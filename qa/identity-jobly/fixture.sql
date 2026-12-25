create table public.profiles(id uuid primary key, username text, actif boolean, role text, pharmacie_id uuid, first_name text default 'A', last_name text default 'B', phone text default '000', date_of_birth date default '2000-01-01', age_verified boolean default true, consent_accepted_at timestamptz default now());
create table public.support_agents(user_id uuid, username text, status text, must_change_password boolean, consent_accepted_at timestamptz);
create table public.pharmacies(id uuid primary key, actif boolean, archivee_le timestamptz);
create table public.promoteur_pharmacies(promoteur_id uuid, pharmacie_id uuid, actif boolean);
create table public.qa_switch(user_id uuid, selected text);
create function public.naxa_business_function() returns text language sql as $$ select role from profiles where id=auth.uid() $$;
create function public.naxa_active_role_pharmacy() returns uuid language sql as $$ select pharmacie_id from profiles where id=auth.uid() $$;
create function public.naxa_select_active_role(p_role_code text,p_pharmacie_id uuid,p_partner_id uuid) returns void language sql as $$ insert into qa_switch values(auth.uid(),p_role_code) $$;
create function public.naxa_rate_limit_v1(p_scope text,p_key_hash text,p_action text,p_limit int,p_window_seconds int,p_base_block_seconds int,p_max_block_seconds int) returns table (allowed boolean,retry_after int,failures int) language sql as $$
 select length(p_key_hash)=64 and not exists(select from profiles where username='throttled'),30,0 $$;
grant all on all tables in schema public to service_role;
grant select on public.profiles to authenticated;
grant insert on public.qa_switch to authenticated;
notify pgrst,'reload schema';