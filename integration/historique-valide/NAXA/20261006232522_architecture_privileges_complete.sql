
-- NAXA 038 — architecture complète des privilèges
-- Additif canonique. Aucun privilège de gouvernance n'est délégable.
-- Responsable reste une fonction interne : role_type reste inchangé.
-- Une architecture non assignée => aucun droit opérationnel pour les non-Admins.

create table if not exists public.pharmacie_architectures (
  pharmacie_id uuid primary key references public.pharmacies(id) on delete restrict,
  architecture_code text not null check (
    architecture_code in ('ORPHELIN','PARENTS_ENFANTS','PARENTS_AINES_CADETS','HYBRIDE')
  ),
  assigned_by uuid references public.profiles(id) on delete set null,
  assigned_at timestamptz not null default now(),
  active boolean not null default true,
  max_responsables integer check (max_responsables is null or max_responsables >= 0),
  max_caisses integer check (max_caisses is null or max_caisses >= 0),
  check (
    (architecture_code='ORPHELIN' and max_responsables=0 and max_caisses=1)
    or (architecture_code='PARENTS_ENFANTS' and max_responsables=0 and max_caisses=5)
    or (architecture_code='PARENTS_AINES_CADETS' and max_responsables=5 and max_caisses=5)
    or (architecture_code='HYBRIDE')
  )
);

create table if not exists public.naxa_architecture_niveaux (
  architecture_code text not null check (
    architecture_code in ('ORPHELIN','PARENTS_ENFANTS','PARENTS_AINES_CADETS','HYBRIDE')
  ),
  niveau smallint not null check (niveau between 1 and 3),
  primary key (architecture_code,niveau)
);

insert into public.naxa_architecture_niveaux values
('ORPHELIN',1),('ORPHELIN',3),
('PARENTS_ENFANTS',1),('PARENTS_ENFANTS',3),
('PARENTS_AINES_CADETS',1),('PARENTS_AINES_CADETS',2),('PARENTS_AINES_CADETS',3),
('HYBRIDE',1),('HYBRIDE',2),('HYBRIDE',3)
on conflict do nothing;

create table if not exists public.naxa_privileges (
  code text primary key,
  family text not null,
  description text not null,
  niveau_min smallint not null default 1 check (niveau_min between 0 and 3),
  niveau_max smallint not null default 3 check (niveau_max between 0 and 3),
  delegable boolean not null default false,
  governance boolean not null default false,
  active boolean not null default true,
  created_at timestamptz not null default now(),
  check (niveau_min <= niveau_max)
);

create table if not exists public.naxa_role_privileges (
  role_key text not null check (role_key in ('admin','promoteur','responsable','caisse')),
  privilege_code text not null references public.naxa_privileges(code) on delete restrict,
  primary key(role_key,privilege_code)
);

create table if not exists public.naxa_architecture_privileges (
  architecture_code text not null check (
    architecture_code in ('ORPHELIN','PARENTS_ENFANTS','PARENTS_AINES_CADETS','HYBRIDE')
  ),
  role_key text not null check (role_key in ('admin','promoteur','responsable','caisse')),
  privilege_code text not null references public.naxa_privileges(code) on delete restrict,
  primary key(architecture_code,role_key,privilege_code)
);

create table if not exists public.naxa_custom_roles (
  id uuid primary key default gen_random_uuid(),
  pharmacie_id uuid not null references public.pharmacies(id) on delete cascade,
  code text not null,
  libelle text not null,
  niveau_hierarchique smallint not null check (niveau_hierarchique between 1 and 3),
  actif boolean not null default true,
  created_by uuid references public.profiles(id) on delete set null,
  created_at timestamptz not null default now(),
  unique(pharmacie_id,code)
);

create table if not exists public.naxa_custom_role_privileges (
  custom_role_id uuid not null references public.naxa_custom_roles(id) on delete cascade,
  privilege_code text not null references public.naxa_privileges(code) on delete restrict,
  primary key(custom_role_id,privilege_code)
);

create table if not exists public.naxa_profile_privileges (
  id uuid primary key default gen_random_uuid(),
  profile_id uuid not null references public.profiles(id) on delete cascade,
  privilege_code text not null references public.naxa_privileges(code) on delete restrict,
  pharmacie_id uuid references public.pharmacies(id) on delete cascade,
  scope_type text not null check (scope_type in ('RESEAU','PHARMACIE','POSTE_CAISSE')),
  granted_by uuid not null references public.profiles(id) on delete restrict,
  granted_at timestamptz not null default now(),
  active boolean not null default true,
  revoked_at timestamptz,
  unique(profile_id,privilege_code,pharmacie_id,scope_type),
  check ((scope_type='RESEAU' and pharmacie_id is null) or (scope_type in ('PHARMACIE','POSTE_CAISSE') and pharmacie_id is not null)),
  check (active or revoked_at is not null)
);

alter table public.profiles add column if not exists architecture_code text;
alter table public.profiles add column if not exists custom_role_code text;
alter table public.profiles drop constraint if exists profiles_fonction_interne_check;
alter table public.profiles add constraint profiles_fonction_interne_check
check (fonction_interne is null or fonction_interne in ('promoteur','responsable','caisse','manager_regional','chef_agence','custom'));
alter table public.profiles drop constraint if exists profiles_architecture_code_check;
alter table public.profiles add constraint profiles_architecture_code_check
check (architecture_code is null or architecture_code in ('ORPHELIN','PARENTS_ENFANTS','PARENTS_AINES_CADETS','HYBRIDE'));

create index if not exists naxa_architecture_active_idx on public.pharmacie_architectures(pharmacie_id,active);
create index if not exists naxa_role_privileges_code_idx on public.naxa_role_privileges(privilege_code);
create index if not exists naxa_architecture_privileges_lookup_idx on public.naxa_architecture_privileges(architecture_code,role_key,privilege_code);
create index if not exists naxa_profile_privileges_profile_idx on public.naxa_profile_privileges(profile_id,active,pharmacie_id);
create index if not exists naxa_profile_privileges_scope_idx on public.naxa_profile_privileges(pharmacie_id,scope_type,active);
create index if not exists naxa_custom_roles_pharmacie_idx on public.naxa_custom_roles(pharmacie_id,actif);
create index if not exists profiles_architecture_role_idx on public.profiles(pharmacie_id,architecture_code,niveau_interne,actif);

alter table public.pharmacie_architectures enable row level security;
alter table public.naxa_architecture_niveaux enable row level security;
alter table public.naxa_privileges enable row level security;
alter table public.naxa_role_privileges enable row level security;
alter table public.naxa_architecture_privileges enable row level security;
alter table public.naxa_custom_roles enable row level security;
alter table public.naxa_custom_role_privileges enable row level security;
alter table public.naxa_profile_privileges enable row level security;

revoke all on public.pharmacie_architectures,public.naxa_architecture_niveaux,public.naxa_privileges,
  public.naxa_role_privileges,public.naxa_architecture_privileges,public.naxa_custom_roles,
  public.naxa_custom_role_privileges,public.naxa_profile_privileges from anon,authenticated;

grant select on public.naxa_architecture_niveaux,public.naxa_privileges,public.naxa_role_privileges,
  public.naxa_architecture_privileges to authenticated;
grant select on public.pharmacie_architectures,public.naxa_custom_roles,public.naxa_custom_role_privileges,
  public.naxa_profile_privileges to authenticated;

drop policy if exists naxa_architecture_levels_read on public.naxa_architecture_niveaux;
create policy naxa_architecture_levels_read on public.naxa_architecture_niveaux
for select to authenticated using (true);

drop policy if exists naxa_privileges_read on public.naxa_privileges;
create policy naxa_privileges_read on public.naxa_privileges
for select to authenticated using (true);

drop policy if exists naxa_role_privileges_read on public.naxa_role_privileges;
create policy naxa_role_privileges_read on public.naxa_role_privileges
for select to authenticated using (true);

drop policy if exists naxa_architecture_privileges_read on public.naxa_architecture_privileges;
create policy naxa_architecture_privileges_read on public.naxa_architecture_privileges
for select to authenticated using (true);

-- Fonctions canoniques de résolution.
create or replace function public.naxa_business_function(p_profile uuid default auth.uid())
returns text
language sql stable security definer set search_path=''
as $$
  select case
    when p.actif is not true then null
    when p.role::text='admin' then 'admin'
    when p.fonction_interne='responsable' then 'responsable'
    when p.role::text='promoteur' then 'promoteur'
    when p.role::text='caisse' then 'caisse'
    when p.fonction_interne in ('manager_regional','chef_agence','custom') then p.fonction_interne
    else null
  end
  from public.profiles p
  where p.id=p_profile
$$;

create or replace function public.naxa_scope_allows(
  p_profile uuid,
  p_pharmacie uuid,
  p_scope text default 'PHARMACIE'
)
returns boolean
language sql stable security definer set search_path=''
as $$
  select case
    when p_profile is null then false
    when p_scope='RESEAU' then exists(
      select 1 from public.profiles p
      where p.id=p_profile and p.actif and p.role::text='promoteur'
    ) and exists(
      select 1 from public.promoteur_pharmacies pp
      where pp.promoteur_id=p_profile and pp.actif
        and (p_pharmacie is null or pp.pharmacie_id=p_pharmacie)
    )
    when p_scope in ('PHARMACIE','POSTE_CAISSE') then exists(
      select 1 from public.profiles p
      where p.id=p_profile and p.actif
        and (
          p.role::text='admin'
          or p.pharmacie_id=p_pharmacie
        )
    )
    else false
  end
$$;

create or replace function public.naxa_can_manage_privilege_target(
  p_target uuid,
  p_pharmacie uuid
)
returns boolean
language sql stable security definer set search_path=''
as $$
select exists(
  select 1
  from public.profiles actor
  join public.profiles target on target.id=p_target
  where actor.id=(select auth.uid()) and actor.actif
    and target.pharmacie_id=p_pharmacie
    and (
      actor.role::text='admin'
      or (
        actor.role::text='promoteur'
        and exists(select 1 from public.promoteur_pharmacies pp
                   where pp.promoteur_id=actor.id and pp.pharmacie_id=p_pharmacie and pp.actif)
        and target.niveau_interne in (2,3)
      )
      or (
        actor.niveau_interne=2
        and public.naxa_business_function(actor.id)='responsable'
        and target.niveau_interne=3
        and target.parent_profile_id=actor.id
      )
    )
)
$$;

create or replace function public.naxa_has_privilege(
  p_privilege text,
  p_pharmacie uuid default null,
  p_scope text default 'PHARMACIE'
)
returns boolean
language plpgsql stable security definer set search_path=''
as $$
declare
  uid uuid := (select auth.uid());
  fn text;
  role_key text;
  arch text;
  target_pharmacy uuid := p_pharmacie;
begin
  if uid is null or p_privilege is null then return false; end if;
  if not exists(select 1 from public.naxa_privileges n where n.code=p_privilege and n.active) then return false; end if;

  select public.naxa_business_function(uid) into fn;
  if fn is null then return false; end if;
  if fn='admin' then return true; end if;

  if p_scope not in ('RESEAU','PHARMACIE','POSTE_CAISSE') then return false; end if;

  if target_pharmacy is null then
    select pharmacie_id into target_pharmacy from public.profiles where id=uid;
  end if;

  if p_scope='RESEAU' then
    if fn <> 'promoteur' then return false; end if;
    return exists(
      select 1 from public.naxa_profile_privileges pp
      where pp.profile_id=uid and pp.privilege_code=p_privilege
        and pp.scope_type='RESEAU' and pp.pharmacie_id is null and pp.active
    );
  end if;

  if target_pharmacy is null then return false; end if;
  if not public.naxa_scope_allows(uid,target_pharmacy,p_scope) then return false; end if;

  select pa.architecture_code into arch
  from public.pharmacie_architectures pa
  where pa.pharmacie_id=target_pharmacy and pa.active;

  if arch is null then return false; end if;

  role_key := case
    when fn in ('promoteur','responsable','caisse') then fn
    else null
  end;

  if role_key is not null then
    if not exists(
      select 1 from public.naxa_architecture_privileges ap
      where ap.architecture_code=arch and ap.role_key=role_key and ap.privilege_code=p_privilege
    ) then return false; end if;
  else
    if not exists(
      select 1
      from public.profiles p
      join public.naxa_custom_roles cr on cr.pharmacie_id=target_pharmacy
       and cr.code=p.custom_role_code and cr.actif
      join public.naxa_custom_role_privileges cp on cp.custom_role_id=cr.id
      where p.id=uid and cp.privilege_code=p_privilege
    ) then return false; end if;
  end if;

  return exists(
    select 1 from public.naxa_profile_privileges pp
    where pp.profile_id=uid and pp.privilege_code=p_privilege
      and pp.pharmacie_id=target_pharmacy
      and pp.scope_type=p_scope and pp.active
  );
end
$$;

create or replace function public.naxa_can(
  p_privilege text,
  p_pharmacie uuid default null,
  p_target uuid default null
)
returns boolean
language plpgsql stable security definer set search_path=''
as $$
declare
  uid uuid := (select auth.uid());
  fn text;
  pid uuid := p_pharmacie;
  target_role text;
  target_fn text;
begin
  if uid is null or p_privilege is null then return false; end if;
  select public.naxa_business_function(uid) into fn;
  if fn is null then return false; end if;

  if fn='admin' then return true; end if;

  if pid is null then
    select pharmacie_id into pid from public.profiles where id=uid;
  end if;

  if not public.naxa_has_privilege(p_privilege,pid,
       case when fn='promoteur' and p_pharmacie is null and p_privilege in
         ('VIEW_NETWORK_PILOTAGE','VIEW_NETWORK_REPORT','VIEW_NETWORK_HEALTH','VIEW_CA_BY_PHARMACY','VIEW_COMPARISON')
       then 'RESEAU' else 'PHARMACIE' end) then
    return false;
  end if;

  if p_target is null then return true; end if;

  select public.naxa_business_function(p_target) into target_fn;
  select role::text into target_role from public.profiles where id=p_target;

  if p_privilege in ('CREATE_RESPONSABLE','CREATE_CAISSE') then
    return false;
  end if;

  if p_privilege in ('MANAGE_RESPONSABLES','SUSPEND_RESPONSABLE','REACTIVATE_RESPONSABLE') then
    return fn='promoteur'
      and target_fn='responsable'
      and exists(select 1 from public.profiles t where t.id=p_target and t.pharmacie_id=pid);
  end if;

  if p_privilege in ('MANAGE_CAISSES','SUSPEND_CAISSE','REACTIVATE_CAISSE') then
    return (
      (fn='promoteur' and target_fn='caisse'
       and exists(select 1 from public.profiles t where t.id=p_target and t.pharmacie_id=pid))
      or
      (fn='responsable' and target_fn='caisse'
       and exists(select 1 from public.profiles t where t.id=p_target and t.pharmacie_id=pid and t.parent_profile_id=uid))
    );
  end if;

  if p_privilege in ('ASSIGN_PRIVILEGE','REVOKE_PRIVILEGE','VIEW_USER_PRIVILEGES') then
    return public.naxa_can_manage_privilege_target(p_target,pid);
  end if;

  return exists(
    select 1 from public.profiles t
    where t.id=p_target and t.pharmacie_id=pid and t.actif
  );
end
$$;

-- Délégation : toujours inférieure ou égale au plafond de la cible, jamais gouvernance.
create or replace function public.naxa_grant_privilege(
  p_target uuid,
  p_privilege text,
  p_pharmacie uuid,
  p_scope text default 'PHARMACIE'
)
returns uuid
language plpgsql security definer set search_path=''
as $$
declare
  uid uuid := (select auth.uid());
  actor_fn text;
  target_fn text;
  arch text;
  v_level smallint;
  v_id uuid;
begin
  select public.naxa_business_function(uid) into actor_fn;
  select public.naxa_business_function(p_target), niveau_interne
    into target_fn,v_level from public.profiles where id=p_target and actif;
  if actor_fn='admin' then
    raise exception 'Le privilège de gouvernance se gère hors délégation';
  end if;
  if not public.naxa_can('ASSIGN_PRIVILEGE',p_pharmacie,p_target) then
    raise exception 'Attribution non autorisée';
  end if;
  if p_scope not in ('PHARMACIE','POSTE_CAISSE') then
    raise exception 'Scope de délégation invalide';
  end if;
  if p_scope='POSTE_CAISSE' and v_level<>3 then
    raise exception 'POSTE_CAISSE réservé à la Caisse';
  end if;
  if not exists(
    select 1 from public.naxa_privileges n
    where n.code=p_privilege and n.active and n.delegable and not n.governance
      and v_level between n.niveau_min and n.niveau_max
  ) then
    raise exception 'Privilège non délégable ou hors niveau';
  end if;
  select architecture_code into arch from public.pharmacie_architectures
  where pharmacie_id=p_pharmacie and active;
  if not exists(
    select 1 from public.naxa_architecture_privileges ap
    where ap.architecture_code=arch
      and ap.role_key=case when target_fn='responsable' then 'responsable'
                           when target_fn='caisse' then 'caisse'
                           when target_fn='promoteur' then 'promoteur'
                           else null end
      and ap.privilege_code=p_privilege
  ) then
    raise exception 'Privilège hors architecture/fonction';
  end if;

  insert into public.naxa_profile_privileges(
    profile_id,privilege_code,pharmacie_id,scope_type,granted_by,active,revoked_at
  ) values(p_target,p_privilege,p_pharmacie,p_scope,uid,true,null)
  on conflict(profile_id,privilege_code,pharmacie_id,scope_type)
  do update set active=true,revoked_at=null,granted_by=excluded.granted_by,granted_at=now()
  returning id into v_id;
  return v_id;
end
$$;

create or replace function public.naxa_revoke_privilege(
  p_target uuid,
  p_privilege text,
  p_pharmacie uuid,
  p_scope text default 'PHARMACIE'
)
returns void
language plpgsql security definer set search_path=''
as $$
begin
  if not public.naxa_can('REVOKE_PRIVILEGE',p_pharmacie,p_target) then
    raise exception 'Révocation non autorisée';
  end if;
  update public.naxa_profile_privileges
  set active=false,revoked_at=now()
  where profile_id=p_target and privilege_code=p_privilege
    and pharmacie_id=p_pharmacie and scope_type=p_scope and active;
  if not found then raise exception 'Privilège introuvable'; end if;
end
$$;

-- Provisionnement interne : le Promoteur reçoit son plafond opérationnel pour chaque pharmacie active liée.
create or replace function public.naxa_provision_promoteur_pharmacie(
  p_promoteur uuid,
  p_pharmacie uuid
)
returns integer
language plpgsql security definer set search_path=''
as $$
declare arch text; cnt integer:=0;
begin
  if not exists(select 1 from public.profiles where id=p_promoteur and role::text='promoteur' and actif) then
    raise exception 'Promoteur invalide';
  end if;
  if not exists(select 1 from public.promoteur_pharmacies
                where promoteur_id=p_promoteur and pharmacie_id=p_pharmacie and actif) then
    raise exception 'Lien Promoteur/pharmacie absent ou inactif';
  end if;
  select architecture_code into arch from public.pharmacie_architectures
  where pharmacie_id=p_pharmacie and active;
  if arch is null then return 0; end if;

  insert into public.naxa_profile_privileges(profile_id,privilege_code,pharmacie_id,scope_type,granted_by)
  select p_promoteur,ap.privilege_code,p_pharmacie,'PHARMACIE',p_promoteur
  from public.naxa_architecture_privileges ap
  join public.naxa_privileges n on n.code=ap.privilege_code
  where ap.architecture_code=arch and ap.role_key='promoteur'
    and n.active and not n.governance and n.delegable
  on conflict(profile_id,privilege_code,pharmacie_id,scope_type)
  do update set active=true,revoked_at=null,granted_by=excluded.granted_by,granted_at=now();

  insert into public.naxa_profile_privileges(profile_id,privilege_code,pharmacie_id,scope_type,granted_by)
  select p_promoteur,ap.privilege_code,null,'RESEAU',p_promoteur
  from public.naxa_architecture_privileges ap
  join public.naxa_privileges n on n.code=ap.privilege_code
  where ap.architecture_code=arch and ap.role_key='promoteur'
    and n.active and not n.governance and n.delegable
    and ap.privilege_code in ('VIEW_NETWORK_PILOTAGE','VIEW_NETWORK_REPORT','VIEW_NETWORK_HEALTH','VIEW_CA_BY_PHARMACY','VIEW_COMPARISON')
  on conflict(profile_id,privilege_code,pharmacie_id,scope_type)
  do update set active=true,revoked_at=null,granted_by=excluded.granted_by,granted_at=now();

  get diagnostics cnt=row_count;
  return cnt;
end
$$;

create or replace function public.trg_naxa_provision_promoteur()
returns trigger
language plpgsql security definer set search_path=''
as $$
begin
  if new.actif then perform public.naxa_provision_promoteur_pharmacie(new.promoteur_id,new.pharmacie_id); end if;
  return new;
end
$$;

create or replace function public.trg_naxa_provision_on_architecture()
returns trigger
language plpgsql security definer set search_path=''
as $$
declare pp record;
begin
  if new.active then
    for pp in select promoteur_id from public.promoteur_pharmacies
              where pharmacie_id=new.pharmacie_id and actif loop
      perform public.naxa_provision_promoteur_pharmacie(pp.promoteur_id,new.pharmacie_id);
    end loop;
  end if;
  return new;
end
$$;

drop trigger if exists trg_naxa_provision_promoteur on public.promoteur_pharmacies;
create trigger trg_naxa_provision_promoteur
after insert or update of actif on public.promoteur_pharmacies
for each row execute function public.trg_naxa_provision_promoteur();

drop trigger if exists trg_naxa_provision_on_architecture on public.pharmacie_architectures;
create trigger trg_naxa_provision_on_architecture
after insert or update of architecture_code,active on public.pharmacie_architectures
for each row execute function public.trg_naxa_provision_on_architecture();

-- Matrice canonique : le rôle définit le plafond, le profil le droit effectif.
insert into public.naxa_role_privileges(role_key,privilege_code)
select r.role_key,n.code
from (values ('admin'),('promoteur'),('responsable'),('caisse')) r(role_key)
cross join public.naxa_privileges n
where n.active
  and (
    r.role_key='admin'
    or (r.role_key='promoteur' and not n.governance)
    or (r.role_key='responsable' and n.family in ('ORGANISATION','PRIVILEGES','PHARMACIE','PRODUITS','STOCK','VENTES','CA','PILOTAGE','RAPPORTS','EXPORTS','SECURITY','CONFIGURATION')
        and n.code not in ('CREATE_RESPONSABLE','MANAGE_RESPONSABLES','SUSPEND_RESPONSABLE','REACTIVATE_RESPONSABLE','CREATE_CUSTOM_ROLE','EDIT_CUSTOM_ROLE','DELETE_CUSTOM_ROLE','VIEW_NETWORK_PILOTAGE','VIEW_NETWORK_REPORT','VIEW_GLOBAL_NETWORK','MANAGE_CONVENTION','CHANGE_CONVENTION','MANAGE_TARIFF','CHANGE_ARCHITECTURE','DEFINE_ARCHITECTURE_LIMITS','MANAGE_NAXA_PRIVILEGES','MANAGE_SYSTEM_ROLES'))
    or (r.role_key='caisse' and n.code in (
      'VIEW_PHARMACY','VIEW_PRODUCTS','VIEW_STOCK','EDIT_STOCK_QUANTITY','VIEW_STOCK_MOVEMENTS','VIEW_STOCK_ANOMALIES',
      'VIEW_LOTS','MANAGE_LOTS','VIEW_EXPIRATION','MANAGE_EXPIRATION',
      'VIEW_RESERVATIONS','PROCESS_RESERVATION','CONFIRM_RESERVATION','CHANGE_RESERVATION_STATUS','CANCEL_RESERVATION','VIEW_RESERVATION_HISTORY',
      'VIEW_SALES','CREATE_SALE','CONFIRM_PAYMENT','CONFIRM_WITHDRAWAL','VIEW_SALES_HISTORY','VIEW_CAISSE_PILOTAGE','VIEW_ACTIVITY_KPI','VIEW_STOCK_KPI','VIEW_ALERT_KPI'
    ))
  )
on conflict do nothing;

-- Matrice architecture : A1/A2 n'ont jamais de Responsable ; A3/A4 l'autorisent.
insert into public.naxa_architecture_privileges(architecture_code,role_key,privilege_code)
select a.architecture_code,r.role_key,rp.privilege_code
from (values ('ORPHELIN'),('PARENTS_ENFANTS'),('PARENTS_AINES_CADETS'),('HYBRIDE')) a(architecture_code)
cross join (values ('promoteur'),('responsable'),('caisse')) r(role_key)
join public.naxa_role_privileges rp on rp.role_key=r.role_key
where (r.role_key<>'responsable' or a.architecture_code in ('PARENTS_AINES_CADETS','HYBRIDE'))
on conflict do nothing;

-- Catalogue canonique.
insert into public.naxa_privileges(code,family,description,niveau_min,niveau_max,delegable,governance) values
('CREATE_RESPONSABLE','ORGANISATION','Créer un Responsable',1,1,true,false),
('MANAGE_RESPONSABLES','ORGANISATION','Gérer les Responsables autorisés',1,1,true,false),
('SUSPEND_RESPONSABLE','ORGANISATION','Suspendre un Responsable',1,1,true,false),
('REACTIVATE_RESPONSABLE','ORGANISATION','Réactiver un Responsable',1,1,true,false),
('CREATE_CAISSE','ORGANISATION','Créer une Caisse',1,2,true,false),
('MANAGE_CAISSES','ORGANISATION','Gérer les Caisses autorisées',1,2,true,false),
('SUSPEND_CAISSE','ORGANISATION','Suspendre une Caisse',1,2,true,false),
('REACTIVATE_CAISSE','ORGANISATION','Réactiver une Caisse',1,2,true,false),
('VIEW_TEAM','ORGANISATION','Voir l’équipe autorisée',1,3,true,false),
('VIEW_TEAM_ACTIVITY','SECURITY','Voir l’activité de l’équipe autorisée',1,2,true,false),
('VIEW_PRIVILEGES','PRIVILEGES','Consulter les privilèges autorisés',1,2,true,false),
('ASSIGN_PRIVILEGE','PRIVILEGES','Attribuer un privilège délégable',1,2,true,false),
('REVOKE_PRIVILEGE','PRIVILEGES','Révoquer un privilège délégué',1,2,true,false),
('VIEW_USER_PRIVILEGES','PRIVILEGES','Voir les privilèges d’une cible autorisée',1,2,true,false),
('VIEW_ROLE_PRIVILEGES','PRIVILEGES','Voir la matrice des privilèges',1,2,true,false),
('MANAGE_ROLE_PROFILE','PRIVILEGES','Gérer un profil de fonction autorisé',1,2,true,false),
('CREATE_CUSTOM_ROLE','PRIVILEGES','Créer un rôle custom HYBRIDE',1,1,true,false),
('EDIT_CUSTOM_ROLE','PRIVILEGES','Modifier un rôle custom HYBRIDE',1,1,true,false),
('DELETE_CUSTOM_ROLE','PRIVILEGES','Supprimer un rôle custom HYBRIDE',1,1,true,false),
('VIEW_PHARMACY','PHARMACIE','Voir la pharmacie autorisée',1,3,true,false),
('EDIT_PHARMACY','PHARMACIE','Modifier la pharmacie autorisée',1,2,true,false),
('VIEW_PRODUCTS','PRODUITS','Voir les produits',1,3,true,false),
('CREATE_PRODUCT','PRODUITS','Créer un produit',1,2,true,false),
('EDIT_PRODUCT','PRODUITS','Modifier un produit',1,2,true,false),
('ARCHIVE_PRODUCT','PRODUITS','Archiver un produit',1,2,true,false),
('VIEW_STOCK','STOCK','Voir le stock',1,3,true,false),
('EDIT_STOCK_QUANTITY','STOCK','Modifier les quantités de stock',1,3,true,false),
('IMPORT_STOCK','STOCK','Importer le stock',1,2,true,false),
('EXPORT_STOCK','EXPORTS','Exporter le stock autorisé',1,2,true,false),
('VIEW_STOCK_MOVEMENTS','STOCK','Voir les mouvements de stock',1,3,true,false),
('VIEW_STOCK_ANOMALIES','STOCK','Voir les anomalies de stock',1,2,true,false),
('MANAGE_STOCK_ANOMALIES','STOCK','Traiter les anomalies de stock',1,2,true,false),
('VIEW_LOTS','STOCK','Voir les lots',1,3,true,false),
('MANAGE_LOTS','STOCK','Gérer les lots',1,2,true,false),
('VIEW_EXPIRATION','STOCK','Voir les péremptions',1,3,true,false),
('MANAGE_EXPIRATION','STOCK','Gérer les péremptions',1,2,true,false),
('VIEW_PURCHASE_COST','STOCK_SENSIBLE','Voir les coûts d’achat',1,1,true,false),
('EDIT_PURCHASE_COST','STOCK_SENSIBLE','Modifier les coûts d’achat',1,1,true,false),
('VIEW_CURRENT_VALUATION','STOCK_SENSIBLE','Voir la valorisation',1,1,true,false),
('VIEW_MARGIN','STOCK_SENSIBLE','Voir la marge',1,1,true,false),
('VIEW_RESERVATIONS','VENTES','Voir les réservations',1,3,true,false),
('PROCESS_RESERVATION','VENTES','Traiter une réservation',1,3,true,false),
('CONFIRM_RESERVATION','VENTES','Confirmer une réservation',1,2,true,false),
('CHANGE_RESERVATION_STATUS','VENTES','Changer un statut de réservation',1,2,true,false),
('CANCEL_RESERVATION','VENTES','Annuler une réservation',1,2,true,false),
('VIEW_RESERVATION_HISTORY','VENTES','Voir l’historique des réservations',1,3,true,false),
('VIEW_SALES','CA','Voir les ventes',1,3,true,false),
('CREATE_SALE','CA','Créer une vente',1,3,true,false),
('CONFIRM_PAYMENT','CA','Confirmer un paiement',1,3,true,false),
('CONFIRM_WITHDRAWAL','CA','Confirmer un retrait',1,3,true,false),
('VIEW_SALES_HISTORY','CA','Voir l’historique des ventes',1,3,true,false),
('CORRECT_SALE','CA','Corriger une vente',1,2,true,false),
('CANCEL_SALE','CA','Annuler une vente',1,2,true,false),
('VIEW_CA','PILOTAGE','Voir le CA autorisé',1,2,true,false),
('VIEW_CA_DETAIL','PILOTAGE','Voir le détail CA autorisé',1,2,true,false),
('VIEW_CA_BY_PHARMACY','PILOTAGE','Voir le CA par pharmacie autorisée',1,1,true,false),
('VIEW_CA_BY_RESPONSABLE','PILOTAGE','Voir le CA par Responsable autorisé',1,2,true,false),
('VIEW_CA_BY_CAISSE','PILOTAGE','Voir le CA par Caisse autorisée',1,2,true,false),
('VIEW_PILOTAGE','PILOTAGE','Accéder au pilotage autorisé',1,2,true,false),
('VIEW_NETWORK_PILOTAGE','PILOTAGE','Voir le pilotage réseau du Promoteur',1,1,true,false),
('VIEW_PHARMACY_PILOTAGE','PILOTAGE','Voir le pilotage pharmacie',1,2,true,false),
('VIEW_RESPONSABLE_PILOTAGE','PILOTAGE','Voir le pilotage Responsable',1,2,true,false),
('VIEW_CAISSE_PILOTAGE','PILOTAGE','Voir le pilotage Caisse',1,3,true,false),
('VIEW_ACTIVITY_KPI','PILOTAGE','Voir les KPI activité',1,3,true,false),
('VIEW_STOCK_KPI','PILOTAGE','Voir les KPI stock',1,3,true,false),
('VIEW_ALERT_KPI','PILOTAGE','Voir les KPI alertes',1,3,true,false),
('VIEW_FUNNEL_KPI','PILOTAGE','Voir les KPI entonnoir',1,2,true,false),
('VIEW_PERFORMANCE_KPI','PILOTAGE','Voir les KPI performance',1,2,true,false),
('VIEW_OBJECTIVES','PILOTAGE','Voir les objectifs',1,2,true,false),
('VIEW_OBJECTIVES_VS_ACTUAL','PILOTAGE','Comparer objectifs et réalisé',1,2,true,false),
('VIEW_COMPARISON','PILOTAGE','Comparer les unités autorisées',1,1,true,false),
('VIEW_DRILLDOWN','PILOTAGE','Descendre dans le détail autorisé',1,2,true,false),
('VIEW_NETWORK_HEALTH','PILOTAGE','Voir la santé réseau',1,1,true,false),
('VIEW_REPORTS','RAPPORTS','Voir les rapports autorisés',1,3,true,false),
('CREATE_REPORT','RAPPORTS','Créer un rapport autorisé',1,2,true,false),
('VIEW_NETWORK_REPORT','RAPPORTS','Voir les rapports réseau',1,1,true,false),
('VIEW_PHARMACY_REPORT','RAPPORTS','Voir les rapports pharmacie',1,2,true,false),
('VIEW_RESPONSABLE_REPORT','RAPPORTS','Voir les rapports Responsable',1,2,true,false),
('VIEW_CAISSE_REPORT','RAPPORTS','Voir les rapports Caisse',1,3,true,false),
('VIEW_REPORT_HISTORY','RAPPORTS','Voir l’historique des rapports',1,2,true,false),
('EXPORT_REPORT','EXPORTS','Exporter un rapport autorisé',1,2,true,false),
('EXPORT_SALES','EXPORTS','Exporter les ventes autorisées',1,2,true,false),
('EXPORT_CA','EXPORTS','Exporter le CA autorisé',1,1,true,false),
('EXPORT_PILOTAGE','EXPORTS','Exporter le pilotage autorisé',1,2,true,false),
('VIEW_SECURITY_ALERTS','SECURITY','Voir les alertes sécurité',1,2,true,false),
('VIEW_SECURITY_EVENTS','SECURITY','Voir les événements sécurité',1,2,true,false),
('VIEW_ACCESS_HISTORY','SECURITY','Voir l’historique des accès',1,2,true,false),
('VIEW_USER_ACTIVITY','SECURITY','Voir l’activité utilisateurs',1,2,true,false),
('VIEW_CONFIGURATION','CONFIGURATION','Voir la configuration opérationnelle',1,2,true,false),
('EDIT_OPERATIONAL_CONFIGURATION','CONFIGURATION','Modifier la configuration opérationnelle',1,2,true,false),
('EDIT_STOCK_PARAMETERS','CONFIGURATION','Modifier les paramètres stock',1,2,true,false),
('EDIT_ALERT_PARAMETERS','CONFIGURATION','Modifier les paramètres alertes',1,2,true,false),
('EDIT_REPORT_PREFERENCES','CONFIGURATION','Modifier les préférences rapports',1,2,true,false),
('CREATE_PROMOTEUR','GOUVERNANCE','Créer un Promoteur',0,0,false,true),
('SUSPEND_PROMOTEUR','GOUVERNANCE','Suspendre un Promoteur',0,0,false,true),
('REACTIVATE_PROMOTEUR','GOUVERNANCE','Réactiver un Promoteur',0,0,false,true),
('MANAGE_CONVENTION','GOUVERNANCE','Gérer les conventions NAXA',0,0,false,true),
('CHANGE_CONVENTION','GOUVERNANCE','Modifier une convention',0,0,false,true),
('MANAGE_TARIFF','GOUVERNANCE','Gérer les tarifs NAXA',0,0,false,true),
('CHANGE_ARCHITECTURE','GOUVERNANCE','Changer l’architecture NAXA',0,0,false,true),
('DEFINE_ARCHITECTURE_LIMITS','GOUVERNANCE','Définir les limites d’architecture',0,0,false,true),
('MANAGE_NAXA_PRIVILEGES','GOUVERNANCE','Gérer le catalogue NAXA',0,0,false,true),
('MANAGE_SYSTEM_ROLES','GOUVERNANCE','Gérer les rôles système',0,0,false,true),
('VIEW_GLOBAL_NETWORK','GOUVERNANCE','Voir le réseau global NAXA',0,0,false,true)
on conflict(code) do update set family=excluded.family,description=excluded.description,niveau_min=excluded.niveau_min,niveau_max=excluded.niveau_max,delegable=excluded.delegable,governance=excluded.governance,active=true;

-- Rebuild matrices after catalogue insertion.
insert into public.naxa_role_privileges(role_key,privilege_code)
select r.role_key,n.code
from (values ('admin'),('promoteur'),('responsable'),('caisse')) r(role_key)
cross join public.naxa_privileges n
where n.active
  and (
    r.role_key='admin'
    or (r.role_key='promoteur' and not n.governance)
    or (r.role_key='responsable' and n.code in (
      'VIEW_TEAM','VIEW_TEAM_ACTIVITY','VIEW_PRIVILEGES','ASSIGN_PRIVILEGE','REVOKE_PRIVILEGE','VIEW_USER_PRIVILEGES','VIEW_ROLE_PRIVILEGES','MANAGE_ROLE_PROFILE',
      'CREATE_CAISSE','MANAGE_CAISSES','SUSPEND_CAISSE','REACTIVATE_CAISSE',
      'VIEW_PHARMACY','EDIT_PHARMACY','VIEW_PRODUCTS','CREATE_PRODUCT','EDIT_PRODUCT','ARCHIVE_PRODUCT',
      'VIEW_STOCK','EDIT_STOCK_QUANTITY','IMPORT_STOCK','EXPORT_STOCK','VIEW_STOCK_MOVEMENTS','VIEW_STOCK_ANOMALIES','MANAGE_STOCK_ANOMALIES','VIEW_LOTS','MANAGE_LOTS','VIEW_EXPIRATION','MANAGE_EXPIRATION',
      'VIEW_RESERVATIONS','PROCESS_RESERVATION','CONFIRM_RESERVATION','CHANGE_RESERVATION_STATUS','CANCEL_RESERVATION','VIEW_RESERVATION_HISTORY',
      'VIEW_SALES','CREATE_SALE','CONFIRM_PAYMENT','CONFIRM_WITHDRAWAL','VIEW_SALES_HISTORY','CORRECT_SALE','CANCEL_SALE',
      'VIEW_CA','VIEW_CA_DETAIL','VIEW_CA_BY_RESPONSABLE','VIEW_CA_BY_CAISSE','VIEW_PILOTAGE','VIEW_PHARMACY_PILOTAGE','VIEW_RESPONSABLE_PILOTAGE','VIEW_CAISSE_PILOTAGE',
      'VIEW_ACTIVITY_KPI','VIEW_STOCK_KPI','VIEW_ALERT_KPI','VIEW_FUNNEL_KPI','VIEW_PERFORMANCE_KPI','VIEW_OBJECTIVES','VIEW_OBJECTIVES_VS_ACTUAL','VIEW_DRILLDOWN',
      'VIEW_REPORTS','CREATE_REPORT','VIEW_PHARMACY_REPORT','VIEW_RESPONSABLE_REPORT','VIEW_CAISSE_REPORT','VIEW_REPORT_HISTORY',
      'EXPORT_REPORT','EXPORT_SALES','EXPORT_CA','EXPORT_PILOTAGE',
      'VIEW_SECURITY_ALERTS','VIEW_SECURITY_EVENTS','VIEW_ACCESS_HISTORY','VIEW_USER_ACTIVITY',
      'VIEW_CONFIGURATION','EDIT_OPERATIONAL_CONFIGURATION','EDIT_STOCK_PARAMETERS','EDIT_ALERT_PARAMETERS','EDIT_REPORT_PREFERENCES'
    ))
    or (r.role_key='caisse' and n.code in (
      'VIEW_PHARMACY','VIEW_PRODUCTS','VIEW_STOCK','EDIT_STOCK_QUANTITY','VIEW_STOCK_MOVEMENTS','VIEW_STOCK_ANOMALIES','VIEW_LOTS','MANAGE_LOTS','VIEW_EXPIRATION','MANAGE_EXPIRATION',
      'VIEW_RESERVATIONS','PROCESS_RESERVATION','CONFIRM_RESERVATION','CHANGE_RESERVATION_STATUS','CANCEL_RESERVATION','VIEW_RESERVATION_HISTORY',
      'VIEW_SALES','CREATE_SALE','CONFIRM_PAYMENT','CONFIRM_WITHDRAWAL','VIEW_SALES_HISTORY','VIEW_CAISSE_PILOTAGE','VIEW_ACTIVITY_KPI','VIEW_STOCK_KPI','VIEW_ALERT_KPI'
    ))
  )
on conflict do nothing;

delete from public.naxa_architecture_privileges;

insert into public.naxa_architecture_privileges(architecture_code,role_key,privilege_code)
select a.architecture_code,r.role_key,rp.privilege_code
from (values ('ORPHELIN'),('PARENTS_ENFANTS'),('PARENTS_AINES_CADETS'),('HYBRIDE')) a(architecture_code)
cross join (values ('promoteur'),('responsable'),('caisse')) r(role_key)
join public.naxa_role_privileges rp on rp.role_key=r.role_key
where r.role_key<>'responsable'
   or a.architecture_code in ('PARENTS_AINES_CADETS','HYBRIDE');

-- Compatibility view expected by historical documentation.
drop view if exists public.profile_privileges;
create view public.profile_privileges as
select id,profile_id,privilege_code,granted_by,granted_at,revoked_at
from public.naxa_profile_privileges;

revoke all on public.profile_privileges from anon,authenticated;
grant select on public.profile_privileges to authenticated;

-- RLS for operational tables.
drop policy if exists pharmacie_architectures_scope on public.pharmacie_architectures;
create policy pharmacie_architectures_scope on public.pharmacie_architectures
for select to authenticated
using (
  public.is_admin()
  or exists(select 1 from public.promoteur_pharmacies pp
            where pp.promoteur_id=(select auth.uid())
              and pp.pharmacie_id=pharmacie_architectures.pharmacie_id and pp.actif)
  or exists(select 1 from public.profiles p
            where p.id=(select auth.uid()) and p.actif
              and p.pharmacie_id=pharmacie_architectures.pharmacie_id
              and p.niveau_interne in (2,3))
);

drop policy if exists naxa_custom_roles_read on public.naxa_custom_roles;
create policy naxa_custom_roles_read on public.naxa_custom_roles
for select to authenticated
using (
  public.is_admin()
  or exists(select 1 from public.promoteur_pharmacies pp where pp.promoteur_id=(select auth.uid()) and pp.pharmacie_id=naxa_custom_roles.pharmacie_id and pp.actif)
  or exists(select 1 from public.profiles p where p.id=(select auth.uid()) and p.actif and p.pharmacie_id=naxa_custom_roles.pharmacie_id)
);

drop policy if exists naxa_custom_role_privileges_read on public.naxa_custom_role_privileges;
create policy naxa_custom_role_privileges_read on public.naxa_custom_role_privileges
for select to authenticated using (
  exists(select 1 from public.naxa_custom_roles cr
         where cr.id=naxa_custom_role_privileges.custom_role_id
           and (public.is_admin()
             or exists(select 1 from public.promoteur_pharmacies pp where pp.promoteur_id=(select auth.uid()) and pp.pharmacie_id=cr.pharmacie_id and pp.actif)
             or exists(select 1 from public.profiles p where p.id=(select auth.uid()) and p.actif and p.pharmacie_id=cr.pharmacie_id)))
);

drop policy if exists naxa_profile_privileges_self_or_manager on public.naxa_profile_privileges;
create policy naxa_profile_privileges_self_or_manager on public.naxa_profile_privileges
for select to authenticated
using (
  profile_id=(select auth.uid())
  or public.is_admin()
  or public.naxa_can_manage_privilege_target(profile_id,pharmacie_id)
);

revoke all on function public.naxa_business_function(uuid),public.naxa_scope_allows(uuid,uuid,text),
  public.naxa_has_privilege(text,uuid,text),public.naxa_can(text,uuid,uuid),
  public.naxa_can_manage_privilege_target(uuid,uuid),
  public.naxa_grant_privilege(uuid,text,uuid,text),public.naxa_revoke_privilege(uuid,text,uuid,text)
from public,anon;
grant execute on function public.naxa_business_function(uuid),public.naxa_scope_allows(uuid,uuid,text),
  public.naxa_has_privilege(text,uuid,text),public.naxa_can(text,uuid,uuid),
  public.naxa_can_manage_privilege_target(uuid,uuid),
  public.naxa_grant_privilege(uuid,text,uuid,text),public.naxa_revoke_privilege(uuid,text,uuid,text)
to authenticated;

revoke all on function public.naxa_provision_promoteur_pharmacie(uuid,uuid),public.trg_naxa_provision_promoteur(),public.trg_naxa_provision_on_architecture()
from public,anon,authenticated;

-- Ensure all non-governance role ceilings are represented.
