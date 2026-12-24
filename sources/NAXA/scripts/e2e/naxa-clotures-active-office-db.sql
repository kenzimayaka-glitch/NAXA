\set ON_ERROR_STOP on
-- Run only on the disposable PostgreSQL service started by the workflow.
\connect naxa_clotures_fixture
create role anon;
create role authenticated;
create role service_role;
create schema private;
create table public.pharmacies(id uuid primary key,actif boolean);
create table public.profiles(id uuid primary key,pharmacie_id uuid,actif boolean);
create table public.naxa_profile_active_roles(profile_id uuid primary key,pharmacie_id uuid,role_code text);
create table public.naxa_professional_assignments(profile_id uuid,pharmacie_id uuid,role_code text,statut text,commence_at timestamptz,expire_at timestamptz);
create table public.compta_droits_ecriture(comptable_id uuid,pharmacie_id uuid,autorise boolean);
create table public.compta_periodes(id uuid primary key default gen_random_uuid(),pharmacie_id uuid,date_debut date,date_fin date,statut text,unique(id,pharmacie_id));
create table public.audit_fixture(site uuid,actor uuid,event text);
-- Minimal transport/scope fixtures: do not claim real deployed policy equivalence.
create function private.naxa_scope_allows(uuid,uuid,text) returns boolean
language sql stable as $$ select $3='PHARMACIE' and exists (
  select 1 from public.naxa_professional_assignments a
  where a.profile_id=$1 and a.pharmacie_id=$2 and a.statut='active'
) $$;
create function public.compta_scope_autorise(uuid) returns boolean language sql stable as $$ select false $$;
create function public.compta_auditer(uuid,uuid,text,text,text,text,text) returns void language sql as $$
  insert into public.audit_fixture values($1,$2,$3)
$$;
\ir ../../supabase/migration_20261025_compta_cloture_etape8.sql
\ir ../../supabase/migration_20261026_compta_controles_cloture_rpc.sql
\ir ../../supabase/migration_20261027_compta_ouvrir_periode.sql
\ir ../../supabase/migrations/20261220011500_compta_clotures_selected_office.sql
-- The migration must also tolerate idempotent reapplication.
\ir ../../supabase/migrations/20261220011500_compta_clotures_selected_office.sql

begin;
do $checks$
declare actor constant uuid := '11111111-1111-4111-8111-111111111111';
  home constant uuid:='22222222-2222-4222-8222-222222222222';
  active_site constant uuid:='33333333-3333-4333-8333-333333333333';
  period_id uuid;
begin
  insert into public.pharmacies values(home,true),(active_site,true);
  insert into public.profiles values(actor,home,true);
  insert into public.naxa_profile_active_roles values(actor,active_site,'comptable');
  insert into public.naxa_professional_assignments values(actor,active_site,'comptable','active',now()-interval '1 day',null),
    (actor,home,'comptable','active',now()-interval '1 day',null);
  insert into public.compta_droits_ecriture values(actor,home,true),(actor,active_site,true);
  if has_function_privilege('authenticated','public.compta_ouvrir_periode(uuid,date,date,uuid)','EXECUTE')
      or has_function_privilege('anon','public.compta_cloturer_periode(uuid,uuid,uuid)','EXECUTE')
      or has_function_privilege('authenticated','public.compta_enregistrer_controle_cloture(uuid,uuid,text,text,text,text,uuid)','EXECUTE')
      or has_function_privilege('service_role','private.compta_can_mutate_closure_at_active_office(uuid,uuid)','EXECUTE')
      then raise exception 'Closure RPC permissions changed'; end if;
  perform set_config('request.jwt.claim.role','authenticated',true);
  begin
    perform public.compta_ouvrir_periode(active_site,'2026-01-01','2026-01-31',actor);
    raise exception 'RPC accepted a non-service request';
  exception when insufficient_privilege then null;
  end;
  perform set_config('request.jwt.claim.role','service_role',true);
  execute 'set local role service_role';
  period_id := public.compta_ouvrir_periode(active_site,'2026-01-01','2026-01-31',actor);
  perform public.compta_enregistrer_controle_cloture(active_site,period_id,'stock','valide','fixture',null,actor);
  begin
    perform public.compta_ouvrir_periode(home,'2026-02-01','2026-02-28',actor);
    raise exception 'Default profile office displaced the active office';
  exception when insufficient_privilege then null;
  end;
  execute 'reset role';
  update public.naxa_profile_active_roles set pharmacie_id=home where profile_id=actor;
  begin
    perform public.compta_cloturer_periode(active_site,period_id,actor);
    raise exception 'Stale office accepted';
  exception when insufficient_privilege then null;
  end;
  update public.naxa_profile_active_roles set pharmacie_id=active_site where profile_id=actor;
  update public.compta_droits_ecriture set autorise=false where comptable_id=actor and pharmacie_id=active_site;
  begin
    perform public.compta_enregistrer_controle_cloture(active_site,period_id,'stock','non_applicable',null,'fixture',actor);
    raise exception 'Revoked writing right accepted';
  exception when insufficient_privilege then null;
  end;
  update public.compta_droits_ecriture set autorise=true where comptable_id=actor and pharmacie_id=active_site;
  update public.naxa_professional_assignments set expire_at=now() where profile_id=actor and pharmacie_id=active_site;
  begin
    perform public.compta_ouvrir_periode(active_site,'2026-02-01','2026-02-28',actor);
    raise exception 'Expired assignment accepted';
  exception when insufficient_privilege then null;
  end;
  if (select count(*) from public.compta_periodes)<>1
     or (select statut from public.compta_controles_cloture where periode_id=period_id)<>'valide'
     or (select count(*) from public.audit_fixture where site=active_site and audit_fixture.actor='11111111-1111-4111-8111-111111111111'::uuid)<>2
     then raise exception 'Unexpected durable mutation or missing audit'; end if;
end $checks$;
rollback;
select 'NAXA_CLOTURE_MULTISITE_DB_GUARDS_PASS' as result;
