-- NAXA Services. New promoter requests only. No backfill.
create table ns_control_private.activation (
 request_id uuid primary key references ns_control_private.promoter_requests(id),
 login_id text unique not null,
 user_id uuid unique not null,
 digest text check(digest ~ '^[0-9a-f]{64}$'),
 expires_at timestamptz not null,
 failures smallint not null default 0 check(failures between 0 and 5),
 phase text not null check(phase in ('issued','claimed','activated','revoked','expired','locked')),
 claim uuid,
 constraint activation_state check ((phase='issued')=(digest is not null) and (phase='claimed')=(claim is not null))
);
create table ns_control_private.activation_audit (
 request_id uuid not null, event text not null, at_time timestamptz not null default clock_timestamp()
);
alter table ns_control_private.activation enable row level security;
alter table ns_control_private.activation_audit enable row level security;
revoke all on ns_control_private.activation, ns_control_private.activation_audit from public,anon,authenticated,service_role;

create function ns_control_private.finish_code(p_request uuid,p_actor uuid,p_session uuid,p_user uuid,p_digest text)
returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare r jsonb; deadline timestamptz;
begin
 if p_digest is null or p_digest !~ '^[0-9a-f]{64}$' then raise exception 'invalid'; end if;
 r:=ns_control_private.promoter_finish(p_request,p_actor,p_session,p_user);
 if r->>'created' is distinct from 'true' or r->>'status' is distinct from 'onboarding_required' then raise exception 'closed'; end if;
 deadline:=clock_timestamp()+interval '10 minutes';
 insert into ns_control_private.activation(request_id,login_id,user_id,digest,expires_at,phase)
 values(p_request,r->>'login_id',p_user,p_digest,deadline,'issued');
 insert into ns_control_private.activation_audit values(p_request,'issued',default);
 return r||jsonb_build_object('activation_expires_at',deadline);
end $$;

create function ns_control_private.activation_step(p_step text,p_login text,p_digest text,p_claim uuid)
returns jsonb language plpgsql security definer set search_path=pg_catalog as $$
declare a ns_control_private.activation%rowtype; outcome text; denied constant jsonb:='{"ok":false}';
begin
 select * into a from ns_control_private.activation where login_id=p_login for update;
 if not found then return case when p_step='revoke' then '{"ok":true}'::jsonb else denied end; end if;
 if p_step='revoke' then
   if a.phase='claimed' then return denied; end if;
   if a.phase='issued' then
     update ns_control_private.activation set phase='revoked',digest=null where request_id=a.request_id;
     insert into ns_control_private.activation_audit values(a.request_id,'revoked',default);
   end if;
   return '{"ok":true}';
 end if;
 if not exists(select from public.ns_accounts n join ns_control_private.promoter_requests r on r.account_id=n.id
     where r.id=a.request_id and r.auth_user_id=a.user_id and r.login_id=a.login_id and n.auth_user_id=a.user_id and n.login_id=a.login_id
       and n.status='active' and n.password_change_required is true) then return denied; end if;
 if p_step='finish' and a.phase='claimed' and a.claim=p_claim and a.expires_at>clock_timestamp() then
    update public.ns_accounts set password_change_required=false where auth_user_id=a.user_id and status='active' and password_change_required;
    if not found then return denied; end if;
    update ns_control_private.activation set phase='activated',claim=null where request_id=a.request_id;
    insert into ns_control_private.activation_audit values(a.request_id,'activated',default);
    return '{"ok":true}';
 end if;
 if a.phase<>'issued' then return denied; end if;
 if a.expires_at<=clock_timestamp() then
    update ns_control_private.activation set phase='expired',digest=null where request_id=a.request_id;
    insert into ns_control_private.activation_audit values(a.request_id,'expired',default);
    return denied;
 end if;
 if p_step='scope' then return jsonb_build_object('ok',true,'request_id',a.request_id); end if;
 if p_step is distinct from 'claim' then return denied; end if;
 if p_digest is distinct from a.digest then
    outcome:=case when a.failures=4 then 'locked' else 'failed' end;
    update ns_control_private.activation set failures=failures+1,
     phase=case when failures=4 then 'locked' else phase end,
     digest=case when failures=4 then null else digest end where request_id=a.request_id;
    insert into ns_control_private.activation_audit values(a.request_id,outcome,default);
    return denied;
 end if;
 update ns_control_private.activation set phase='claimed',digest=null,claim=gen_random_uuid(),
    expires_at=clock_timestamp()+interval '5 minutes' where request_id=a.request_id returning * into a;
 insert into ns_control_private.activation_audit values(a.request_id,'claimed',default);
 return jsonb_build_object('ok',true,'claim',a.claim,'user_id',a.user_id);
end $$;
create function public.ns_control_promoter_finish_code(p_request uuid,p_actor uuid,p_session uuid,p_user uuid,p_digest text)
returns jsonb language sql set search_path=pg_catalog as $$ select ns_control_private.finish_code(p_request,p_actor,p_session,p_user,p_digest) $$;
create function public.ns_control_promoter_activation(p_step text,p_login text,p_digest text default null,p_claim uuid default null)
returns jsonb language sql set search_path=pg_catalog as $$ select ns_control_private.activation_step(p_step,p_login,p_digest,p_claim) $$;
revoke all on function ns_control_private.finish_code(uuid,uuid,uuid,uuid,text),ns_control_private.activation_step(text,text,text,uuid),public.ns_control_promoter_finish_code(uuid,uuid,uuid,uuid,text),public.ns_control_promoter_activation(text,text,text,uuid) from public,anon,authenticated;
grant execute on function ns_control_private.finish_code(uuid,uuid,uuid,uuid,text),ns_control_private.activation_step(text,text,text,uuid),public.ns_control_promoter_finish_code(uuid,uuid,uuid,uuid,text),public.ns_control_promoter_activation(text,text,text,uuid) to service_role;
