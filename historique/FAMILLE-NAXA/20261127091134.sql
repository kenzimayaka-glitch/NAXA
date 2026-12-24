set local lock_timeout='3s';set local statement_timeout='45s';
do $guard$ begin
 if (select count(*) from public.ns_accounts)<>0 or to_regclass('public.ns_roster_shifts') is not null or to_regclass('public.ns_attendance_evidence') is not null or to_regclass('public.ns_internal_meetings') is not null or exists(select 1 from storage.buckets where id='ns-attendance-selfies') then raise exception 'NS_HOSTED_BASELINE_CHANGED';end if;
end $guard$;
create temporary table ns_qa_existing_procs on commit drop as select p.oid from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public';
create temporary table ns_qa_existing_tables on commit drop as select c.oid from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public';

-- Candidate: manager policy and immutable proof, isolated until clients and sync are qualified.
create table public.ns_attendance_policies (
 org_id uuid not null, site_id uuid not null, event_type text not null check(event_type in ('staff_clock_in','staff_break_start','staff_break_end','staff_clock_out')),
 require_gps boolean not null default false, require_selfie boolean not null default false,
 revision bigint not null default 1, updated_at timestamptz not null default now(), updated_by uuid not null,
 primary key(org_id,site_id,event_type), foreign key(site_id,org_id) references public.ns_sites(id,org_id),
 foreign key(updated_by,org_id) references public.ns_members(id,org_id));
alter table public.ns_attendance_policies enable row level security;
revoke all on public.ns_attendance_policies from public,anon,authenticated;
grant select,insert,update on public.ns_attendance_policies to authenticated;
create policy ns_attendance_policy_read on public.ns_attendance_policies for select to authenticated using(public.ns_can_access_site(org_id,site_id));
create policy ns_attendance_policy_create on public.ns_attendance_policies for insert to authenticated with check(public.ns_can_manage_site(org_id,site_id) and updated_by=public.ns_current_member_id(org_id));
create policy ns_attendance_policy_update on public.ns_attendance_policies for update to authenticated using(public.ns_can_manage_site(org_id,site_id)) with check(public.ns_can_manage_site(org_id,site_id) and updated_by=public.ns_current_member_id(org_id));
create function public.ns_attendance_policy_version() returns trigger language plpgsql set search_path='' as $$
begin
 if tg_op='UPDATE' then
  if (new.org_id,new.site_id,new.event_type) is distinct from (old.org_id,old.site_id,old.event_type) then raise exception 'NS_ATTENDANCE_POLICY_IMMUTABLE_KEY'; end if;
  new.revision:=old.revision+1;
 else new.revision:=1; end if;
 new.updated_at:=clock_timestamp(); return new;
end $$;
revoke all on function public.ns_attendance_policy_version() from public,anon,authenticated;
do $acl$ begin
 if has_function_privilege('anon','public.ns_attendance_policy_version()','EXECUTE') or has_function_privilege('authenticated','public.ns_attendance_policy_version()','EXECUTE') then raise exception 'NS_ATTENDANCE_INTERNAL_TRIGGER_EXPOSED'; end if;
end $acl$;
create trigger ns_attendance_policy_version before insert or update on public.ns_attendance_policies for each row execute function public.ns_attendance_policy_version();
create table public.ns_attendance_evidence (
 event_id uuid primary key references public.ns_staff_time_events(id) deferrable initially deferred,
 org_id uuid not null, site_id uuid not null, member_id uuid not null, event_type text not null,
 policy_revision bigint not null, required_gps boolean not null, required_selfie boolean not null,
 latitude double precision, longitude double precision, accuracy_m double precision, gps_captured_at timestamptz,
 selfie_path text unique, selfie_captured_at timestamptz, received_at timestamptz not null default clock_timestamp(),
 foreign key(site_id,org_id) references public.ns_sites(id,org_id), foreign key(member_id,org_id) references public.ns_members(id,org_id),
 check ((latitude is null and longitude is null and accuracy_m is null and gps_captured_at is null) or (latitude is not null and longitude is not null and accuracy_m is not null and gps_captured_at is not null and latitude between -90 and 90 and longitude between -180 and 180 and accuracy_m > 0 and accuracy_m <= 500)),
 check ((selfie_path is null)=(selfie_captured_at is null)), check(not required_gps or latitude is not null), check(not required_selfie or selfie_path is not null));
alter table public.ns_attendance_evidence enable row level security;
revoke all on public.ns_attendance_evidence from public,anon,authenticated;
grant select on public.ns_attendance_evidence to authenticated;
create policy ns_attendance_evidence_read on public.ns_attendance_evidence for select to authenticated using(public.ns_can_access_site(org_id,site_id) and (member_id=public.ns_current_member_id(org_id) or public.ns_can_manage_site(org_id,site_id)));
insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types) values('ns-attendance-selfies','ns-attendance-selfies',false,2097152,array['image/jpeg']);
create function public.ns_attendance_selfie_upload_allowed(p_name text) returns boolean language sql stable security definer set search_path='' as $$
 select exists(select 1 from public.ns_members m join public.ns_sites s on s.org_id=m.org_id where m.id=public.ns_current_member_id(m.org_id) and public.ns_can_operate_site(m.org_id,s.id)
 and p_name ~ ('^'||m.org_id::text||'/'||s.id::text||'/'||m.id::text||'/[0-9a-f]{8}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{4}-[0-9a-f]{12}[.]jpg$')
 and not exists(select 1 from public.ns_attendance_evidence e where e.selfie_path=p_name))
$$;
create function public.ns_attendance_selfie_read_allowed(p_name text) returns boolean language sql stable security invoker set search_path='' as $$ select exists(select 1 from public.ns_attendance_evidence e where e.selfie_path=p_name) $$;
revoke all on function public.ns_attendance_selfie_upload_allowed(text),public.ns_attendance_selfie_read_allowed(text) from public,anon,authenticated;
grant execute on function public.ns_attendance_selfie_upload_allowed(text),public.ns_attendance_selfie_read_allowed(text) to authenticated;
create policy ns_attendance_selfie_insert on storage.objects for insert to authenticated with check(bucket_id='ns-attendance-selfies' and public.ns_attendance_selfie_upload_allowed(name));
create policy ns_attendance_selfie_read on storage.objects for select to authenticated using(bucket_id='ns-attendance-selfies' and public.ns_attendance_selfie_read_allowed(name));
create policy ns_attendance_selfie_insert_guard on storage.objects as restrictive for insert to authenticated with check(bucket_id<>'ns-attendance-selfies' or public.ns_attendance_selfie_upload_allowed(name));
create policy ns_attendance_selfie_read_guard on storage.objects as restrictive for select to authenticated using(bucket_id<>'ns-attendance-selfies' or public.ns_attendance_selfie_read_allowed(name));
create policy ns_attendance_selfie_update_guard on storage.objects as restrictive for update to authenticated using(bucket_id<>'ns-attendance-selfies') with check(bucket_id<>'ns-attendance-selfies');
create policy ns_attendance_selfie_delete_guard on storage.objects as restrictive for delete to authenticated using(bucket_id<>'ns-attendance-selfies');
create policy ns_attendance_selfie_anon_guard on storage.objects as restrictive for all to anon using(bucket_id<>'ns-attendance-selfies') with check(bucket_id<>'ns-attendance-selfies');
create function public.ns_attendance_guard() returns trigger language plpgsql security definer set search_path='' as $$
declare p public.ns_attendance_policies%rowtype; e public.ns_attendance_evidence%rowtype;
begin
 if new.actor_member_id is distinct from new.staff_member_id or new.actor_member_id is distinct from public.ns_current_member_id(new.org_id) then raise exception 'NS_ATTENDANCE_SELF_ONLY'; end if;
 select * into p from public.ns_attendance_policies where org_id=new.org_id and site_id=new.site_id and event_type=new.event_type;
 select * into e from public.ns_attendance_evidence where event_id=new.id;
 if coalesce(p.require_gps,false) or coalesce(p.require_selfie,false) or e.event_id is not null then
  if e.event_id is null or (e.org_id,e.site_id,e.member_id,e.event_type,e.policy_revision,e.required_gps,e.required_selfie) is distinct from (new.org_id,new.site_id,new.staff_member_id,new.event_type,coalesce(p.revision,0),coalesce(p.require_gps,false),coalesce(p.require_selfie,false)) then raise exception 'NS_ATTENDANCE_EVIDENCE_REQUIRED'; end if;
 end if; return new;
end $$;
revoke all on function public.ns_attendance_guard() from public,anon,authenticated;
create trigger ns_attendance_guard before insert on public.ns_staff_time_events for each row execute function public.ns_attendance_guard();
drop policy ns_staff_time_events_select on public.ns_staff_time_events;
create policy ns_staff_time_events_select on public.ns_staff_time_events for select to authenticated using(public.ns_can_access_site(org_id,site_id) and (staff_member_id=public.ns_current_member_id(org_id) or public.ns_can_manage_site(org_id,site_id)));
create function public.ns_record_staff_time_with_evidence(p_event_id uuid,p_org_id uuid,p_site_id uuid,p_workstation_id uuid,p_event_type text,p_occurred_at timestamptz,p_policy_revision bigint,p_latitude double precision,p_longitude double precision,p_accuracy_m double precision,p_gps_captured_at timestamptz,p_selfie_captured_at timestamptz)
 returns jsonb language plpgsql security definer set search_path='' as $$
declare m uuid; n text; p public.ns_attendance_policies%rowtype; path text; existing public.ns_staff_time_events%rowtype;
begin
 m:=public.ns_current_member_id(p_org_id);
 if m is null or not public.ns_can_operate_site(p_org_id,p_site_id) then raise exception 'NS_ATTENDANCE_FORBIDDEN'; end if;
 select display_name into n from public.ns_members where id=m and org_id=p_org_id;
 perform pg_catalog.pg_advisory_xact_lock(pg_catalog.hashtextextended(p_event_id::text,0));
 select * into existing from public.ns_staff_time_events where id=p_event_id;
 if found then
  if (existing.org_id,existing.site_id,existing.staff_member_id,existing.event_type,existing.occurred_at,existing.workstation_id) is distinct from (p_org_id,p_site_id,m,p_event_type,p_occurred_at,p_workstation_id) then raise exception 'NS_ATTENDANCE_EVENT_CONFLICT'; end if;
  return jsonb_build_object('time_event_id',p_event_id,'recorded',true,'duplicate',true);
 end if;
 select * into p from public.ns_attendance_policies where org_id=p_org_id and site_id=p_site_id and event_type=p_event_type;
 if p_policy_revision is distinct from coalesce(p.revision,0) then raise exception 'NS_ATTENDANCE_POLICY_CHANGED'; end if;
 if p_occurred_at is null or p_occurred_at > clock_timestamp()+interval '1 minute' or p_occurred_at < clock_timestamp()-interval '5 minutes' then raise exception 'NS_ATTENDANCE_TIME_INVALID'; end if;
 if coalesce(p.require_gps,false) and (p_latitude is null or p_longitude is null or p_accuracy_m is null or p_gps_captured_at is null) then raise exception 'NS_ATTENDANCE_GPS_REQUIRED'; end if;
 if p_gps_captured_at is not null and abs(extract(epoch from p_gps_captured_at-p_occurred_at))>120 then raise exception 'NS_ATTENDANCE_GPS_STALE'; end if;
 if coalesce(p.require_selfie,false) and p_selfie_captured_at is null then raise exception 'NS_ATTENDANCE_SELFIE_REQUIRED'; end if;
 if p_selfie_captured_at is not null then
  if abs(extract(epoch from p_selfie_captured_at-p_occurred_at))>120 then raise exception 'NS_ATTENDANCE_SELFIE_STALE'; end if;
  path:=p_org_id::text||'/'||p_site_id::text||'/'||m::text||'/'||p_event_id::text||'.jpg';
  if not exists(select 1 from storage.objects o where o.bucket_id='ns-attendance-selfies' and o.name=path and o.owner_id=auth.uid()::text and o.created_at>=p_occurred_at-interval '2 minutes' and o.metadata->>'mimetype'='image/jpeg') then raise exception 'NS_ATTENDANCE_SELFIE_MISSING'; end if;
 end if;
 insert into public.ns_attendance_evidence(event_id,org_id,site_id,member_id,event_type,policy_revision,required_gps,required_selfie,latitude,longitude,accuracy_m,gps_captured_at,selfie_path,selfie_captured_at)
 values(p_event_id,p_org_id,p_site_id,m,p_event_type,coalesce(p.revision,0),coalesce(p.require_gps,false),coalesce(p.require_selfie,false),p_latitude,p_longitude,p_accuracy_m,p_gps_captured_at,path,p_selfie_captured_at);
 return public.ns_record_staff_time_event(p_event_id,p_org_id,p_site_id,p_workstation_id,m,n,p_event_type,p_occurred_at);
end $$;
revoke all on function public.ns_record_staff_time_with_evidence(uuid,uuid,uuid,uuid,text,timestamptz,bigint,double precision,double precision,double precision,timestamptz,timestamptz) from public,anon,authenticated;
grant execute on function public.ns_record_staff_time_with_evidence(uuid,uuid,uuid,uuid,text,timestamptz,bigint,double precision,double precision,double precision,timestamptz,timestamptz) to authenticated;



-- Candidate follow-on: four canonical operations use the existing atomic sync.
create function public.ns_record_attendance_sync(p_org uuid,p_site uuid,p_event_type text,p_payload jsonb)
returns jsonb language plpgsql security invoker set search_path='' as $$
declare e jsonb:=p_payload->'attendance_evidence';
begin
 if (p_payload->>'staff_member_id')::uuid is distinct from public.ns_current_member_id(p_org) then raise exception 'NS_ATTENDANCE_SELF_ONLY'; end if;
 if e is null then
  return public.ns_record_staff_time_event((p_payload->>'time_event_id')::uuid,p_org,p_site,nullif(p_payload->>'workstation_id','')::uuid,(p_payload->>'staff_member_id')::uuid,p_payload->>'staff_name_snapshot',p_event_type,(p_payload->>'occurred_at')::timestamptz);
 end if;
 if jsonb_typeof(e)<>'object' then raise exception 'NS_ATTENDANCE_EVIDENCE_INVALID'; end if;
 return public.ns_record_staff_time_with_evidence((p_payload->>'time_event_id')::uuid,p_org,p_site,nullif(p_payload->>'workstation_id','')::uuid,p_event_type,(p_payload->>'occurred_at')::timestamptz,(e->>'policy_revision')::bigint,(e->>'latitude')::double precision,(e->>'longitude')::double precision,(e->>'accuracy_m')::double precision,(e->>'gps_captured_at')::timestamptz,(e->>'selfie_captured_at')::timestamptz);
end $$;
revoke all on function public.ns_record_attendance_sync(uuid,uuid,text,jsonb) from public,anon,authenticated;
do $patch$ declare d text; old text; event text; projection text:='public.ns_sync_redact_payload(p_payload || jsonb_build_object(''actor_member_id'', v_member_id, ''server_result'', coalesce(v_result, ''{}''::jsonb)))';
begin
 select pg_get_functiondef('public.ns_apply_sync_event(uuid,uuid,uuid,uuid,uuid,bigint,text,text,text,jsonb)'::regprocedure) into d;
 foreach event in array array['staff_clock_in','staff_break_start','staff_break_end','staff_clock_out'] loop
 old:=format($fmt$v_result := public.ns_record_staff_time_event(
        (p_payload->>'time_event_id')::uuid,p_org_id,p_site_id,
        nullif(p_payload->>'workstation_id','')::uuid,(p_payload->>'staff_member_id')::uuid,
        p_payload->>'staff_name_snapshot',%L,(p_payload->>'occurred_at')::timestamptz
      );$fmt$,event);
 if strpos(d,old)=0 then raise exception 'NS_ATTENDANCE_SYNC_PATCH_DRIFT: %',event; end if;
 d:=replace(d,old,format('v_result := public.ns_record_attendance_sync(p_org_id,p_site_id,%L,p_payload);',event));
 end loop;
 if strpos(d,projection)=0 then raise exception 'NS_ATTENDANCE_PROJECTION_PATCH_DRIFT'; end if;
 d:=replace(d,projection,$projection$case when p_action_code in ('staff_clock_in.recorded','staff_break_start.recorded','staff_break_end.recorded','staff_clock_out.recorded') then jsonb_build_object('time_event_id',p_payload->>'time_event_id','staff_member_id',v_member_id,'staff_name_snapshot',p_payload->>'staff_name_snapshot','occurred_at',p_payload->>'occurred_at','workstation_id',p_payload->>'workstation_id','org_id',p_org_id,'site_id',p_site_id,'actor_member_id',v_member_id,'server_result',v_result) else $projection$||projection||' end');
 execute d;
 select pg_get_functiondef('public.ns_pull_sync_changes(uuid,uuid,bigint,integer)'::regprocedure) into d;
 old:='and c.source_device_id <> p_device_id';
 if strpos(d,old)=0 then raise exception 'NS_ATTENDANCE_PULL_PATCH_DRIFT'; end if;
 d:=replace(d,old,old||$filter$
    and (c.action_code not in ('staff_clock_in.recorded','staff_break_start.recorded','staff_break_end.recorded','staff_clock_out.recorded')
      or c.projection_json->>'staff_member_id'=v_member_id::text
      or public.ns_can_manage_site(p_org_id,c.site_id))$filter$);
 execute d;
end $patch$;
revoke execute on function public.ns_record_staff_time_with_evidence(uuid,uuid,uuid,uuid,text,timestamptz,bigint,double precision,double precision,double precision,timestamptz,timestamptz) from authenticated;



-- v15 candidate: private temporary proof staging; durable sync contains only the reference.
create table public.ns_attendance_staged_proof(
 event_id uuid primary key,org_id uuid not null,site_id uuid not null,member_id uuid not null,workstation_id uuid,
 event_type text not null check(event_type in ('staff_clock_in','staff_break_start','staff_break_end','staff_clock_out')),
 occurred_at timestamptz not null,policy_revision bigint not null,latitude double precision,longitude double precision,
 accuracy_m double precision,gps_captured_at timestamptz,selfie_captured_at timestamptz,
 expires_at timestamptz not null default (clock_timestamp()+interval '5 minutes'),
 foreign key(site_id,org_id) references public.ns_sites(id,org_id),
 foreign key(member_id,org_id) references public.ns_members(id,org_id),
 check((latitude is null and longitude is null and accuracy_m is null and gps_captured_at is null) or
 (latitude is not null and longitude is not null and accuracy_m is not null and gps_captured_at is not null and latitude between -90 and 90 and longitude between -180 and 180 and accuracy_m>0 and accuracy_m<=500)));
alter table public.ns_attendance_staged_proof enable row level security;
revoke all on public.ns_attendance_staged_proof from public,anon,authenticated;
create function public.ns_stage_attendance_proof(p_event_id uuid,p_org uuid,p_site uuid,p_post uuid,p_event text,p_occurred timestamptz,p_revision bigint,p_latitude double precision,p_longitude double precision,p_accuracy double precision,p_gps_at timestamptz,p_selfie_at timestamptz)
returns jsonb language plpgsql security definer set search_path='' as $f$
declare m uuid:=public.ns_current_member_id(p_org); p public.ns_attendance_policies%rowtype; s public.ns_attendance_staged_proof%rowtype; path text;
begin
 if m is null or not public.ns_can_operate_site(p_org,p_site) or not exists(select 1 from public.ns_organizations where id=p_org and business_mode in ('single_site_multi_workstation','multi_site_network')) or p_event_id is null or p_event is null or p_event not in ('staff_clock_in','staff_break_start','staff_break_end','staff_clock_out') then raise exception 'NS_PROOF_FORBIDDEN';end if;
 if p_post is not null and not public.ns_can_operate_workstation(p_org,p_site,p_post) then raise exception 'NS_PROOF_FORBIDDEN';end if;
 if p_occurred is null or p_occurred>clock_timestamp()+interval '1 minute' or p_occurred<clock_timestamp()-interval '5 minutes' then raise exception 'NS_PROOF_TIME_INVALID';end if;
 select * into p from public.ns_attendance_policies where org_id=p_org and site_id=p_site and event_type=p_event;
 if p_revision is distinct from coalesce(p.revision,0) then raise exception 'NS_ATTENDANCE_POLICY_CHANGED';end if;
 if coalesce(p.require_gps,false) and (p_latitude is null or p_longitude is null or p_accuracy is null or p_gps_at is null) then raise exception 'NS_ATTENDANCE_GPS_REQUIRED';end if;
 if coalesce(p.require_selfie,false) and p_selfie_at is null then raise exception 'NS_ATTENDANCE_SELFIE_REQUIRED';end if;
 if (p_gps_at is not null and abs(extract(epoch from p_gps_at-p_occurred))>120) or (p_selfie_at is not null and abs(extract(epoch from p_selfie_at-p_occurred))>120) then raise exception 'NS_PROOF_STALE';end if;
 if p_selfie_at is not null then
  path:=p_org::text||'/'||p_site::text||'/'||m::text||'/'||p_event_id::text||'.jpg';
  if not exists(select 1 from storage.objects o where o.bucket_id='ns-attendance-selfies' and o.name=path and o.owner_id=auth.uid()::text and o.created_at>=p_occurred-interval '2 minutes' and o.metadata->>'mimetype'='image/jpeg') then raise exception 'NS_ATTENDANCE_SELFIE_MISSING';end if;
 end if;
 perform pg_catalog.pg_advisory_xact_lock(pg_catalog.hashtextextended(p_event_id::text,0));
 if exists(select 1 from public.ns_staff_time_events where id=p_event_id) then raise exception 'NS_PROOF_ALREADY_USED';end if;
 select * into s from public.ns_attendance_staged_proof where event_id=p_event_id;
 if found then
  if (s.org_id,s.site_id,s.member_id,s.workstation_id,s.event_type,s.occurred_at,s.policy_revision,s.latitude,s.longitude,s.accuracy_m,s.gps_captured_at,s.selfie_captured_at) is distinct from (p_org,p_site,m,p_post,p_event,p_occurred,p_revision,p_latitude,p_longitude,p_accuracy,p_gps_at,p_selfie_at) or s.expires_at<clock_timestamp() then raise exception 'NS_PROOF_CONFLICT';end if;
 else
  insert into public.ns_attendance_staged_proof(event_id,org_id,site_id,member_id,workstation_id,event_type,occurred_at,policy_revision,latitude,longitude,accuracy_m,gps_captured_at,selfie_captured_at,expires_at)
  values(p_event_id,p_org,p_site,m,p_post,p_event,p_occurred,p_revision,p_latitude,p_longitude,p_accuracy,p_gps_at,p_selfie_at,least(p_occurred+interval '5 minutes',clock_timestamp()+interval '5 minutes'));
 end if;
 return jsonb_build_object('proof_ref',p_event_id,'staged',true);
end $f$;
revoke all on function public.ns_stage_attendance_proof(uuid,uuid,uuid,uuid,text,timestamptz,bigint,double precision,double precision,double precision,timestamptz,timestamptz) from public,anon,authenticated;
grant execute on function public.ns_stage_attendance_proof(uuid,uuid,uuid,uuid,text,timestamptz,bigint,double precision,double precision,double precision,timestamptz,timestamptz) to authenticated;
create or replace function public.ns_record_attendance_sync(p_org uuid,p_site uuid,p_event_type text,p_payload jsonb)
returns jsonb language plpgsql security invoker set search_path='' as $f$
declare s public.ns_attendance_staged_proof%rowtype; m uuid:=public.ns_current_member_id(p_org); eid uuid:=(p_payload->>'time_event_id')::uuid; v jsonb;
begin
 if (p_payload->>'staff_member_id')::uuid is distinct from m then raise exception 'NS_ATTENDANCE_SELF_ONLY';end if;
 if p_payload ? 'attendance_evidence' or p_payload ? 'latitude' or p_payload ? 'longitude' or p_payload ? 'selfie_path' then raise exception 'NS_RAW_PROOF_FORBIDDEN';end if;
 if not (p_payload ? 'attendance_proof_ref') then
  return public.ns_record_staff_time_event(eid,p_org,p_site,nullif(p_payload->>'workstation_id','')::uuid,m,p_payload->>'staff_name_snapshot',p_event_type,(p_payload->>'occurred_at')::timestamptz);
 end if;
 if (p_payload->>'attendance_proof_ref')::uuid is distinct from eid then raise exception 'NS_PROOF_CONFLICT';end if;
 perform pg_catalog.pg_advisory_xact_lock(pg_catalog.hashtextextended(eid::text,0));
 select * into s from public.ns_attendance_staged_proof where event_id=eid for update;
 if not found or s.expires_at<clock_timestamp() or (s.org_id,s.site_id,s.member_id,s.workstation_id,s.event_type,s.occurred_at) is distinct from (p_org,p_site,m,nullif(p_payload->>'workstation_id','')::uuid,p_event_type,(p_payload->>'occurred_at')::timestamptz) then raise exception 'NS_PROOF_EXPIRED_OR_FORBIDDEN';end if;
 v:=public.ns_record_staff_time_with_evidence(eid,p_org,p_site,s.workstation_id,p_event_type,s.occurred_at,s.policy_revision,s.latitude,s.longitude,s.accuracy_m,s.gps_captured_at,s.selfie_captured_at);
 delete from public.ns_attendance_staged_proof where event_id=eid;
 return v;
end $f$;
-- Policy history and fail-closed UI changes use compare-and-set.
create table public.ns_attendance_policy_history(
 org_id uuid not null,site_id uuid not null,event_type text not null,revision bigint not null,
 require_gps boolean not null,require_selfie boolean not null,changed_by uuid not null,changed_at timestamptz not null,
 primary key(org_id,site_id,event_type,revision));
alter table public.ns_attendance_policy_history enable row level security;
revoke all on public.ns_attendance_policy_history from public,anon,authenticated;
grant select on public.ns_attendance_policy_history to authenticated;
create policy ns_attendance_history_read on public.ns_attendance_policy_history for select to authenticated using(public.ns_can_manage_site(org_id,site_id));
create function public.ns_attendance_history_trigger() returns trigger language plpgsql security definer set search_path='' as $f$
begin insert into public.ns_attendance_policy_history values(new.org_id,new.site_id,new.event_type,new.revision,new.require_gps,new.require_selfie,new.updated_by,new.updated_at);return new;end $f$;
revoke all on function public.ns_attendance_history_trigger() from public,anon,authenticated;
create trigger ns_attendance_history after insert or update on public.ns_attendance_policies for each row execute function public.ns_attendance_history_trigger();
create function public.ns_set_attendance_policy(p_org uuid,p_site uuid,p_event text,p_revision bigint,p_gps boolean,p_selfie boolean) returns jsonb language plpgsql security definer set search_path='' as $f$
declare m uuid:=public.ns_current_member_id(p_org); p public.ns_attendance_policies%rowtype;
begin
 if m is null or not public.ns_can_manage_site(p_org,p_site) or not exists(select 1 from public.ns_organizations where id=p_org and business_mode in ('single_site_multi_workstation','multi_site_network')) or p_event is null or p_event not in ('staff_clock_in','staff_break_start','staff_break_end','staff_clock_out') or p_gps is null or p_selfie is null then raise exception 'NS_POLICY_FORBIDDEN';end if;
 perform pg_catalog.pg_advisory_xact_lock(pg_catalog.hashtextextended(p_org::text||':'||p_site::text||':'||p_event,0));
 select * into p from public.ns_attendance_policies where org_id=p_org and site_id=p_site and event_type=p_event;
 if p_revision is distinct from coalesce(p.revision,0) then raise exception 'NS_ATTENDANCE_POLICY_CHANGED';end if;
 insert into public.ns_attendance_policies(org_id,site_id,event_type,require_gps,require_selfie,updated_by) values(p_org,p_site,p_event,p_gps,p_selfie,m)
 on conflict(org_id,site_id,event_type) do update set require_gps=excluded.require_gps,require_selfie=excluded.require_selfie,updated_by=excluded.updated_by returning * into p;
 return jsonb_build_object('revision',p.revision,'require_gps',p.require_gps,'require_selfie',p.require_selfie);
end $f$;
revoke all on function public.ns_set_attendance_policy(uuid,uuid,text,bigint,boolean,boolean) from public,anon,authenticated;
grant execute on function public.ns_set_attendance_policy(uuid,uuid,text,bigint,boolean,boolean) to authenticated;
revoke insert,update on public.ns_attendance_policies from authenticated;
-- Cleanup of expired staging and unlinked Storage objects is a separate server worker gate.



-- v16 candidate: review restricted to self or strictly superior authorized manager.
create function public.ns_attendance_review_allowed(p_event uuid) returns boolean language sql stable security definer set search_path='' as $f$
 select exists(
 select 1 from public.ns_staff_time_events e join public.ns_members a on a.org_id=e.org_id and a.id=public.ns_current_member_id(e.org_id)
 join public.ns_members t on t.org_id=e.org_id and t.id=e.staff_member_id
 join public.ns_organizations o on o.id=e.org_id
 where e.id=p_event and o.status='active' and a.status='active'
 and public.ns_erp_access_reason(e.org_id)<>'blocked'
 and (public.ns_can_access_site(e.org_id,e.site_id) or (e.workstation_id is not null and public.ns_can_access_workstation(e.org_id,e.site_id,e.workstation_id)))
 and (a.id=t.id or (o.business_mode in ('single_site_multi_workstation','multi_site_network')
 and (case a.role_code when 'promoter' then 40 when 'network_manager' then 30 when 'site_manager' then 20 when 'workstation_manager' then 10 else 0 end)>
 (case t.role_code when 'promoter' then 40 when 'network_manager' then 30 when 'site_manager' then 20 when 'workstation_manager' then 10 else 0 end)
 and exists(select 1 from public.ns_member_scopes x where x.org_id=e.org_id and x.member_id=a.id and x.can_manage and
 ((a.role_code='promoter' and x.scope_type='organization') or
 (a.role_code in ('promoter','network_manager','site_manager') and x.scope_type='site' and x.site_id=e.site_id) or
 (a.role_code='workstation_manager' and x.scope_type='workstation' and x.site_id=e.site_id and x.workstation_id=e.workstation_id))))))
 $f$;
revoke all on function public.ns_attendance_review_allowed(uuid) from public,anon,authenticated;
grant execute on function public.ns_attendance_review_allowed(uuid) to authenticated;
drop policy ns_attendance_evidence_read on public.ns_attendance_evidence;
create policy ns_attendance_evidence_read on public.ns_attendance_evidence for select to authenticated using(public.ns_attendance_review_allowed(event_id));
create function public.ns_attendance_review(p_org uuid,p_site uuid,p_before timestamptz default now(),p_limit integer default 30)
returns table(event_id uuid,member_name text,event_type text,occurred_at timestamptz,required_gps boolean,required_selfie boolean,latitude double precision,longitude double precision,accuracy_m double precision,gps_captured_at timestamptz,selfie_path text,selfie_captured_at timestamptz,policy_revision bigint)
language sql stable security definer set search_path='' as $f$
 select e.event_id,t.staff_name_snapshot,e.event_type,t.occurred_at,e.required_gps,e.required_selfie,e.latitude,e.longitude,e.accuracy_m,e.gps_captured_at,e.selfie_path,e.selfie_captured_at,e.policy_revision
 from public.ns_attendance_evidence e join public.ns_staff_time_events t on t.id=e.event_id
 where e.org_id=p_org and e.site_id=p_site and t.occurred_at<p_before and public.ns_attendance_review_allowed(e.event_id)
 order by t.occurred_at desc,e.event_id desc limit greatest(1,least(coalesce(p_limit,30),100))
 $f$;
revoke all on function public.ns_attendance_review(uuid,uuid,timestamptz,integer) from public,anon,authenticated;
grant execute on function public.ns_attendance_review(uuid,uuid,timestamptz,integer) to authenticated;
-- No direct deletion from storage.objects. Binary cleanup must use the Storage API in a separate worker.
create function public.ns_purge_expired_attendance_staging(p_limit integer default 100) returns integer
language plpgsql security definer set search_path='' as $f$
declare n integer;
begin
 with expired as (select event_id from public.ns_attendance_staged_proof where expires_at<clock_timestamp() order by expires_at limit greatest(1,least(coalesce(p_limit,100),500)) for update skip locked)
 delete from public.ns_attendance_staged_proof s using expired e where s.event_id=e.event_id;
 get diagnostics n=row_count;return n;
end $f$;
revoke all on function public.ns_purge_expired_attendance_staging(integer) from public,anon,authenticated;
grant execute on function public.ns_purge_expired_attendance_staging(integer) to service_role;



-- Planning candidate. Install only in disposable qualification until UI and delivery pass.
create function public.ns_roster_enabled(p_org uuid) returns boolean language sql stable security definer set search_path='' as $$
 select auth.uid() is not null and public.ns_current_member_id(p_org) is not null and exists(select 1 from public.ns_organizations o where o.id=p_org and o.status='active' and o.business_mode in ('single_site_multi_workstation','multi_site_network'))
$$;
create function public.ns_roster_rank(p_role text) returns integer language sql immutable set search_path='' as $$
 select case p_role when 'promoter' then 40 when 'network_manager' then 30 when 'site_manager' then 20 when 'workstation_manager' then 10 else 0 end
$$;
create function public.ns_roster_can_manage(p_org uuid,p_site uuid,p_post uuid,p_member uuid) returns boolean language sql stable security definer set search_path='' as $$
 select public.ns_roster_enabled(p_org) and public.ns_erp_access_reason(p_org)<>'blocked' and exists(
 select 1 from public.ns_members a join public.ns_members t on t.org_id=a.org_id
 join public.ns_sites s on s.org_id=a.org_id and s.id=p_site and s.status='active'
 where a.id=public.ns_current_member_id(p_org) and a.org_id=p_org and t.id=p_member and t.status='active'
 and public.ns_roster_rank(a.role_code)>public.ns_roster_rank(t.role_code)
 and (p_post is null or exists(select 1 from public.ns_workstations w where w.id=p_post and w.org_id=p_org and w.site_id=p_site and w.status='active'))
 and exists(select 1 from public.ns_member_scopes x where x.org_id=p_org and x.member_id=a.id and x.can_manage and (
 (a.role_code='promoter' and x.scope_type='organization')
 or (a.role_code in ('network_manager','site_manager') and x.scope_type='site' and x.site_id=p_site)
 or (a.role_code='workstation_manager' and p_post is not null and x.scope_type='workstation' and x.site_id=p_site and x.workstation_id=p_post)))
 and exists(select 1 from public.ns_member_scopes x where x.org_id=p_org and x.member_id=t.id and (x.can_operate or x.can_manage) and (
 x.scope_type='organization' or (x.scope_type='site' and x.site_id=p_site) or (x.scope_type='workstation' and x.site_id=p_site and x.workstation_id=p_post))))
$$;
create function public.ns_roster_can_read(p_org uuid,p_site uuid,p_post uuid,p_member uuid) returns boolean language sql stable security definer set search_path='' as $$
 select public.ns_roster_enabled(p_org) and (p_member=public.ns_current_member_id(p_org) or public.ns_roster_can_manage(p_org,p_site,p_post,p_member))
$$;
revoke all on function public.ns_roster_enabled(uuid),public.ns_roster_rank(text),public.ns_roster_can_manage(uuid,uuid,uuid,uuid),public.ns_roster_can_read(uuid,uuid,uuid,uuid) from public,anon,authenticated;
grant execute on function public.ns_roster_enabled(uuid),public.ns_roster_can_manage(uuid,uuid,uuid,uuid),public.ns_roster_can_read(uuid,uuid,uuid,uuid) to authenticated;
create table public.ns_roster_shifts(
 id uuid primary key, org_id uuid not null, site_id uuid not null, workstation_id uuid, member_id uuid not null,
 starts_at timestamptz not null, ends_at timestamptz not null, planned_break_minutes integer not null default 0,
 tolerance_minutes integer not null default 10, status text not null check(status in ('published','cancelled')),
 revision bigint not null check(revision>0), updated_by uuid not null, updated_at timestamptz not null,
 change_reason text not null check(length(trim(change_reason)) between 1 and 500),
 foreign key(site_id,org_id) references public.ns_sites(id,org_id),
 foreign key(workstation_id,site_id,org_id) references public.ns_workstations(id,site_id,org_id),
 foreign key(member_id,org_id) references public.ns_members(id,org_id),
 foreign key(updated_by,org_id) references public.ns_members(id,org_id),
 check(ends_at>starts_at and ends_at<=starts_at+interval '24 hours'),
 check(planned_break_minutes>=0 and planned_break_minutes<extract(epoch from ends_at-starts_at)/60),
 check(tolerance_minutes between 0 and 120));
create index ns_roster_member_period on public.ns_roster_shifts(org_id,member_id,starts_at,ends_at) where status='published';
create table public.ns_roster_revisions(
 shift_id uuid not null references public.ns_roster_shifts(id), revision bigint not null,
 org_id uuid not null, site_id uuid not null, workstation_id uuid, member_id uuid not null,
 starts_at timestamptz not null, ends_at timestamptz not null, planned_break_minutes integer not null,
 tolerance_minutes integer not null,status text not null,updated_by uuid not null,updated_at timestamptz not null,change_reason text not null,
 primary key(shift_id,revision));
create table public.ns_roster_acknowledgements(
 shift_id uuid not null, revision bigint not null, org_id uuid not null, site_id uuid not null, workstation_id uuid, member_id uuid not null,
 acknowledged_at timestamptz not null default clock_timestamp(), primary key(shift_id,revision),
 foreign key(shift_id,revision) references public.ns_roster_revisions(shift_id,revision));
alter table public.ns_roster_shifts enable row level security;
alter table public.ns_roster_revisions enable row level security;
alter table public.ns_roster_acknowledgements enable row level security;
revoke all on public.ns_roster_shifts,public.ns_roster_revisions,public.ns_roster_acknowledgements from public,anon,authenticated;
grant select on public.ns_roster_shifts,public.ns_roster_revisions,public.ns_roster_acknowledgements to authenticated;
create policy ns_roster_shift_read on public.ns_roster_shifts for select to authenticated using(public.ns_roster_can_read(org_id,site_id,workstation_id,member_id));
create policy ns_roster_revision_read on public.ns_roster_revisions for select to authenticated using(public.ns_roster_can_read(org_id,site_id,workstation_id,member_id));
create policy ns_roster_ack_read on public.ns_roster_acknowledgements for select to authenticated using(public.ns_roster_can_read(org_id,site_id,workstation_id,member_id));
create function public.ns_publish_roster_shift(p_id uuid,p_org uuid,p_site uuid,p_post uuid,p_member uuid,p_starts timestamptz,p_ends timestamptz,p_break integer,p_tolerance integer,p_status text,p_expected_revision bigint,p_reason text)
returns jsonb language plpgsql security definer set search_path='' as $$
declare v public.ns_roster_shifts%rowtype; old public.ns_roster_shifts%rowtype; v_notification uuid; v_locale text; v_message jsonb; v_actor uuid;
begin
 if p_id is null or p_expected_revision is null or p_status not in ('published','cancelled') or p_reason is null or length(trim(p_reason)) not between 1 and 500 then raise exception 'NS_ROSTER_INVALID'; end if;
 if not public.ns_roster_can_manage(p_org,p_site,p_post,p_member) then raise exception 'NS_ROSTER_FORBIDDEN'; end if;
 v_actor:=public.ns_current_member_id(p_org);
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_member::text||':roster',0));
 select * into old from public.ns_roster_shifts where id=p_id for update;
 if found then
  if (old.org_id,old.member_id) is distinct from (p_org,p_member) or not public.ns_roster_can_manage(old.org_id,old.site_id,old.workstation_id,old.member_id) then raise exception 'NS_ROSTER_FORBIDDEN'; end if;
  -- A lost response may be retried only with the identical command by the same actor.
  if old.revision=p_expected_revision+1 and old.updated_by=v_actor and
     (old.site_id,old.workstation_id,old.starts_at,old.ends_at,old.planned_break_minutes,old.tolerance_minutes,old.status,old.change_reason)
     is not distinct from (p_site,p_post,p_starts,p_ends,p_break,p_tolerance,p_status,trim(p_reason)) then
   select n.id into v_notification from public.ns_notification_outbox n where n.org_id=p_org and n.recipient_member_id=p_member and n.idempotency_key='staff-schedule:'||p_id::text||':'||old.revision::text;
   if v_notification is null then raise exception 'NS_ROSTER_RECEIPT_MISSING'; end if;
   return jsonb_build_object('id',old.id,'revision',old.revision,'status',old.status,'notification_id',v_notification);
  end if;
  if old.revision<>p_expected_revision then raise exception 'NS_ROSTER_REVISION_CONFLICT'; end if;
  if old.status='cancelled' then raise exception 'NS_ROSTER_CANCELLED'; end if;
  if p_status='cancelled' and (old.site_id,old.workstation_id,old.starts_at,old.ends_at,old.planned_break_minutes,old.tolerance_minutes) is distinct from (p_site,p_post,p_starts,p_ends,p_break,p_tolerance) then raise exception 'NS_ROSTER_CANCEL_CHANGE'; end if;
 else
  if p_expected_revision<>0 or p_status<>'published' then raise exception 'NS_ROSTER_REVISION_CONFLICT'; end if;
 end if;
 if p_starts is null or p_ends is null or p_ends<=p_starts or p_ends>p_starts+interval '24 hours' or p_break is null or p_break<0 or p_break>=extract(epoch from p_ends-p_starts)/60 or p_tolerance is null or p_tolerance not between 0 and 120 then raise exception 'NS_ROSTER_TIME_INVALID'; end if;
 if p_status='published' and exists(select 1 from public.ns_roster_shifts s where s.org_id=p_org and s.member_id=p_member and s.id<>p_id and s.status='published' and s.starts_at<p_ends and p_starts<s.ends_at) then raise exception 'NS_ROSTER_OVERLAP'; end if;
 insert into public.ns_roster_shifts(id,org_id,site_id,workstation_id,member_id,starts_at,ends_at,planned_break_minutes,tolerance_minutes,status,revision,updated_by,updated_at,change_reason)
 values(p_id,p_org,p_site,p_post,p_member,p_starts,p_ends,p_break,p_tolerance,p_status,p_expected_revision+1,v_actor,clock_timestamp(),trim(p_reason))
 on conflict(id) do update set site_id=excluded.site_id,workstation_id=excluded.workstation_id,starts_at=excluded.starts_at,ends_at=excluded.ends_at,planned_break_minutes=excluded.planned_break_minutes,tolerance_minutes=excluded.tolerance_minutes,status=excluded.status,revision=excluded.revision,updated_by=excluded.updated_by,updated_at=excluded.updated_at,change_reason=excluded.change_reason
 where ns_roster_shifts.org_id=excluded.org_id and ns_roster_shifts.member_id=excluded.member_id and ns_roster_shifts.revision=p_expected_revision
 returning * into v;
 if not found then raise exception 'NS_ROSTER_REVISION_CONFLICT'; end if;
 insert into public.ns_roster_revisions select v.id,v.revision,v.org_id,v.site_id,v.workstation_id,v.member_id,v.starts_at,v.ends_at,v.planned_break_minutes,v.tolerance_minutes,v.status,v.updated_by,v.updated_at,v.change_reason;
 select coalesce(m.preferred_locale,o.default_locale,'fr') into v_locale from public.ns_members m join public.ns_organizations o on o.id=m.org_id where m.id=p_member;
 v_message:=case v_locale when 'en' then jsonb_build_object('title','Work schedule updated','body','Open your schedule to review and acknowledge the latest change.')
 when 'ff-CM' then jsonb_build_object('title','Feere golle hesɗitinaama','body','Uddit feere golle maa ngam ƴeewtaade baylugol kesol.')
 else jsonb_build_object('title','Planning de service mis à jour','body','Consultez votre planning et confirmez la prise de connaissance.') end;
 v_message:=v_message||jsonb_build_object('route','/team','shift_id',p_id,'revision',v.revision);
 insert into public.ns_notification_outbox(org_id,site_id,recipient_member_id,channel,event_code,idempotency_key,payload_redacted)
 values(p_org,p_site,p_member,'push','staff_schedule.updated','staff-schedule:'||p_id::text||':'||v.revision::text,v_message)
 returning id into v_notification;
 -- In-app visible even without a push token. Push worker later updates the SAME inbox record.
 insert into public.ns_notification_inbox(org_id,site_id,member_id,notification_id,event_code,payload_redacted,status,sent_at)
 values(p_org,p_site,p_member,v_notification,'staff_schedule.updated',v_message,'sent',clock_timestamp());
 return jsonb_build_object('id',v.id,'revision',v.revision,'status',v.status,'notification_id',v_notification);
end $$;
create function public.ns_ack_roster_shift(p_id uuid,p_revision bigint) returns jsonb language plpgsql security definer set search_path='' as $$
declare v public.ns_roster_shifts%rowtype;
begin
 select * into v from public.ns_roster_shifts where id=p_id for share;
 if not found or not public.ns_roster_enabled(v.org_id) or public.ns_current_member_id(v.org_id) is distinct from v.member_id then raise exception 'NS_ROSTER_FORBIDDEN'; end if;
 if v.revision is distinct from p_revision then raise exception 'NS_ROSTER_REVISION_CONFLICT'; end if;
 insert into public.ns_roster_acknowledgements(shift_id,revision,org_id,site_id,workstation_id,member_id) values(v.id,v.revision,v.org_id,v.site_id,v.workstation_id,v.member_id) on conflict do nothing;
 return jsonb_build_object('id',v.id,'revision',v.revision,'acknowledged',true);
end $$;
revoke all on function public.ns_publish_roster_shift(uuid,uuid,uuid,uuid,uuid,timestamptz,timestamptz,integer,integer,text,bigint,text),public.ns_ack_roster_shift(uuid,bigint) from public,anon,authenticated;
grant execute on function public.ns_publish_roster_shift(uuid,uuid,uuid,uuid,uuid,timestamptz,timestamptz,integer,integer,text,bigint,text),public.ns_ack_roster_shift(uuid,bigint) to authenticated;

-- Atomic bounded publication; each item uses the canonical authorized, idempotent RPC.
create function public.ns_publish_roster_batch(p_commands jsonb) returns jsonb
language plpgsql security invoker set search_path='' as $fn$
declare c jsonb; receipts jsonb:='[]'::jsonb;
begin
 if jsonb_typeof(p_commands) is distinct from 'array' then raise exception 'NS_ROSTER_BATCH_INVALID'; end if;
 if jsonb_array_length(p_commands) not between 2 and 31 then raise exception 'NS_ROSTER_BATCH_INVALID'; end if;
 if exists(select 1 from jsonb_array_elements(p_commands) e where jsonb_typeof(e) is distinct from 'object'
  or e->>'p_id' is null or e->>'p_org' is null or e->>'p_member' is null or e->>'p_expected_revision' is distinct from '0'
  or e->>'p_status' is distinct from 'published') then raise exception 'NS_ROSTER_BATCH_INVALID'; end if;
 if (select count(distinct (e->>'p_id')::uuid) from jsonb_array_elements(p_commands) e)<>jsonb_array_length(p_commands) then raise exception 'NS_ROSTER_BATCH_INVALID'; end if;
 -- Deterministic member lock order for concurrent multi-member batches.
 for c in select e from jsonb_array_elements(p_commands) e order by (e->>'p_org')::uuid,(e->>'p_member')::uuid,(e->>'p_id')::uuid loop
  receipts:=receipts||jsonb_build_array(public.ns_publish_roster_shift(
    (c->>'p_id')::uuid,(c->>'p_org')::uuid,(c->>'p_site')::uuid,(c->>'p_post')::uuid,(c->>'p_member')::uuid,
    (c->>'p_starts')::timestamptz,(c->>'p_ends')::timestamptz,(c->>'p_break')::integer,(c->>'p_tolerance')::integer,
    c->>'p_status',0,c->>'p_reason'));
 end loop;
 return jsonb_build_object('receipts',receipts);
end $fn$;
revoke all on function public.ns_publish_roster_batch(jsonb) from public,anon,authenticated;
grant execute on function public.ns_publish_roster_batch(jsonb) to authenticated;




create table public.ns_roster_clock_links(
 event_id uuid primary key references public.ns_staff_time_events(id),
 shift_id uuid not null, revision bigint not null, org_id uuid not null, site_id uuid not null, workstation_id uuid, member_id uuid not null,
 foreign key(shift_id,revision) references public.ns_roster_revisions(shift_id,revision));
alter table public.ns_roster_clock_links enable row level security;
revoke all on public.ns_roster_clock_links from public,anon,authenticated;
grant select on public.ns_roster_clock_links to authenticated;
create policy ns_roster_clock_read on public.ns_roster_clock_links for select to authenticated using(public.ns_roster_can_read(org_id,site_id,workstation_id,member_id));
create function public.ns_roster_link_clock() returns trigger language plpgsql security definer set search_path='' as $fn$
declare v public.ns_roster_shifts%rowtype; l public.ns_roster_clock_links%rowtype; n integer;
begin
 if not exists(select 1 from public.ns_organizations o where o.id=new.org_id and o.business_mode in ('single_site_multi_workstation','multi_site_network') and o.status='active') or new.staff_member_id is distinct from new.actor_member_id then return new; end if;
 perform pg_advisory_xact_lock(hashtextextended(new.org_id::text||':'||new.staff_member_id::text||':roster',0));
 if new.event_type='staff_clock_in' then
  select count(*) into n from public.ns_roster_shifts s where s.org_id=new.org_id and s.site_id=new.site_id and s.member_id=new.staff_member_id and s.status='published' and (s.workstation_id is null or s.workstation_id=new.workstation_id) and new.occurred_at>=s.starts_at and new.occurred_at<s.ends_at;
  if n=1 then
   select * into v from public.ns_roster_shifts s where s.org_id=new.org_id and s.site_id=new.site_id and s.member_id=new.staff_member_id and s.status='published' and (s.workstation_id is null or s.workstation_id=new.workstation_id) and new.occurred_at>=s.starts_at and new.occurred_at<s.ends_at;
  elsif n=0 then
   select count(*) into n from public.ns_roster_shifts s where s.org_id=new.org_id and s.site_id=new.site_id and s.member_id=new.staff_member_id and s.status='published' and (s.workstation_id is null or s.workstation_id=new.workstation_id) and new.occurred_at>=s.starts_at-interval '2 hours' and new.occurred_at<s.starts_at;
   if n=1 then select * into v from public.ns_roster_shifts s where s.org_id=new.org_id and s.site_id=new.site_id and s.member_id=new.staff_member_id and s.status='published' and (s.workstation_id is null or s.workstation_id=new.workstation_id) and new.occurred_at>=s.starts_at-interval '2 hours' and new.occurred_at<s.starts_at; end if;
  end if;
  if v.id is not null then insert into public.ns_roster_clock_links values(new.id,v.id,v.revision,new.org_id,new.site_id,v.workstation_id,new.staff_member_id); end if;
 else
  select cl.* into l from public.ns_staff_time_events e join public.ns_roster_clock_links cl on cl.event_id=e.id where e.org_id=new.org_id and e.site_id=new.site_id and e.staff_member_id=new.staff_member_id and e.sequence_no=new.sequence_no-1;
  if found then insert into public.ns_roster_clock_links values(new.id,l.shift_id,l.revision,l.org_id,l.site_id,l.workstation_id,l.member_id); end if;
 end if;
 return new;
end $fn$;
revoke all on function public.ns_roster_link_clock() from public,anon,authenticated;
create trigger ns_roster_link_clock after insert on public.ns_staff_time_events for each row execute function public.ns_roster_link_clock();
create view public.ns_roster_service_comparison with (security_invoker=true) as
with paired as (
 select c.shift_id,c.revision,e.event_type,e.occurred_at,e.sequence_no,
 lead(e.event_type) over(partition by c.shift_id,c.revision order by e.sequence_no) next_type,
 lead(e.occurred_at) over(partition by c.shift_id,c.revision order by e.sequence_no) next_at
 from public.ns_roster_clock_links c join public.ns_staff_time_events e on e.id=c.event_id
), totals as (
 select shift_id,revision,min(occurred_at) filter(where event_type='staff_clock_in') actual_start,
 max(occurred_at) filter(where event_type='staff_clock_out') actual_end,
 count(*) filter(where event_type='staff_clock_in') starts_count,
 count(*) filter(where event_type='staff_clock_out') ends_count,
 coalesce(sum(extract(epoch from next_at-occurred_at)/60) filter(where event_type='staff_break_start' and next_type='staff_break_end'),0)::integer actual_break_minutes
 from paired group by shift_id,revision
)
select s.id shift_id,s.org_id,s.site_id,s.workstation_id,s.member_id,s.revision current_revision,r.revision baseline_revision,
 r.starts_at planned_start,r.ends_at planned_end,r.planned_break_minutes,r.tolerance_minutes,s.status,
 t.actual_start,t.actual_end,t.actual_break_minutes,
 case when t.actual_start is not null then greatest(0,floor(extract(epoch from t.actual_start-r.starts_at)/60)::integer) end late_minutes,
 case when t.actual_end is not null and t.starts_count=t.ends_count then greatest(0,floor(extract(epoch from r.ends_at-t.actual_end)/60)::integer) end early_departure_minutes,
 case when t.actual_end is not null and t.starts_count=t.ends_count then greatest(0,floor(extract(epoch from t.actual_end-r.ends_at)/60)::integer) end extra_minutes,
 case when t.actual_start is null and s.status='cancelled' then 'cancelled'
 when t.actual_start is null and now()>=r.ends_at then 'unmatched_review'
 when t.actual_start is null then 'awaiting_clock_in'
 when t.actual_end is null or t.starts_count<>t.ends_count then 'in_service_or_incomplete'
 when t.starts_count<>1 then 'multiple_sessions_review'
 when t.actual_start>r.starts_at+make_interval(mins=>r.tolerance_minutes) or t.actual_end<r.ends_at-make_interval(mins=>r.tolerance_minutes) or t.actual_end>r.ends_at+make_interval(mins=>r.tolerance_minutes) or abs(t.actual_break_minutes-r.planned_break_minutes)>r.tolerance_minutes then 'variance_review'
 else 'within_tolerance' end comparison_status
 from public.ns_roster_shifts s left join totals t on t.shift_id=s.id
 join public.ns_roster_revisions r on r.shift_id=s.id and r.revision=coalesce(t.revision,s.revision);
revoke all on public.ns_roster_service_comparison from public,anon,authenticated;
grant select on public.ns_roster_service_comparison to authenticated;

-- A justification and a decision are independent of the immutable clock and planning history.
create table public.ns_roster_justifications(
 shift_id uuid not null, baseline_revision bigint not null, org_id uuid not null, site_id uuid not null,
 workstation_id uuid, member_id uuid not null, explanation text not null check(length(trim(explanation)) between 1 and 1000),
 submitted_at timestamptz not null default clock_timestamp(),
 decision text check(decision in ('accepted','rejected')), decision_reason text,
 decided_by uuid, decided_at timestamptz,
 primary key(shift_id,baseline_revision),
 foreign key(shift_id,baseline_revision) references public.ns_roster_revisions(shift_id,revision),
 foreign key(member_id,org_id) references public.ns_members(id,org_id),
 foreign key(decided_by,org_id) references public.ns_members(id,org_id),
 check((decision is null and decision_reason is null and decided_by is null and decided_at is null)
    or (decision is not null and decision_reason is not null and length(trim(decision_reason)) between 1 and 1000 and decided_by is not null and decided_at is not null)));
alter table public.ns_roster_justifications enable row level security;
revoke all on public.ns_roster_justifications from public,anon,authenticated;
grant select on public.ns_roster_justifications to authenticated;
create policy ns_roster_justification_read on public.ns_roster_justifications for select to authenticated
 using(public.ns_roster_can_read(org_id,site_id,workstation_id,member_id));

create function public.ns_submit_roster_justification(p_shift uuid,p_revision bigint,p_explanation text)
returns jsonb language plpgsql security definer set search_path='' as $fn$
declare r public.ns_roster_revisions%rowtype; j public.ns_roster_justifications%rowtype;
begin
 select * into r from public.ns_roster_revisions where shift_id=p_shift and revision=p_revision;
 if not found or not public.ns_roster_enabled(r.org_id) or public.ns_current_member_id(r.org_id) is distinct from r.member_id
 or public.ns_erp_access_reason(r.org_id)='blocked' then raise exception 'NS_ROSTER_JUSTIFICATION_FORBIDDEN'; end if;
 if p_explanation is null or length(trim(p_explanation)) not between 1 and 1000 then raise exception 'NS_ROSTER_JUSTIFICATION_INVALID'; end if;
 perform pg_advisory_xact_lock(hashtextextended(r.org_id::text||':'||r.member_id::text||':roster',0));
 select * into j from public.ns_roster_justifications where shift_id=p_shift and baseline_revision=p_revision;
 if found then
  if j.explanation is distinct from trim(p_explanation) then raise exception 'NS_ROSTER_JUSTIFICATION_CONFLICT'; end if;
 else
  if not exists(select 1 from public.ns_roster_service_comparison c where c.shift_id=p_shift and c.baseline_revision=p_revision
      and c.comparison_status in ('variance_review','unmatched_review','multiple_sessions_review')) then raise exception 'NS_ROSTER_JUSTIFICATION_NOT_REVIEWABLE'; end if;
  insert into public.ns_roster_justifications(shift_id,baseline_revision,org_id,site_id,workstation_id,member_id,explanation)
   values(p_shift,p_revision,r.org_id,r.site_id,r.workstation_id,r.member_id,trim(p_explanation)) returning * into j;
 end if;
 return jsonb_build_object('shift_id',j.shift_id,'baseline_revision',j.baseline_revision,'submitted',true,'decision',j.decision);
end $fn$;
create function public.ns_decide_roster_justification(p_shift uuid,p_revision bigint,p_decision text,p_reason text)
returns jsonb language plpgsql security definer set search_path='' as $fn$
declare j public.ns_roster_justifications%rowtype; actor uuid;
begin
 select * into j from public.ns_roster_justifications where shift_id=p_shift and baseline_revision=p_revision for update;
 if not found or not public.ns_roster_can_manage(j.org_id,j.site_id,j.workstation_id,j.member_id) then raise exception 'NS_ROSTER_JUSTIFICATION_FORBIDDEN'; end if;
 actor:=public.ns_current_member_id(j.org_id);
 if p_decision is null or p_decision not in ('accepted','rejected') or p_reason is null or length(trim(p_reason)) not between 1 and 1000 then raise exception 'NS_ROSTER_JUSTIFICATION_INVALID'; end if;
 if j.decision is not null then
  if (j.decision,j.decision_reason,j.decided_by) is distinct from (p_decision,trim(p_reason),actor) then raise exception 'NS_ROSTER_JUSTIFICATION_CONFLICT'; end if;
 else
  update public.ns_roster_justifications set decision=p_decision,decision_reason=trim(p_reason),decided_by=actor,decided_at=clock_timestamp()
   where shift_id=p_shift and baseline_revision=p_revision returning * into j;
 end if;
 return jsonb_build_object('shift_id',j.shift_id,'baseline_revision',j.baseline_revision,'decision',j.decision);
end $fn$;
revoke all on function public.ns_submit_roster_justification(uuid,bigint,text),public.ns_decide_roster_justification(uuid,bigint,text,text) from public,anon,authenticated;
grant execute on function public.ns_submit_roster_justification(uuid,bigint,text),public.ns_decide_roster_justification(uuid,bigint,text,text) to authenticated;

-- B1 operational extensions: scoped availability, atomic replacement and reusable shift templates.
create table public.ns_roster_availability(
 id uuid primary key, org_id uuid not null, site_id uuid not null, workstation_id uuid, member_id uuid not null,
 starts_at timestamptz not null, ends_at timestamptz not null, kind text not null check(kind in ('leave','unavailable')),
 reason text not null check(length(trim(reason)) between 1 and 500),
 status text not null default 'pending' check(status in ('pending','approved','rejected')),
 submitted_at timestamptz not null default clock_timestamp(), decided_by uuid, decided_at timestamptz, decision_reason text,
 foreign key(site_id,org_id) references public.ns_sites(id,org_id),
 foreign key(workstation_id,site_id,org_id) references public.ns_workstations(id,site_id,org_id),
 foreign key(member_id,org_id) references public.ns_members(id,org_id),
 foreign key(decided_by,org_id) references public.ns_members(id,org_id),
 check(ends_at>starts_at and ends_at<=starts_at+interval '366 days'),
 check((status='pending' and decided_by is null and decided_at is null and decision_reason is null)
 or (status<>'pending' and decided_by is not null and decided_at is not null and length(trim(decision_reason)) between 1 and 500)));
create index ns_roster_availability_period on public.ns_roster_availability(org_id,member_id,starts_at,ends_at) where status in ('pending','approved');
alter table public.ns_roster_availability enable row level security;
revoke all on public.ns_roster_availability from public,anon,authenticated;
grant select on public.ns_roster_availability to authenticated;
create policy ns_roster_availability_read on public.ns_roster_availability for select to authenticated using(public.ns_roster_can_read(org_id,site_id,workstation_id,member_id));
create function public.ns_request_roster_availability(p_id uuid,p_org uuid,p_site uuid,p_post uuid,p_start timestamptz,p_end timestamptz,p_kind text,p_reason text)
returns jsonb language plpgsql security definer set search_path='' as $fn$
declare m uuid; a public.ns_roster_availability%rowtype;
begin
 m:=public.ns_current_member_id(p_org);
 if m is null or not public.ns_roster_enabled(p_org) or not exists(select 1 from public.ns_sites where id=p_site and org_id=p_org and status='active')
 or (p_post is null and not public.ns_can_operate_site(p_org,p_site))
 or (p_post is not null and (not public.ns_can_operate_workstation(p_org,p_site,p_post) or not exists(select 1 from public.ns_workstations where id=p_post and org_id=p_org and site_id=p_site and status='active')))
 then raise exception 'NS_ROSTER_AVAILABILITY_FORBIDDEN'; end if;
 if p_id is null or p_start is null or p_end is null or p_end<=p_start or p_end>p_start+interval '366 days' or p_kind is null or p_kind not in ('leave','unavailable') or p_reason is null or length(trim(p_reason)) not between 1 and 500 then raise exception 'NS_ROSTER_AVAILABILITY_INVALID'; end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||m::text||':roster',0));
 select * into a from public.ns_roster_availability where id=p_id;
 if found then
  if (a.org_id,a.site_id,a.workstation_id,a.member_id,a.starts_at,a.ends_at,a.kind,a.reason) is distinct from (p_org,p_site,p_post,m,p_start,p_end,p_kind,trim(p_reason)) then raise exception 'NS_ROSTER_AVAILABILITY_CONFLICT'; end if;
 else
  if p_start<clock_timestamp() then raise exception 'NS_ROSTER_AVAILABILITY_PAST'; end if;
  if exists(select 1 from public.ns_roster_availability x where x.org_id=p_org and x.member_id=m and x.status in ('pending','approved') and x.starts_at<p_end and p_start<x.ends_at) then raise exception 'NS_ROSTER_AVAILABILITY_OVERLAP'; end if;
  insert into public.ns_roster_availability(id,org_id,site_id,workstation_id,member_id,starts_at,ends_at,kind,reason)
  values(p_id,p_org,p_site,p_post,m,p_start,p_end,p_kind,trim(p_reason)) returning * into a;
 end if;
 return jsonb_build_object('id',a.id,'status',a.status);
end $fn$;
create function public.ns_decide_roster_availability(p_id uuid,p_status text,p_reason text)
returns jsonb language plpgsql security definer set search_path='' as $fn$
declare a public.ns_roster_availability%rowtype; actor uuid;
begin
 select * into a from public.ns_roster_availability where id=p_id;
 if not found or not public.ns_roster_can_manage(a.org_id,a.site_id,a.workstation_id,a.member_id) then raise exception 'NS_ROSTER_AVAILABILITY_FORBIDDEN'; end if;
 actor:=public.ns_current_member_id(a.org_id);
 if p_status is null or p_status not in ('approved','rejected') or p_reason is null or length(trim(p_reason)) not between 1 and 500 then raise exception 'NS_ROSTER_AVAILABILITY_INVALID'; end if;
 perform pg_advisory_xact_lock(hashtextextended(a.org_id::text||':'||a.member_id::text||':roster',0));
 select * into a from public.ns_roster_availability where id=p_id for update;
 if a.status<>'pending' then
  if (a.status,a.decided_by,a.decision_reason) is distinct from (p_status,actor,trim(p_reason)) then raise exception 'NS_ROSTER_AVAILABILITY_CONFLICT'; end if;
 else
  if p_status='approved' and (a.starts_at<clock_timestamp() or exists(select 1 from public.ns_roster_shifts s where s.org_id=a.org_id and s.member_id=a.member_id and s.status='published' and s.starts_at<a.ends_at and a.starts_at<s.ends_at)) then raise exception 'NS_ROSTER_AVAILABILITY_SHIFT_CONFLICT'; end if;
  update public.ns_roster_availability set status=p_status,decided_by=actor,decided_at=clock_timestamp(),decision_reason=trim(p_reason) where id=p_id returning * into a;
 end if;
 return jsonb_build_object('id',a.id,'status',a.status);
end $fn$;
create function public.ns_roster_guard_availability() returns trigger language plpgsql security definer set search_path='' as $fn$
begin
 if new.status='published' and exists(select 1 from public.ns_roster_availability a where a.org_id=new.org_id and a.member_id=new.member_id and a.status='approved' and a.starts_at<new.ends_at and new.starts_at<a.ends_at) then raise exception 'NS_ROSTER_MEMBER_UNAVAILABLE'; end if;
 return new;
end $fn$;
create trigger ns_roster_guard_availability before insert or update on public.ns_roster_shifts for each row execute function public.ns_roster_guard_availability();

-- Original shift, acknowledgement and revisions remain intact; replace only a future unstarted shift.
create table public.ns_roster_replacements(
 original_shift_id uuid primary key references public.ns_roster_shifts(id), replacement_shift_id uuid not null unique references public.ns_roster_shifts(id),
 original_revision bigint not null, org_id uuid not null, site_id uuid not null, workstation_id uuid, original_member_id uuid not null,
 replacement_member_id uuid not null, actor_member_id uuid not null, reason text not null, created_at timestamptz not null default clock_timestamp(),
 foreign key(original_shift_id,original_revision) references public.ns_roster_revisions(shift_id,revision));
alter table public.ns_roster_replacements enable row level security;
revoke all on public.ns_roster_replacements from public,anon,authenticated;
create function public.ns_replace_roster_shift(p_shift uuid,p_revision bigint,p_new_shift uuid,p_member uuid,p_reason text)
returns jsonb language plpgsql security definer set search_path='' as $fn$
declare s public.ns_roster_shifts%rowtype; r public.ns_roster_replacements%rowtype; actor uuid;
begin
 select * into s from public.ns_roster_shifts where id=p_shift;
 if not found or not public.ns_roster_can_manage(s.org_id,s.site_id,s.workstation_id,s.member_id) or not public.ns_roster_can_manage(s.org_id,s.site_id,s.workstation_id,p_member) then raise exception 'NS_ROSTER_REPLACEMENT_FORBIDDEN'; end if;
 actor:=public.ns_current_member_id(s.org_id);
 if p_new_shift is null or p_new_shift=p_shift or p_member=s.member_id or p_revision is null or p_reason is null or length(trim(p_reason)) not between 1 and 500 then raise exception 'NS_ROSTER_REPLACEMENT_INVALID'; end if;
 perform pg_advisory_xact_lock(hashtextextended(s.org_id::text||':'||least(s.member_id,p_member)::text||':roster',0));
 perform pg_advisory_xact_lock(hashtextextended(s.org_id::text||':'||greatest(s.member_id,p_member)::text||':roster',0));
 select * into s from public.ns_roster_shifts where id=p_shift for update;
 if not public.ns_roster_can_manage(s.org_id,s.site_id,s.workstation_id,s.member_id) or not public.ns_roster_can_manage(s.org_id,s.site_id,s.workstation_id,p_member) then raise exception 'NS_ROSTER_REPLACEMENT_FORBIDDEN'; end if;
 select * into r from public.ns_roster_replacements where original_shift_id=p_shift;
 if found then
  if (r.original_revision,r.replacement_shift_id,r.replacement_member_id,r.actor_member_id,r.reason) is distinct from (p_revision,p_new_shift,p_member,actor,trim(p_reason)) then raise exception 'NS_ROSTER_REPLACEMENT_CONFLICT'; end if;
 else
  if s.revision<>p_revision or s.status<>'published' or s.starts_at<=clock_timestamp() or exists(select 1 from public.ns_roster_clock_links where shift_id=p_shift) then raise exception 'NS_ROSTER_REPLACEMENT_CONFLICT'; end if;
  perform public.ns_publish_roster_shift(s.id,s.org_id,s.site_id,s.workstation_id,s.member_id,s.starts_at,s.ends_at,s.planned_break_minutes,s.tolerance_minutes,'cancelled',p_revision,trim(p_reason));
  perform public.ns_publish_roster_shift(p_new_shift,s.org_id,s.site_id,s.workstation_id,p_member,s.starts_at,s.ends_at,s.planned_break_minutes,s.tolerance_minutes,'published',0,trim(p_reason));
  insert into public.ns_roster_replacements(original_shift_id,replacement_shift_id,original_revision,org_id,site_id,workstation_id,original_member_id,replacement_member_id,actor_member_id,reason)
  values(p_shift,p_new_shift,p_revision,s.org_id,s.site_id,s.workstation_id,s.member_id,p_member,actor,trim(p_reason));
 end if;
 return jsonb_build_object('original_shift_id',p_shift,'replacement_shift_id',p_new_shift,'replaced',true);
end $fn$;

create table public.ns_roster_templates(
 id uuid primary key, org_id uuid not null, site_id uuid not null, workstation_id uuid, member_id uuid not null,
 name text not null check(length(trim(name)) between 1 and 80),
 start_minute integer not null check(start_minute between 0 and 1439), duration_minutes integer not null check(duration_minutes between 1 and 1440),
 break_minutes integer not null check(break_minutes>=0 and break_minutes<duration_minutes), tolerance_minutes integer not null check(tolerance_minutes between 0 and 120),
 repeat_days integer not null check(repeat_days in (1,7)), repeat_count integer not null check(repeat_count between 1 and 31),
 created_by uuid not null, created_at timestamptz not null default clock_timestamp(), archived_at timestamptz,
 foreign key(site_id,org_id) references public.ns_sites(id,org_id),
 foreign key(workstation_id,site_id,org_id) references public.ns_workstations(id,site_id,org_id),
 foreign key(member_id,org_id) references public.ns_members(id,org_id),
 foreign key(created_by,org_id) references public.ns_members(id,org_id));
alter table public.ns_roster_templates enable row level security;
revoke all on public.ns_roster_templates from public,anon,authenticated;
grant select on public.ns_roster_templates to authenticated;
create policy ns_roster_template_read on public.ns_roster_templates for select to authenticated using(public.ns_roster_can_manage(org_id,site_id,workstation_id,member_id));
create function public.ns_save_roster_template(p_id uuid,p_org uuid,p_site uuid,p_post uuid,p_member uuid,p_name text,p_start integer,p_duration integer,p_break integer,p_tolerance integer,p_step integer,p_count integer)
returns jsonb language plpgsql security definer set search_path='' as $fn$
declare t public.ns_roster_templates%rowtype; actor uuid;
begin
 if not public.ns_roster_can_manage(p_org,p_site,p_post,p_member) then raise exception 'NS_ROSTER_TEMPLATE_FORBIDDEN'; end if;
 actor:=public.ns_current_member_id(p_org);
 if p_id is null or p_name is null or length(trim(p_name)) not between 1 and 80 or p_start is null or p_start not between 0 and 1439 or p_duration is null or p_duration not between 1 and 1440 or p_break is null or p_break<0 or p_break>=p_duration or p_tolerance is null or p_tolerance not between 0 and 120 or p_step is null or p_step not in (1,7) or p_count is null or p_count not between 1 and 31 then raise exception 'NS_ROSTER_TEMPLATE_INVALID'; end if;
 perform pg_advisory_xact_lock(hashtextextended(p_org::text||':'||p_member::text||':roster',0));
 select * into t from public.ns_roster_templates where id=p_id;
 if found then
  if (t.org_id,t.site_id,t.workstation_id,t.member_id,t.name,t.start_minute,t.duration_minutes,t.break_minutes,t.tolerance_minutes,t.repeat_days,t.repeat_count,t.created_by) is distinct from (p_org,p_site,p_post,p_member,trim(p_name),p_start,p_duration,p_break,p_tolerance,p_step,p_count,actor) then raise exception 'NS_ROSTER_TEMPLATE_CONFLICT'; end if;
 else
  insert into public.ns_roster_templates(id,org_id,site_id,workstation_id,member_id,name,start_minute,duration_minutes,break_minutes,tolerance_minutes,repeat_days,repeat_count,created_by)
  values(p_id,p_org,p_site,p_post,p_member,trim(p_name),p_start,p_duration,p_break,p_tolerance,p_step,p_count,actor) returning * into t;
 end if;
 return jsonb_build_object('id',t.id,'saved',true);
end $fn$;
create function public.ns_archive_roster_template(p_id uuid) returns jsonb language plpgsql security definer set search_path='' as $fn$
declare t public.ns_roster_templates%rowtype;
begin
 select * into t from public.ns_roster_templates where id=p_id for update;
 if not found or not public.ns_roster_can_manage(t.org_id,t.site_id,t.workstation_id,t.member_id) then raise exception 'NS_ROSTER_TEMPLATE_FORBIDDEN'; end if;
 update public.ns_roster_templates set archived_at=coalesce(archived_at,clock_timestamp()) where id=p_id;
 return jsonb_build_object('id',p_id,'archived',true);
end $fn$;

-- Current revision reminders. Generic message contains no attendance or HR details.
create function public.ns_roster_schedule_reminders() returns trigger language plpgsql security definer set search_path='' as $fn$
declare locale text; msg jsonb;
begin
 update public.ns_notification_outbox set status='cancelled',claim_token=null,claim_expires_at=null
 where org_id=new.org_id and channel='push' and event_code in ('staff_schedule.reminder','staff_schedule.unacknowledged')
 and payload_redacted->>'shift_id'=new.id::text and status in ('pending','processing');
 if new.status='published' and new.starts_at>clock_timestamp() then
  select coalesce(m.preferred_locale,o.default_locale,'fr') into locale from public.ns_members m join public.ns_organizations o on o.id=m.org_id where m.id=new.member_id;
  msg:=case locale when 'en' then jsonb_build_object('title','Upcoming work shift','body','Check your current schedule.') when 'ff-CM' then jsonb_build_object('title','Golle arde','body','Ƴeewto feere golle maa.') else jsonb_build_object('title','Service à venir','body','Consultez votre planning actuel.') end;
  msg:=msg||jsonb_build_object('route','/team','shift_id',new.id,'revision',new.revision);
  insert into public.ns_notification_outbox(org_id,site_id,recipient_member_id,channel,event_code,idempotency_key,payload_redacted,scheduled_at)
  values(new.org_id,new.site_id,new.member_id,'push','staff_schedule.reminder','staff-schedule-reminder:'||new.id||':'||new.revision,msg,greatest(clock_timestamp(),new.starts_at-interval '30 minutes')) on conflict do nothing;
 end if;
 return new;
end $fn$;
create trigger ns_roster_schedule_reminders after insert or update on public.ns_roster_shifts for each row execute function public.ns_roster_schedule_reminders();

-- Alert only when an active appointment intersects a shift but no current published
-- shift at the same site/compatible post fully covers that appointment.
create function public.ns_roster_alerts(p_org uuid,p_site uuid)
returns table(shift_id uuid,revision bigint,unacknowledged_due boolean,appointment_conflicts bigint)
language sql stable security definer set search_path='' as $fn$
 select s.id,s.revision,
 (s.status='published' and s.starts_at<=now()+interval '30 minutes' and not exists(select 1 from public.ns_roster_acknowledgements a where a.shift_id=s.id and a.revision=s.revision)),
 (select count(*) from public.ns_appointments a where a.org_id=s.org_id and a.site_id=s.site_id and a.assigned_member_id=s.member_id and a.status in ('requested','booked','confirmed','arrived') and a.starts_at<s.ends_at and s.starts_at<a.ends_at
 and (s.workstation_id is null or a.workstation_id=s.workstation_id)
 and not exists(select 1 from public.ns_roster_shifts x where x.org_id=a.org_id and x.site_id=a.site_id and x.member_id=a.assigned_member_id and x.status='published' and x.starts_at<=a.starts_at and x.ends_at>=a.ends_at and (x.workstation_id is null or x.workstation_id=a.workstation_id)))
 from public.ns_roster_shifts s where s.org_id=p_org and s.site_id=p_site and public.ns_roster_can_manage(s.org_id,s.site_id,s.workstation_id,s.member_id)
 order by s.starts_at desc limit 200
$fn$;
revoke all on function public.ns_request_roster_availability(uuid,uuid,uuid,uuid,timestamptz,timestamptz,text,text),public.ns_decide_roster_availability(uuid,text,text),public.ns_replace_roster_shift(uuid,bigint,uuid,uuid,text),public.ns_save_roster_template(uuid,uuid,uuid,uuid,uuid,text,integer,integer,integer,integer,integer,integer),public.ns_archive_roster_template(uuid),public.ns_roster_alerts(uuid,uuid),public.ns_roster_guard_availability(),public.ns_roster_schedule_reminders() from public,anon,authenticated;
grant execute on function public.ns_request_roster_availability(uuid,uuid,uuid,uuid,timestamptz,timestamptz,text,text),public.ns_decide_roster_availability(uuid,text,text),public.ns_replace_roster_shift(uuid,bigint,uuid,uuid,text),public.ns_save_roster_template(uuid,uuid,uuid,uuid,uuid,text,integer,integer,integer,integer,integer,integer),public.ns_archive_roster_template(uuid),public.ns_roster_alerts(uuid,uuid) to authenticated;

create function public.ns_roster_own_posts(p_org uuid,p_site uuid)
returns table(workstation_id uuid,workstation_name text) language sql stable security definer set search_path='' as $fn$
 select null::uuid,null::text where public.ns_roster_enabled(p_org) and public.ns_can_operate_site(p_org,p_site)
 and exists(select 1 from public.ns_sites where org_id=p_org and id=p_site and status='active')
 union all select w.id,w.name from public.ns_workstations w where w.org_id=p_org and w.site_id=p_site and w.status='active' and public.ns_roster_enabled(p_org) and public.ns_can_operate_workstation(p_org,p_site,w.id)
 order by 2 nulls first
$fn$;
revoke all on function public.ns_roster_own_posts(uuid,uuid) from public,anon,authenticated;
grant execute on function public.ns_roster_own_posts(uuid,uuid) to authenticated;





-- Scoped target directory: only assignable members and posts, no personal contact information.
create function public.ns_roster_targets(p_org uuid,p_site uuid)
returns table(member_id uuid,display_name text,workstation_id uuid,workstation_name text)
language sql stable security definer set search_path='' as $fn$
 select m.id,m.display_name,null::uuid,null::text
 from public.ns_members m where m.org_id=p_org and public.ns_roster_can_manage(p_org,p_site,null,m.id)
 union all
 select m.id,m.display_name,w.id,w.name
 from public.ns_members m join public.ns_workstations w on w.org_id=m.org_id and w.site_id=p_site and w.status='active'
 where m.org_id=p_org and public.ns_roster_can_manage(p_org,p_site,w.id,m.id)
 order by 2,4 nulls first
$fn$;
revoke all on function public.ns_roster_targets(uuid,uuid) from public,anon,authenticated;
grant execute on function public.ns_roster_targets(uuid,uuid) to authenticated;



-- Candidate v11: meeting authorization and auditable scheduling, not media transport.
create table public.ns_internal_meetings(
 id uuid primary key,org_id uuid not null,site_id uuid not null,workstation_id uuid,host_member_id uuid not null,
 title text not null check(length(trim(title)) between 1 and 160),scheduled_at timestamptz not null,
 status text not null check(status in ('scheduled','open','closed','cancelled')),revision integer not null default 1,
 started_at timestamptz,ended_at timestamptz,created_at timestamptz not null default now(),
 foreign key(site_id,org_id) references public.ns_sites(id,org_id),
 foreign key(workstation_id,site_id,org_id) references public.ns_workstations(id,site_id,org_id),
 foreign key(host_member_id,org_id) references public.ns_members(id,org_id));
create table public.ns_internal_meeting_invitees(
 meeting_id uuid not null references public.ns_internal_meetings(id),org_id uuid not null,member_id uuid not null,
 listening_locale text not null default 'fr' check(listening_locale in ('fr','en','ff-CM','es','it','zh-CN','original')),
 recording_consent boolean,consent_at timestamptz,
 primary key(meeting_id,member_id),foreign key(member_id,org_id) references public.ns_members(id,org_id));
create function public.ns_meeting_can_read(p_id uuid) returns boolean language sql stable security definer set search_path='' as $f$
 select exists(select 1 from public.ns_internal_meetings m where m.id=p_id and public.ns_roster_enabled(m.org_id) and public.ns_erp_access_reason(m.org_id)<>'blocked' and
 (m.host_member_id=public.ns_current_member_id(m.org_id) or exists(select 1 from public.ns_internal_meeting_invitees i where i.meeting_id=m.id and i.member_id=public.ns_current_member_id(m.org_id))))
$f$;
create function public.ns_meeting_can_host(p_id uuid) returns boolean language sql stable security definer set search_path='' as $f$
 select exists(select 1 from public.ns_internal_meetings m where m.id=p_id and public.ns_roster_enabled(m.org_id) and m.host_member_id=public.ns_current_member_id(m.org_id)
 and exists(select 1 from public.ns_internal_meeting_invitees i where i.meeting_id=m.id and i.member_id<>m.host_member_id)
 and not exists(select 1 from public.ns_internal_meeting_invitees i where i.meeting_id=m.id and i.member_id<>m.host_member_id and not public.ns_roster_can_manage(m.org_id,m.site_id,m.workstation_id,i.member_id)))
$f$;
revoke all on function public.ns_meeting_can_read(uuid),public.ns_meeting_can_host(uuid) from public,anon,authenticated;
grant execute on function public.ns_meeting_can_read(uuid),public.ns_meeting_can_host(uuid) to authenticated;
alter table public.ns_internal_meetings enable row level security;
alter table public.ns_internal_meeting_invitees enable row level security;
revoke all on public.ns_internal_meetings,public.ns_internal_meeting_invitees from public,anon,authenticated;
grant select on public.ns_internal_meetings,public.ns_internal_meeting_invitees to authenticated;
create policy ns_meeting_read on public.ns_internal_meetings for select to authenticated using(public.ns_meeting_can_read(id));
create policy ns_meeting_invite_read on public.ns_internal_meeting_invitees for select to authenticated using(public.ns_meeting_can_read(meeting_id) and (member_id=public.ns_current_member_id(org_id) or public.ns_meeting_can_host(meeting_id)));
create function public.ns_schedule_internal_meeting(p_id uuid,p_org uuid,p_site uuid,p_post uuid,p_title text,p_at timestamptz,p_members uuid[]) returns jsonb language plpgsql security definer set search_path='' as $f$
declare actor uuid:=public.ns_current_member_id(p_org); target uuid; nid uuid; msg jsonb; loc text;
begin
 if not public.ns_roster_enabled(p_org) or p_id is null or p_at is null or p_at<now()-interval '5 minutes' or p_title is null or length(trim(p_title)) not between 1 and 160 or coalesce(cardinality(p_members),0) not between 1 and 100 then raise exception 'NS_MEETING_FORBIDDEN_OR_INVALID'; end if;
 foreach target in array p_members loop
  if target is null or not public.ns_roster_can_manage(p_org,p_site,p_post,target) then raise exception 'NS_MEETING_FORBIDDEN_OR_INVALID'; end if;
 end loop;
 insert into public.ns_internal_meetings(id,org_id,site_id,workstation_id,host_member_id,title,scheduled_at,status) values(p_id,p_org,p_site,p_post,actor,trim(p_title),p_at,'scheduled');
 insert into public.ns_internal_meeting_invitees(meeting_id,org_id,member_id) values(p_id,p_org,actor);
 foreach target in array p_members loop
  insert into public.ns_internal_meeting_invitees(meeting_id,org_id,member_id) values(p_id,p_org,target) on conflict do nothing;
  if found then
   select coalesce(preferred_locale,'fr') into loc from public.ns_members where id=target;
   msg:=case loc when 'en' then jsonb_build_object('title','Meeting invitation','body','Open your internal meetings to review the invitation.')
    when 'ff-CM' then jsonb_build_object('title','Noddaango dental','body','Uddit dental golle ngam ƴeewtaade noddaango.')
    else jsonb_build_object('title','Invitation à une réunion','body','Consultez vos réunions internes pour voir votre invitation.') end;
   msg:=msg||jsonb_build_object('meeting_id',p_id,'route','/team');
   insert into public.ns_notification_outbox(org_id,site_id,recipient_member_id,channel,event_code,idempotency_key,payload_redacted)
    values(p_org,p_site,target,'push','internal_meeting.invited','meeting:'||p_id::text||':'||target::text,msg) returning id into nid;
   insert into public.ns_notification_inbox(org_id,site_id,member_id,notification_id,event_code,payload_redacted,status,sent_at)
    values(p_org,p_site,target,nid,'internal_meeting.invited',msg,'sent',now());
  end if;
 end loop;
 return jsonb_build_object('id',p_id,'status','scheduled');
end $f$;
create function public.ns_transition_internal_meeting(p_id uuid,p_revision integer,p_next text) returns jsonb language plpgsql security definer set search_path='' as $f$
declare m public.ns_internal_meetings%rowtype;
begin
 if not public.ns_meeting_can_host(p_id) then raise exception 'NS_MEETING_FORBIDDEN'; end if;
 select * into m from public.ns_internal_meetings where id=p_id for update;
 if m.revision is distinct from p_revision or not ((m.status='scheduled' and p_next in ('open','cancelled')) or (m.status='open' and p_next='closed')) then raise exception 'NS_MEETING_STATE_CONFLICT'; end if;
 update public.ns_internal_meetings set status=p_next,revision=revision+1,started_at=case when p_next='open' then clock_timestamp() else started_at end,ended_at=case when p_next in ('closed','cancelled') then clock_timestamp() else ended_at end where id=p_id returning * into m;
 return jsonb_build_object('id',m.id,'status',m.status,'revision',m.revision);
end $f$;
create function public.ns_set_meeting_listener(p_id uuid,p_locale text,p_consent boolean default null) returns boolean language plpgsql security definer set search_path='' as $f$
declare m public.ns_internal_meetings%rowtype;
begin
 if not public.ns_meeting_can_read(p_id) or p_locale is null or p_locale not in ('fr','en','ff-CM','es','it','zh-CN','original') then raise exception 'NS_MEETING_FORBIDDEN_OR_INVALID'; end if;
 select * into m from public.ns_internal_meetings where id=p_id for update;
 if m.status not in ('scheduled','open') then raise exception 'NS_MEETING_STATE_CONFLICT'; end if;
 update public.ns_internal_meeting_invitees set listening_locale=p_locale,recording_consent=coalesce(p_consent,recording_consent),consent_at=case when p_consent is not null then now() else consent_at end where meeting_id=p_id and member_id=public.ns_current_member_id(m.org_id);
 return found;
end $f$;
revoke all on function public.ns_schedule_internal_meeting(uuid,uuid,uuid,uuid,text,timestamptz,uuid[]),public.ns_transition_internal_meeting(uuid,integer,text),public.ns_set_meeting_listener(uuid,text,boolean) from public,anon,authenticated;
grant execute on function public.ns_schedule_internal_meeting(uuid,uuid,uuid,uuid,text,timestamptz,uuid[]),public.ns_transition_internal_meeting(uuid,integer,text),public.ns_set_meeting_listener(uuid,text,boolean) to authenticated;
-- Report reads only confirmed server facts. Site finance restricted to site managers; other staff see own assignments.
create function public.ns_daily_briefing(p_org uuid,p_site uuid,p_day date) returns jsonb language plpgsql stable security definer set search_path='' as $f$
declare actor uuid:=public.ns_current_member_id(p_org); manager boolean; start_at timestamptz; stop_at timestamptz; fin jsonb; appointments jsonb; clocks jsonb;
begin
 if actor is null or p_day is null or p_day>(now() at time zone 'Africa/Douala')::date or p_day<(now() at time zone 'Africa/Douala')::date-366 or public.ns_erp_access_reason(p_org)='blocked' or not exists(select 1 from public.ns_sites where id=p_site and org_id=p_org and status='active') then raise exception 'NS_BRIEFING_FORBIDDEN'; end if;
 if not public.ns_can_access_site(p_org,p_site) and not exists(select 1 from public.ns_member_scopes s where s.org_id=p_org and s.member_id=actor and s.site_id=p_site and s.scope_type='workstation' and s.can_read) then raise exception 'NS_BRIEFING_FORBIDDEN'; end if;
 manager:=public.ns_can_manage_site(p_org,p_site);
 start_at:=p_day::timestamp at time zone 'Africa/Douala';stop_at:=(p_day+1)::timestamp at time zone 'Africa/Douala';
 if manager then select jsonb_build_object('revenue_xaf',v.revenue_xaf,'confirmed_sales_count',v.confirmed_sales_count,'uncosted_sales_count',v.uncosted_sales_count) into fin from public.ns_performance_daily v where v.org_id=p_org and v.site_id=p_site and v.performance_day=p_day; end if;
 select jsonb_build_object('scheduled_count',count(*),'completed_count',count(*) filter(where a.status='completed')) into appointments from public.ns_appointments a where a.org_id=p_org and a.site_id=p_site and a.starts_at>=start_at and a.starts_at<stop_at and (manager or a.assigned_member_id=actor);
 if public.ns_roster_enabled(p_org) then
  select jsonb_build_object('first_clock_in',min(e.occurred_at) filter(where e.event_type='staff_clock_in'),'last_clock_out',max(e.occurred_at) filter(where e.event_type='staff_clock_out'),'event_count',count(*)) into clocks from public.ns_staff_time_events e where e.org_id=p_org and e.site_id=p_site and e.staff_member_id=actor and e.occurred_at>=start_at and e.occurred_at<stop_at and e.actor_member_id=actor;
 end if;
 return jsonb_build_object('day',p_day,'generated_at',now(),'scope',case when manager then 'site' else 'personal' end,'finance',fin,'appointments',appointments,'personal_clock_events',clocks,'coverage','partial_confirmed_server_facts');
end $f$;
revoke all on function public.ns_daily_briefing(uuid,uuid,date) from public,anon,authenticated;
grant execute on function public.ns_daily_briefing(uuid,uuid,date) to authenticated;



-- v12 candidate: invitation lifecycle, scope revocation and auditable meeting changes.
alter table public.ns_internal_meetings add column agenda text not null default '' check(length(agenda)<=2000),add column duration_minutes integer not null default 30 check(duration_minutes between 5 and 480);
alter table public.ns_internal_meeting_invitees add column response text not null default 'pending' check(response in ('pending','accepted','declined','tentative')),add column response_revision integer,add column responded_at timestamptz;
create table public.ns_internal_meeting_history(
 meeting_id uuid not null references public.ns_internal_meetings(id), revision integer not null, actor_member_id uuid not null,
 title text not null,scheduled_at timestamptz not null,agenda text not null,duration_minutes integer not null,status text not null,changed_at timestamptz not null default clock_timestamp(),primary key(meeting_id,revision));
alter table public.ns_internal_meeting_history enable row level security;
revoke all on public.ns_internal_meeting_history from public,anon,authenticated;
grant select on public.ns_internal_meeting_history to authenticated;
create policy ns_meeting_history_read on public.ns_internal_meeting_history for select to authenticated using(public.ns_meeting_can_read(meeting_id));
create function public.ns_meeting_scope_valid(p_org uuid,p_site uuid,p_post uuid,p_member uuid,p_manage boolean) returns boolean language sql stable security definer set search_path='' as $f$
 select exists(select 1 from public.ns_members m join public.ns_member_scopes s on s.org_id=m.org_id and s.member_id=m.id
 join public.ns_sites t on t.org_id=m.org_id and t.id=p_site and t.status='active'
 where m.org_id=p_org and m.id=p_member and m.status='active'
 and (p_post is null or exists(select 1 from public.ns_workstations w where w.id=p_post and w.org_id=p_org and w.site_id=p_site and w.status='active'))
 and (case when p_manage then s.can_manage and m.role_code in ('promoter','network_manager','site_manager','workstation_manager') else (s.can_read or s.can_operate or s.can_manage) end)
 and ((s.scope_type='organization' and (not p_manage or m.role_code='promoter'))
 or (s.scope_type='site' and s.site_id=p_site and (not p_manage or m.role_code in ('promoter','network_manager','site_manager')))
 or (s.scope_type='workstation' and p_post is not null and s.site_id=p_site and s.workstation_id=p_post and (not p_manage or m.role_code='workstation_manager'))))
$f$;
revoke all on function public.ns_meeting_scope_valid(uuid,uuid,uuid,uuid,boolean) from public,anon,authenticated;
create or replace function public.ns_meeting_can_host(p_id uuid) returns boolean language sql stable security definer set search_path='' as $f$
 select exists(select 1 from public.ns_internal_meetings m where m.id=p_id and public.ns_roster_enabled(m.org_id) and public.ns_erp_access_reason(m.org_id)<>'blocked'
 and m.host_member_id=public.ns_current_member_id(m.org_id) and public.ns_meeting_scope_valid(m.org_id,m.site_id,m.workstation_id,m.host_member_id,true))
$f$;
create or replace function public.ns_meeting_can_read(p_id uuid) returns boolean language sql stable security definer set search_path='' as $f$
 select exists(select 1 from public.ns_internal_meetings m where m.id=p_id and public.ns_roster_enabled(m.org_id) and public.ns_erp_access_reason(m.org_id)<>'blocked'
 and (public.ns_meeting_can_host(m.id) or (m.host_member_id<>public.ns_current_member_id(m.org_id)
 and public.ns_meeting_scope_valid(m.org_id,m.site_id,m.workstation_id,public.ns_current_member_id(m.org_id),false)
 and exists(select 1 from public.ns_internal_meeting_invitees i where i.meeting_id=m.id and i.member_id=public.ns_current_member_id(m.org_id)))))
$f$;
create function public.ns_meeting_history_trigger() returns trigger language plpgsql security definer set search_path='' as $f$
declare i record; n uuid; msg jsonb; loc text; code text;
begin
 insert into public.ns_internal_meeting_history(meeting_id,revision,actor_member_id,title,scheduled_at,agenda,duration_minutes,status)
 values(new.id,new.revision,new.host_member_id,new.title,new.scheduled_at,new.agenda,new.duration_minutes,new.status);
 if tg_op='UPDATE' then
  if new.status='scheduled' then
   update public.ns_internal_meeting_invitees set response='pending',response_revision=null,responded_at=null,recording_consent=null,consent_at=null where meeting_id=new.id;
  end if;
  code:=case new.status when 'scheduled' then 'internal_meeting.updated' when 'open' then 'internal_meeting.opened' when 'closed' then 'internal_meeting.closed' else 'internal_meeting.cancelled' end;
  for i in select member_id from public.ns_internal_meeting_invitees where meeting_id=new.id and member_id<>new.host_member_id loop
   if public.ns_meeting_scope_valid(new.org_id,new.site_id,new.workstation_id,i.member_id,false) then
    select coalesce(preferred_locale,'fr') into loc from public.ns_members where id=i.member_id;
    msg:=case loc when 'en' then jsonb_build_object('title','Meeting update','body','Open your internal meetings to see the latest change.')
      when 'ff-CM' then jsonb_build_object('title','Dental hesɗitinaama','body','Uddit dental ngam ƴeewtaade baylugol.')
      else jsonb_build_object('title','Réunion mise à jour','body','Consultez vos réunions pour voir le changement.') end;
    msg:=msg||jsonb_build_object('meeting_id',new.id,'revision',new.revision,'route','/team');
    insert into public.ns_notification_outbox(org_id,site_id,recipient_member_id,channel,event_code,idempotency_key,payload_redacted)
    values(new.org_id,new.site_id,i.member_id,'push',code,'meeting:'||new.id::text||':'||i.member_id::text||':'||new.revision,msg) returning id into n;
    insert into public.ns_notification_inbox(org_id,site_id,member_id,notification_id,event_code,payload_redacted,status,sent_at)
    values(new.org_id,new.site_id,i.member_id,n,code,msg,'sent',now());
   end if;
  end loop;
 end if;
 return new;
end $f$;
revoke all on function public.ns_meeting_history_trigger() from public,anon,authenticated;
create trigger ns_meeting_history after insert or update on public.ns_internal_meetings for each row execute function public.ns_meeting_history_trigger();
create function public.ns_revise_internal_meeting(p_id uuid,p_revision integer,p_title text,p_at timestamptz,p_agenda text,p_duration integer) returns jsonb language plpgsql security definer set search_path='' as $f$
declare m public.ns_internal_meetings%rowtype;
begin
 if not public.ns_meeting_can_host(p_id) then raise exception 'NS_MEETING_FORBIDDEN'; end if;
 select * into m from public.ns_internal_meetings where id=p_id for update;
 if m.status<>'scheduled' or m.revision is distinct from p_revision then raise exception 'NS_MEETING_STATE_CONFLICT'; end if;
 if p_title is null or length(trim(p_title)) not between 1 and 160 or p_at is null or p_at<now()-interval '5 minutes' or p_agenda is null or length(p_agenda)>2000 or p_duration is null or p_duration not between 5 and 480 then raise exception 'NS_MEETING_INVALID'; end if;
 update public.ns_internal_meetings set title=trim(p_title),scheduled_at=p_at,agenda=trim(p_agenda),duration_minutes=p_duration,revision=revision+1 where id=p_id returning * into m;
 return jsonb_build_object('id',m.id,'revision',m.revision,'status',m.status);
end $f$;
create function public.ns_respond_meeting_invitation(p_id uuid,p_revision integer,p_response text) returns boolean language plpgsql security definer set search_path='' as $f$
declare m public.ns_internal_meetings%rowtype;
begin
 if not public.ns_meeting_can_read(p_id) or p_response is null or p_response not in ('accepted','declined','tentative') then raise exception 'NS_MEETING_FORBIDDEN_OR_INVALID'; end if;
 select * into m from public.ns_internal_meetings where id=p_id for share;
 if m.status<>'scheduled' or m.revision is distinct from p_revision then raise exception 'NS_MEETING_STATE_CONFLICT'; end if;
 update public.ns_internal_meeting_invitees set response=p_response,response_revision=p_revision,responded_at=now()
 where meeting_id=p_id and member_id=public.ns_current_member_id(m.org_id) and member_id<>m.host_member_id;
 if not found then raise exception 'NS_MEETING_FORBIDDEN'; end if;
 return true;
end $f$;
revoke all on function public.ns_revise_internal_meeting(uuid,integer,text,timestamptz,text,integer),public.ns_respond_meeting_invitation(uuid,integer,text) from public,anon,authenticated;
grant execute on function public.ns_revise_internal_meeting(uuid,integer,text,timestamptz,text,integer),public.ns_respond_meeting_invitation(uuid,integer,text) to authenticated;



-- Candidate only: authorization for a single opaque SFU room, never provider admin credentials.
create function public.ns_meeting_media_grant(p_id uuid) returns jsonb language plpgsql stable security definer set search_path='' as $f$
declare m public.ns_internal_meetings%rowtype; actor uuid; host boolean;
begin
 if not public.ns_meeting_can_read(p_id) then raise exception 'NS_MEDIA_FORBIDDEN'; end if;
 select * into m from public.ns_internal_meetings where id=p_id;
 if m.status<>'open' then raise exception 'NS_MEDIA_NOT_OPEN'; end if;
 actor:=public.ns_current_member_id(m.org_id);host:=public.ns_meeting_can_host(p_id);
 if not host and not exists(select 1 from public.ns_internal_meeting_invitees i where i.meeting_id=p_id and i.member_id=actor and i.response<>'declined') then raise exception 'NS_MEDIA_FORBIDDEN'; end if;
 return jsonb_build_object('meeting_id',m.id,'member_id',actor,'room','ns-'||m.id::text,'host',host,'revision',m.revision);
end $f$;
revoke all on function public.ns_meeting_media_grant(uuid) from public,anon,authenticated;
grant execute on function public.ns_meeting_media_grant(uuid) to authenticated;



-- v13 candidate: scoped in-meeting collaboration and moderation intent; no SFU effects implied.
alter table public.ns_internal_meeting_invitees
 add column excluded_at timestamptz,
 add column hand_raised_at timestamptz,
 add column screen_allowed boolean not null default false,
 add column chat_allowed boolean not null default true,
 add column mic_muted_by_host boolean not null default false;
create table public.ns_meeting_chat(
 id uuid primary key,meeting_id uuid not null references public.ns_internal_meetings(id),
 member_id uuid not null, message text not null check(length(trim(message)) between 1 and 2000),
 created_at timestamptz not null default clock_timestamp());
create index ns_meeting_chat_recent on public.ns_meeting_chat(meeting_id,created_at desc,id);
create table public.ns_meeting_reactions(
 id uuid primary key,meeting_id uuid not null references public.ns_internal_meetings(id),
 member_id uuid not null,reaction text not null check(reaction in ('like','clap','heart','laugh','agree','celebrate')),
 created_at timestamptz not null default clock_timestamp());
create index ns_meeting_reactions_recent on public.ns_meeting_reactions(meeting_id,created_at desc,id);
create table public.ns_meeting_moderation(
 id uuid primary key,meeting_id uuid not null references public.ns_internal_meetings(id),actor_member_id uuid not null,
 target_member_id uuid not null,action text not null check(action in ('lower_hand','mute','allow_mic','allow_screen','deny_screen','allow_chat','deny_chat','exclude')),
 created_at timestamptz not null default clock_timestamp());
create or replace function public.ns_meeting_can_read(p_id uuid) returns boolean language sql stable security definer set search_path='' as $f$
 select exists(select 1 from public.ns_internal_meetings m where m.id=p_id and public.ns_roster_enabled(m.org_id) and public.ns_erp_access_reason(m.org_id)<>'blocked'
 and (public.ns_meeting_can_host(m.id) or (m.host_member_id<>public.ns_current_member_id(m.org_id)
 and public.ns_meeting_scope_valid(m.org_id,m.site_id,m.workstation_id,public.ns_current_member_id(m.org_id),false)
 and exists(select 1 from public.ns_internal_meeting_invitees i where i.meeting_id=m.id and i.member_id=public.ns_current_member_id(m.org_id) and i.excluded_at is null))))
$f$;
create function public.ns_meeting_can_interact(p_id uuid) returns boolean language sql stable security definer set search_path='' as $f$
 select exists(select 1 from public.ns_internal_meetings m join public.ns_internal_meeting_invitees i on i.meeting_id=m.id
 where m.id=p_id and m.status='open' and public.ns_meeting_can_read(m.id)
 and i.member_id=public.ns_current_member_id(m.org_id) and i.response<>'declined' and i.excluded_at is null)
$f$;
revoke all on function public.ns_meeting_can_interact(uuid) from public,anon,authenticated;
grant execute on function public.ns_meeting_can_interact(uuid) to authenticated;
alter table public.ns_meeting_chat enable row level security;
alter table public.ns_meeting_reactions enable row level security;
alter table public.ns_meeting_moderation enable row level security;
revoke all on public.ns_meeting_chat,public.ns_meeting_reactions,public.ns_meeting_moderation from public,anon,authenticated;
grant select on public.ns_meeting_chat,public.ns_meeting_reactions,public.ns_meeting_moderation to authenticated;
create policy ns_meeting_chat_read on public.ns_meeting_chat for select to authenticated using(public.ns_meeting_can_interact(meeting_id));
create policy ns_meeting_reactions_read on public.ns_meeting_reactions for select to authenticated using(public.ns_meeting_can_interact(meeting_id) and created_at>now()-interval '2 minutes');
create policy ns_meeting_moderation_read on public.ns_meeting_moderation for select to authenticated using(public.ns_meeting_can_host(meeting_id));
create function public.ns_meeting_participants(p_id uuid) returns table(member_id uuid,display_name text,hand_raised_at timestamptz,screen_allowed boolean,chat_allowed boolean,mic_muted_by_host boolean) language sql stable security definer set search_path='' as $f$
 select i.member_id,m.display_name,i.hand_raised_at,i.screen_allowed,i.chat_allowed,i.mic_muted_by_host
 from public.ns_internal_meeting_invitees i join public.ns_internal_meetings r on r.id=i.meeting_id
 join public.ns_members m on m.org_id=i.org_id and m.id=i.member_id
 where i.meeting_id=p_id and public.ns_meeting_can_interact(p_id) and i.excluded_at is null and i.response<>'declined'
 and public.ns_meeting_scope_valid(r.org_id,r.site_id,r.workstation_id,i.member_id,false)
$f$;
revoke all on function public.ns_meeting_participants(uuid) from public,anon,authenticated;
grant execute on function public.ns_meeting_participants(uuid) to authenticated;
create function public.ns_meeting_action(p_id uuid,p_event uuid,p_action text,p_value text default null) returns boolean language plpgsql security definer set search_path='' as $f$
declare m public.ns_internal_meetings%rowtype; actor uuid; i public.ns_internal_meeting_invitees%rowtype;
begin
 select * into m from public.ns_internal_meetings where id=p_id for update;
 if not found or not public.ns_meeting_can_interact(p_id) then raise exception 'NS_MEETING_INTERACTION_FORBIDDEN';end if;
 actor:=public.ns_current_member_id(m.org_id);
 select * into i from public.ns_internal_meeting_invitees where meeting_id=p_id and member_id=actor;
 if p_action in ('raise_hand','lower_hand') then
  update public.ns_internal_meeting_invitees set hand_raised_at=case when p_action='raise_hand' then coalesce(hand_raised_at,clock_timestamp()) else null end where meeting_id=p_id and member_id=actor;
 elsif p_action='chat' then
  if not i.chat_allowed or p_event is null or p_value is null or length(trim(p_value)) not between 1 and 2000 then raise exception 'NS_MEETING_CHAT_FORBIDDEN_OR_INVALID';end if;
  if exists(select 1 from public.ns_meeting_chat where id=p_event and meeting_id=p_id and member_id=actor and message=trim(p_value)) then return true;end if;
  if (select count(*) from public.ns_meeting_chat where meeting_id=p_id and member_id=actor and created_at>clock_timestamp()-interval '10 seconds')>=5 then raise exception 'NS_MEETING_RATE_LIMIT';end if;
  insert into public.ns_meeting_chat(id,meeting_id,member_id,message) values(p_event,p_id,actor,trim(p_value));
 elsif p_action='reaction' then
  if p_event is null or p_value is null or p_value not in ('like','clap','heart','laugh','agree','celebrate') then raise exception 'NS_MEETING_REACTION_INVALID';end if;
  if exists(select 1 from public.ns_meeting_reactions where id=p_event and meeting_id=p_id and member_id=actor and reaction=p_value) then return true;end if;
  if (select count(*) from public.ns_meeting_reactions where meeting_id=p_id and member_id=actor and created_at>clock_timestamp()-interval '10 seconds')>=5 then raise exception 'NS_MEETING_RATE_LIMIT';end if;
  insert into public.ns_meeting_reactions(id,meeting_id,member_id,reaction) values(p_event,p_id,actor,p_value);
 else raise exception 'NS_MEETING_INTERACTION_INVALID';
 end if;
 return true;
end $f$;
revoke all on function public.ns_meeting_action(uuid,uuid,text,text) from public,anon,authenticated;
grant execute on function public.ns_meeting_action(uuid,uuid,text,text) to authenticated;
create function public.ns_moderate_meeting(p_id uuid,p_event uuid,p_target uuid,p_action text) returns boolean language plpgsql security definer set search_path='' as $f$
declare m public.ns_internal_meetings%rowtype; actor uuid;
begin
 select * into m from public.ns_internal_meetings where id=p_id for update;
 if not found or m.status<>'open' or not public.ns_meeting_can_host(p_id) or p_target is null or p_target=m.host_member_id or p_event is null or p_action is null or p_action not in ('lower_hand','mute','allow_mic','allow_screen','deny_screen','allow_chat','deny_chat','exclude') then raise exception 'NS_MEETING_MODERATION_FORBIDDEN';end if;
 actor:=public.ns_current_member_id(m.org_id);
 if exists(select 1 from public.ns_meeting_moderation where id=p_event and meeting_id=p_id and actor_member_id=actor and target_member_id=p_target and action=p_action) then return true;end if;
 update public.ns_internal_meeting_invitees set
 hand_raised_at=case when p_action in ('lower_hand','exclude') then null else hand_raised_at end,
 mic_muted_by_host=case when p_action='mute' then true when p_action='allow_mic' then false else mic_muted_by_host end,
 screen_allowed=case when p_action='allow_screen' then true when p_action in ('deny_screen','exclude') then false else screen_allowed end,
 chat_allowed=case when p_action='allow_chat' then true when p_action in ('deny_chat','exclude') then false else chat_allowed end,
 excluded_at=case when p_action='exclude' then clock_timestamp() else excluded_at end
 where meeting_id=p_id and member_id=p_target and excluded_at is null;
 if not found then raise exception 'NS_MEETING_MODERATION_FORBIDDEN';end if;
 insert into public.ns_meeting_moderation(id,meeting_id,actor_member_id,target_member_id,action) values(p_event,p_id,actor,p_target,p_action);
 return true;
end $f$;
revoke all on function public.ns_moderate_meeting(uuid,uuid,uuid,text) from public,anon,authenticated;
grant execute on function public.ns_moderate_meeting(uuid,uuid,uuid,text) to authenticated;
-- Permissions are desired state; active SFU participants must still be reconciled before enabling media.
create or replace function public.ns_meeting_media_grant(p_id uuid) returns jsonb language plpgsql stable security definer set search_path='' as $f$
declare m public.ns_internal_meetings%rowtype; actor uuid; host boolean; i public.ns_internal_meeting_invitees%rowtype;
begin
 if not public.ns_meeting_can_read(p_id) then raise exception 'NS_MEDIA_FORBIDDEN';end if;
 select * into m from public.ns_internal_meetings where id=p_id;
 if m.status<>'open' then raise exception 'NS_MEDIA_NOT_OPEN';end if;
 actor:=public.ns_current_member_id(m.org_id);host:=public.ns_meeting_can_host(p_id);
 select * into i from public.ns_internal_meeting_invitees where meeting_id=p_id and member_id=actor and excluded_at is null and response<>'declined';
 if not found then raise exception 'NS_MEDIA_FORBIDDEN';end if;
 return jsonb_build_object('meeting_id',m.id,'member_id',actor,'room','ns-'||m.id::text,'host',host,'revision',m.revision,'screen_allowed',host or i.screen_allowed,'microphone_allowed',not i.mic_muted_by_host);
end $f$;



-- v14 candidate: recording authorization lifecycle only. No worker, media file or successful recording is simulated.
create table public.ns_meeting_recording_requests(
 id uuid primary key,meeting_id uuid not null references public.ns_internal_meetings(id),requested_by uuid not null,
 status text not null check(status in ('requested','cancelled','stop_requested','failed','recording','ready')),
 requested_at timestamptz not null default clock_timestamp(),stop_requested_at timestamptz,
 display_name text not null check(length(display_name) between 1 and 220),
 check(status not in ('cancelled','stop_requested') or stop_requested_at is not null));
create unique index ns_recording_active on public.ns_meeting_recording_requests(meeting_id) where status in ('requested','recording','stop_requested');
alter table public.ns_meeting_recording_requests enable row level security;
revoke all on public.ns_meeting_recording_requests from public,anon,authenticated;
grant select on public.ns_meeting_recording_requests to authenticated;
create policy ns_recording_status_read on public.ns_meeting_recording_requests for select to authenticated using(public.ns_meeting_can_read(meeting_id));
create function public.ns_meeting_recording_consent_ok(p_id uuid) returns boolean language sql stable security definer set search_path='' as $f$
 select exists(select 1 from public.ns_internal_meetings m where m.id=p_id and m.status='open'
 and exists(select 1 from public.ns_internal_meeting_invitees i where i.meeting_id=m.id and i.member_id=m.host_member_id and i.recording_consent is true)
 and not exists(select 1 from public.ns_internal_meeting_invitees i where i.meeting_id=m.id and i.excluded_at is null and i.response<>'declined'
 and public.ns_meeting_scope_valid(m.org_id,m.site_id,m.workstation_id,i.member_id,false) and i.recording_consent is distinct from true))
$f$;
revoke all on function public.ns_meeting_recording_consent_ok(uuid) from public,anon,authenticated;
create function public.ns_request_meeting_recording(p_id uuid,p_request uuid,p_action text) returns jsonb language plpgsql security definer set search_path='' as $f$
declare m public.ns_internal_meetings%rowtype; r public.ns_meeting_recording_requests%rowtype;
begin
 select * into m from public.ns_internal_meetings where id=p_id for update;
 if not found or not public.ns_meeting_can_host(p_id) or p_request is null or p_action is null or p_action not in ('start','stop') then raise exception 'NS_RECORDING_FORBIDDEN';end if;
 if p_action='start' then
  if m.status<>'open' or not public.ns_meeting_recording_consent_ok(p_id) then raise exception 'NS_RECORDING_CONSENT_REQUIRED';end if;
  select * into r from public.ns_meeting_recording_requests where id=p_request and meeting_id=p_id;
  if not found then
   insert into public.ns_meeting_recording_requests(id,meeting_id,requested_by,status,display_name) values(p_request,p_id,m.host_member_id,'requested',m.title||' — '||to_char(m.scheduled_at at time zone 'Africa/Douala','YYYY-MM-DD HH24-MI')) returning * into r;
  end if;
 else
  select * into r from public.ns_meeting_recording_requests where id=p_request and meeting_id=p_id for update;
  if not found then raise exception 'NS_RECORDING_FORBIDDEN';end if;
  if r.status in ('requested','recording') then
   update public.ns_meeting_recording_requests set status=case when status='requested' then 'cancelled' else 'stop_requested' end,stop_requested_at=clock_timestamp() where id=r.id returning * into r;
  end if;
 end if;
 return jsonb_build_object('id',r.id,'status',r.status,'display_name',r.display_name);
end $f$;
revoke all on function public.ns_request_meeting_recording(uuid,uuid,text) from public,anon,authenticated;
grant execute on function public.ns_request_meeting_recording(uuid,uuid,text) to authenticated;
create function public.ns_recording_cancel_on_consent() returns trigger language plpgsql security definer set search_path='' as $f$
begin
 if new.recording_consent is distinct from true and old.recording_consent is true then
  update public.ns_meeting_recording_requests set status=case when status='requested' then 'cancelled' else 'stop_requested' end,stop_requested_at=clock_timestamp()
  where meeting_id=new.meeting_id and status in ('requested','recording');
 end if;
 return new;
end $f$;
revoke all on function public.ns_recording_cancel_on_consent() from public,anon,authenticated;
create trigger ns_recording_consent_guard after update of recording_consent on public.ns_internal_meeting_invitees for each row execute function public.ns_recording_cancel_on_consent();
create function public.ns_recording_cancel_on_close() returns trigger language plpgsql security definer set search_path='' as $f$
begin
 if old.status='open' and new.status<>'open' then
  update public.ns_meeting_recording_requests set status=case when status='requested' then 'cancelled' else 'stop_requested' end,stop_requested_at=clock_timestamp()
  where meeting_id=new.id and status in ('requested','recording');
 end if;
 return new;
end $f$;
revoke all on function public.ns_recording_cancel_on_close() from public,anon,authenticated;
create trigger ns_recording_close_guard after update of status on public.ns_internal_meetings for each row execute function public.ns_recording_cancel_on_close();
-- No authenticated route may mark recording/ready. Future trusted egress worker must enforce
-- current consent, active room membership, recording notice, provider receipt and private Storage object.



create function public.ns_schedule_internal_meeting_details(p_id uuid,p_org uuid,p_site uuid,p_post uuid,p_title text,p_at timestamptz,p_members uuid[],p_agenda text,p_duration integer) returns jsonb language plpgsql security definer set search_path='' as $f$
declare actor uuid:=public.ns_current_member_id(p_org); target uuid; nid uuid; msg jsonb; loc text; existing public.ns_internal_meetings%rowtype;
begin
 if p_agenda is null or length(p_agenda)>2000 or p_duration is null or p_duration not between 5 and 480 or not public.ns_roster_enabled(p_org) or p_id is null or p_at is null or p_at<now()-interval '5 minutes' or p_title is null or length(trim(p_title)) not between 1 and 160 or coalesce(cardinality(p_members),0) not between 1 and 100 then raise exception 'NS_MEETING_FORBIDDEN_OR_INVALID'; end if;
 foreach target in array p_members loop
  if target is null or not public.ns_roster_can_manage(p_org,p_site,p_post,target) then raise exception 'NS_MEETING_FORBIDDEN_OR_INVALID'; end if;
 end loop;
 perform pg_catalog.pg_advisory_xact_lock(pg_catalog.hashtextextended(p_id::text,0));
 select * into existing from public.ns_internal_meetings where id=p_id;
 if found then
  if existing.host_member_id is distinct from actor or not public.ns_meeting_can_host(p_id) or (existing.org_id,existing.site_id,existing.workstation_id,existing.title,existing.scheduled_at,existing.agenda,existing.duration_minutes) is distinct from (p_org,p_site,p_post,trim(p_title),p_at,trim(p_agenda),p_duration) or existing.status<>'scheduled' or existing.revision<>1 or (select array_agg(distinct i.member_id order by i.member_id) from public.ns_internal_meeting_invitees i where i.meeting_id=p_id and i.member_id<>actor) is distinct from (select array_agg(distinct x order by x) from unnest(p_members) x) then raise exception 'NS_MEETING_CREATE_CONFLICT';end if;
  return jsonb_build_object('id',p_id,'status','scheduled','revision',1,'duplicate',true);
 end if;
 insert into public.ns_internal_meetings(id,org_id,site_id,workstation_id,host_member_id,title,scheduled_at,status,agenda,duration_minutes) values(p_id,p_org,p_site,p_post,actor,trim(p_title),p_at,'scheduled',trim(p_agenda),p_duration);
 insert into public.ns_internal_meeting_invitees(meeting_id,org_id,member_id) values(p_id,p_org,actor);
 foreach target in array p_members loop
  insert into public.ns_internal_meeting_invitees(meeting_id,org_id,member_id) values(p_id,p_org,target) on conflict do nothing;
  if found then
   select coalesce(preferred_locale,'fr') into loc from public.ns_members where id=target;
   msg:=case loc when 'en' then jsonb_build_object('title','Meeting invitation','body','Open your internal meetings to review the invitation.')
    when 'ff-CM' then jsonb_build_object('title','Noddaango dental','body','Uddit dental golle ngam ƴeewtaade noddaango.')
    else jsonb_build_object('title','Invitation à une réunion','body','Consultez vos réunions internes pour voir votre invitation.') end;
   msg:=msg||jsonb_build_object('meeting_id',p_id,'route','/team');
   insert into public.ns_notification_outbox(org_id,site_id,recipient_member_id,channel,event_code,idempotency_key,payload_redacted)
    values(p_org,p_site,target,'push','internal_meeting.invited','meeting:'||p_id::text||':'||target::text,msg) returning id into nid;
   insert into public.ns_notification_inbox(org_id,site_id,member_id,notification_id,event_code,payload_redacted,status,sent_at)
    values(p_org,p_site,target,nid,'internal_meeting.invited',msg,'sent',now());
  end if;
 end loop;
 return jsonb_build_object('id',p_id,'status','scheduled','revision',1);
end $f$;

revoke all on function public.ns_schedule_internal_meeting_details(uuid,uuid,uuid,uuid,text,timestamptz,uuid[],text,integer) from public,anon,authenticated;
grant execute on function public.ns_schedule_internal_meeting_details(uuid,uuid,uuid,uuid,text,timestamptz,uuid[],text,integer) to authenticated;



-- v19: bounded recurring series; all occurrences created atomically using the qualified v18 path.
create table public.ns_meeting_series(
 id uuid primary key,org_id uuid not null,site_id uuid not null,host_member_id uuid not null,
 frequency text not null check(frequency in ('daily','weekly')),occurrence_count integer not null check(occurrence_count between 2 and 12),
 request_payload jsonb not null,created_at timestamptz not null default now(),
 foreign key(site_id,org_id) references public.ns_sites(id,org_id),
 foreign key(host_member_id,org_id) references public.ns_members(id,org_id));
alter table public.ns_meeting_series enable row level security;
revoke all on public.ns_meeting_series from public,anon,authenticated;
alter table public.ns_internal_meetings add column series_id uuid references public.ns_meeting_series(id),add column series_occurrence integer;
alter table public.ns_internal_meetings add constraint ns_meeting_series_pair check((series_id is null and series_occurrence is null) or (series_id is not null and series_occurrence between 1 and 12));
create unique index ns_meeting_series_occurrence on public.ns_internal_meetings(series_id,series_occurrence) where series_id is not null;
-- Attach series metadata at INSERT, not UPDATE: the existing revision/history trigger remains unchanged.
create function public.ns_meeting_attach_series() returns trigger language plpgsql security definer set search_path='' as $f$
declare s public.ns_meeting_series%rowtype; n integer;
begin
 for s in select * from public.ns_meeting_series where org_id=new.org_id and site_id=new.site_id and host_member_id=new.host_member_id and id::text=current_setting('ns.meeting_series_id',true) loop
  for n in 1..s.occurrence_count loop
   if new.id=md5(s.id::text||':'||n)::uuid then new.series_id:=s.id;new.series_occurrence:=n;return new;end if;
  end loop;
 end loop;
 return new;
end $f$;
revoke all on function public.ns_meeting_attach_series() from public,anon,authenticated;
create trigger ns_meeting_attach_series before insert on public.ns_internal_meetings for each row execute function public.ns_meeting_attach_series();
create function public.ns_schedule_meeting_series(p_id uuid,p_org uuid,p_site uuid,p_post uuid,p_title text,p_at timestamptz,p_members uuid[],p_agenda text,p_duration integer,p_frequency text,p_count integer) returns jsonb language plpgsql security definer set search_path='' as $f$
declare actor uuid:=public.ns_current_member_id(p_org); target uuid; n integer; s public.ns_meeting_series%rowtype; payload jsonb; ids uuid[]:='{}'; mid uuid; prior text;
begin
 if actor is null or not public.ns_roster_enabled(p_org) or p_id is null or p_frequency is null or p_frequency not in ('daily','weekly') or p_count is null or p_count not between 2 and 12 or p_at is null or p_at<now()-interval '5 minutes' or p_at>now()+interval '1 year' or p_title is null or length(trim(p_title)) not between 1 and 160 or p_agenda is null or length(p_agenda)>2000 or p_duration is null or p_duration not between 5 and 480 or coalesce(cardinality(p_members),0) not between 1 and 100 then raise exception 'NS_SERIES_INVALID';end if;
 foreach target in array p_members loop
  if target is null or not public.ns_roster_can_manage(p_org,p_site,p_post,target) then raise exception 'NS_SERIES_FORBIDDEN';end if;
 end loop;
 payload:=jsonb_build_object('org',p_org,'site',p_site,'post',p_post,'title',trim(p_title),'at',p_at,'members',(select array_agg(distinct x order by x) from unnest(p_members) x),'agenda',trim(p_agenda),'duration',p_duration,'frequency',p_frequency,'count',p_count);
 perform pg_catalog.pg_advisory_xact_lock(pg_catalog.hashtextextended(p_id::text,0));
 select * into s from public.ns_meeting_series where id=p_id;
 if found then
  if s.host_member_id is distinct from actor or s.request_payload is distinct from payload then raise exception 'NS_SERIES_CONFLICT';end if;
  select array_agg(id order by series_occurrence) into ids from public.ns_internal_meetings where series_id=p_id;
  if coalesce(cardinality(ids),0)<>p_count then raise exception 'NS_SERIES_INCOMPLETE';end if;
  return jsonb_build_object('id',p_id,'meeting_ids',ids,'duplicate',true);
 end if;
 insert into public.ns_meeting_series(id,org_id,site_id,host_member_id,frequency,occurrence_count,request_payload) values(p_id,p_org,p_site,actor,p_frequency,p_count,payload);
 prior:=current_setting('ns.meeting_series_id',true);
 perform set_config('ns.meeting_series_id',p_id::text,true);
 for n in 1..p_count loop
  mid:=md5(p_id::text||':'||n)::uuid;
  perform public.ns_schedule_internal_meeting_details(mid,p_org,p_site,p_post,p_title,p_at+make_interval(hours=>24*(n-1)*case when p_frequency='weekly' then 7 else 1 end),p_members,p_agenda,p_duration);
  if not exists(select 1 from public.ns_internal_meetings where id=mid and series_id=p_id and series_occurrence=n) then raise exception 'NS_SERIES_LINK_FAILED';end if;
  ids:=array_append(ids,mid);
 end loop;
 perform set_config('ns.meeting_series_id',coalesce(prior,''),true);
 return jsonb_build_object('id',p_id,'meeting_ids',ids,'duplicate',false);
end $f$;
revoke all on function public.ns_schedule_meeting_series(uuid,uuid,uuid,uuid,text,timestamptz,uuid[],text,integer,text,integer) from public,anon,authenticated;
grant execute on function public.ns_schedule_meeting_series(uuid,uuid,uuid,uuid,text,timestamptz,uuid[],text,integer,text,integer) to authenticated;

-- Atomically cancel all still-scheduled occurrences; preserve opened/closed/cancelled history.
create function public.ns_cancel_meeting_series(p_id uuid,p_expected jsonb) returns jsonb language plpgsql security definer set search_path='' as $f$
declare s public.ns_meeting_series%rowtype; m public.ns_internal_meetings%rowtype; actual jsonb; n integer:=0;
begin
 select * into s from public.ns_meeting_series where id=p_id for update;
 if not found or s.host_member_id is distinct from public.ns_current_member_id(s.org_id) or not public.ns_roster_enabled(s.org_id) then raise exception 'NS_SERIES_FORBIDDEN';end if;
 -- Lock all occurrences before validating the caller's snapshot.
 perform 1 from public.ns_internal_meetings where series_id=p_id order by id for update;
 if exists(select 1 from public.ns_internal_meetings where series_id=p_id and not public.ns_meeting_can_host(id)) then raise exception 'NS_SERIES_FORBIDDEN';end if;
 select coalesce(jsonb_agg(jsonb_build_object('id',id,'revision',revision) order by id),'[]'::jsonb) into actual from public.ns_internal_meetings where series_id=p_id and status='scheduled';
 if jsonb_typeof(p_expected) is distinct from 'array' or jsonb_array_length(p_expected)>12 then raise exception 'NS_SERIES_STATE_CONFLICT';end if;
 if actual is distinct from (select coalesce(jsonb_agg(x order by x->>'id'),'[]'::jsonb) from jsonb_array_elements(p_expected) x) then raise exception 'NS_SERIES_STATE_CONFLICT';end if;
 for m in select * from public.ns_internal_meetings where series_id=p_id and status='scheduled' order by id loop
  perform public.ns_transition_internal_meeting(m.id,m.revision,'cancelled');n:=n+1;
 end loop;
 return jsonb_build_object('id',p_id,'cancelled_count',n);
end $f$;
revoke all on function public.ns_cancel_meeting_series(uuid,jsonb) from public,anon,authenticated;
grant execute on function public.ns_cancel_meeting_series(uuid,jsonb) to authenticated;

-- Scheduled-only invite edits, with revision checks and a private audit of added/removed participants.
create table public.ns_meeting_invitation_changes(
 meeting_id uuid not null references public.ns_internal_meetings(id),revision integer not null,actor_member_id uuid not null,
 added uuid[] not null,removed uuid[] not null,changed_at timestamptz not null default clock_timestamp(),primary key(meeting_id,revision));
alter table public.ns_meeting_invitation_changes enable row level security;
revoke all on public.ns_meeting_invitation_changes from public,anon,authenticated;
create function public.ns_revise_meeting_invitees(p_id uuid,p_revision integer,p_title text,p_at timestamptz,p_agenda text,p_duration integer,p_members uuid[]) returns jsonb language plpgsql security definer set search_path='' as $f$
declare m public.ns_internal_meetings%rowtype; target uuid; wanted uuid[]; added uuid[]; removed uuid[]; result jsonb; loc text; msg jsonb; nid uuid;
begin
 select * into m from public.ns_internal_meetings where id=p_id for update;
 if not found or not public.ns_meeting_can_host(p_id) then raise exception 'NS_MEETING_FORBIDDEN';end if;
 if m.status<>'scheduled' or m.revision is distinct from p_revision then raise exception 'NS_MEETING_STATE_CONFLICT';end if;
 if coalesce(cardinality(p_members),0) not between 1 and 100 then raise exception 'NS_MEETING_INVALID';end if;
 foreach target in array p_members loop
  if target is null or target=m.host_member_id or not public.ns_roster_can_manage(m.org_id,m.site_id,m.workstation_id,target) then raise exception 'NS_MEETING_FORBIDDEN_OR_INVALID';end if;
 end loop;
 select array_agg(distinct x order by x) into wanted from unnest(p_members) x;
 select coalesce(array_agg(i.member_id order by i.member_id),'{}') into removed from public.ns_internal_meeting_invitees i where i.meeting_id=p_id and i.member_id<>m.host_member_id and not(i.member_id=any(wanted));
 select coalesce(array_agg(x order by x),'{}') into added from unnest(wanted) x where not exists(select 1 from public.ns_internal_meeting_invitees i where i.meeting_id=p_id and i.member_id=x);
 delete from public.ns_internal_meeting_invitees where meeting_id=p_id and member_id=any(removed);
 insert into public.ns_internal_meeting_invitees(meeting_id,org_id,member_id) select p_id,m.org_id,x from unnest(added) x;
 -- Existing revision/history trigger resets RSVP and notifies the newly selected invitees.
 result:=public.ns_revise_internal_meeting(p_id,p_revision,p_title,p_at,p_agenda,p_duration);
 insert into public.ns_meeting_invitation_changes(meeting_id,revision,actor_member_id,added,removed) values(p_id,p_revision+1,m.host_member_id,added,removed);
 foreach target in array removed loop
  select coalesce(preferred_locale,'fr') into loc from public.ns_members where id=target and org_id=m.org_id;
  msg:=case loc when 'en' then jsonb_build_object('title','Invitation withdrawn','body','Your invitation to an internal meeting was withdrawn.')
   when 'ff-CM' then jsonb_build_object('title','Noddaango momtaama','body','Noddaango maa dental momtaama.')
   else jsonb_build_object('title','Invitation retirée','body','Votre invitation à une réunion interne a été retirée.') end;
  -- No meeting title, time, link or participant list is disclosed to a removed member.
  insert into public.ns_notification_outbox(org_id,site_id,recipient_member_id,channel,event_code,idempotency_key,payload_redacted)
    values(m.org_id,m.site_id,target,'push','internal_meeting.invitation_withdrawn','meeting-withdrawn:'||p_id::text||':'||target::text||':'||(p_revision+1),msg) returning id into nid;
  insert into public.ns_notification_inbox(org_id,site_id,member_id,notification_id,event_code,payload_redacted,status,sent_at)
    values(m.org_id,m.site_id,target,nid,'internal_meeting.invitation_withdrawn',msg,'sent',now());
 end loop;
 return result||jsonb_build_object('added_count',cardinality(added),'removed_count',cardinality(removed));
end $f$;
revoke all on function public.ns_revise_meeting_invitees(uuid,integer,text,timestamptz,text,integer,uuid[]) from public,anon,authenticated;
grant execute on function public.ns_revise_meeting_invitees(uuid,integer,text,timestamptz,text,integer,uuid[]) to authenticated;

-- Schedule one generic reminder per active invitee and meeting revision, through the existing worker.
-- The 30-minute lead is provisional. A claimed provider request may already be in flight;
-- cancellation invalidates its lease but cannot retract a push already accepted by FCM.
create function public.ns_refresh_meeting_reminders(p_id uuid) returns void language plpgsql security definer set search_path='' as $f$
declare m public.ns_internal_meetings%rowtype;i record;due timestamptz;msg jsonb;
begin
 select * into m from public.ns_internal_meetings where id=p_id;
 if not found then return;end if;
 due:=m.scheduled_at-interval '30 minutes';
 update public.ns_notification_outbox n set status='cancelled',claim_token=null,claim_expires_at=null
 where n.org_id=m.org_id and n.event_code='internal_meeting.reminder' and n.payload_redacted->>'meeting_id'=p_id::text
 and n.status in ('pending','processing') and (m.status<>'scheduled' or m.scheduled_at<=now() or n.payload_redacted->>'revision'<>m.revision::text or not exists(
 select 1 from public.ns_internal_meeting_invitees v where v.meeting_id=p_id and v.member_id=n.recipient_member_id and v.response<>'declined' and public.ns_meeting_scope_valid(m.org_id,m.site_id,m.workstation_id,v.member_id,false)));
 if m.status<>'scheduled' or due<=now() then return;end if;
 for i in select v.member_id,coalesce(u.preferred_locale,'fr') locale from public.ns_internal_meeting_invitees v join public.ns_members u on u.id=v.member_id and u.org_id=v.org_id
 where v.meeting_id=p_id and v.response<>'declined' and public.ns_meeting_scope_valid(m.org_id,m.site_id,m.workstation_id,v.member_id,false) loop
  msg:=case i.locale when 'en' then jsonb_build_object('title','Meeting reminder','body','An internal meeting is approaching. Check your meetings.')
   when 'ff-CM' then jsonb_build_object('title','Ciftinol dental','body','Dental golle ɓadii. Ƴeewto dentuuji maa.')
   else jsonb_build_object('title','Rappel de réunion','body','Une réunion interne approche. Consultez vos réunions.') end;
  msg:=msg||jsonb_build_object('meeting_id',m.id,'revision',m.revision,'route','/team');
  insert into public.ns_notification_outbox(org_id,site_id,recipient_member_id,channel,event_code,idempotency_key,payload_redacted,scheduled_at)
  values(m.org_id,m.site_id,i.member_id,'push','internal_meeting.reminder','meeting-reminder:'||m.id::text||':'||i.member_id::text||':'||m.revision,msg,due)
  on conflict(org_id,channel,idempotency_key) do update set status='pending',scheduled_at=excluded.scheduled_at,payload_redacted=excluded.payload_redacted
  where ns_notification_outbox.status='cancelled' and ns_notification_outbox.attempts=0;
 end loop;
end $f$;
revoke all on function public.ns_refresh_meeting_reminders(uuid) from public,anon,authenticated;
create function public.ns_meeting_reminder_trigger() returns trigger language plpgsql security definer set search_path='' as $f$
begin
 if tg_table_name='ns_internal_meetings' then perform public.ns_refresh_meeting_reminders(new.id);return new;end if;
 if tg_op='DELETE' then perform public.ns_refresh_meeting_reminders(old.meeting_id);return old;end if;
 perform public.ns_refresh_meeting_reminders(new.meeting_id);return new;
end $f$;
revoke all on function public.ns_meeting_reminder_trigger() from public,anon,authenticated;
create trigger ns_meeting_reminder_revision after update of revision,status,scheduled_at on public.ns_internal_meetings for each row execute function public.ns_meeting_reminder_trigger();
create trigger ns_meeting_reminder_invitee after insert or update of response or delete on public.ns_internal_meeting_invitees for each row execute function public.ns_meeting_reminder_trigger();



-- Candidate only; existing signature and ACL retained. Roll back by default.

create or replace function public.ns_activity_workflow_fields_valid(p text,f jsonb) returns boolean
language sql immutable set search_path='' as $function$
with definitions(profile,key,required,kind,max_length,min_value,max_value,choices) as (values
 ('coiffure','style',true,'select',500,null::numeric,null::numeric,array['coupe','tresses','locks','coloration','brushing','soin','autre']::text[]),
 ('coiffure','technique',true,'textarea',1000,null::numeric,null::numeric,array[]::text[]),
 ('coiffure','provider',false,'text',500,null::numeric,null::numeric,array[]::text[]),
 ('coiffure','workstation',false,'text',500,null::numeric,null::numeric,array[]::text[]),
 ('coiffure','products',false,'textarea',700,null::numeric,null::numeric,array[]::text[]),
 ('couture','garment',true,'text',500,null::numeric,null::numeric,array[]::text[]),
 ('couture','measurements',true,'textarea',1200,null::numeric,null::numeric,array[]::text[]),
 ('couture','fabric',false,'textarea',700,null::numeric,null::numeric,array[]::text[]),
 ('couture','fitting',false,'date',500,null::numeric,null::numeric,array[]::text[]),
 ('couture','delivery',false,'date',500,null::numeric,null::numeric,array[]::text[]),
 ('beaute','treatment',true,'select',500,null::numeric,null::numeric,array['soin_visage','soin_corps','manucure','pedicure','maquillage','epilation','massage_bien_etre','autre']::text[]),
 ('beaute','protocol',true,'textarea',1000,null::numeric,null::numeric,array[]::text[]),
 ('beaute','provider',false,'text',500,null::numeric,null::numeric,array[]::text[]),
 ('beaute','room',false,'text',500,null::numeric,null::numeric,array[]::text[]),
 ('beaute','products',false,'textarea',700,null::numeric,null::numeric,array[]::text[]),
 ('parfumerie','product',true,'text',500,null::numeric,null::numeric,array[]::text[]),
 ('parfumerie','format',true,'select',500,null::numeric,null::numeric,array['30ml','50ml','75ml','100ml','coffret','testeur','autre']::text[]),
 ('parfumerie','family',false,'select',500,null::numeric,null::numeric,array['floral','boisee','orientale','fraiche','gourmande','aquatique','autre']::text[]),
 ('parfumerie','batch',false,'text',500,null::numeric,null::numeric,array[]::text[]),
 ('parfumerie','special_order',false,'textarea',700,null::numeric,null::numeric,array[]::text[]),
 ('reparation','device',true,'text',500,null::numeric,null::numeric,array[]::text[]),
 ('reparation','fault',true,'textarea',1000,null::numeric,null::numeric,array[]::text[]),
 ('reparation','diagnosis',false,'textarea',1200,null::numeric,null::numeric,array[]::text[]),
 ('reparation','parts',false,'textarea',1000,null::numeric,null::numeric,array[]::text[]),
 ('reparation','warranty',false,'textarea',700,null::numeric,null::numeric,array[]::text[]),
 ('menuiserie','piece',true,'text',500,null::numeric,null::numeric,array[]::text[]),
 ('menuiserie','dimensions',true,'textarea',1200,null::numeric,null::numeric,array[]::text[]),
 ('menuiserie','materials',false,'textarea',700,null::numeric,null::numeric,array[]::text[]),
 ('menuiserie','finish',false,'textarea',700,null::numeric,null::numeric,array[]::text[]),
 ('menuiserie','installation',false,'text',700,null::numeric,null::numeric,array[]::text[]),
 ('garage','vehicle',true,'text',500,null::numeric,null::numeric,array[]::text[]),
 ('garage','odometer',false,'number',500,0::numeric,5000000::numeric,array[]::text[]),
 ('garage','fault',true,'textarea',1000,null::numeric,null::numeric,array[]::text[]),
 ('garage','diagnosis',false,'textarea',1200,null::numeric,null::numeric,array[]::text[]),
 ('garage','parts',false,'textarea',1000,null::numeric,null::numeric,array[]::text[]),
 ('garage','handover',false,'textarea',800,null::numeric,null::numeric,array[]::text[]),
 ('nettoyage','site',true,'text',500,null::numeric,null::numeric,array[]::text[]),
 ('nettoyage','tasks',true,'textarea',1000,null::numeric,null::numeric,array[]::text[]),
 ('nettoyage','team',false,'text',500,null::numeric,null::numeric,array[]::text[]),
 ('nettoyage','equipment',false,'textarea',800,null::numeric,null::numeric,array[]::text[]),
 ('nettoyage','checklist',false,'textarea',1200,null::numeric,null::numeric,array[]::text[]),
 ('domicile','address',true,'text',500,null::numeric,null::numeric,array[]::text[]),
 ('domicile','service',true,'textarea',1000,null::numeric,null::numeric,array[]::text[]),
 ('domicile','provider',false,'text',500,null::numeric,null::numeric,array[]::text[]),
 ('domicile','materials',false,'textarea',800,null::numeric,null::numeric,array[]::text[]),
 ('domicile','visit',false,'date',500,null::numeric,null::numeric,array[]::text[]),
 ('impression','format',true,'select',500,null::numeric,null::numeric,array['A6','A5','A4','A3','A2','carte_visite','flyer','affiche','grand_format','autre']::text[]),
 ('impression','quantity',true,'number',500,1::numeric,1000000::numeric,array[]::text[]),
 ('impression','colors',false,'select',500,null::numeric,null::numeric,array['mono','cmyk','spot','other']::text[]),
 ('impression','proof',false,'textarea',800,null::numeric,null::numeric,array[]::text[]),
 ('impression','finishing',false,'textarea',800,null::numeric,null::numeric,array[]::text[]),
 ('photo_evenementiel','event',true,'text',700,null::numeric,null::numeric,array[]::text[]),
 ('photo_evenementiel','date',true,'date',500,null::numeric,null::numeric,array[]::text[]),
 ('photo_evenementiel','deliverables',true,'textarea',1200,null::numeric,null::numeric,array[]::text[]),
 ('photo_evenementiel','crew',false,'text',500,null::numeric,null::numeric,array[]::text[]),
 ('photo_evenementiel','equipment',false,'textarea',900,null::numeric,null::numeric,array[]::text[]),
 ('autre','service',true,'text',500,null::numeric,null::numeric,array[]::text[]),
 ('autre','specifications',true,'textarea',1200,null::numeric,null::numeric,array[]::text[]),
 ('autre','resources',false,'textarea',800,null::numeric,null::numeric,array[]::text[]),
 ('autre','instructions',false,'textarea',800,null::numeric,null::numeric,array[]::text[]),
 ('autre','delivery',false,'date',500,null::numeric,null::numeric,array[]::text[])
), input_fields as (
 select x.key, x.value, regexp_replace(x.value #>> '{}','^[[:space:]]+|[[:space:]]+$','','g') as normalized
 from jsonb_each(case when jsonb_typeof(f)='object' then f else '{}'::jsonb end) x
), scoped as (
 select d.*,coalesce(i.normalized,'') as v from definitions d left join input_fields i on i.key=d.key where d.profile=p
)
select coalesce(jsonb_typeof(f)='object' and exists(select 1 from scoped)
 and not exists(select 1 from input_fields i where jsonb_typeof(i.value)<>'string' or char_length(i.value #>> '{}')>1200)
 and not exists(select 1 from scoped d where
  case when d.v='' then d.required
       when char_length(d.v)>d.max_length then true
       when d.kind='select' then not(d.v=any(d.choices))
       when d.kind='date' then not(case when d.v ~ '^[0-9]{4}-[0-9]{2}-[0-9]{2}$' then pg_input_is_valid(d.v,'date') else false end)
       when d.kind='number' then not(case when d.v ~ '^[0-9]+$' and char_length(d.v)<=16 then (d.min_value is null or d.v::numeric>=d.min_value) and (d.max_value is null or d.v::numeric<=d.max_value) else false end)
       else false end
 ),false)
$function$;


-- v21: enforce shift boundaries even without policy or with legacy false. Breaks remain configurable.
create or replace function public.ns_attendance_guard() returns trigger language plpgsql security definer set search_path='' as $$
declare p public.ns_attendance_policies%rowtype; e public.ns_attendance_evidence%rowtype;
begin
 if new.actor_member_id is distinct from new.staff_member_id or new.actor_member_id is distinct from public.ns_current_member_id(new.org_id) then raise exception 'NS_ATTENDANCE_SELF_ONLY'; end if;
 select * into p from public.ns_attendance_policies where org_id=new.org_id and site_id=new.site_id and event_type=new.event_type;
 if new.event_type in ('staff_clock_in','staff_clock_out') and exists(select 1 from public.ns_organizations where id=new.org_id and business_mode in ('single_site_multi_workstation','multi_site_network')) then p.require_gps:=true; end if;
 select * into e from public.ns_attendance_evidence where event_id=new.id;
 if coalesce(p.require_gps,false) or coalesce(p.require_selfie,false) or e.event_id is not null then
  if e.event_id is null or (e.org_id,e.site_id,e.member_id,e.event_type,e.policy_revision,e.required_gps,e.required_selfie) is distinct from (new.org_id,new.site_id,new.staff_member_id,new.event_type,coalesce(p.revision,0),coalesce(p.require_gps,false),coalesce(p.require_selfie,false)) then raise exception 'NS_ATTENDANCE_EVIDENCE_REQUIRED'; end if;
 end if; return new;
end $$;

create or replace function public.ns_record_staff_time_with_evidence(p_event_id uuid,p_org_id uuid,p_site_id uuid,p_workstation_id uuid,p_event_type text,p_occurred_at timestamptz,p_policy_revision bigint,p_latitude double precision,p_longitude double precision,p_accuracy_m double precision,p_gps_captured_at timestamptz,p_selfie_captured_at timestamptz)
 returns jsonb language plpgsql security definer set search_path='' as $$
declare m uuid; n text; p public.ns_attendance_policies%rowtype; path text; existing public.ns_staff_time_events%rowtype;
begin
 m:=public.ns_current_member_id(p_org_id);
 if m is null or not public.ns_can_operate_site(p_org_id,p_site_id) then raise exception 'NS_ATTENDANCE_FORBIDDEN'; end if;
 select display_name into n from public.ns_members where id=m and org_id=p_org_id;
 perform pg_catalog.pg_advisory_xact_lock(pg_catalog.hashtextextended(p_event_id::text,0));
 select * into existing from public.ns_staff_time_events where id=p_event_id;
 if found then
  if (existing.org_id,existing.site_id,existing.staff_member_id,existing.event_type,existing.occurred_at,existing.workstation_id) is distinct from (p_org_id,p_site_id,m,p_event_type,p_occurred_at,p_workstation_id) then raise exception 'NS_ATTENDANCE_EVENT_CONFLICT'; end if;
  return jsonb_build_object('time_event_id',p_event_id,'recorded',true,'duplicate',true);
 end if;
 select * into p from public.ns_attendance_policies where org_id=p_org_id and site_id=p_site_id and event_type=p_event_type;
 if p_event_type in ('staff_clock_in','staff_clock_out') and exists(select 1 from public.ns_organizations where id=p_org_id and business_mode in ('single_site_multi_workstation','multi_site_network')) then p.require_gps:=true; end if;
 if p_policy_revision is distinct from coalesce(p.revision,0) then raise exception 'NS_ATTENDANCE_POLICY_CHANGED'; end if;
 if p_occurred_at is null or p_occurred_at > clock_timestamp()+interval '1 minute' or p_occurred_at < clock_timestamp()-interval '5 minutes' then raise exception 'NS_ATTENDANCE_TIME_INVALID'; end if;
 if coalesce(p.require_gps,false) and (p_latitude is null or p_longitude is null or p_accuracy_m is null or p_gps_captured_at is null) then raise exception 'NS_ATTENDANCE_GPS_REQUIRED'; end if;
 if p_gps_captured_at is not null and abs(extract(epoch from p_gps_captured_at-p_occurred_at))>120 then raise exception 'NS_ATTENDANCE_GPS_STALE'; end if;
 if coalesce(p.require_selfie,false) and p_selfie_captured_at is null then raise exception 'NS_ATTENDANCE_SELFIE_REQUIRED'; end if;
 if p_selfie_captured_at is not null then
  if abs(extract(epoch from p_selfie_captured_at-p_occurred_at))>120 then raise exception 'NS_ATTENDANCE_SELFIE_STALE'; end if;
  path:=p_org_id::text||'/'||p_site_id::text||'/'||m::text||'/'||p_event_id::text||'.jpg';
  if not exists(select 1 from storage.objects o where o.bucket_id='ns-attendance-selfies' and o.name=path and o.owner_id=auth.uid()::text and o.created_at>=p_occurred_at-interval '2 minutes' and o.metadata->>'mimetype'='image/jpeg') then raise exception 'NS_ATTENDANCE_SELFIE_MISSING'; end if;
 end if;
 insert into public.ns_attendance_evidence(event_id,org_id,site_id,member_id,event_type,policy_revision,required_gps,required_selfie,latitude,longitude,accuracy_m,gps_captured_at,selfie_path,selfie_captured_at)
 values(p_event_id,p_org_id,p_site_id,m,p_event_type,coalesce(p.revision,0),coalesce(p.require_gps,false),coalesce(p.require_selfie,false),p_latitude,p_longitude,p_accuracy_m,p_gps_captured_at,path,p_selfie_captured_at);
 return public.ns_record_staff_time_event(p_event_id,p_org_id,p_site_id,p_workstation_id,m,n,p_event_type,p_occurred_at);
end $$;

create or replace function public.ns_stage_attendance_proof(p_event_id uuid,p_org uuid,p_site uuid,p_post uuid,p_event text,p_occurred timestamptz,p_revision bigint,p_latitude double precision,p_longitude double precision,p_accuracy double precision,p_gps_at timestamptz,p_selfie_at timestamptz)
returns jsonb language plpgsql security definer set search_path='' as $f$
declare m uuid:=public.ns_current_member_id(p_org); p public.ns_attendance_policies%rowtype; s public.ns_attendance_staged_proof%rowtype; path text;
begin
 if m is null or not public.ns_can_operate_site(p_org,p_site) or not exists(select 1 from public.ns_organizations where id=p_org and business_mode in ('single_site_multi_workstation','multi_site_network')) or p_event_id is null or p_event is null or p_event not in ('staff_clock_in','staff_break_start','staff_break_end','staff_clock_out') then raise exception 'NS_PROOF_FORBIDDEN';end if;
 if p_post is not null and not public.ns_can_operate_workstation(p_org,p_site,p_post) then raise exception 'NS_PROOF_FORBIDDEN';end if;
 if p_occurred is null or p_occurred>clock_timestamp()+interval '1 minute' or p_occurred<clock_timestamp()-interval '5 minutes' then raise exception 'NS_PROOF_TIME_INVALID';end if;
 select * into p from public.ns_attendance_policies where org_id=p_org and site_id=p_site and event_type=p_event;
 if p_event in ('staff_clock_in','staff_clock_out') then p.require_gps:=true; end if;
 if p_revision is distinct from coalesce(p.revision,0) then raise exception 'NS_ATTENDANCE_POLICY_CHANGED';end if;
 if coalesce(p.require_gps,false) and (p_latitude is null or p_longitude is null or p_accuracy is null or p_gps_at is null) then raise exception 'NS_ATTENDANCE_GPS_REQUIRED';end if;
 if coalesce(p.require_selfie,false) and p_selfie_at is null then raise exception 'NS_ATTENDANCE_SELFIE_REQUIRED';end if;
 if (p_gps_at is not null and abs(extract(epoch from p_gps_at-p_occurred))>120) or (p_selfie_at is not null and abs(extract(epoch from p_selfie_at-p_occurred))>120) then raise exception 'NS_PROOF_STALE';end if;
 if p_selfie_at is not null then
  path:=p_org::text||'/'||p_site::text||'/'||m::text||'/'||p_event_id::text||'.jpg';
  if not exists(select 1 from storage.objects o where o.bucket_id='ns-attendance-selfies' and o.name=path and o.owner_id=auth.uid()::text and o.created_at>=p_occurred-interval '2 minutes' and o.metadata->>'mimetype'='image/jpeg') then raise exception 'NS_ATTENDANCE_SELFIE_MISSING';end if;
 end if;
 perform pg_catalog.pg_advisory_xact_lock(pg_catalog.hashtextextended(p_event_id::text,0));
 if exists(select 1 from public.ns_staff_time_events where id=p_event_id) then raise exception 'NS_PROOF_ALREADY_USED';end if;
 select * into s from public.ns_attendance_staged_proof where event_id=p_event_id;
 if found then
  if (s.org_id,s.site_id,s.member_id,s.workstation_id,s.event_type,s.occurred_at,s.policy_revision,s.latitude,s.longitude,s.accuracy_m,s.gps_captured_at,s.selfie_captured_at) is distinct from (p_org,p_site,m,p_post,p_event,p_occurred,p_revision,p_latitude,p_longitude,p_accuracy,p_gps_at,p_selfie_at) or s.expires_at<clock_timestamp() then raise exception 'NS_PROOF_CONFLICT';end if;
 else
  insert into public.ns_attendance_staged_proof(event_id,org_id,site_id,member_id,workstation_id,event_type,occurred_at,policy_revision,latitude,longitude,accuracy_m,gps_captured_at,selfie_captured_at,expires_at)
  values(p_event_id,p_org,p_site,m,p_post,p_event,p_occurred,p_revision,p_latitude,p_longitude,p_accuracy,p_gps_at,p_selfie_at,least(p_occurred+interval '5 minutes',clock_timestamp()+interval '5 minutes'));
 end if;
 return jsonb_build_object('proof_ref',p_event_id,'staged',true);
end $f$;

create or replace function public.ns_set_attendance_policy(p_org uuid,p_site uuid,p_event text,p_revision bigint,p_gps boolean,p_selfie boolean) returns jsonb language plpgsql security definer set search_path='' as $f$
declare m uuid:=public.ns_current_member_id(p_org); p public.ns_attendance_policies%rowtype;
begin
 if m is null or not public.ns_can_manage_site(p_org,p_site) or not exists(select 1 from public.ns_organizations where id=p_org and business_mode in ('single_site_multi_workstation','multi_site_network')) or p_event is null or p_event not in ('staff_clock_in','staff_break_start','staff_break_end','staff_clock_out') or p_gps is null or p_selfie is null then raise exception 'NS_POLICY_FORBIDDEN';end if;
 if p_event in ('staff_clock_in','staff_clock_out') and not p_gps then raise exception 'NS_ATTENDANCE_GPS_MANDATORY';end if;
 perform pg_catalog.pg_advisory_xact_lock(pg_catalog.hashtextextended(p_org::text||':'||p_site::text||':'||p_event,0));
 select * into p from public.ns_attendance_policies where org_id=p_org and site_id=p_site and event_type=p_event;
 if p_revision is distinct from coalesce(p.revision,0) then raise exception 'NS_ATTENDANCE_POLICY_CHANGED';end if;
 insert into public.ns_attendance_policies(org_id,site_id,event_type,require_gps,require_selfie,updated_by) values(p_org,p_site,p_event,p_gps,p_selfie,m)
 on conflict(org_id,site_id,event_type) do update set require_gps=excluded.require_gps,require_selfie=excluded.require_selfie,updated_by=excluded.updated_by returning * into p;
 return jsonb_build_object('revision',p.revision,'require_gps',p.require_gps,'require_selfie',p.require_selfie);
end $f$;

do $qa$ declare bad text; begin
if (select count(*) from public.ns_accounts)<>0 then raise exception 'NS_TEST_ACCOUNTS_CHANGED';end if;
select string_agg(c.relname,', ') into bad from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relkind in ('r','p') and c.relname like 'ns\_%' and (not c.relrowsecurity or has_table_privilege('anon',c.oid,'SELECT,INSERT,UPDATE,DELETE'));
if bad is not null then raise exception 'NS_RLS_OR_ANON_TABLE: %',bad;end if;
select string_agg(p.proname,', ') into bad from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname like 'ns\_%' and not exists(select 1 from ns_qa_existing_procs b where b.oid=p.oid) and has_function_privilege('anon',p.oid,'EXECUTE');
if bad is not null then raise exception 'NS_ANON_NEW_RPC: %',bad;end if;
select string_agg(c.relname,', ') into bad from pg_class c join pg_namespace n on n.oid=c.relnamespace where n.nspname='public' and c.relkind='v' and not exists(select 1 from ns_qa_existing_tables b where b.oid=c.oid) and (not ('security_invoker=true'=any(coalesce(c.reloptions,array[]::text[]))) or has_table_privilege('anon',c.oid,'SELECT'));
if bad is not null then raise exception 'NS_VIEW_SECURITY: %',bad;end if;
if not exists(select 1 from storage.buckets where id='ns-attendance-selfies' and not public) then raise exception 'NS_BUCKET_SECURITY';end if;
if (select count(*) from pg_proc p join pg_namespace n on n.oid=p.pronamespace where n.nspname='public' and p.proname in ('ns_publish_roster_shift','ns_publish_roster_batch','ns_roster_alerts','ns_roster_own_posts','ns_submit_roster_justification','ns_decide_roster_justification'))<>6 then raise exception 'NS_ROSTER_RPC_INCOMPLETE';end if;
end $qa$;
notify pgrst, 'reload schema';