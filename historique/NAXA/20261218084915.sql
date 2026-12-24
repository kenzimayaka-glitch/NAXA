set local lock_timeout='1500ms'; set local statement_timeout='30s';
-- Disposable production-shape rehearsal. No assignment, entitlement or suspension data seeded.

set local lock_timeout='1500ms';
set local search_path=pg_catalog,public;
insert into public.naxa_roles(code,libelle,description,categorie,portee,assignable,actif)
values ('prestations','Prestations à domicile','Accès à un espace professionnel SPD selon un membership actif.','PROFESSIONNEL','RESEAU',false,true);
create table public.naxa_partner_architectures(
 partner_id uuid not null, architecture_code text not null, assigned_by uuid, assigned_at timestamp with time zone not null default now(), active boolean not null default false, max_responsables integer not null default 0, max_caisses integer,
 CHECK ((architecture_code = ANY (ARRAY['ORPHELIN'::text, 'PARENTS_ENFANTS'::text, 'PARENTS_AINES_CADETS'::text, 'HYBRIDE'::text]))),
 CHECK (((max_caisses IS NULL) OR (max_caisses >= 0))),
 CHECK ((max_responsables >= 0)),
 PRIMARY KEY (partner_id),
 FOREIGN KEY (assigned_by) REFERENCES profiles(id) ON DELETE SET NULL,
 FOREIGN KEY (partner_id) REFERENCES partners(id) ON DELETE RESTRICT
);
alter table public.naxa_partner_architectures enable row level security;
revoke all on public.naxa_partner_architectures from public,anon,authenticated,service_role;
create table public.naxa_partner_professional_assignments(
 id uuid not null default gen_random_uuid(), profile_id uuid not null, partner_id uuid not null, fonction text not null, role_code text not null, statut text not null default 'active'::text, nature_affectation text not null default 'ordinaire'::text, motif text not null, commence_at timestamp with time zone not null, expire_at timestamp with time zone, accorde_par uuid not null, accorde_at timestamp with time zone not null default now(), revoque_par uuid, revoque_at timestamp with time zone, motif_revocation text, created_at timestamp with time zone not null default now(),
 CHECK ((((nature_affectation = 'ordinaire'::text) AND (expire_at IS NULL)) OR ((nature_affectation = 'urgence'::text) AND (expire_at IS NOT NULL) AND (expire_at > commence_at)))),
 CHECK ((((statut = 'active'::text) AND (revoque_par IS NULL) AND (revoque_at IS NULL)) OR ((statut = 'revoked'::text) AND (revoque_par IS NOT NULL) AND (revoque_at IS NOT NULL)))),
 CHECK ((fonction = role_code)),
 CHECK (((length(TRIM(BOTH FROM motif)) >= 5) AND (length(TRIM(BOTH FROM motif)) <= 500))),
 CHECK ((nature_affectation = ANY (ARRAY['ordinaire'::text, 'urgence'::text]))),
 PRIMARY KEY (id),
 CHECK ((statut = ANY (ARRAY['active'::text, 'revoked'::text]))),
 FOREIGN KEY (accorde_par) REFERENCES profiles(id) ON DELETE RESTRICT,
 FOREIGN KEY (partner_id) REFERENCES partners(id) ON DELETE RESTRICT,
 FOREIGN KEY (profile_id) REFERENCES profiles(id) ON DELETE RESTRICT,
 FOREIGN KEY (revoque_par) REFERENCES profiles(id) ON DELETE RESTRICT,
 FOREIGN KEY (role_code) REFERENCES naxa_roles(code) ON DELETE RESTRICT
);
alter table public.naxa_partner_professional_assignments enable row level security;
revoke all on public.naxa_partner_professional_assignments from public,anon,authenticated,service_role;
create table public.naxa_professional_account_domains(
 profile_id uuid not null, domain_code text not null, created_at timestamp with time zone not null default now(),
 CHECK ((domain_code = ANY (ARRAY['PHARMACIE'::text, 'PARAPHARMACIE'::text]))),
 PRIMARY KEY (profile_id),
 FOREIGN KEY (profile_id) REFERENCES profiles(id) ON DELETE RESTRICT
);
alter table public.naxa_professional_account_domains enable row level security;
revoke all on public.naxa_professional_account_domains from public,anon,authenticated,service_role;
alter table public.naxa_profile_active_roles add column partner_id uuid references public.partners(id) on delete restrict,
 drop constraint naxa_profile_active_roles_scope_ck,
 add constraint naxa_profile_active_roles_scope_ck CHECK ((((role_code = ANY (ARRAY['admin'::text, 'client'::text])) AND (pharmacie_id IS NULL) AND (partner_id IS NULL)) OR ((role_code = 'promoteur'::text) AND (pharmacie_id IS NULL)) OR ((role_code = ANY (ARRAY['pharmacie'::text, 'caisse'::text])) AND (pharmacie_id IS NOT NULL) AND (partner_id IS NULL)) OR ((role_code <> ALL (ARRAY['admin'::text, 'client'::text, 'promoteur'::text, 'pharmacie'::text, 'caisse'::text])) AND (((pharmacie_id IS NOT NULL) AND (partner_id IS NULL)) OR ((pharmacie_id IS NULL) AND (partner_id IS NOT NULL))))));
create index naxa_jia_partner_scope_read on public.naxa_partner_professional_assignments(profile_id,partner_id,role_code) where statut='active';


-- Qualifications only. These helpers are private to the reports candidate, not replacements for global production permissions.

create function private.naxa_reports_owner_clear_for_access(p_owner_id uuid)
returns boolean language plpgsql stable security definer set search_path='' as $gate$
declare active_suspension boolean;
begin
 if p_owner_id is null or to_regclass('public.promoteur_suspensions_disciplinaires') is null then return false; end if;
 execute 'select not exists(select 1 from public.promoteur_suspensions_disciplinaires) or exists(select 1 from public.promoteur_suspensions_disciplinaires where promoteur_id=$1 and statut=''active'')'
 into active_suspension using p_owner_id;
 return active_suspension is false;
end $gate$;

CREATE FUNCTION private.naxa_reports_partner_has_current_entitlement(p_partner_id uuid,p_universe text)
 RETURNS boolean
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO ''
AS $function$
  select exists (
    select 1
    from public.admin_partner_dossiers d
    join public.partners pa on pa.id=d.partner_id and pa.status='active'
    join public.partner_universes pu on pu.partner_id=pa.id
      and pu.universe_slug=d.universe_slug and pu.enabled=true
    join public.profiles owner_profile on owner_profile.id=d.promoteur_id and owner_profile.actif=true
    join public.partner_subscriptions s on s.partner_id=d.partner_id and s.universe_slug=d.universe_slug
    where d.partner_id=p_partner_id and d.universe_slug=p_universe
      and d.dossier_status='validated'
      and private.naxa_reports_owner_clear_for_access(d.promoteur_id)
      and (
        (s.status='active' and s.first_confirmed_payment_at is not null and s.first_confirmed_payment_at<=now()
          and s.period_start<=(now() at time zone 'Africa/Douala')::date
          and s.due_date>=(now() at time zone 'Africa/Douala')::date)
        or (s.status in ('pending_payment','active') and s.first_confirmed_payment_at is null
          and s.legacy_access_until is not null
          and s.legacy_access_until>=(now() at time zone 'Africa/Douala')::date)
      )
  );
$function$;
CREATE FUNCTION private.naxa_reports_partner_business_function(p_profile uuid)
 RETURNS text
 LANGUAGE sql
 STABLE SECURITY DEFINER
 SET search_path TO ''
AS $function$
 select case when pa.partner_type='professionnel_domicile' then 'prestations' else ar.role_code end
 from public.naxa_profile_active_roles ar
 join public.profiles p on p.id=ar.profile_id and p.actif=true
 join public.partners pa on pa.id=ar.partner_id and pa.status='active'
 where ar.profile_id=p_profile and ar.partner_id is not null and ar.pharmacie_id is null
   and private.naxa_reports_partner_has_current_entitlement(pa.id,case when pa.partner_type='professionnel_domicile' then 'prestations' else 'parapharmacie' end)
   and (
     (pa.partner_type='parapharmacie'
      and ar.role_code<>'prestations'
      and exists(select 1 from public.naxa_professional_account_domains d
        where d.profile_id=p.id and d.domain_code='PARAPHARMACIE')
      and exists(select 1 from public.naxa_partner_architectures aa
        where aa.partner_id=pa.id and aa.active=true)
      and (
        (ar.role_code='promoteur' and exists(select 1 from public.partner_members pm
          where pm.partner_id=pa.id and pm.user_id=p.id and pm.member_role='owner'))
        or exists(select 1 from public.naxa_partner_professional_assignments a
          where a.profile_id=p.id and a.partner_id=pa.id and a.role_code=ar.role_code
            and a.statut='active' and a.commence_at<=now()
            and (a.expire_at is null or a.expire_at>now()))
      ))
     or
     (pa.partner_type='professionnel_domicile' and ar.role_code='prestations'
      and exists(select 1 from public.partner_universes pu
        where pu.partner_id=pa.id and pu.universe_slug='prestations' and pu.enabled=true)
      and exists(select 1 from public.partner_members pm
        where pm.partner_id=pa.id and pm.user_id=p.id
          and pm.member_role in ('owner','manager','operator')))
   )
 limit 1
$function$;
revoke all on function private.naxa_reports_owner_clear_for_access(uuid),
private.naxa_reports_partner_has_current_entitlement(uuid,text),
private.naxa_reports_partner_business_function(uuid) from public,anon,authenticated,service_role;
do $$ begin if private.naxa_reports_owner_clear_for_access(gen_random_uuid()) or exists(select 1 from public.naxa_partner_professional_assignments) then raise exception 'unexpected partner access'; end if; end $$;
