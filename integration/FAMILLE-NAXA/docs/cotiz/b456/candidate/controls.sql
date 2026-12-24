-- Candidate after network.sql. Only internal server processes can approve campaigns or agreements.
begin;
create table public.cz_b4_affiliation (
 hub uuid not null references public.cz_b1_groups(id),
 local_group uuid not null references public.cz_b1_groups(id),
 central_approval uuid references public.cz_b1_profiles(id),
 local_approval uuid references public.cz_b1_profiles(id),
 aggregates_allowed boolean not null default false,
 valid_until timestamptz not null,
 revoked_at timestamptz,
 primary key(hub,local_group), check(hub<>local_group)
);
create function public.cz_b4_summary(actor_id uuid, session_id uuid, hub_id uuid)
returns table(group_id uuid, active_count bigint)
language sql stable security invoker set search_path=pg_catalog as $$
 select a.local_group,count(distinct m.member_id)
 from public.cz_b4_affiliation a
 join public.cz_b1_groups hub on hub.id=a.hub and hub.creator=a.central_approval and hub.state='active'
 join public.cz_b1_groups sub on sub.id=a.local_group and sub.creator=a.local_approval and sub.state='active'
 left join public.cz_b1_memberships m on m.group_id=sub.id and m.active
 where public.cz_b1_session_valid(actor_id,session_id) is true
 and a.hub=hub_id and hub.creator=actor_id and a.aggregates_allowed
 and a.valid_until>now() and a.revoked_at is null
 and exists(select 1 from public.cz_b1_profiles p where p.id=actor_id and p.verified)
 and exists(select 1 from public.cz_b1_memberships h where h.group_id=hub_id and h.member_id=actor_id and h.active)
 group by a.local_group
$$;
create table public.cz_b4_campaign (
 id uuid primary key default gen_random_uuid(),
 group_id uuid not null references public.cz_b1_groups(id),
 zone text not null check(length(trim(zone)) between 1 and 120),
 audience text not null check(length(trim(audience)) between 1 and 120),
 budget_xaf integer not null check(budget_xaf>0),
 invoice_id uuid unique, reviewed_at timestamptz, paid_at timestamptz, stopped_at timestamptz,
 starts_at timestamptz not null, ends_at timestamptz not null,
 daily_cap integer not null check(daily_cap>0), check(ends_at>starts_at)
);
create table public.cz_b4_delivery (
 campaign uuid references public.cz_b4_campaign(id), viewer uuid references public.cz_b1_profiles(id),
 day_key date, impressions integer not null check(impressions>0),
 primary key(campaign,viewer,day_key)
);
-- Placement séparé. Ne modifie ni les vues organiques, ni le score, ni les abonnements.
create function public.cz_b4_placement(actor_id uuid,session_id uuid,campaign_id uuid,zone_key text)
returns jsonb language plpgsql security invoker set search_path=pg_catalog as $$
declare item public.cz_b4_campaign%rowtype; total integer;
begin
 if public.cz_b1_session_valid(actor_id,session_id) is not true then raise exception 'unauthorized';end if;
 select c.* into item from public.cz_b4_campaign c join public.cz_b1_groups g on g.id=c.group_id
 where c.id=campaign_id and c.zone=zone_key and c.invoice_id is not null and c.paid_at<=now()
 and c.reviewed_at<=now() and c.stopped_at is null and now()>=c.starts_at and now()<c.ends_at
 and g.state='active' and g.dossier->>'visibility'='public' for share;
 if not found then return null;end if;
 insert into public.cz_b4_delivery as d values(item.id,actor_id,(now() at time zone 'Africa/Douala')::date,1)
 on conflict(campaign,viewer,day_key) do update set impressions=d.impressions+1
 where d.impressions<item.daily_cap returning impressions into total;
 if total is null then return null;end if;
 return jsonb_build_object('group_id',item.group_id,'campaign_id',item.id,'sponsored',true,'label','Sponsorisé');
end $$;
create table public.cz_b5_recording_choices (
 meeting uuid references cotiz_network_private.meetings(id),
 participant uuid references public.cz_b1_profiles(id),
 policy_version uuid not null, recording boolean not null default false,
 transcription boolean not null default false, changed_at timestamptz not null default now(),
 primary key(meeting,participant),check(not transcription or recording)
);
create function public.cz_b5_choice(actor_id uuid,session_id uuid,meeting_id_in uuid,policy_id uuid,record_ok boolean,voice_ok boolean)
returns void language plpgsql security invoker set search_path=pg_catalog as $$
begin
 if public.cz_b1_session_valid(actor_id,session_id) is not true or not exists(
 select 1 from cotiz_network_private.meetings t join public.cz_b1_memberships m on m.group_id=t.group_id
 join public.cz_b1_groups g on g.id=t.group_id and g.state='active'
 where t.id=meeting_id_in and m.member_id=actor_id and m.active and
 (t.host=actor_id or exists(select 1 from cotiz_network_private.notices n where n.meeting_id=t.id and n.recipient=actor_id)))
 then raise exception 'forbidden';end if;
 insert into public.cz_b5_recording_choices values(meeting_id_in,actor_id,policy_id,record_ok,voice_ok,now())
 on conflict(meeting,participant) do update set policy_version=excluded.policy_version,recording=excluded.recording,
 transcription=excluded.transcription,changed_at=clock_timestamp();
end $$;
-- Internal predicate only. Roster supplied by media server. Recheck on every change and before every segment.
create function public.cz_b5_permitted(mid uuid,policy_id uuid,participants uuid[],voice boolean)
returns boolean language sql stable security invoker set search_path=pg_catalog as $$
 select coalesce(cardinality(participants)>0 and voice is not null and exists(
 select 1 from cotiz_network_private.meetings t join public.cz_b1_groups g on g.id=t.group_id
 where t.id=mid and g.state='active' and t.host=any(participants)
 and not exists(select 1 from unnest(participants) who(uid) where not exists(
 select 1 from public.cz_b5_recording_choices c join public.cz_b1_memberships m on m.member_id=c.participant
 where m.group_id=t.group_id and m.active and c.meeting=t.id and c.participant=who.uid
 and (who.uid=t.host or exists(select 1 from cotiz_network_private.notices n where n.meeting_id=t.id and n.recipient=who.uid))
 and c.policy_version=policy_id and c.recording and (not voice or c.transcription)))),false)
$$;
alter table public.cz_b4_affiliation enable row level security;
revoke all on public.cz_b4_affiliation from public,anon,authenticated;
grant select,insert,update on public.cz_b4_affiliation to service_role;
alter table public.cz_b4_campaign enable row level security;
revoke all on public.cz_b4_campaign from public,anon,authenticated;
grant select,insert,update on public.cz_b4_campaign to service_role;
alter table public.cz_b4_delivery enable row level security;
revoke all on public.cz_b4_delivery from public,anon,authenticated;
grant select,insert,update on public.cz_b4_delivery to service_role;
alter table public.cz_b5_recording_choices enable row level security;
revoke all on public.cz_b5_recording_choices from public,anon,authenticated;
grant select,insert,update on public.cz_b5_recording_choices to service_role;
revoke all on function public.cz_b4_summary(uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function public.cz_b4_summary(uuid,uuid,uuid) to service_role;
revoke all on function public.cz_b4_placement(uuid,uuid,uuid,text) from public,anon,authenticated;
grant execute on function public.cz_b4_placement(uuid,uuid,uuid,text) to service_role;
revoke all on function public.cz_b5_choice(uuid,uuid,uuid,uuid,boolean,boolean) from public,anon,authenticated;
grant execute on function public.cz_b5_choice(uuid,uuid,uuid,uuid,boolean,boolean) to service_role;
revoke all on function public.cz_b5_permitted(uuid,uuid,uuid[],boolean) from public,anon,authenticated;
grant execute on function public.cz_b5_permitted(uuid,uuid,uuid[],boolean) to service_role;
commit;
