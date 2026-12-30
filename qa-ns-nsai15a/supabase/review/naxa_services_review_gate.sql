-- Controlled review only. No grant rows or customer data are provisioned.
begin;
create schema ns_review_private;
revoke all on schema ns_review_private from public,anon,authenticated;
create table ns_review_private.eligibility(
 org uuid not null, member uuid not null, synthetic boolean not null default false,
 professional_adult boolean not null default false, region_eligible boolean not null default false,
 valid_until timestamptz not null, primary key(org,member)
);
create table ns_review_private.daily_budget(
 org uuid not null, day_utc date not null, remaining integer not null check(remaining>=0),
 primary key(org,day_utc)
);
alter table ns_review_private.eligibility enable row level security;
alter table ns_review_private.daily_budget enable row level security;
revoke all on all tables in schema ns_review_private from public,anon,authenticated;
create function public.ns_review_gate_v1(p_org uuid,p_reserve boolean)
returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare actor_id uuid; accepted boolean:=false;
begin
 select t.id into strict actor_id from public.ns_members t
 join public.ns_accounts u on t.account_id=u.id
 join public.ns_devices d on d.account_id=u.id
 join public.ns_organizations o on o.id=t.org_id
 join ns_review_private.eligibility e on e.org=t.org_id and e.member=t.id
 where t.org_id=p_org and t.id=public.ns_current_member_id(p_org)
 and u.auth_user_id=auth.uid() and u.status='active' and not u.password_change_required
 and d.session_id=auth.jwt()->>'session_id' and d.revoked_at is null
 and t.status='active' and t.role_code='promoter' and o.status='active'
 and e.synthetic and e.professional_adult and e.region_eligible and e.valid_until>clock_timestamp()
 and exists(select 1 from public.ns_sites s where s.org_id=p_org and s.status='active'
   and public.ns_can_access_site(p_org,s.id) and public.ns_can_manage_site(p_org,s.id))
 for share of t,u,d,o,e;
 if (public.ns_subscription_access_state(p_org) @> '{"state":"active","paid_access":true}'::jsonb) is not true then raise insufficient_privilege;end if;
 if p_reserve then
   update ns_review_private.daily_budget set remaining=remaining-1
   where org=p_org and day_utc=(clock_timestamp() at time zone 'UTC')::date and remaining>0;
   accepted:=found;
 end if;
 return jsonb_build_object('app','naxa-services','tenant',p_org,'actor',actor_id,'role','promoter',
   'stage','synthetic','audience','adult_professional','active',true,'entitled',true,'regionEligible',true,'reserved',accepted);
end$$;
revoke all on function public.ns_review_gate_v1(uuid,boolean) from public,anon,service_role,authenticated;
grant execute on function public.ns_review_gate_v1(uuid,boolean) to authenticated;
commit;
