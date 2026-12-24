-- Candidate only; qualify against isolated Supabase before applying.

create schema if not exists naxa_control_private;
revoke all on schema naxa_control_private from public,anon,authenticated;
create table naxa_control_private.operators(
 user_id uuid primary key references auth.users(id) on delete restrict,
 role_code text not null check(role_code in ('administrator','finance','support')),
 active boolean not null default true,
 created_at timestamptz not null default now()
);
alter table naxa_control_private.operators enable row level security;
revoke all on naxa_control_private.operators from public,anon,authenticated;
create table naxa_control_private.action_log(
 id bigint generated always as identity primary key, actor uuid not null references auth.users(id),
 action_code text not null, target uuid not null, reason text not null,
 created_at timestamptz not null default now()
);
alter table naxa_control_private.action_log enable row level security;
revoke all on naxa_control_private.action_log from public,anon,authenticated;
create function naxa_control_private.operator_role() returns text
language sql stable security definer set search_path=pg_catalog as $$
 select o.role_code from naxa_control_private.operators o
 where o.user_id=auth.uid() and o.active and auth.jwt()->>'aal'='aal2'
 and exists(select 1 from auth.sessions s where s.user_id=o.user_id and s.id::text=auth.jwt()->>'session_id')
$$;
create table naxa_control_private.account_decisions(
 user_id uuid not null, app_id uuid not null, decision text not null check(decision in ('granted','revoked')),
 actor uuid not null references auth.users(id), reason text not null, decided_at timestamptz not null default now(),
 primary key(user_id,app_id),foreign key(user_id,app_id) references famille_core.client_app_access(user_id,app_id)
);
alter table naxa_control_private.account_decisions enable row level security;
revoke all on naxa_control_private.account_decisions from public,anon,authenticated;
create function naxa_control_private.dashboard(p_app uuid default null) returns jsonb
language plpgsql stable security definer set search_path=pg_catalog as $$
declare r text:=naxa_control_private.operator_role(); result jsonb;
begin
 if r is null then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if p_app is not null and not exists(select 1 from famille_core.applications where id=p_app) then raise exception 'CONTROL_UNKNOWN_APP' using errcode='22023';end if;
 result:=jsonb_build_object('role',r,'applications',coalesce((select jsonb_agg(to_jsonb(x) order by x.display_name) from (select id,code,display_name,status from famille_core.applications)x),'[]'::jsonb));
 if r='administrator' then
 result:=result||jsonb_build_object('accounts',coalesce((select jsonb_agg(to_jsonb(x)) from (select c.user_id,c.app_id,c.status,c.granted_at from famille_core.client_app_access c where p_app is null or c.app_id=p_app order by (c.status='pending') desc,c.granted_at desc limit 200)x),'[]'::jsonb),'organizations',coalesce((select jsonb_agg(to_jsonb(x)) from (select distinct o.id,o.legal_name,o.status from famille_core.organizations o join famille_core.organization_apps a on a.organization_id=o.id where (p_app is null or a.app_id=p_app) and o.deleted_at is null order by o.legal_name limit 200)x),'[]'::jsonb));
 result:=result||jsonb_build_object('decisions',coalesce((select jsonb_agg(to_jsonb(x)) from (select user_id,app_id,decision,actor,reason,decided_at from naxa_control_private.account_decisions where p_app is null or app_id=p_app order by decided_at desc limit 200)x),'[]'::jsonb));
 elsif r='finance' then
 result:=result||jsonb_build_object('plans',coalesce((select jsonb_agg(to_jsonb(x)) from (select id,app_id,name,amount_fcfa,billing_period,status from famille_core.plans where p_app is null or app_id=p_app order by name limit 200)x),'[]'::jsonb),'subscriptions',coalesce((select jsonb_agg(to_jsonb(x)) from (select id,organization_id,app_id,plan_id,status,starts_at,ends_at from famille_core.subscriptions where p_app is null or app_id=p_app order by created_at desc limit 200)x),'[]'::jsonb),'payments',coalesce((select jsonb_agg(to_jsonb(x)) from (select i.id,s.app_id,i.expected_amount_fcfa,i.channel,i.status,i.created_at from famille_core.payment_intents i join famille_core.subscriptions s on s.id=i.subscription_id where p_app is null or s.app_id=p_app order by i.created_at desc limit 200)x),'[]'::jsonb));
 elsif r='support' then
 result:=result||jsonb_build_object('tickets',coalesce((select jsonb_agg(to_jsonb(x)) from (select id,app_id,subject,description,status,created_at,updated_at from famille_core.support_tickets where deleted_at is null and (p_app is null or app_id=p_app) order by updated_at desc limit 200)x),'[]'::jsonb),'recoveries',coalesce((select jsonb_agg(to_jsonb(x)) from (select id,app_code,channel,status,created_at from famille_private.recovery_requests where p_app is null or app_code=(select code from famille_core.applications where id=p_app) order by created_at desc limit 200)x),'[]'::jsonb));
 end if;return result;
end $$;
create function naxa_control_private.ticket_transition(p_ticket uuid,p_expected text,p_next text,p_reason text) returns boolean
language plpgsql security definer set search_path=pg_catalog as $$
begin
 if naxa_control_private.operator_role() is distinct from 'support' then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if length(coalesce(btrim(p_reason),'')) not between 10 and 300 or not coalesce((p_expected='open' and p_next='in_progress') or (p_expected='in_progress' and p_next in ('waiting_user','resolved')) or (p_expected='waiting_user' and p_next='in_progress') or (p_expected='resolved' and p_next='closed'),false) then raise exception 'CONTROL_INVALID_TRANSITION' using errcode='22023';end if;
 update famille_core.support_tickets set status=p_next,updated_at=now() where id=p_ticket and status=p_expected and deleted_at is null;
 if not found then raise exception 'CONTROL_STALE_TICKET' using errcode='40001';end if;
 insert into naxa_control_private.action_log(actor,action_code,target,reason) values(auth.uid(),'ticket.'||p_next,p_ticket,btrim(p_reason));
 return true;
end $$;
revoke all on all functions in schema naxa_control_private from public,anon,authenticated;
grant usage on schema naxa_control_private to authenticated;
grant execute on function naxa_control_private.dashboard(uuid),naxa_control_private.ticket_transition(uuid,text,text,text) to authenticated;
create function public.naxa_control_dashboard(p_app uuid default null) returns jsonb language sql stable security invoker set search_path=pg_catalog as $$select naxa_control_private.dashboard(p_app)$$;
create function public.naxa_control_ticket_transition(p_ticket uuid,p_expected text,p_next text,p_reason text) returns boolean language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.ticket_transition(p_ticket,p_expected,p_next,p_reason)$$;
revoke all on function public.naxa_control_dashboard(uuid),public.naxa_control_ticket_transition(uuid,text,text,text) from public,anon,authenticated;
grant execute on function public.naxa_control_dashboard(uuid),public.naxa_control_ticket_transition(uuid,text,text,text) to authenticated;
-- Approval of already provisioned, pending accounts only. No new role, subscription or payment is created.
create function naxa_control_private.account_decide(p_user uuid,p_app uuid,p_decision text,p_reason text) returns boolean
language plpgsql security definer set search_path=pg_catalog as $$
declare c text;
begin
 if naxa_control_private.operator_role() is distinct from 'administrator' then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if p_user is null or p_app is null or p_decision is null or p_decision not in ('granted','revoked') or length(coalesce(btrim(p_reason),'')) not between 10 and 300 then raise exception 'CONTROL_INVALID_DECISION' using errcode='22023';end if;
 select a.code into c from famille_core.applications a where a.id=p_app;
 if c is null then raise exception 'CONTROL_UNKNOWN_APP' using errcode='22023';end if;
 perform 1 from famille_core.client_app_access where user_id=p_user and app_id=p_app and status='pending' for update;
 if not found then raise exception 'CONTROL_STALE_ACCOUNT' using errcode='40001';end if;
 if p_decision='granted' then
 if not exists(select 1 from famille_core.applications where id=p_app and status='active') or not exists(
 select 1 from famille_core.memberships m join famille_core.organizations o on o.id=m.organization_id and o.status='active' and o.deleted_at is null
 join famille_core.organization_apps oa on oa.organization_id=m.organization_id and oa.app_id=m.app_id and oa.status='active'
 join famille_core.role_assignments ra on ra.membership_id=m.id and ra.app_id=m.app_id and ra.organization_id=m.organization_id and ra.status='active' and ra.starts_at<=now() and (ra.expires_at is null or ra.expires_at>now())
 join famille_private.account_app_access g on g.user_id=m.user_id and g.app_code=c and g.organization_id=m.organization_id and g.role_code=ra.role_code and g.location_id is not distinct from ra.location_id and g.status='active' and g.starts_at<=now() and (g.ends_at is null or g.ends_at>now())
 where m.user_id=p_user and m.app_id=p_app and m.status='active'
 ) then raise exception 'CONTROL_PROVISION_REQUIRED' using errcode='42501';end if;
 end if;
 update famille_core.client_app_access set status=p_decision,granted_by=case when p_decision='granted' then auth.uid() else granted_by end,granted_at=case when p_decision='granted' then now() else granted_at end,revoked_at=case when p_decision='revoked' then now() else null end where user_id=p_user and app_id=p_app and status='pending';
 insert into naxa_control_private.account_decisions(user_id,app_id,decision,actor,reason) values(p_user,p_app,p_decision,auth.uid(),btrim(p_reason));
 return true;
end $$;
revoke all on function naxa_control_private.account_decide(uuid,uuid,text,text) from public,anon,authenticated;
grant execute on function naxa_control_private.account_decide(uuid,uuid,text,text) to authenticated;
create function public.naxa_control_account_decide(p_user uuid,p_app uuid,p_decision text,p_reason text) returns boolean language sql security invoker set search_path=pg_catalog as $$select naxa_control_private.account_decide(p_user,p_app,p_decision,p_reason)$$;
revoke all on function public.naxa_control_account_decide(uuid,uuid,text,text) from public,anon,authenticated;
grant execute on function public.naxa_control_account_decide(uuid,uuid,text,text) to authenticated;

-- Qualification candidate. No public visitor RPC grants. Gateway must authenticate,
-- verify anti-abuse and keep its service credential server-side before activation.

create table naxa_control_private.chat_threads(
 id uuid primary key, token_digest bytea not null,
 product text not null check(product ~ '^[a-z0-9-]{1,40}$'),
 created_at timestamptz not null default now(),
 expires_at timestamptz not null default now()+interval '7 days',
 updated_at timestamptz not null default now()
);
create table naxa_control_private.chat_messages(
 id uuid primary key, thread_id uuid not null references naxa_control_private.chat_threads(id) on delete cascade,
 sender text not null check(sender in ('visitor','support')),
 actor uuid references auth.users(id),
 body text not null check(length(btrim(body)) between 1 and 2000),
 created_at timestamptz not null default clock_timestamp(),
 check((sender='support')=(actor is not null))
);
create index chat_message_thread_idx on naxa_control_private.chat_messages(thread_id,created_at,id);
alter table naxa_control_private.chat_threads enable row level security;
alter table naxa_control_private.chat_messages enable row level security;
revoke all on naxa_control_private.chat_threads,naxa_control_private.chat_messages from public,anon,authenticated;
create function naxa_control_private.chat_transcript(p_thread uuid) returns jsonb
language sql stable security definer set search_path=pg_catalog as $$
 select coalesce(jsonb_agg(jsonb_build_object('id',id,'sender',sender,'body',body,'created_at',created_at) order by created_at,id),'[]'::jsonb)
 from naxa_control_private.chat_messages where thread_id=p_thread
$$;
create function naxa_control_private.chat_add(p_thread uuid,p_message uuid,p_body text,p_sender text,p_actor uuid) returns jsonb
language plpgsql security definer set search_path=pg_catalog as $$
declare existing naxa_control_private.chat_messages%rowtype;
begin
 if p_message is null or length(coalesce(btrim(p_body),'')) not between 1 and 2000 then raise exception 'CHAT_INVALID' using errcode='22023'; end if;
 perform 1 from naxa_control_private.chat_threads where id=p_thread and expires_at>now() for update;
 if not found then raise exception 'CHAT_DENIED' using errcode='42501';end if;
 select * into existing from naxa_control_private.chat_messages where id=p_message;
 if found then
 if existing.thread_id<>p_thread or existing.sender<>p_sender or existing.actor is distinct from p_actor or existing.body<>btrim(p_body) then raise exception 'CHAT_CONFLICT' using errcode='22023';end if;
 else
 if (select count(*) from naxa_control_private.chat_messages where thread_id=p_thread)>=200 then raise exception 'CHAT_LIMIT' using errcode='22023';end if;
 insert into naxa_control_private.chat_messages(id,thread_id,sender,actor,body) values(p_message,p_thread,p_sender,p_actor,btrim(p_body));
 update naxa_control_private.chat_threads set updated_at=now() where id=p_thread;
 end if;
 return naxa_control_private.chat_transcript(p_thread);
end $$;
create function naxa_control_private.chat_visitor(p_action text,p_thread uuid,p_token text,p_product text,p_message uuid,p_body text) returns jsonb
language plpgsql security definer set search_path=pg_catalog as $$
begin
 if p_thread is null or p_token is null or p_token !~ '^[a-f0-9]{64}$' then raise exception 'CHAT_DENIED' using errcode='42501';end if;
 if p_action='start' then
 if p_product is null or p_product !~ '^[a-z0-9-]{1,40}$' then raise exception 'CHAT_INVALID' using errcode='22023';end if;
 insert into naxa_control_private.chat_threads(id,token_digest,product) values(p_thread,sha256(convert_to(p_token,'UTF8')),p_product) on conflict(id) do nothing;
 end if;
 if not exists(select 1 from naxa_control_private.chat_threads where id=p_thread and token_digest=sha256(convert_to(p_token,'UTF8')) and expires_at>now()) then raise exception 'CHAT_DENIED' using errcode='42501';end if;
 if p_action='start' or p_action='send' then return naxa_control_private.chat_add(p_thread,p_message,p_body,'visitor',null);
 elsif p_action='read' then return naxa_control_private.chat_transcript(p_thread);
 else raise exception 'CHAT_INVALID' using errcode='22023';end if;
end $$;
create function naxa_control_private.chat_agent(p_action text,p_thread uuid,p_message uuid,p_body text) returns jsonb
language plpgsql security definer set search_path=pg_catalog as $$
begin
 if naxa_control_private.operator_role() is distinct from 'support' then raise exception 'CONTROL_ACCESS_DENIED' using errcode='42501';end if;
 if p_action='list' then return coalesce((select jsonb_agg(to_jsonb(t) order by t.updated_at desc) from
 (select id,product,updated_at from naxa_control_private.chat_threads where expires_at>now() order by updated_at desc limit 100)t),'[]'::jsonb);end if;
 if not exists(select 1 from naxa_control_private.chat_threads where id=p_thread and expires_at>now()) then raise exception 'CHAT_DENIED' using errcode='42501';end if;
 if p_action='read' then return naxa_control_private.chat_transcript(p_thread);
 elsif p_action='reply' then return naxa_control_private.chat_add(p_thread,p_message,p_body,'support',auth.uid());
 else raise exception 'CHAT_INVALID' using errcode='22023';end if;
end $$;
revoke all on function naxa_control_private.chat_transcript(uuid),naxa_control_private.chat_add(uuid,uuid,text,text,uuid),naxa_control_private.chat_visitor(text,uuid,text,text,uuid,text),naxa_control_private.chat_agent(text,uuid,uuid,text) from public,anon,authenticated,service_role;
grant usage on schema naxa_control_private to service_role;
grant execute on function naxa_control_private.chat_visitor(text,uuid,text,text,uuid,text) to service_role;
grant execute on function naxa_control_private.chat_agent(text,uuid,uuid,text) to authenticated;
create function public.naxa_control_chat_visitor(p_action text,p_thread uuid,p_token text,p_product text,p_message uuid,p_body text) returns jsonb language sql security invoker set search_path=pg_catalog as $$ select naxa_control_private.chat_visitor(p_action,p_thread,p_token,p_product,p_message,p_body) $$;
create function public.naxa_control_chat_agent(p_action text,p_thread uuid,p_message uuid,p_body text) returns jsonb language sql security invoker set search_path=pg_catalog as $$ select naxa_control_private.chat_agent(p_action,p_thread,p_message,p_body) $$;
revoke all on function public.naxa_control_chat_visitor(text,uuid,text,text,uuid,text),public.naxa_control_chat_agent(text,uuid,uuid,text) from public,anon,authenticated,service_role;
grant execute on function public.naxa_control_chat_visitor(text,uuid,text,text,uuid,text) to service_role;
grant execute on function public.naxa_control_chat_agent(text,uuid,uuid,text) to authenticated;

-- Candidate: server-only rate gate, independent transaction before visitor RPC.

create table naxa_control_private.chat_rate(
 bucket timestamptz not null, scope text not null, count integer not null check(count>0),
 primary key(bucket,scope)
);
alter table naxa_control_private.chat_rate enable row level security;
revoke all on naxa_control_private.chat_rate from public,anon,authenticated,service_role;
create function naxa_control_private.chat_rate_take(p_key text,p_action text) returns boolean
language plpgsql security definer set search_path=pg_catalog as $$
declare b timestamptz:=date_trunc('minute',now()); n integer; cap integer;
begin
 if p_key is null or p_key !~ '^[a-f0-9]{64}$' or p_action is null or p_action not in ('start','send','read') then return false; end if;
 cap:=case p_action when 'start' then 3 when 'send' then 15 else 30 end;
 -- Global limit first, limiting number of per-source rows even in distributed abuse.
 insert into naxa_control_private.chat_rate as q(bucket,scope,count) values(b,'global:'||p_action,1)
 on conflict(bucket,scope) do update set count=q.count+1 where q.count<case p_action when 'start' then 60 when 'send' then 300 else 600 end returning count into n;
 if n is null then return false;end if;
 n:=null;
 insert into naxa_control_private.chat_rate as q(bucket,scope,count) values(b,p_action||':'||p_key,1)
 on conflict(bucket,scope) do update set count=q.count+1 where q.count<cap returning count into n;
 if n is null then return false;end if;
 delete from naxa_control_private.chat_rate where bucket<b-interval '10 minutes';
 return true;
end $$;
revoke all on function naxa_control_private.chat_rate_take(text,text) from public,anon,authenticated,service_role;
grant execute on function naxa_control_private.chat_rate_take(text,text) to service_role;
create function public.naxa_control_chat_rate_take(p_key text,p_action text) returns boolean language sql security invoker set search_path=pg_catalog as $$ select naxa_control_private.chat_rate_take(p_key,p_action) $$;
revoke all on function public.naxa_control_chat_rate_take(text,text) from public,anon,authenticated,service_role;
grant execute on function public.naxa_control_chat_rate_take(text,text) to service_role;
