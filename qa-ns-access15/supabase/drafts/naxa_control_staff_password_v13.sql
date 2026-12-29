-- MY NAXA only. Apply as one transaction (psql -1), after V12.
-- No changes to Auth configuration, users, factors, sessions or grants.
-- Password proof is checked on the server, including for the service credential lifecycle.
set local lock_timeout='3s';
set local statement_timeout='12s';
do $gate$
declare
 r record; f pg_proc%rowtype;
begin
 perform pg_advisory_xact_lock(21439,4201);
 for r in select * from (values
  ('session_allowed','0e5dbc18b076a64ef9224690d18d1316e66887b34db1c37cf0238c6e76f9a512','464f53e36033b5bb79abb3184ca5de52ab47259776b593d81897be4ebaac1175'),
  ('staff_password_session','7acc34a2272181af608c2c44ac19d60bd81fa7d740bf699f70aae71dc2b91065','a799f485066ba07087d8a73599bf36eb0b76528311a3eac0343c05dfeaf8d997'),
  ('operator_role','d2ec5f649951485e05f93680ff25d8a69ee85994db9bbac195c4dfdb03abe864','aba30ce766ae703ecc3f7bd2eacb857a34d7fa7010d1aa9b4bb02363307ca46e'),
  ('password_status','dbc3932843f17e70c108183fd8d176bf5d1e5096efb8934d062a5791faedec5d','7e26e6ea6240a3d77dafeef0c7e6e2c307e682676b2dc77501fed94a4d0679f8'),
  ('mfa_enrollment_allowed','7022b04d980f57414129b069a600c98528a66fbacfddff34894a919cd23b8f65','5493dbe21bb4d893c505759bec612ac1d017e1d0a4a6bf83f4e8a2f9330f4cfb'),
  ('staff_scoped_provisionable','80b76ba47eb1e3770dc5b00e057d247acb1c5a445156393da79db9e0691a41c4','5202dac46dc592a9d3a643d37e5eb986a4a0c682484925af2696734122fa2c0a'),
  ('password_transition','2539c62500d6791f8a1239b18c5d51960e69cc75d2d8bfc5faf798f797cffdd2','86eaef03f4fd673017a8a2c19242e21d19192f9bbcb80efe3350cc6c849e2748')
 ) expected(fn,prior,final)
 loop
  select * into strict f from pg_proc where pronamespace='naxa_control_private'::regnamespace and proname=r.fn;
  if not f.prosecdef or not (f.proconfig @> array['search_path=pg_catalog'])
   or has_function_privilege('anon',f.oid,'execute')
   or has_function_privilege('authenticated',f.oid,'execute') is distinct from (r.fn in ('session_allowed','mfa_enrollment_allowed','password_status'))
   or has_function_privilege('service_role',f.oid,'execute') is distinct from (r.fn='password_transition')
   or encode(sha256(convert_to(f.prosrc,'UTF8')),'hex') not in (r.prior,r.final)
  then raise exception 'MY_NAXA_AUTH_CONTRACT %',r.fn; end if;
 end loop;
end $gate$;

CREATE OR REPLACE FUNCTION naxa_control_private.session_allowed()
 RETURNS boolean
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'pg_catalog'
AS $function$
 select exists(
  select 1 from naxa_control_private.operators o
  join auth.users u on u.id=o.user_id
  join auth.sessions s on s.user_id=u.id
  where o.user_id=auth.uid() and s.id::text=auth.jwt()->>'session_id'
   and s.aal::text in ('aal1','aal2') and s.aal::text=auth.jwt()->>'aal'
   and naxa_control_private.operator_eligible(o.user_id)
   and u.email_confirmed_at is not null and u.raw_app_meta_data->>'app_code'='naxa-control'
   and (o.sessions_valid_after is null or s.created_at>o.sessions_valid_after)
   and s.created_at between now()-interval '10 minutes' and now()
   and (s.not_after is null or s.not_after>now())
   and exists(select 1 from auth.mfa_amr_claims m
     where m.session_id=s.id and m.authentication_method='password'
       and m.created_at between now()-interval '10 minutes' and now())
 )
$function$;

CREATE OR REPLACE FUNCTION naxa_control_private.staff_password_session(p_actor uuid, p_session uuid)
 RETURNS boolean
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'pg_catalog'
AS $function$
 select exists(
  select 1 from naxa_control_private.operators o
  join auth.users u on u.id=o.user_id
  join auth.sessions s on s.user_id=u.id
  left join naxa_control_private.password_lifecycle p on p.user_id=o.user_id
  where o.user_id=p_actor and s.id=p_session
   and (p.state='ready' or (p.user_id is null and u.raw_app_meta_data->>'control_password_managed' is distinct from 'true'))
   and s.aal::text in ('aal1','aal2')
   and naxa_control_private.operator_eligible(o.user_id)
   and u.email_confirmed_at is not null and u.raw_app_meta_data->>'app_code'='naxa-control'
   and (o.sessions_valid_after is null or s.created_at>o.sessions_valid_after)
   and s.created_at between now()-interval '10 minutes' and now()
   and (s.not_after is null or s.not_after>now())
   and exists(select 1 from auth.mfa_amr_claims m
     where m.session_id=s.id and m.authentication_method='password'
       and m.created_at between now()-interval '10 minutes' and now())
 )
$function$;

CREATE OR REPLACE FUNCTION naxa_control_private.operator_role()
 RETURNS text
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'pg_catalog'
AS $function$
 select o.role_code from naxa_control_private.operators o
 join auth.users u on u.id=o.user_id
 left join naxa_control_private.password_lifecycle p on p.user_id=o.user_id
 where o.user_id=auth.uid() and naxa_control_private.session_allowed()
   and (p.state='ready' or (p.user_id is null and u.raw_app_meta_data->>'control_password_managed' is distinct from 'true'))
$function$;

CREATE OR REPLACE FUNCTION naxa_control_private.password_status()
 RETURNS jsonb
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'pg_catalog'
AS $function$
 select jsonb_build_object('state',case when p.state='temporary' and p.expires_at<=now() then 'expired' else coalesce(p.state,case when u.raw_app_meta_data->>'control_password_managed'='true' then 'blocked' else 'legacy' end) end,
 'mfa_required',false,
 'generation',p.generation)
 from naxa_control_private.operators o join auth.users u on u.id=o.user_id
 left join naxa_control_private.password_lifecycle p on p.user_id=o.user_id
 where o.user_id=auth.uid() and naxa_control_private.session_allowed() and u.raw_app_meta_data->>'app_code'='naxa-control'
$function$;

CREATE OR REPLACE FUNCTION naxa_control_private.mfa_enrollment_allowed()
 RETURNS boolean
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'pg_catalog'
AS $function$
 select false
$function$;

CREATE OR REPLACE FUNCTION naxa_control_private.staff_scoped_provisionable(p_request uuid)
 RETURNS boolean
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO 'pg_catalog'
AS $function$
 select coalesce(naxa_control_private.operator_role()='administrator'
 and exists(
 select 1 from naxa_control_private.staff_requests r
 where r.id=p_request and r.provisioned_user is null and r.role_code in ('finance','support')
 and r.region_code='ALL' and r.territory is null and cardinality(r.app_ids)>0
 and cardinality(r.app_ids)=(select count(*) from famille_core.applications a where a.id=any(r.app_ids) and a.status='active')
 ),false)
$function$;

CREATE OR REPLACE FUNCTION naxa_control_private.password_transition(p_actor uuid, p_session uuid, p_target uuid, p_action text, p_generation uuid)
 RETURNS uuid
 LANGUAGE plpgsql
 SECURITY DEFINER
 SET search_path TO 'pg_catalog'
AS $function$
 declare st naxa_control_private.password_lifecycle%rowtype; g uuid; actor_role text; target_role text;
begin
 if p_actor is null or p_session is null or p_target is null or p_action is null then raise exception 'CONTROL_PASSWORD_DENIED' using errcode='42501';end if;
 perform pg_advisory_xact_lock(21439,4201);
 select o.role_code into actor_role
 from naxa_control_private.operators o join auth.sessions s on s.user_id=o.user_id
 join auth.users u on u.id=o.user_id
 where o.user_id=p_actor and s.id=p_session and naxa_control_private.operator_eligible(o.user_id)
 and u.raw_app_meta_data->>'app_code'='naxa-control'
 and u.email_confirmed_at is not null and s.aal::text in ('aal1','aal2')
 and s.created_at between now()-interval '10 minutes' and now()
   and (s.not_after is null or s.not_after>now())
   and exists(select 1 from auth.mfa_amr_claims m
     where m.session_id=s.id and m.authentication_method='password'
       and m.created_at between now()-interval '10 minutes' and now())
 and (o.sessions_valid_after is null or s.created_at>o.sessions_valid_after);
 if not found then raise exception 'CONTROL_PASSWORD_DENIED' using errcode='42501';end if;
 select o.role_code into target_role from naxa_control_private.operators o join auth.users u on u.id=o.user_id
 where o.user_id=p_target and u.raw_app_meta_data->>'app_code'='naxa-control'
 and u.raw_app_meta_data->>'control_password_managed'='true'
 and not exists(select 1 from famille_core.memberships m where m.user_id=p_target)
 and not exists(select 1 from famille_core.client_app_access c where c.user_id=p_target) for update of o;
 if not found or target_role='administrator' then raise exception 'CONTROL_PASSWORD_DENIED' using errcode='42501';end if;
 select * into st from naxa_control_private.password_lifecycle where user_id=p_target for update;
 if p_action in ('begin_issue','begin_recover','finish_issue') then
  if p_actor=p_target or actor_role is distinct from 'administrator' or not naxa_control_private.staff_password_session(p_actor,p_session)
  or exists(select 1 from naxa_control_private.password_lifecycle where user_id=p_actor and state<>'ready')
  or (exists(select 1 from auth.users where id=p_actor and raw_app_meta_data->>'control_password_managed'='true') and not exists(select 1 from naxa_control_private.password_lifecycle where user_id=p_actor and state='ready')) then raise exception 'CONTROL_PASSWORD_DENIED' using errcode='42501';end if;
 elsif p_action in ('begin_rotate','finish_rotate') then
  if p_actor<>p_target then raise exception 'CONTROL_PASSWORD_DENIED' using errcode='42501';end if;
 else raise exception 'CONTROL_PASSWORD_DENIED' using errcode='42501';end if;
 if p_action in ('begin_issue','begin_recover') then
  if p_generation is distinct from st.generation then raise exception 'CONTROL_PASSWORD_STALE' using errcode='40001';end if;
  if p_action='begin_issue' and st.state in ('issuing','rotating') then raise exception 'CONTROL_PASSWORD_STALE' using errcode='40001';end if;
  if p_action='begin_recover' and (st.state is null or st.state not in ('issuing','rotating') or st.changed_at>clock_timestamp()-interval '10 minutes') then raise exception 'CONTROL_PASSWORD_RECOVERY_WAIT' using errcode='42501';end if;
  g:=gen_random_uuid();
  insert into naxa_control_private.password_lifecycle(user_id,state,generation) values(p_target,'issuing',g)
  on conflict(user_id) do update set state='issuing',generation=excluded.generation,expires_at=null,changed_at=clock_timestamp();
  update naxa_control_private.operators set sessions_valid_after=clock_timestamp() where user_id=p_target;
 elsif p_action='finish_issue' then
  if st.state is distinct from 'issuing' or p_generation is distinct from st.generation then raise exception 'CONTROL_PASSWORD_STALE' using errcode='40001';end if;
  g:=st.generation;
  update naxa_control_private.password_lifecycle set state='temporary',expires_at=clock_timestamp()+interval '24 hours',changed_at=clock_timestamp() where user_id=p_target;
  update naxa_control_private.operators set sessions_valid_after=clock_timestamp() where user_id=p_target;
 elsif p_action='begin_rotate' then
  if st.state is distinct from 'temporary' or st.expires_at<=clock_timestamp() or p_generation is distinct from st.generation then raise exception 'CONTROL_PASSWORD_STALE' using errcode='40001';end if;
  g:=gen_random_uuid();
  update naxa_control_private.password_lifecycle set state='rotating',generation=g,expires_at=null,changed_at=clock_timestamp() where user_id=p_target;
 else
  if st.state is distinct from 'rotating' or p_generation is distinct from st.generation then raise exception 'CONTROL_PASSWORD_STALE' using errcode='40001';end if;
  g:=st.generation;
  update naxa_control_private.password_lifecycle set state='ready',changed_at=clock_timestamp() where user_id=p_target;
  update naxa_control_private.operators set sessions_valid_after=clock_timestamp() where user_id=p_target;
 end if;
 insert into naxa_control_private.action_log(actor,action_code,target,reason) values(p_actor,'password.'||p_action,p_target,'Managed credential lifecycle; no password stored');
 return g;
end
$function$;

do $gate$
declare
 r record; f pg_proc%rowtype;
begin
 perform pg_advisory_xact_lock(21439,4201);
 for r in select * from (values
  ('session_allowed','0e5dbc18b076a64ef9224690d18d1316e66887b34db1c37cf0238c6e76f9a512','464f53e36033b5bb79abb3184ca5de52ab47259776b593d81897be4ebaac1175'),
  ('staff_password_session','7acc34a2272181af608c2c44ac19d60bd81fa7d740bf699f70aae71dc2b91065','a799f485066ba07087d8a73599bf36eb0b76528311a3eac0343c05dfeaf8d997'),
  ('operator_role','d2ec5f649951485e05f93680ff25d8a69ee85994db9bbac195c4dfdb03abe864','aba30ce766ae703ecc3f7bd2eacb857a34d7fa7010d1aa9b4bb02363307ca46e'),
  ('password_status','dbc3932843f17e70c108183fd8d176bf5d1e5096efb8934d062a5791faedec5d','7e26e6ea6240a3d77dafeef0c7e6e2c307e682676b2dc77501fed94a4d0679f8'),
  ('mfa_enrollment_allowed','7022b04d980f57414129b069a600c98528a66fbacfddff34894a919cd23b8f65','5493dbe21bb4d893c505759bec612ac1d017e1d0a4a6bf83f4e8a2f9330f4cfb'),
  ('staff_scoped_provisionable','80b76ba47eb1e3770dc5b00e057d247acb1c5a445156393da79db9e0691a41c4','5202dac46dc592a9d3a643d37e5eb986a4a0c682484925af2696734122fa2c0a'),
  ('password_transition','2539c62500d6791f8a1239b18c5d51960e69cc75d2d8bfc5faf798f797cffdd2','86eaef03f4fd673017a8a2c19242e21d19192f9bbcb80efe3350cc6c849e2748')
 ) expected(fn,prior,final)
 loop
  select * into strict f from pg_proc where pronamespace='naxa_control_private'::regnamespace and proname=r.fn;
  if not f.prosecdef or not (f.proconfig @> array['search_path=pg_catalog'])
   or has_function_privilege('anon',f.oid,'execute')
   or has_function_privilege('authenticated',f.oid,'execute') is distinct from (r.fn in ('session_allowed','mfa_enrollment_allowed','password_status'))
   or has_function_privilege('service_role',f.oid,'execute') is distinct from (r.fn='password_transition')
   or encode(sha256(convert_to(f.prosrc,'UTF8')),'hex') not in (r.final)
  then raise exception 'MY_NAXA_AUTH_CONTRACT %',r.fn; end if;
 end loop;
end $gate$;
