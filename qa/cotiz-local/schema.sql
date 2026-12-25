-- Synthetic fixtures only, in an empty runner database.
create table public.cz_b1_profiles(id uuid primary key references auth.users, phone text unique not null, name text not null, consent_version text not null, verified boolean not null default false, organizer boolean not null default false);
create table public.cz_b1_devices(session_id uuid primary key, member_id uuid not null references public.cz_b1_profiles,device_id uuid not null,label text, revoked boolean not null default false);
create table public.cz_b1_groups(id uuid primary key, creator uuid not null references public.cz_b1_profiles, state text, version int, dossier jsonb);
create table public.cz_b1_memberships(group_id uuid references public.cz_b1_groups, member_id uuid references public.cz_b1_profiles, active boolean, primary key(group_id,member_id));
create table public.cz_b1_invitation_links(id uuid primary key default gen_random_uuid(),group_id uuid references public.cz_b1_groups,issuer uuid references public.cz_b1_profiles,token_hash text unique not null,version int not null,expires_at timestamptz not null,created_at timestamptz default now(),revoked_at timestamptz,accepted_by uuid references public.cz_b1_profiles,accepted_at timestamptz);
create table public.cz_b1_receipts(actor uuid,request_id uuid,action text,payload jsonb,result jsonb,primary key(actor,request_id));
create table public.cz_b1_audit(actor uuid,action text,target uuid,correlation uuid);
-- Rate limiting is outside this test. Device checking and revocation use a minimal contract.
create function public.cz_b1_rate_limit(p_bucket text) returns boolean language sql as $$ select p_bucket is not null $$;
create function public.cz_b1_session_valid(p_actor uuid,p_session uuid) returns boolean language sql stable as $$
 select exists(select 1 from public.cz_b1_devices where session_id=p_session and member_id=p_actor and not revoked)
$$;
create function public.cz_b1_extended(p_actor uuid,p_aal text,p_session uuid,p_action text,p_payload jsonb,p_request uuid) returns jsonb language plpgsql as $$
begin
 if p_action <> 'device_revoke' or p_payload->>'id'<>p_session::text then raise exception 'disabled'; end if;
 update public.cz_b1_devices set revoked=true where session_id=p_session and member_id=p_actor;
 if not found then raise exception 'refused'; end if;
 return '{"state":"signed_out"}'::jsonb;
end $$;
