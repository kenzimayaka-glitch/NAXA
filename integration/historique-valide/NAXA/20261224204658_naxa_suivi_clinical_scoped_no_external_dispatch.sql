set local lock_timeout='2s';
do $$begin
 if exists(select 1 from public.suivi_professionals) or exists(select 1 from public.suivi_shares) or exists(select 1 from public.suivi_measurements) or to_regclass('public.suivi_patient_cases') is not null or exists(select 1 from storage.buckets where id='suivi-accreditations') then raise exception 'Clinical baseline changed';end if;
end$$;
-- NAXA — Extension du suivi santé : multi-instances, flux temps réel, programmations et accès professionnels.

-- Plusieurs modèles physiques d'une même catégorie pour un patient.
drop index if exists public.suivi_user_devices_owner_key_uidx;
alter table public.suivi_user_devices
  add column if not exists platform_device_id text,
  add column if not exists hardware_id text,
  add column if not exists firmware_version text,
  add column if not exists connection_state text not null default 'unpaired',
  add column if not exists auto_reconnect boolean not null default false,
  add column if not exists background_supported boolean not null default false,
  add column if not exists last_seen_at timestamptz,
  add column if not exists last_measurement_at timestamptz,
  add column if not exists decoder_key text,
  add column if not exists metadata jsonb not null default '{}'::jsonb;
alter table public.suivi_user_devices
  add constraint suivi_user_devices_connection_state_check
  check (connection_state in ('unpaired','connecting','connected','disconnected','error','unsupported')) not valid;
alter table public.suivi_user_devices validate constraint suivi_user_devices_connection_state_check;
create unique index if not exists suivi_user_devices_owner_platform_uidx
  on public.suivi_user_devices(user_id, platform_device_id)
  where platform_device_id is not null and length(platform_device_id) > 0;
create index if not exists suivi_user_devices_owner_category_idx
  on public.suivi_user_devices(user_id, device_key, active);

-- Provenance appareil et idempotence des mesures.
alter table public.suivi_measurements
  add column if not exists device_id uuid references public.suivi_user_devices(id) on delete set null,
  add column if not exists received_at timestamptz not null default now(),
  add column if not exists device_event_id text,
  add column if not exists sync_origin text not null default 'app',
  add column if not exists device_model_snapshot text,
  add column if not exists device_brand_snapshot text;
alter table public.suivi_measurements
  add constraint suivi_measurements_sync_origin_check
  check (sync_origin in ('app','android_native','ios_native','pwa','manual_import')) not valid;
alter table public.suivi_measurements validate constraint suivi_measurements_sync_origin_check;
create unique index if not exists suivi_measurements_device_event_uidx
  on public.suivi_measurements(user_id, device_id, device_event_id)
  where device_id is not null and device_event_id is not null;
create index if not exists suivi_measurements_device_time_idx
  on public.suivi_measurements(user_id, device_id, measured_at desc);

-- Consentements séparés : historique, nouvelles mesures en temps réel et alertes.
alter table public.suivi_shares
  add column if not exists allow_history boolean not null default true,
  add column if not exists allow_realtime boolean not null default false,
  add column if not exists allow_alerts boolean not null default false;
create index if not exists suivi_shares_recipient_realtime_idx
  on public.suivi_shares(recipient_user_id, owner_user_id)
  where active and revoked_at is null and allow_realtime;
create index if not exists suivi_shares_recipient_alerts_idx
  on public.suivi_shares(recipient_user_id, owner_user_id)
  where active and revoked_at is null and allow_alerts;

-- Calendrier récurrent par type de mesure/appareil : heure locale + fuseau explicite.
create table if not exists public.suivi_measurement_schedules (
  id uuid primary key default gen_random_uuid(),
  user_id uuid not null references auth.users(id) on delete cascade,
  measurement_type text not null,
  device_id uuid references public.suivi_user_devices(id) on delete set null,
  local_time time not null,
  timezone text not null default 'Africa/Douala',
  days_of_week smallint[] not null default array[0,1,2,3,4,5,6]::smallint[],
  lead_minutes smallint not null default 5 check (lead_minutes between 1 and 30),
  freshness_window_minutes smallint not null default 5 check (freshness_window_minutes between 1 and 1440),
  enabled boolean not null default true,
  last_prealert_key text,
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  check (cardinality(days_of_week) between 1 and 7),
  check (days_of_week <@ array[0,1,2,3,4,5,6]::smallint[])
);
create index if not exists suivi_measurement_schedules_due_idx
  on public.suivi_measurement_schedules(enabled, local_time) where enabled;
alter table public.suivi_measurement_schedules enable row level security;
drop policy if exists suivi_measurement_schedules_owner_all on public.suivi_measurement_schedules;
create policy suivi_measurement_schedules_owner_all on public.suivi_measurement_schedules
  for all to authenticated
  using (user_id = (select auth.uid()) and public.suivi_is_enabled_user((select auth.uid())))
  with check (
    user_id = (select auth.uid())
    and public.suivi_is_enabled_user((select auth.uid()))
    and public.suivi_has_consent(user_id, public.suivi_measurement_family(measurement_type))
    and (device_id is null or exists (
      select 1 from public.suivi_user_devices d
      where d.id = device_id and d.user_id = user_id and d.active = true
    ))
  );
grant select, insert, update, delete on public.suivi_measurement_schedules to authenticated;

-- Dossier de suivi médical et historique versionné du diagnostic.
create table if not exists public.suivi_care_links (
  id uuid primary key default gen_random_uuid(),
  patient_user_id uuid not null references auth.users(id) on delete cascade,
  professional_user_id uuid not null references auth.users(id) on delete cascade,
  active boolean not null default true,
  history_access boolean not null default true,
  realtime_access boolean not null default false,
  alerts_access boolean not null default false,
  clinical_notes_access boolean not null default false,
  accepted_at timestamptz not null default now(),
  revoked_at timestamptz,
  created_at timestamptz not null default now(),
  unique(patient_user_id, professional_user_id),
  check(patient_user_id <> professional_user_id),
  check((active and revoked_at is null) or not active)
);
insert into public.suivi_care_links(patient_user_id,professional_user_id,active,history_access,realtime_access,alerts_access,accepted_at)
select owner_user_id, recipient_user_id, bool_or(active and revoked_at is null), true, false, false, min(granted_at)
from public.suivi_shares
group by owner_user_id,recipient_user_id
on conflict(patient_user_id,professional_user_id) do nothing;
alter table public.suivi_care_links enable row level security;
drop policy if exists suivi_care_links_patient_all on public.suivi_care_links;
create policy suivi_care_links_patient_all on public.suivi_care_links
  for all to authenticated
  using(patient_user_id = (select auth.uid()) and public.suivi_is_enabled_user((select auth.uid())))
  with check(patient_user_id = (select auth.uid()) and public.suivi_is_enabled_user((select auth.uid())));
drop policy if exists suivi_care_links_professional_select on public.suivi_care_links;
create policy suivi_care_links_professional_select on public.suivi_care_links
  for select to authenticated
  using(professional_user_id = (select auth.uid()) and active and revoked_at is null
    and public.suivi_is_enabled_user((select auth.uid()))
    and public.suivi_is_verified_professional((select auth.uid())));
grant select, insert, update on public.suivi_care_links to authenticated;

create table if not exists public.suivi_patient_cases (
  id uuid primary key default gen_random_uuid(),
  patient_user_id uuid not null references auth.users(id) on delete cascade,
  professional_user_id uuid not null references auth.users(id) on delete cascade,
  initial_diagnosis text not null check(length(trim(initial_diagnosis)) between 3 and 4000),
  monitoring_reason text,
  status text not null default 'active' check(status in ('active','paused','closed')),
  created_at timestamptz not null default now(),
  updated_at timestamptz not null default now(),
  unique(patient_user_id,professional_user_id)
);
create table if not exists public.suivi_clinical_entries (
  id uuid primary key default gen_random_uuid(),
  case_id uuid not null references public.suivi_patient_cases(id) on delete cascade,
  professional_user_id uuid not null references auth.users(id) on delete restrict,
  entry_type text not null check(entry_type in ('diagnosis','observation','follow_up')),
  content text not null check(length(trim(content)) between 3 and 6000),
  created_at timestamptz not null default now()
);
create index if not exists suivi_patient_cases_professional_idx
  on public.suivi_patient_cases(professional_user_id,status,updated_at desc);
create index if not exists suivi_clinical_entries_case_idx
  on public.suivi_clinical_entries(case_id,created_at desc);
alter table public.suivi_patient_cases enable row level security;
alter table public.suivi_clinical_entries enable row level security;
drop policy if exists suivi_patient_cases_professional_all on public.suivi_patient_cases;
create policy suivi_patient_cases_professional_all on public.suivi_patient_cases
  for all to authenticated
  using(professional_user_id=(select auth.uid()) and public.suivi_is_enabled_user((select auth.uid()))
    and public.suivi_is_verified_professional((select auth.uid()))
    and exists(select 1 from public.suivi_care_links l where l.patient_user_id=suivi_patient_cases.patient_user_id
      and l.professional_user_id=(select auth.uid()) and l.active and l.clinical_notes_access))
  with check(professional_user_id=(select auth.uid()) and public.suivi_is_enabled_user((select auth.uid()))
    and public.suivi_is_verified_professional((select auth.uid()))
    and exists(select 1 from public.suivi_care_links l where l.patient_user_id=suivi_patient_cases.patient_user_id
      and l.professional_user_id=(select auth.uid()) and l.active and l.clinical_notes_access));
drop policy if exists suivi_clinical_entries_professional_all on public.suivi_clinical_entries;
create policy suivi_clinical_entries_professional_all on public.suivi_clinical_entries
  for all to authenticated
  using(professional_user_id=(select auth.uid()) and public.suivi_is_verified_professional((select auth.uid()))
    and exists(select 1 from public.suivi_patient_cases c join public.suivi_care_links l
      on l.patient_user_id=c.patient_user_id and l.professional_user_id=c.professional_user_id
      where c.id=suivi_clinical_entries.case_id and c.professional_user_id=(select auth.uid())
        and l.active and l.clinical_notes_access))
  with check(professional_user_id=(select auth.uid()) and public.suivi_is_verified_professional((select auth.uid()))
    and exists(select 1 from public.suivi_patient_cases c join public.suivi_care_links l
      on l.patient_user_id=c.patient_user_id and l.professional_user_id=c.professional_user_id
      where c.id=suivi_clinical_entries.case_id and c.professional_user_id=(select auth.uid())
        and l.active and l.clinical_notes_access));
grant select, insert, update, delete on public.suivi_patient_cases,public.suivi_clinical_entries to authenticated;

-- Registre des justificatifs d'agrément : verified reste le verrou d'accès historique.
alter table public.suivi_professionals
  add column if not exists registration_number text,
  add column if not exists issuing_authority text,
  add column if not exists specialty text,
  add column if not exists credential_storage_path text,
  add column if not exists verified_at timestamptz,
  add column if not exists verification_expires_at timestamptz,
  add column if not exists verification_status text not null default 'pending';

update public.suivi_professionals set verification_status='verified' where verified=true and verification_status='pending';
alter table public.suivi_professionals validate constraint suivi_professionals_verification_status_check;
create index if not exists suivi_professionals_directory_idx
  on public.suivi_professionals(verified,professional_role,display_name);

-- NAXA — Types standards supplémentaires décodés par les adaptateurs BLE.

alter table public.suivi_measurements drop constraint if exists suivi_measurements_measurement_type_check;
alter table public.suivi_measurements add constraint suivi_measurements_measurement_type_check check (measurement_type in (
  'tension_systolique','tension_diastolique','tension_arterielle_moyenne','frequence_cardiaque','temperature','saturation_oxygene',
  'glycemie','poids','taille','imc','frequence_respiratoire','cholesterol_total','sommeil_heures',
  'pas_jour','activite_minutes','hydratation_ml','douleur_score','humeur_score','cycle_jour',
  'medicament_pris','symptome_note','debit_expiratoire','ecg_note','masse_grasse','masse_musculaire',
  'masse_osseuse','cetonemie','acide_urique','cholesterol_hdl','cholesterol_ldl','capacite_vitale',
  'vitesse_course','cadence_course','longueur_foulee','pourcentage_musculaire','masse_maigre',
  'masse_maigre_molle','masse_eau_corporelle','metabolisme_basal'
));

alter table public.suivi_reminders drop constraint if exists suivi_reminders_measurement_type_check;
alter table public.suivi_reminders add constraint suivi_reminders_measurement_type_check check (measurement_type in (
  'tension_systolique','tension_diastolique','tension_arterielle_moyenne','frequence_cardiaque','temperature','saturation_oxygene',
  'glycemie','poids','taille','imc','frequence_respiratoire','cholesterol_total','sommeil_heures',
  'pas_jour','activite_minutes','hydratation_ml','douleur_score','humeur_score','cycle_jour',
  'medicament_pris','symptome_note','debit_expiratoire','ecg_note','masse_grasse','masse_musculaire',
  'masse_osseuse','cetonemie','acide_urique','cholesterol_hdl','cholesterol_ldl','capacite_vitale',
  'vitesse_course','cadence_course','longueur_foulee','pourcentage_musculaire','masse_maigre',
  'masse_maigre_molle','masse_eau_corporelle','metabolisme_basal'
));

alter table public.suivi_alert_rules drop constraint if exists suivi_alert_rules_measurement_type_check;
alter table public.suivi_alert_rules add constraint suivi_alert_rules_measurement_type_check check (measurement_type in (
  'tension_systolique','tension_diastolique','tension_arterielle_moyenne','frequence_cardiaque','temperature','saturation_oxygene',
  'glycemie','poids','taille','imc','frequence_respiratoire','cholesterol_total','sommeil_heures',
  'pas_jour','activite_minutes','hydratation_ml','douleur_score','humeur_score','cycle_jour',
  'debit_expiratoire','masse_grasse','masse_musculaire','masse_osseuse','cetonemie','acide_urique',
  'cholesterol_hdl','cholesterol_ldl','capacite_vitale','vitesse_course','cadence_course','longueur_foulee',
  'pourcentage_musculaire','masse_maigre','masse_maigre_molle','masse_eau_corporelle','metabolisme_basal'
));

create or replace function public.suivi_measurement_family(p_type text)
returns text language sql immutable set search_path=public,pg_temp as $$
  select case
    when p_type in ('tension_systolique','tension_diastolique','tension_arterielle_moyenne','frequence_cardiaque','temperature','saturation_oxygene','frequence_respiratoire','debit_expiratoire','ecg_note','capacite_vitale') then 'constantes'
    when p_type in ('glycemie','poids','taille','imc','cholesterol_total','masse_grasse','masse_musculaire','masse_osseuse','cetonemie','acide_urique','cholesterol_hdl','cholesterol_ldl','pourcentage_musculaire','masse_maigre','masse_maigre_molle','masse_eau_corporelle','metabolisme_basal') then 'metabolisme'
    when p_type in ('pas_jour','activite_minutes','hydratation_ml','vitesse_course','cadence_course','longueur_foulee') then 'activite'
    when p_type='sommeil_heures' then 'sommeil'
    when p_type in ('douleur_score','humeur_score','cycle_jour','symptome_note') then 'bien_etre'
    when p_type='medicament_pris' then 'traitements'
    else null end;
$$;
revoke all on function public.suivi_measurement_family(text) from public,anon;
grant execute on function public.suivi_measurement_family(text) to authenticated;

-- NAXA — files de notification de suivi, annuaire vérifié et contrôle H-5.

create table if not exists public.suivi_push_outbox (
  id uuid primary key default gen_random_uuid(),
  alert_id uuid not null references public.suivi_alerts(id) on delete cascade,
  patient_user_id uuid not null references auth.users(id) on delete cascade,
  recipient_user_id uuid not null references auth.users(id) on delete cascade,
  measurement_type text not null,
  created_at timestamptz not null default now(),
  attempt_count integer not null default 0 check(attempt_count between 0 and 20),
  locked_until timestamptz,
  in_app_created_at timestamptz,
  processed_at timestamptz,
  last_error text,
  unique(alert_id,recipient_user_id)
);
create index if not exists suivi_push_outbox_pending_idx
  on public.suivi_push_outbox(created_at) where processed_at is null;
alter table public.suivi_push_outbox enable row level security;
revoke all on public.suivi_push_outbox from anon,authenticated;
grant select,insert,update,delete on public.suivi_push_outbox to service_role;

create or replace function public.queue_suivi_alert_push()
returns trigger language plpgsql security definer set search_path=public,pg_temp as $$
begin
  insert into public.suivi_push_outbox(alert_id,patient_user_id,recipient_user_id,measurement_type)
  values(new.id,new.user_id,new.user_id,new.measurement_type)
  on conflict(alert_id,recipient_user_id) do nothing;

  insert into public.suivi_push_outbox(alert_id,patient_user_id,recipient_user_id,measurement_type)
  select new.id,new.user_id,targets.recipient_user_id,new.measurement_type
  from (
    select l.professional_user_id as recipient_user_id
      from public.suivi_care_links l
      where l.patient_user_id=new.user_id and l.active and l.revoked_at is null and l.alerts_access
    union
    select s.recipient_user_id
      from public.suivi_shares s
      where s.owner_user_id=new.user_id and s.measurement_type=new.measurement_type
        and s.active and s.revoked_at is null and s.allow_alerts
  ) targets
  join public.suivi_professionals p on p.user_id=targets.recipient_user_id
  where p.verified=true and p.verification_status='verified'
    and (p.verification_expires_at is null or p.verification_expires_at>now())
  on conflict(alert_id,recipient_user_id) do nothing;
  return new;
end;
$$;
revoke all on function public.queue_suivi_alert_push() from public,anon,authenticated;
drop trigger if exists queue_suivi_alert_push on public.suivi_alerts;
create trigger queue_suivi_alert_push after insert on public.suivi_alerts
for each row execute function public.queue_suivi_alert_push();

create or replace function public.suivi_list_verified_professional_directory()
returns table(user_id uuid,professional_role text,display_name text,specialty text)
language sql stable security definer set search_path='' as $$
  select p.user_id,p.professional_role,p.display_name,p.specialty
  from public.suivi_professionals p
  where p.verified is true
    and p.verification_status='verified'
    and (p.verification_expires_at is null or p.verification_expires_at>now())
    and exists(select 1 from public.feature_flags f where f.flag_key='suivi_connecte' and f.enabled=true)
    and exists(select 1 from public.profiles u where u.id=(select auth.uid()) and u.actif=true)
  order by p.professional_role,p.display_name;
$$;
revoke all on function public.suivi_list_verified_professional_directory() from public,anon;
grant execute on function public.suivi_list_verified_professional_directory() to authenticated;

-- Le dispatcher H-5 exige une précision d'une minute et ne dépend pas de l'application ouverte.

-- NAXA — séparation opposable historique / temps réel / alertes et contrôle d'agrément.

alter table public.suivi_shares
  add column if not exists realtime_from_at timestamptz;
update public.suivi_shares
set realtime_from_at=coalesce(realtime_from_at,granted_at)
where allow_realtime=true;

-- L'agrément expire effectivement : un compte expiré ne peut plus recevoir de nouvelles données.
create or replace function public.suivi_is_verified_professional(p_user_id uuid default auth.uid())
returns boolean
language sql stable security definer set search_path='' as $$
  select coalesce(exists(
    select 1 from public.suivi_professionals p
    join public.profiles account on account.id=p.user_id
    where p.user_id=p_user_id
      and p.verified=true
      and p.verification_status='verified'
      and (p.verification_expires_at is null or p.verification_expires_at>now())
      and account.actif=true
  ),false);
$$;
revoke all on function public.suivi_is_verified_professional(uuid) from public,anon;
grant execute on function public.suivi_is_verified_professional(uuid) to authenticated,service_role;

-- Un patient peut autoriser l'historique, le flux à partir de l'activation ou les alertes séparément.
drop policy if exists suivi_measurements_owner_select on public.suivi_measurements;
create policy suivi_measurements_owner_select on public.suivi_measurements
for select to authenticated using (
  (user_id=(select auth.uid()) and public.suivi_is_enabled_user((select auth.uid())))
  or (
    public.suivi_is_enabled_user((select auth.uid()))
    and public.suivi_is_verified_professional((select auth.uid()))
    and public.suivi_has_consent(user_id,public.suivi_measurement_family(measurement_type))
    and exists (
      select 1 from public.suivi_shares s
      where s.owner_user_id=suivi_measurements.user_id
        and s.recipient_user_id=(select auth.uid())
        and s.measurement_type=suivi_measurements.measurement_type
        and s.active=true and s.revoked_at is null
        and (
          s.allow_history=true
          or (s.allow_realtime=true and s.realtime_from_at is not null and suivi_measurements.measured_at>=s.realtime_from_at)
        )
    )
  )
);

drop policy if exists suivi_alerts_recipient_shared_select on public.suivi_alerts;
create policy suivi_alerts_recipient_shared_select on public.suivi_alerts
for select to authenticated using (
  public.suivi_is_enabled_user((select auth.uid()))
  and public.suivi_is_verified_professional((select auth.uid()))
  and public.suivi_has_consent(user_id,public.suivi_measurement_family(measurement_type))
  and exists (
    select 1 from public.suivi_shares s
    where s.owner_user_id=suivi_alerts.user_id
      and s.recipient_user_id=(select auth.uid())
      and s.measurement_type=suivi_alerts.measurement_type
      and s.active=true and s.revoked_at is null and s.allow_alerts=true
  )
  and exists (
    select 1 from public.suivi_measurements m
    where m.id=suivi_alerts.measurement_id and m.user_id=suivi_alerts.user_id
      and m.measurement_type=suivi_alerts.measurement_type
  )
);

-- Les notifications pro ne sont placées en file que si le consentement santé existe encore.
create or replace function public.queue_suivi_alert_push()
returns trigger language plpgsql security definer set search_path=public,pg_temp as $$
begin
  if not public.suivi_has_consent(new.user_id,public.suivi_measurement_family(new.measurement_type)) then
    return new;
  end if;
  insert into public.suivi_push_outbox(alert_id,patient_user_id,recipient_user_id,measurement_type)
  values(new.id,new.user_id,new.user_id,new.measurement_type)
  on conflict(alert_id,recipient_user_id) do nothing;

  insert into public.suivi_push_outbox(alert_id,patient_user_id,recipient_user_id,measurement_type)
  select new.id,new.user_id,targets.recipient_user_id,new.measurement_type
  from (
    select l.professional_user_id as recipient_user_id
      from public.suivi_care_links l
      where l.patient_user_id=new.user_id and l.active and l.revoked_at is null and l.alerts_access
    union
    select s.recipient_user_id
      from public.suivi_shares s
      where s.owner_user_id=new.user_id and s.measurement_type=new.measurement_type
        and s.active and s.revoked_at is null and s.allow_alerts
  ) targets
  where public.suivi_is_verified_professional(targets.recipient_user_id)
  on conflict(alert_id,recipient_user_id) do nothing;
  return new;
end;
$$;
revoke all on function public.queue_suivi_alert_push() from public,anon,authenticated;

-- NAXA — dépôt sécurisé des justificatifs et procédure Admin d'agrément.

-- Champs du dossier d'accréditation utilisés par l'application et l'espace Admin.
alter table public.suivi_professionals
  add column if not exists registration_number text,
  add column if not exists issuing_authority text,
  add column if not exists specialty text,
  add column if not exists credential_storage_path text,
  add column if not exists verification_status text not null default 'pending',
  add column if not exists verified_at timestamptz,
  add column if not exists verification_expires_at timestamptz;

update public.suivi_professionals
set verification_status=case when verified then 'verified' else 'pending' end
where verification_status is null
   or (verified=true and verification_status='pending');

alter table public.suivi_professionals
  drop constraint if exists suivi_professionals_verification_status_check;
alter table public.suivi_professionals
  add constraint suivi_professionals_verification_status_check
  check(verification_status in ('pending','verified','rejected','expired'));

alter table public.suivi_professionals
  drop constraint if exists suivi_professionals_professional_role_check;
alter table public.suivi_professionals
  add constraint suivi_professionals_professional_role_check
  check(professional_role in ('medecin','pharmacien','infirmier','sage_femme','chirurgien_dentiste','kinesitherapeute','technicien_laboratoire','autre_sante'));

insert into storage.buckets(id,name,public,file_size_limit,allowed_mime_types)
values('suivi-accreditations','suivi-accreditations',false,10485760,array['application/pdf','image/jpeg','image/png'])
on conflict(id) do update set public=false,file_size_limit=10485760,allowed_mime_types=array['application/pdf','image/jpeg','image/png'];

drop policy if exists suivi_professionals_self_insert_pending on public.suivi_professionals;
create policy suivi_professionals_self_insert_pending on public.suivi_professionals
for insert to authenticated with check(
  user_id=(select auth.uid())
  and verified=false
  and verification_status='pending'
  and verified_by is null
  and verified_at is null
);
drop policy if exists suivi_professionals_self_update_pending on public.suivi_professionals;
create policy suivi_professionals_self_update_pending on public.suivi_professionals
for update to authenticated
using(user_id=(select auth.uid()) and verification_status in ('pending','rejected','expired'))
with check(
  user_id=(select auth.uid())
  and verified=false
  and verification_status='pending'
  and verified_by is null
  and verified_at is null
);
grant select,insert,update on public.suivi_professionals to authenticated;

drop policy if exists suivi_accreditations_owner_insert on storage.objects;
create policy suivi_accreditations_owner_insert on storage.objects
for insert to authenticated with check(
  bucket_id='suivi-accreditations'
  and (storage.foldername(name))[1]=(select auth.uid())::text
);
drop policy if exists suivi_accreditations_owner_or_admin_select on storage.objects;
create policy suivi_accreditations_owner_or_admin_select on storage.objects
for select to authenticated using(
  bucket_id='suivi-accreditations'
  and (
    (storage.foldername(name))[1]=(select auth.uid())::text
    or exists(select 1 from public.profiles p where p.id=(select auth.uid()) and p.role='admin')
  )
);
drop policy if exists suivi_accreditations_owner_delete on storage.objects;
create policy suivi_accreditations_owner_delete on storage.objects
for delete to authenticated using(
  bucket_id='suivi-accreditations'
  and (
    (storage.foldername(name))[1]=(select auth.uid())::text
    or exists(select 1 from public.profiles p where p.id=(select auth.uid()) and p.role='admin')
  )
);

-- NAXA — resserrer les droits d'accès et rendre le contrôle Admin exécutable.

drop policy if exists suivi_professionals_owner_select on public.suivi_professionals;
create policy suivi_professionals_owner_select on public.suivi_professionals
for select to authenticated using(
  user_id=(select auth.uid()) and public.suivi_is_enabled_user((select auth.uid()))
);

drop policy if exists suivi_professionals_admin_manage on public.suivi_professionals;
create policy suivi_professionals_admin_manage on public.suivi_professionals
for all to authenticated
using(exists(select 1 from public.profiles p where p.id=(select auth.uid()) and p.role='admin' and p.actif=true))
with check(exists(select 1 from public.profiles p where p.id=(select auth.uid()) and p.role='admin' and p.actif=true));

-- L'historique seul s'arrête à l'instant du consentement. Le temps réel ne commence qu'à realtime_from_at.
drop policy if exists suivi_measurements_owner_select on public.suivi_measurements;
create policy suivi_measurements_owner_select on public.suivi_measurements
for select to authenticated using(
  (user_id=(select auth.uid()) and public.suivi_is_enabled_user((select auth.uid())))
  or (
    public.suivi_is_enabled_user((select auth.uid()))
    and public.suivi_is_verified_professional((select auth.uid()))
    and public.suivi_has_consent(user_id,public.suivi_measurement_family(measurement_type))
    and exists(
      select 1 from public.suivi_shares s
      where s.owner_user_id=suivi_measurements.user_id
        and s.recipient_user_id=(select auth.uid())
        and s.measurement_type=suivi_measurements.measurement_type
        and s.active and s.revoked_at is null
        and (
          (s.allow_history and suivi_measurements.measured_at<=s.granted_at)
          or
          (s.allow_realtime and s.realtime_from_at is not null and suivi_measurements.measured_at>=s.realtime_from_at)
        )
    )
  )
);

-- NAXA — cycle de partage atomique et chronologie clinique alimentée par les mesures.

-- Un même parcours patient pilote désormais les partages par type et le dossier clinique.
create or replace function public.suivi_upsert_professional_share(
  p_recipient_user_id uuid,
  p_measurement_type text,
  p_allow_history boolean,
  p_allow_realtime boolean,
  p_allow_alerts boolean,
  p_clinical_notes_access boolean
)
returns void
language plpgsql
security definer
set search_path=''
as $$
declare
  v_patient uuid := auth.uid();
  v_family text;
  v_now timestamptz := now();
  v_history boolean := false;
  v_realtime boolean := false;
  v_alerts boolean := false;
begin
  if v_patient is null or p_recipient_user_id is null or p_recipient_user_id = v_patient then
    raise exception 'Identité patient ou professionnel invalide';
  end if;
  if not public.suivi_is_enabled_user(v_patient) then
    raise exception 'Suivi connecté indisponible pour ce compte';
  end if;
  v_family := public.suivi_measurement_family(p_measurement_type);
  if v_family is null then
    raise exception 'Type de mesure non pris en charge';
  end if;
  if not public.suivi_has_consent(v_patient, v_family) then
    raise exception 'Consentement patient requis';
  end if;
  if not public.suivi_is_verified_professional(p_recipient_user_id) then
    raise exception 'Professionnel non agréé, expiré ou désactivé';
  end if;
  if not coalesce(p_allow_history,false)
     and not coalesce(p_allow_realtime,false)
     and not coalesce(p_allow_alerts,false)
     and not coalesce(p_clinical_notes_access,false) then
    raise exception 'Au moins une autorisation doit être activée';
  end if;

  insert into public.suivi_shares as current_share(
    owner_user_id,recipient_user_id,measurement_type,active,granted_at,revoked_at,
    allow_history,allow_realtime,allow_alerts,realtime_from_at
  ) values (
    v_patient,p_recipient_user_id,p_measurement_type,true,v_now,null,
    coalesce(p_allow_history,false),coalesce(p_allow_realtime,false),
    coalesce(p_allow_alerts,false),
    case when coalesce(p_allow_realtime,false) then v_now else null end
  )
  on conflict(owner_user_id,recipient_user_id,measurement_type) do update set
    active=true,
    granted_at=case
      when current_share.active and current_share.revoked_at is null
        and current_share.allow_history=coalesce(p_allow_history,false)
      then current_share.granted_at
      else v_now
    end,
    revoked_at=null,
    allow_history=coalesce(p_allow_history,false),
    allow_realtime=coalesce(p_allow_realtime,false),
    allow_alerts=coalesce(p_allow_alerts,false),
    realtime_from_at=case
      when coalesce(p_allow_realtime,false) then
        case when current_share.active and current_share.revoked_at is null and current_share.allow_realtime
          then coalesce(current_share.realtime_from_at,v_now) else v_now end
      else null end;

  select coalesce(bool_or(s.allow_history),false),
         coalesce(bool_or(s.allow_realtime),false),
         coalesce(bool_or(s.allow_alerts),false)
    into v_history,v_realtime,v_alerts
  from public.suivi_shares s
  where s.owner_user_id=v_patient and s.recipient_user_id=p_recipient_user_id
    and s.active=true and s.revoked_at is null;

  insert into public.suivi_care_links as current_link(
    patient_user_id,professional_user_id,active,history_access,realtime_access,
    alerts_access,clinical_notes_access,accepted_at,revoked_at
  ) values (
    v_patient,p_recipient_user_id,
    v_history or v_realtime or v_alerts or coalesce(p_clinical_notes_access,false),
    v_history,v_realtime,v_alerts,coalesce(p_clinical_notes_access,false),v_now,null
  )
  on conflict(patient_user_id,professional_user_id) do update set
    active=excluded.active,
    history_access=excluded.history_access,
    realtime_access=excluded.realtime_access,
    alerts_access=excluded.alerts_access,
    clinical_notes_access=excluded.clinical_notes_access,
    accepted_at=case when current_link.active and current_link.revoked_at is null
      then current_link.accepted_at else v_now end,
    revoked_at=null;
end;
$$;

create or replace function public.suivi_revoke_professional_share_type(
  p_recipient_user_id uuid,
  p_measurement_type text
)
returns void
language plpgsql
security definer
set search_path=''
as $$
declare
  v_patient uuid := auth.uid();
  v_now timestamptz := now();
  v_history boolean := false;
  v_realtime boolean := false;
  v_alerts boolean := false;
  v_clinical boolean := false;
begin
  if v_patient is null or not public.suivi_is_enabled_user(v_patient) then
    raise exception 'Session patient invalide';
  end if;
  update public.suivi_shares
    set active=false,revoked_at=coalesce(revoked_at,v_now)
  where owner_user_id=v_patient and recipient_user_id=p_recipient_user_id
    and measurement_type=p_measurement_type and active=true;

  select coalesce(bool_or(s.allow_history),false),
         coalesce(bool_or(s.allow_realtime),false),
         coalesce(bool_or(s.allow_alerts),false)
    into v_history,v_realtime,v_alerts
  from public.suivi_shares s
  where s.owner_user_id=v_patient and s.recipient_user_id=p_recipient_user_id
    and s.active=true and s.revoked_at is null;

  select coalesce((
    select l.clinical_notes_access
    from public.suivi_care_links l
    where l.patient_user_id=v_patient and l.professional_user_id=p_recipient_user_id
  ),false) into v_clinical;

  update public.suivi_care_links
  set history_access=v_history,realtime_access=v_realtime,alerts_access=v_alerts,
      active=(v_history or v_realtime or v_alerts or v_clinical),
      revoked_at=case when (v_history or v_realtime or v_alerts or v_clinical) then null else v_now end
  where patient_user_id=v_patient and professional_user_id=p_recipient_user_id;
end;
$$;

create or replace function public.suivi_disconnect_professional(p_recipient_user_id uuid)
returns void
language plpgsql
security definer
set search_path=''
as $$
declare
  v_patient uuid := auth.uid();
  v_now timestamptz := now();
begin
  if v_patient is null or p_recipient_user_id is null or not public.suivi_is_enabled_user(v_patient) then
    raise exception 'Session patient invalide';
  end if;
  update public.suivi_shares
    set active=false,revoked_at=coalesce(revoked_at,v_now)
  where owner_user_id=v_patient and recipient_user_id=p_recipient_user_id
    and (active=true or revoked_at is null);
  update public.suivi_care_links
    set active=false,history_access=false,realtime_access=false,alerts_access=false,
        clinical_notes_access=false,revoked_at=v_now
  where patient_user_id=v_patient and professional_user_id=p_recipient_user_id;
end;
$$;

-- Le patient conserve un accès en lecture à son propre dossier clinique.
drop policy if exists suivi_patient_cases_owner_select on public.suivi_patient_cases;
create policy suivi_patient_cases_owner_select on public.suivi_patient_cases
for select to authenticated
using(
  patient_user_id=(select auth.uid())
  and public.suivi_is_enabled_user((select auth.uid()))
);
drop policy if exists suivi_clinical_entries_owner_select on public.suivi_clinical_entries;
create policy suivi_clinical_entries_owner_select on public.suivi_clinical_entries
for select to authenticated
using(
  exists(
    select 1 from public.suivi_patient_cases c
    where c.id=suivi_clinical_entries.case_id
      and c.patient_user_id=(select auth.uid())
      and public.suivi_is_enabled_user((select auth.uid()))
  )
);

-- Le patient peut retirer indépendamment le droit de consulter le dossier clinique.
create or replace function public.suivi_revoke_clinical_notes_access(p_professional_user_id uuid)
returns void
language plpgsql
security definer
set search_path=''
as $$
declare
  v_patient uuid:=auth.uid();
  v_now timestamptz:=now();
  v_history boolean:=false;
  v_realtime boolean:=false;
  v_alerts boolean:=false;
begin
  if v_patient is null or p_professional_user_id is null
     or not public.suivi_is_enabled_user(v_patient) then
    raise exception 'Session patient invalide';
  end if;

  update public.suivi_care_links
  set clinical_notes_access=false
  where patient_user_id=v_patient and professional_user_id=p_professional_user_id;

  -- Les lignes qui ne portaient que le droit clinique ne doivent pas maintenir
  -- une pseudo-autorisation de mesure dans la liste des patients partagés.
  update public.suivi_shares
  set active=false,revoked_at=coalesce(revoked_at,v_now)
  where owner_user_id=v_patient and recipient_user_id=p_professional_user_id
    and active=true and not allow_history and not allow_realtime and not allow_alerts;

  select coalesce(bool_or(s.allow_history),false),
         coalesce(bool_or(s.allow_realtime),false),
         coalesce(bool_or(s.allow_alerts),false)
    into v_history,v_realtime,v_alerts
  from public.suivi_shares s
  where s.owner_user_id=v_patient and s.recipient_user_id=p_professional_user_id
    and s.active=true and s.revoked_at is null;

  update public.suivi_care_links
  set history_access=v_history,realtime_access=v_realtime,alerts_access=v_alerts,
      active=(v_history or v_realtime or v_alerts),
      revoked_at=case when (v_history or v_realtime or v_alerts) then null else v_now end
  where patient_user_id=v_patient and professional_user_id=p_professional_user_id;
end;
$$;
-- Création du dossier et première entrée diagnostique dans une seule transaction.
create or replace function public.suivi_create_patient_case(
  p_patient_user_id uuid,
  p_initial_diagnosis text,
  p_monitoring_reason text default null
)
returns uuid
language plpgsql
security definer
set search_path=''
as $$
declare
  v_professional uuid := auth.uid();
  v_case_id uuid;
begin
  if v_professional is null
     or not public.suivi_is_enabled_user(v_professional)
     or not public.suivi_is_verified_professional(v_professional) then
    raise exception 'Professionnel non autorisé';
  end if;
  if length(trim(coalesce(p_initial_diagnosis,''))) not between 3 and 4000 then
    raise exception 'Diagnostic initial invalide';
  end if;
  if not exists(
    select 1 from public.suivi_care_links l
    where l.patient_user_id=p_patient_user_id
      and l.professional_user_id=v_professional
      and l.active=true and l.revoked_at is null
      and l.clinical_notes_access=true
  ) then
    raise exception 'Le patient n’a pas autorisé le dossier clinique';
  end if;
  if exists(select 1 from public.suivi_patient_cases c
      where c.patient_user_id=p_patient_user_id and c.professional_user_id=v_professional) then
    raise exception 'Le dossier clinique existe déjà';
  end if;
  insert into public.suivi_patient_cases(
    patient_user_id,professional_user_id,initial_diagnosis,monitoring_reason,status
  ) values (
    p_patient_user_id,v_professional,trim(p_initial_diagnosis),nullif(trim(p_monitoring_reason),''),'active'
  ) returning id into v_case_id;
  insert into public.suivi_clinical_entries(case_id,professional_user_id,entry_type,content)
  values(v_case_id,v_professional,'diagnosis',trim(p_initial_diagnosis));
  return v_case_id;
end;
$$;

create or replace function public.suivi_add_clinical_entry(
  p_case_id uuid,
  p_entry_type text,
  p_content text
)
returns void
language plpgsql
security definer
set search_path=''
as $$
declare
  v_professional uuid := auth.uid();
  v_patient uuid;
begin
  if v_professional is null
     or not public.suivi_is_enabled_user(v_professional)
     or not public.suivi_is_verified_professional(v_professional) then
    raise exception 'Professionnel non autorisé';
  end if;
  if p_entry_type not in ('diagnosis','observation','follow_up')
     or length(trim(coalesce(p_content,''))) not between 3 and 6000 then
    raise exception 'Entrée clinique invalide';
  end if;
  select c.patient_user_id into v_patient
  from public.suivi_patient_cases c
  join public.suivi_care_links l
    on l.patient_user_id=c.patient_user_id
   and l.professional_user_id=c.professional_user_id
  where c.id=p_case_id and c.professional_user_id=v_professional
    and l.active=true and l.revoked_at is null and l.clinical_notes_access=true;
  if not found then raise exception 'Accès au dossier clinique révoqué'; end if;

  insert into public.suivi_clinical_entries(case_id,professional_user_id,entry_type,content)
  values(p_case_id,v_professional,p_entry_type,trim(p_content));
  if p_entry_type='diagnosis' then
    update public.suivi_patient_cases
      set initial_diagnosis=trim(p_content),updated_at=now()
    where id=p_case_id and professional_user_id=v_professional;
  end if;
end;
$$;

-- Le flux en temps réel se fonde sur l'instant de réception serveur.
-- measured_at reste réservé au cadrage de l'historique déjà existant.
drop policy if exists suivi_measurements_owner_select on public.suivi_measurements;
create policy suivi_measurements_owner_select on public.suivi_measurements
for select to authenticated using(
  (user_id=(select auth.uid()) and public.suivi_is_enabled_user((select auth.uid())))
  or (
    public.suivi_is_enabled_user((select auth.uid()))
    and public.suivi_is_verified_professional((select auth.uid()))
    and public.suivi_has_consent(user_id,public.suivi_measurement_family(measurement_type))
    and exists(
      select 1 from public.suivi_shares s
      where s.owner_user_id=suivi_measurements.user_id
        and s.recipient_user_id=(select auth.uid())
        and s.measurement_type=suivi_measurements.measurement_type
        and s.active=true and s.revoked_at is null
        and (
          (s.allow_history and suivi_measurements.measured_at<=s.granted_at)
          or
          (s.allow_realtime and s.realtime_from_at is not null and suivi_measurements.received_at>=s.realtime_from_at)
        )
    )
  )
);

-- Les mesures sont ajoutées à la chronologie à leur réception, même si l'appareil
-- fournit un timestamp de mesure antérieur à l'activation du flux.
-- Les mesures réellement autorisées en temps réel deviennent des éléments de la chronologie clinique.
alter table public.suivi_clinical_entries
  add column if not exists measurement_id uuid references public.suivi_measurements(id) on delete set null;
alter table public.suivi_clinical_entries
  drop constraint if exists suivi_clinical_entries_entry_type_check;
alter table public.suivi_clinical_entries
  add constraint suivi_clinical_entries_entry_type_check
  check(entry_type in ('diagnosis','observation','follow_up','measurement'));
create unique index if not exists suivi_clinical_entries_measurement_professional_uidx
  on public.suivi_clinical_entries(measurement_id,professional_user_id)
  where measurement_id is not null;

create or replace function public.suivi_append_shared_measurement_to_clinical_timeline()
returns trigger
language plpgsql
security definer
set search_path=''
as $$
begin
  if not public.suivi_has_consent(
      new.user_id,public.suivi_measurement_family(new.measurement_type)
    ) then
    return new;
  end if;

  insert into public.suivi_clinical_entries(
    case_id,professional_user_id,entry_type,content,measurement_id
  )
  select
    c.id,l.professional_user_id,'measurement',
    'Mesure reçue — ' || new.measurement_type || ' : ' ||
      coalesce(new.value_numeric::text,new.value_text,'valeur non renseignée') ||
      coalesce(' ' || nullif(new.unit,''),'') ||
      ' · relevée le ' || to_char(new.measured_at at time zone 'UTC','YYYY-MM-DD HH24:MI:SS') || ' UTC' ||
      case when nullif(trim(new.note),'') is not null then ' · note : ' || trim(new.note) else '' end,
    new.id
  from public.suivi_patient_cases c
  join public.suivi_care_links l
    on l.patient_user_id=c.patient_user_id
   and l.professional_user_id=c.professional_user_id
  join public.suivi_shares s
    on s.owner_user_id=new.user_id
   and s.recipient_user_id=l.professional_user_id
   and s.measurement_type=new.measurement_type
  where c.patient_user_id=new.user_id
    and c.status='active'
    and l.active=true and l.revoked_at is null and l.clinical_notes_access=true
    and s.active=true and s.revoked_at is null
    and s.allow_realtime=true and s.realtime_from_at is not null
    and new.received_at>=s.realtime_from_at
    and public.suivi_is_verified_professional(l.professional_user_id)
  on conflict do nothing;
  return new;
end;
$$;
revoke all on function public.suivi_append_shared_measurement_to_clinical_timeline() from public,anon,authenticated;
drop trigger if exists suivi_append_shared_measurement_to_clinical_timeline on public.suivi_measurements;
create trigger suivi_append_shared_measurement_to_clinical_timeline
after insert on public.suivi_measurements
for each row execute function public.suivi_append_shared_measurement_to_clinical_timeline();

revoke all on function public.suivi_upsert_professional_share(uuid,text,boolean,boolean,boolean,boolean) from public,anon;
revoke all on function public.suivi_revoke_professional_share_type(uuid,text) from public,anon;
revoke all on function public.suivi_disconnect_professional(uuid) from public,anon;
revoke all on function public.suivi_create_patient_case(uuid,text,text) from public,anon;
revoke all on function public.suivi_add_clinical_entry(uuid,text,text) from public,anon;
grant execute on function public.suivi_upsert_professional_share(uuid,text,boolean,boolean,boolean,boolean) to authenticated;
grant execute on function public.suivi_revoke_professional_share_type(uuid,text) to authenticated;
grant execute on function public.suivi_disconnect_professional(uuid) to authenticated;
revoke all on function public.suivi_revoke_clinical_notes_access(uuid) from public,anon;
grant execute on function public.suivi_revoke_clinical_notes_access(uuid) to authenticated;
grant execute on function public.suivi_create_patient_case(uuid,text,text) to authenticated;
grant execute on function public.suivi_add_clinical_entry(uuid,text,text) to authenticated;

-- NAXA — fermeture cohérente des automatismes lors du retrait d'un consentement.

-- Référentiel complet des types de mesure réellement proposés par l'interface.
create or replace function public.suivi_measurement_family(p_type text)
returns text
language sql immutable
set search_path=''
as $$
  select case
    when p_type in (
      'tension_systolique','tension_diastolique','tension_arterielle_moyenne',
      'frequence_cardiaque','temperature','saturation_oxygene','frequence_respiratoire',
      'debit_expiratoire','ecg_note','capacite_vitale'
    ) then 'constantes'
    when p_type in (
      'glycemie','poids','taille','imc','cholesterol_total','masse_grasse',
      'masse_musculaire','masse_osseuse','cetonemie','acide_urique',
      'cholesterol_hdl','cholesterol_ldl','pourcentage_musculaire','masse_maigre',
      'masse_maigre_molle','masse_eau_corporelle','metabolisme_basal'
    ) then 'metabolisme'
    when p_type in (
      'pas_jour','activite_minutes','hydratation_ml','vitesse_course',
      'cadence_course','longueur_foulee'
    ) then 'activite'
    when p_type='sommeil_heures' then 'sommeil'
    when p_type in ('douleur_score','humeur_score','cycle_jour','symptome_note') then 'bien_etre'
    when p_type='medicament_pris' then 'traitements'
    else null
  end;
$$;
revoke all on function public.suivi_measurement_family(text) from public,anon;
grant execute on function public.suivi_measurement_family(text) to authenticated,service_role;

-- Correspondance explicite entre les familles d'appareils et de mesures.
-- Une clé inconnue ne donne aucun droit de partage ni de programmation.
create or replace function public.suivi_device_family(p_device_key text)
returns text
language sql immutable
set search_path=''
as $$
  select case p_device_key
    when 'tensiometre' then 'constantes'
    when 'thermometre' then 'constantes'
    when 'oxymetre' then 'constantes'
    when 'glucometre' then 'metabolisme'
    when 'balance' then 'metabolisme'
    when 'capteur_cardiaque_bluetooth' then 'constantes'
    when 'podometre' then 'activite'
    when 'ecg' then 'constantes'
    when 'spirometre' then 'constantes'
    when 'peak_flow' then 'constantes'
    when 'balance_impedance' then 'metabolisme'
    when 'cholesterolometre' then 'metabolisme'
    when 'cetonemetre' then 'metabolisme'
    when 'uricometre' then 'metabolisme'
    when 'montre_connectee' then 'activite'
    when 'bracelet_activite' then 'activite'
    when 'tracker_sommeil' then 'sommeil'
    when 'thermometre_infrarouge' then 'constantes'
    when 'capteur_respiration' then 'constantes'
    when 'pilulier_connecte' then 'traitements'
    when 'bouteille_hydratation' then 'activite'
    else null
  end;
$$;
revoke all on function public.suivi_device_family(text) from public,anon;
grant execute on function public.suivi_device_family(text) to authenticated;

-- Les propriétaires doivent pouvoir désactiver une programmation même après avoir
-- retiré le consentement qui autorisait sa création.
drop policy if exists suivi_measurement_schedules_owner_all on public.suivi_measurement_schedules;
create policy suivi_measurement_schedules_owner_all on public.suivi_measurement_schedules
for all to authenticated
using(
  user_id=(select auth.uid())
  and public.suivi_is_enabled_user((select auth.uid()))
)
with check(
  user_id=(select auth.uid())
  and public.suivi_is_enabled_user((select auth.uid()))
  and (
    not enabled
    or (
      public.suivi_has_consent(user_id,public.suivi_measurement_family(measurement_type))
      and (
        device_id is null
        or exists(
          select 1 from public.suivi_user_devices d
          where d.id=device_id and d.user_id=user_id and d.active=true
            and public.suivi_device_family(d.device_key)=public.suivi_measurement_family(measurement_type)
        )
      )
    )
  )
);

drop policy if exists suivi_reminders_self on public.suivi_reminders;
create policy suivi_reminders_self on public.suivi_reminders
for all to authenticated
using(
  user_id=(select auth.uid())
  and public.suivi_is_enabled_user((select auth.uid()))
)
with check(
  user_id=(select auth.uid())
  and public.suivi_is_enabled_user((select auth.uid()))
  and (
    not enabled
    or public.suivi_has_consent(user_id,public.suivi_measurement_family(measurement_type))
  )
);

drop policy if exists suivi_alert_rules_self on public.suivi_alert_rules;
create policy suivi_alert_rules_self on public.suivi_alert_rules
for all to authenticated
using(
  user_id=(select auth.uid())
  and public.suivi_is_enabled_user((select auth.uid()))
)
with check(
  user_id=(select auth.uid())
  and public.suivi_is_enabled_user((select auth.uid()))
  and (
    not enabled
    or public.suivi_has_consent(user_id,public.suivi_measurement_family(measurement_type))
  )
);

-- NAXA — cycle récurrent des rappels personnels.

alter table public.suivi_reminders
  add column if not exists last_notified_due_at timestamptz;

create index if not exists suivi_reminders_due_unnotified_idx
  on public.suivi_reminders(due_at,user_id)
  where enabled=true;

-- NAXA — les alertes professionnelles suivent chaque autorisation de mesure individuellement.

create or replace function public.queue_suivi_alert_push()
returns trigger
language plpgsql
security definer
set search_path=public,pg_temp
as $$
begin
  if not public.suivi_has_consent(
    new.user_id,public.suivi_measurement_family(new.measurement_type)
  ) then
    return new;
  end if;

  -- Le patient reçoit toujours ses propres alertes si son consentement est actif.
  insert into public.suivi_push_outbox(alert_id,patient_user_id,recipient_user_id,measurement_type)
  values(new.id,new.user_id,new.user_id,new.measurement_type)
  on conflict(alert_id,recipient_user_id) do nothing;

  -- Le droit professionnel est évalué par type de mesure, jamais par le droit
  -- agrégé du dossier clinique, qui peut couvrir une autre famille.
  insert into public.suivi_push_outbox(alert_id,patient_user_id,recipient_user_id,measurement_type)
  select new.id,new.user_id,s.recipient_user_id,new.measurement_type
  from public.suivi_shares s
  where s.owner_user_id=new.user_id
    and s.recipient_user_id<>new.user_id
    and s.measurement_type=new.measurement_type
    and s.active=true and s.revoked_at is null
    and s.allow_alerts=true
    and public.suivi_is_verified_professional(s.recipient_user_id)
  on conflict(alert_id,recipient_user_id) do nothing;

  return new;
end;
$$;

revoke all on function public.queue_suivi_alert_push() from public,anon,authenticated;

-- NAXA — renouvellement d'un agrément expiré et exclusion des comptes inactifs.

-- Une demande/renouvellement d'agrément reste possible même lorsque l'univers
-- de suivi est fermé : il ne donne aucun accès patient avant validation et activation.
drop policy if exists suivi_professionals_owner_select on public.suivi_professionals;
create policy suivi_professionals_owner_select on public.suivi_professionals
for select to authenticated using(
  user_id=(select auth.uid())
  and exists(select 1 from public.profiles p where p.id=(select auth.uid()) and p.actif=true)
);

drop policy if exists suivi_professionals_self_insert_pending on public.suivi_professionals;
create policy suivi_professionals_self_insert_pending on public.suivi_professionals
for insert to authenticated with check(
  user_id=(select auth.uid())
  and exists(select 1 from public.profiles p where p.id=(select auth.uid()) and p.actif=true)
  and verified=false
  and verification_status='pending'
  and verified_by is null
  and verified_at is null
);

drop policy if exists suivi_professionals_self_update_pending on public.suivi_professionals;
create policy suivi_professionals_self_update_pending on public.suivi_professionals
for update to authenticated
using(
  user_id=(select auth.uid())
  and exists(select 1 from public.profiles p where p.id=(select auth.uid()) and p.actif=true)
  and (
    verification_status in ('pending','rejected','expired')
    or (verified=true and verification_status='verified'
      and verification_expires_at is not null
      and verification_expires_at<=now())
  )
)
with check(
  user_id=(select auth.uid())
  and verified=false
  and verification_status='pending'
  and verified_by is null
  and verified_at is null
);

create or replace function public.suivi_list_verified_professional_directory()
returns table(user_id uuid,professional_role text,display_name text,specialty text)
language sql stable security definer set search_path='' as $$
  select p.user_id,p.professional_role,p.display_name,p.specialty
  from public.suivi_professionals p
  join public.profiles account on account.id=p.user_id and account.actif=true
  where p.verified is true
    and p.verification_status='verified'
    and (p.verification_expires_at is null or p.verification_expires_at>now())
    and exists(
      select 1 from public.feature_flags f
      where f.flag_key='suivi_connecte' and f.enabled=true
    )
    and exists(
      select 1 from public.profiles patient
      where patient.id=(select auth.uid()) and patient.actif=true
    )
  order by p.professional_role,p.display_name;
$$;
revoke all on function public.suivi_list_verified_professional_directory() from public,anon;
grant execute on function public.suivi_list_verified_professional_directory() to authenticated;

-- NAXA — aucun suivi professionnel des données avant le diagnostic initial.

drop policy if exists suivi_measurements_owner_select on public.suivi_measurements;
create policy suivi_measurements_owner_select on public.suivi_measurements
for select to authenticated using(
  (user_id=(select auth.uid()) and public.suivi_is_enabled_user((select auth.uid())))
  or (
    public.suivi_is_enabled_user((select auth.uid()))
    and public.suivi_is_verified_professional((select auth.uid()))
    and public.suivi_has_consent(user_id,public.suivi_measurement_family(measurement_type))
    and exists(
      select 1 from public.suivi_patient_cases c
      where c.patient_user_id=suivi_measurements.user_id
        and c.professional_user_id=(select auth.uid())
        and c.status='active'
    )
    and exists(
      select 1 from public.suivi_shares s
      where s.owner_user_id=suivi_measurements.user_id
        and s.recipient_user_id=(select auth.uid())
        and s.measurement_type=suivi_measurements.measurement_type
        and s.active=true and s.revoked_at is null
        and (
          (s.allow_history=true and suivi_measurements.measured_at<=s.granted_at)
          or (
            s.allow_realtime=true and s.realtime_from_at is not null
            and suivi_measurements.measured_at>=s.realtime_from_at
            and suivi_measurements.received_at>=s.realtime_from_at
          )
        )
    )
  )
);

drop policy if exists suivi_alerts_recipient_shared_select on public.suivi_alerts;
create policy suivi_alerts_recipient_shared_select on public.suivi_alerts
for select to authenticated using(
  public.suivi_is_enabled_user((select auth.uid()))
  and public.suivi_is_verified_professional((select auth.uid()))
  and public.suivi_has_consent(user_id,public.suivi_measurement_family(measurement_type))
  and exists(
    select 1 from public.suivi_patient_cases c
    where c.patient_user_id=suivi_alerts.user_id
      and c.professional_user_id=(select auth.uid())
      and c.status='active'
  )
  and exists(
    select 1 from public.suivi_shares s
    where s.owner_user_id=suivi_alerts.user_id
      and s.recipient_user_id=(select auth.uid())
      and s.measurement_type=suivi_alerts.measurement_type
      and s.active=true and s.revoked_at is null and s.allow_alerts=true
  )

);

create or replace function public.queue_suivi_alert_push()
returns trigger
language plpgsql
security definer
set search_path=public,pg_temp
as $$
begin
  if not public.suivi_has_consent(
    new.user_id,public.suivi_measurement_family(new.measurement_type)
  ) then
    return new;
  end if;

  insert into public.suivi_push_outbox(alert_id,patient_user_id,recipient_user_id,measurement_type)
  values(new.id,new.user_id,new.user_id,new.measurement_type)
  on conflict(alert_id,recipient_user_id) do nothing;

  insert into public.suivi_push_outbox(alert_id,patient_user_id,recipient_user_id,measurement_type)
  select new.id,new.user_id,s.recipient_user_id,new.measurement_type
  from public.suivi_shares s
  where s.owner_user_id=new.user_id
    and s.recipient_user_id<>new.user_id
    and s.measurement_type=new.measurement_type
    and s.active=true and s.revoked_at is null
    and s.allow_alerts=true
    and public.suivi_is_verified_professional(s.recipient_user_id)
    and exists(
      select 1 from public.suivi_patient_cases c
      where c.patient_user_id=new.user_id
        and c.professional_user_id=s.recipient_user_id
        and c.status='active'
    )
  on conflict(alert_id,recipient_user_id) do nothing;

  return new;
end;
$$;
revoke all on function public.queue_suivi_alert_push() from public,anon,authenticated;

-- Les détails d'un appareil ne sont visibles qu'après le dossier initial,
-- et seulement si une famille de mesures correspondante est partagée en lecture/temps réel.
drop policy if exists suivi_user_devices_professional_shared_select on public.suivi_user_devices;
create policy suivi_user_devices_professional_shared_select on public.suivi_user_devices
for select to authenticated using(
  public.suivi_is_enabled_user((select auth.uid()))
  and public.suivi_is_verified_professional((select auth.uid()))
  and exists(
    select 1 from public.suivi_patient_cases c
    where c.patient_user_id=suivi_user_devices.user_id
      and c.professional_user_id=(select auth.uid())
      and c.status='active'
  )
  and public.suivi_device_family(device_key) is not null
  and public.suivi_has_consent(user_id,public.suivi_device_family(device_key))
  and exists(
    select 1 from public.suivi_shares s
    where s.owner_user_id=suivi_user_devices.user_id
      and s.recipient_user_id=(select auth.uid())
      and s.active=true and s.revoked_at is null
      and (s.allow_history=true or s.allow_realtime=true)
      and public.suivi_measurement_family(s.measurement_type)=public.suivi_device_family(suivi_user_devices.device_key)
  )
);

-- NAXA — retrait d'un consentement : fermeture atomique des droits et automatismes liés.

create or replace function public.suivi_cleanup_revoked_family_consent()
returns trigger
language plpgsql
security definer
set search_path=''
as $$
declare
  v_now timestamptz:=coalesce(new.revoked_at,now());
begin
  if new.granted=true and new.revoked_at is null then
    return new;
  end if;
  if old.granted is not true or old.revoked_at is not null then
    return new;
  end if;

  -- Les partages de mesure de cette famille sont fermés immédiatement.
  update public.suivi_shares s
  set active=false,revoked_at=coalesce(s.revoked_at,v_now)
  where s.owner_user_id=new.user_id
    and s.active=true and s.revoked_at is null
    and public.suivi_measurement_family(s.measurement_type)=new.family_key;

  -- Recalculer chaque relation professionnelle sans effacer le droit clinique
  -- indépendant que le patient a explicitement accordé.
  update public.suivi_care_links l
  set history_access=coalesce((
        select bool_or(s.allow_history) from public.suivi_shares s
        where s.owner_user_id=l.patient_user_id
          and s.recipient_user_id=l.professional_user_id
          and s.active=true and s.revoked_at is null
      ),false),
      realtime_access=coalesce((
        select bool_or(s.allow_realtime) from public.suivi_shares s
        where s.owner_user_id=l.patient_user_id
          and s.recipient_user_id=l.professional_user_id
          and s.active=true and s.revoked_at is null
      ),false),
      alerts_access=coalesce((
        select bool_or(s.allow_alerts) from public.suivi_shares s
        where s.owner_user_id=l.patient_user_id
          and s.recipient_user_id=l.professional_user_id
          and s.active=true and s.revoked_at is null
      ),false),
      active=(
        coalesce((select bool_or(s.allow_history) from public.suivi_shares s
          where s.owner_user_id=l.patient_user_id and s.recipient_user_id=l.professional_user_id
            and s.active=true and s.revoked_at is null),false)
        or coalesce((select bool_or(s.allow_realtime) from public.suivi_shares s
          where s.owner_user_id=l.patient_user_id and s.recipient_user_id=l.professional_user_id
            and s.active=true and s.revoked_at is null),false)
        or coalesce((select bool_or(s.allow_alerts) from public.suivi_shares s
          where s.owner_user_id=l.patient_user_id and s.recipient_user_id=l.professional_user_id
            and s.active=true and s.revoked_at is null),false)
        or l.clinical_notes_access
      ),
      revoked_at=case when (
        coalesce((select bool_or(s.allow_history) from public.suivi_shares s
          where s.owner_user_id=l.patient_user_id and s.recipient_user_id=l.professional_user_id
            and s.active=true and s.revoked_at is null),false)
        or coalesce((select bool_or(s.allow_realtime) from public.suivi_shares s
          where s.owner_user_id=l.patient_user_id and s.recipient_user_id=l.professional_user_id
            and s.active=true and s.revoked_at is null),false)
        or coalesce((select bool_or(s.allow_alerts) from public.suivi_shares s
          where s.owner_user_id=l.patient_user_id and s.recipient_user_id=l.professional_user_id
            and s.active=true and s.revoked_at is null),false)
        or l.clinical_notes_access
      ) then null else v_now end
  where l.patient_user_id=new.user_id;

  update public.suivi_user_devices
  set active=false,auto_reconnect=false,connection_state='disconnected',updated_at=v_now
  where user_id=new.user_id
    and public.suivi_device_family(device_key)=new.family_key;

  update public.suivi_measurement_schedules
  set enabled=false,updated_at=v_now
  where user_id=new.user_id
    and public.suivi_measurement_family(measurement_type)=new.family_key
    and enabled=true;

  update public.suivi_reminders
  set enabled=false,updated_at=v_now
  where user_id=new.user_id
    and public.suivi_measurement_family(measurement_type)=new.family_key
    and enabled=true;

  update public.suivi_alert_rules
  set enabled=false,updated_at=v_now
  where user_id=new.user_id
    and public.suivi_measurement_family(measurement_type)=new.family_key
    and enabled=true;

  return new;
end;
$$;

revoke all on function public.suivi_cleanup_revoked_family_consent() from public,anon,authenticated;
drop trigger if exists suivi_cleanup_revoked_family_consent on public.suivi_consents;
create trigger suivi_cleanup_revoked_family_consent
after update of granted,revoked_at on public.suivi_consents
for each row execute function public.suivi_cleanup_revoked_family_consent();

-- NAXA — visibilité professionnelle des appareils strictement liée au partage des mesures.

drop policy if exists suivi_user_devices_professional_shared_select on public.suivi_user_devices;
create policy suivi_user_devices_professional_shared_select
on public.suivi_user_devices
for select to authenticated
using(
  public.suivi_is_enabled_user((select auth.uid()))
  and public.suivi_is_verified_professional((select auth.uid()))
  and exists(
    select 1 from public.suivi_patient_cases c
    where c.patient_user_id=suivi_user_devices.user_id
      and c.professional_user_id=(select auth.uid())
      and c.status='active'
  )
  and public.suivi_device_family(device_key) is not null
  and exists(
    select 1 from public.suivi_shares s
    where s.owner_user_id=suivi_user_devices.user_id
      and s.recipient_user_id=(select auth.uid())
      and s.active=true and s.revoked_at is null
      and (s.allow_history=true or s.allow_realtime=true)
      and public.suivi_measurement_family(s.measurement_type)=public.suivi_device_family(suivi_user_devices.device_key)
      and public.suivi_has_consent(s.owner_user_id,public.suivi_device_family(suivi_user_devices.device_key))
  )
);

-- NAXA — suspension d'un compte : révocation durable des suivis entrants et sortants.

-- Un professionnel ne peut conserver un accès à un patient dont le compte est inactif,
-- même si un ancien consentement n'a pas encore été nettoyé.
create or replace function public.suivi_has_consent(p_user_id uuid,p_family text)
returns boolean
language sql
stable
security definer
set search_path=''
as $$
  select coalesce(
    p_user_id is not null
    and p_family is not null
    and exists(
      select 1 from public.profiles patient
      where patient.id=p_user_id and patient.actif=true
    )
    and exists(
      select 1 from public.suivi_consents c
      where c.user_id=p_user_id and c.family_key=p_family
        and c.granted=true and c.granted_at is not null and c.revoked_at is null
    )
    and (
      (
        p_user_id=(select auth.uid())
        and public.suivi_is_enabled_user((select auth.uid()))
      )
      or (select auth.role())='service_role'
      or (
        public.suivi_is_enabled_user((select auth.uid()))
        and public.suivi_is_verified_professional((select auth.uid()))
        and exists(
          select 1 from public.suivi_shares s
          where s.owner_user_id=p_user_id
            and s.recipient_user_id=(select auth.uid())
            and s.active=true and s.revoked_at is null
            and public.suivi_measurement_family(s.measurement_type)=p_family
        )
      )
    ),
    false
  );
$$;
revoke all on function public.suivi_has_consent(uuid,text) from public,anon;
grant execute on function public.suivi_has_consent(uuid,text) to authenticated,service_role;

create or replace function public.suivi_cleanup_suspended_account()
returns trigger
language plpgsql
security definer
set search_path=''
as $$
declare
  v_now timestamptz:=now();
begin
  if old.actif is true and new.actif is false then
    -- Le compte suspendu comme patient perd tous ses partages sortants.
    update public.suivi_shares
      set active=false,revoked_at=coalesce(revoked_at,v_now)
    where owner_user_id=new.id and (active=true or revoked_at is null);

    update public.suivi_care_links
      set active=false,history_access=false,realtime_access=false,
          alerts_access=false,clinical_notes_access=false,revoked_at=v_now
    where patient_user_id=new.id and (active=true or revoked_at is null);

    update public.suivi_user_devices
      set active=false,auto_reconnect=false,connection_state='disconnected',updated_at=v_now
    where user_id=new.id;

    update public.suivi_measurement_schedules
      set enabled=false,updated_at=v_now where user_id=new.id and enabled=true;
    update public.suivi_reminders
      set enabled=false,updated_at=v_now where user_id=new.id and enabled=true;
    update public.suivi_alert_rules
      set enabled=false,updated_at=v_now where user_id=new.id and enabled=true;

    -- Le compte suspendu comme professionnel perd les dossiers et mesures entrants.
    update public.suivi_shares
      set active=false,revoked_at=coalesce(revoked_at,v_now)
    where recipient_user_id=new.id and (active=true or revoked_at is null);

    update public.suivi_care_links
      set active=false,history_access=false,realtime_access=false,
          alerts_access=false,clinical_notes_access=false,revoked_at=v_now
    where professional_user_id=new.id and (active=true or revoked_at is null);
  end if;
  return new;
end;
$$;

revoke all on function public.suivi_cleanup_suspended_account() from public,anon,authenticated;
drop trigger if exists suivi_cleanup_suspended_account on public.profiles;
create trigger suivi_cleanup_suspended_account
after update of actif on public.profiles
for each row
when(old.actif is true and new.actif is false)
execute function public.suivi_cleanup_suspended_account();

-- NAXA — cycle de vie du dossier clinique : actif, pause, clôture.

-- Le patient conserve la lecture de son propre dossier et de sa chronologie,
-- même après révocation ou déconnexion complète du professionnel.
drop policy if exists suivi_patient_cases_patient_select on public.suivi_patient_cases;
create policy suivi_patient_cases_patient_select on public.suivi_patient_cases
for select to authenticated
using(
  patient_user_id=(select auth.uid())
  and public.suivi_is_enabled_user((select auth.uid()))
  and exists(select 1 from public.profiles p where p.id=(select auth.uid()) and p.actif=true)
);

drop policy if exists suivi_clinical_entries_patient_select on public.suivi_clinical_entries;
create policy suivi_clinical_entries_patient_select on public.suivi_clinical_entries
for select to authenticated
using(exists(
  select 1 from public.suivi_patient_cases c
  where c.id=suivi_clinical_entries.case_id
    and c.patient_user_id=(select auth.uid())
));

create or replace function public.suivi_set_patient_case_status(
  p_case_id uuid,
  p_status text
)
returns void
language plpgsql
security definer
set search_path=''
as $$
declare
  v_professional uuid:=auth.uid();
  v_current text;
begin
  if v_professional is null
     or not public.suivi_is_enabled_user(v_professional)
     or not public.suivi_is_verified_professional(v_professional) then
    raise exception 'Professionnel non autorisé';
  end if;
  if p_status not in ('active','paused','closed') then
    raise exception 'Statut de dossier invalide';
  end if;

  select c.status into v_current
  from public.suivi_patient_cases c
  join public.suivi_care_links l
    on l.patient_user_id=c.patient_user_id
   and l.professional_user_id=c.professional_user_id
  where c.id=p_case_id
    and c.professional_user_id=v_professional
    and l.active=true and l.revoked_at is null
    and l.clinical_notes_access=true
  for update of c;
  if not found then raise exception 'Dossier introuvable ou accès clinique révoqué'; end if;
  if v_current='closed' then raise exception 'Un dossier clôturé ne peut pas être réactivé'; end if;

  update public.suivi_patient_cases
  set status=p_status,updated_at=now()
  where id=p_case_id and professional_user_id=v_professional;
end;
$$;

create or replace function public.suivi_add_clinical_entry(
  p_case_id uuid,
  p_entry_type text,
  p_content text
)
returns void
language plpgsql
security definer
set search_path=''
as $$
declare
  v_professional uuid:=auth.uid();
begin
  if v_professional is null
     or not public.suivi_is_enabled_user(v_professional)
     or not public.suivi_is_verified_professional(v_professional) then
    raise exception 'Professionnel non autorisé';
  end if;
  if p_entry_type not in ('diagnosis','observation','follow_up')
     or length(trim(coalesce(p_content,''))) not between 3 and 6000 then
    raise exception 'Entrée clinique invalide';
  end if;
  if not exists(
    select 1
    from public.suivi_patient_cases c
    join public.suivi_care_links l
      on l.patient_user_id=c.patient_user_id
     and l.professional_user_id=c.professional_user_id
    where c.id=p_case_id
      and c.professional_user_id=v_professional
      and c.status='active'
      and l.active=true and l.revoked_at is null and l.clinical_notes_access=true
  ) then
    raise exception 'Le dossier est en pause, clôturé ou son accès clinique a été révoqué';
  end if;

  insert into public.suivi_clinical_entries(case_id,professional_user_id,entry_type,content)
  values(p_case_id,v_professional,p_entry_type,trim(p_content));
  if p_entry_type='diagnosis' then
    update public.suivi_patient_cases
    set initial_diagnosis=trim(p_content),updated_at=now()
    where id=p_case_id and professional_user_id=v_professional and status='active';
  end if;
end;
$$;

revoke all on function public.suivi_set_patient_case_status(uuid,text) from public,anon;
revoke all on function public.suivi_add_clinical_entry(uuid,text,text) from public,anon;
grant execute on function public.suivi_set_patient_case_status(uuid,text) to authenticated;
grant execute on function public.suivi_add_clinical_entry(uuid,text,text) to authenticated;

-- NAXA — retrait de consentement atomique : aucun partage ancien ne se réactive seul.

create or replace function public.suivi_set_family_consent(
  p_family text,
  p_granted boolean
)
returns void
language plpgsql
security definer
set search_path=''
as $$
declare
  v_patient uuid:=auth.uid();
  v_now timestamptz:=now();
begin
  if v_patient is null or not public.suivi_is_enabled_user(v_patient) then
    raise exception 'Session patient invalide';
  end if;
  if p_family is null or p_family not in ('constantes','metabolisme','activite','sommeil','bien_etre','traitements')
     or p_granted is null then
    raise exception 'Famille de consentement invalide';
  end if;

  insert into public.suivi_consents(
    user_id,family_key,granted,consent_version,granted_at,revoked_at,updated_at
  ) values(
    v_patient,p_family,p_granted,'1.0',
    case when p_granted then v_now else null end,
    case when p_granted then null else v_now end,v_now
  )
  on conflict(user_id,family_key) do update set
    granted=excluded.granted,
    consent_version=excluded.consent_version,
    granted_at=case when excluded.granted then v_now else public.suivi_consents.granted_at end,
    revoked_at=excluded.revoked_at,
    updated_at=v_now;

  if not p_granted then
    update public.suivi_shares
    set active=false,revoked_at=coalesce(revoked_at,v_now)
    where owner_user_id=v_patient
      and public.suivi_measurement_family(measurement_type)=p_family
      and (active=true or revoked_at is null);

    update public.suivi_care_links l
    set history_access=coalesce(share_rights.history_access,false),
        realtime_access=coalesce(share_rights.realtime_access,false),
        alerts_access=coalesce(share_rights.alerts_access,false),
        active=coalesce(share_rights.history_access,false)
          or coalesce(share_rights.realtime_access,false)
          or coalesce(share_rights.alerts_access,false)
          or l.clinical_notes_access,
        revoked_at=case when (
          coalesce(share_rights.history_access,false)
          or coalesce(share_rights.realtime_access,false)
          or coalesce(share_rights.alerts_access,false)
          or l.clinical_notes_access
        ) then null else v_now end
    from (
      select s.recipient_user_id,
        bool_or(s.active and s.revoked_at is null and s.allow_history) as history_access,
        bool_or(s.active and s.revoked_at is null and s.allow_realtime) as realtime_access,
        bool_or(s.active and s.revoked_at is null and s.allow_alerts) as alerts_access
      from public.suivi_shares s
      where s.owner_user_id=v_patient
      group by s.recipient_user_id
    ) share_rights
    where l.patient_user_id=v_patient
      and l.professional_user_id=share_rights.recipient_user_id;

    update public.suivi_care_links l
    set history_access=false,realtime_access=false,alerts_access=false,
        active=l.clinical_notes_access,
        revoked_at=case when l.clinical_notes_access then null else v_now end
    where l.patient_user_id=v_patient
      and not exists(
        select 1 from public.suivi_shares s
        where s.owner_user_id=v_patient and s.recipient_user_id=l.professional_user_id
          and s.active=true and s.revoked_at is null
      );
  end if;
end;
$$;

revoke all on function public.suivi_set_family_consent(text,boolean) from public,anon;
grant execute on function public.suivi_set_family_consent(text,boolean) to authenticated;

-- NAXA — séparer l'existence du diagnostic initial des droits de lecture du dossier clinique.

create or replace function public.suivi_has_active_patient_case(p_patient_user_id uuid)
returns boolean
language sql stable security definer set search_path='' as $$
  select coalesce(
    p_patient_user_id is not null
    and public.suivi_is_enabled_user((select auth.uid()))
    and public.suivi_is_verified_professional((select auth.uid()))
    and exists(
      select 1
      from public.suivi_patient_cases c
      join public.suivi_care_links l
        on l.patient_user_id=c.patient_user_id
       and l.professional_user_id=c.professional_user_id
      where c.patient_user_id=p_patient_user_id
        and c.professional_user_id=(select auth.uid())
        and c.status='active'
        and l.active=true and l.revoked_at is null
    ),
    false
  );
$$;
revoke all on function public.suivi_has_active_patient_case(uuid) from public,anon;
grant execute on function public.suivi_has_active_patient_case(uuid) to authenticated,service_role;

-- Retourne uniquement l'identifiant du patient, l'état du suivi et le booléen
-- d'autorisation clinique. Aucun diagnostic ni contenu médical n'est exposé ici.
create or replace function public.suivi_list_professional_case_states()
returns table(patient_user_id uuid,case_status text,clinical_notes_access boolean)
language sql stable security definer set search_path='' as $$
  select l.patient_user_id,c.status,l.clinical_notes_access
  from public.suivi_care_links l
  left join public.suivi_patient_cases c
    on c.patient_user_id=l.patient_user_id
   and c.professional_user_id=l.professional_user_id
  where l.professional_user_id=(select auth.uid())
    and l.active=true and l.revoked_at is null
    and public.suivi_is_enabled_user((select auth.uid()))
    and public.suivi_is_verified_professional((select auth.uid()))
    and exists(select 1 from public.profiles patient where patient.id=l.patient_user_id and patient.actif=true)
    and (
      l.clinical_notes_access=true
      or exists(
        select 1 from public.suivi_shares s
        where s.owner_user_id=l.patient_user_id
          and s.recipient_user_id=l.professional_user_id
          and s.active=true and s.revoked_at is null
      )
    );
$$;
revoke all on function public.suivi_list_professional_case_states() from public,anon;
grant execute on function public.suivi_list_professional_case_states() to authenticated;

-- Les droits de mesure/alerte restent indépendants du droit de lire les notes cliniques.
drop policy if exists suivi_measurements_owner_select on public.suivi_measurements;
create policy suivi_measurements_owner_select on public.suivi_measurements
for select to authenticated using(
  (user_id=(select auth.uid()) and public.suivi_is_enabled_user((select auth.uid())))
  or (
    public.suivi_is_enabled_user((select auth.uid()))
    and public.suivi_is_verified_professional((select auth.uid()))
    and public.suivi_has_active_patient_case(user_id)
    and public.suivi_has_consent(user_id,public.suivi_measurement_family(measurement_type))
    and exists(
      select 1 from public.suivi_shares s
      where s.owner_user_id=suivi_measurements.user_id
        and s.recipient_user_id=(select auth.uid())
        and s.measurement_type=suivi_measurements.measurement_type
        and s.active=true and s.revoked_at is null
        and (
          (s.allow_history=true and suivi_measurements.measured_at<=s.granted_at)
          or (s.allow_realtime=true and s.realtime_from_at is not null
            and suivi_measurements.measured_at>=s.realtime_from_at
            and suivi_measurements.received_at>=s.realtime_from_at)
        )
    )
  )
);

drop policy if exists suivi_alerts_recipient_shared_select on public.suivi_alerts;
create policy suivi_alerts_recipient_shared_select on public.suivi_alerts
for select to authenticated using(
  public.suivi_is_enabled_user((select auth.uid()))
  and public.suivi_is_verified_professional((select auth.uid()))
  and public.suivi_has_active_patient_case(user_id)
  and public.suivi_has_consent(user_id,public.suivi_measurement_family(measurement_type))
  and exists(
    select 1 from public.suivi_shares s
    where s.owner_user_id=suivi_alerts.user_id
      and s.recipient_user_id=(select auth.uid())
      and s.measurement_type=suivi_alerts.measurement_type
      and s.active=true and s.revoked_at is null and s.allow_alerts=true
  )

);

drop policy if exists suivi_user_devices_professional_shared_select on public.suivi_user_devices;
create policy suivi_user_devices_professional_shared_select on public.suivi_user_devices
for select to authenticated using(
  public.suivi_is_enabled_user((select auth.uid()))
  and public.suivi_is_verified_professional((select auth.uid()))
  and public.suivi_has_active_patient_case(user_id)
  and public.suivi_device_family(device_key) is not null
  and public.suivi_has_consent(user_id,public.suivi_device_family(device_key))
  and exists(
    select 1 from public.suivi_shares s
    where s.owner_user_id=suivi_user_devices.user_id
      and s.recipient_user_id=(select auth.uid())
      and s.active=true and s.revoked_at is null
      and (s.allow_history=true or s.allow_realtime=true)
      and public.suivi_measurement_family(s.measurement_type)=public.suivi_device_family(suivi_user_devices.device_key)
  )
);

-- NAXA — allow the Android/PWA standard indoor-bike speed metric already present in the UI catalog.


alter table public.suivi_measurements
  drop constraint if exists suivi_measurements_measurement_type_check;
alter table public.suivi_measurements
  add constraint suivi_measurements_measurement_type_check check (measurement_type in (
    'tension_systolique','tension_diastolique','tension_arterielle_moyenne','frequence_cardiaque','temperature','saturation_oxygene',
    'glycemie','poids','taille','imc','frequence_respiratoire','cholesterol_total','sommeil_heures',
    'pas_jour','activite_minutes','hydratation_ml','douleur_score','humeur_score','cycle_jour',
    'medicament_pris','symptome_note','debit_expiratoire','ecg_note','masse_grasse','masse_musculaire',
    'masse_osseuse','cetonemie','acide_urique','cholesterol_hdl','cholesterol_ldl','capacite_vitale',
    'vitesse_course','vitesse_cyclisme','cadence_course','longueur_foulee','pourcentage_musculaire',
    'masse_maigre','masse_maigre_molle','masse_eau_corporelle','metabolisme_basal'
  ));

alter table public.suivi_reminders
  drop constraint if exists suivi_reminders_measurement_type_check;
alter table public.suivi_reminders
  add constraint suivi_reminders_measurement_type_check check (measurement_type in (
    'tension_systolique','tension_diastolique','tension_arterielle_moyenne','frequence_cardiaque','temperature','saturation_oxygene',
    'glycemie','poids','taille','imc','frequence_respiratoire','cholesterol_total','sommeil_heures',
    'pas_jour','activite_minutes','hydratation_ml','douleur_score','humeur_score','cycle_jour',
    'medicament_pris','symptome_note','debit_expiratoire','ecg_note','masse_grasse','masse_musculaire',
    'masse_osseuse','cetonemie','acide_urique','cholesterol_hdl','cholesterol_ldl','capacite_vitale',
    'vitesse_course','vitesse_cyclisme','cadence_course','longueur_foulee','pourcentage_musculaire',
    'masse_maigre','masse_maigre_molle','masse_eau_corporelle','metabolisme_basal'
  ));

alter table public.suivi_alert_rules
  drop constraint if exists suivi_alert_rules_measurement_type_check;
alter table public.suivi_alert_rules
  add constraint suivi_alert_rules_measurement_type_check check (measurement_type in (
    'tension_systolique','tension_diastolique','tension_arterielle_moyenne','frequence_cardiaque','temperature','saturation_oxygene',
    'glycemie','poids','taille','imc','frequence_respiratoire','cholesterol_total','sommeil_heures',
    'pas_jour','activite_minutes','hydratation_ml','douleur_score','humeur_score','cycle_jour',
    'debit_expiratoire','ecg_note','masse_grasse','masse_musculaire','masse_osseuse','cetonemie',
    'acide_urique','cholesterol_hdl','cholesterol_ldl','capacite_vitale','vitesse_course','vitesse_cyclisme',
    'cadence_course','longueur_foulee','pourcentage_musculaire','masse_maigre','masse_maigre_molle',
    'masse_eau_corporelle','metabolisme_basal'
  ));

create or replace function public.suivi_measurement_family(p_type text)
returns text language sql immutable set search_path=public,pg_temp as $$
  select case
    when p_type in ('tension_systolique','tension_diastolique','tension_arterielle_moyenne','frequence_cardiaque','temperature','saturation_oxygene','frequence_respiratoire','debit_expiratoire','ecg_note','capacite_vitale') then 'constantes'
    when p_type in ('glycemie','poids','taille','imc','cholesterol_total','masse_grasse','masse_musculaire','masse_osseuse','cetonemie','acide_urique','cholesterol_hdl','cholesterol_ldl','pourcentage_musculaire','masse_maigre','masse_maigre_molle','masse_eau_corporelle','metabolisme_basal') then 'metabolisme'
    when p_type in ('pas_jour','activite_minutes','hydratation_ml','vitesse_course','vitesse_cyclisme','cadence_course','longueur_foulee') then 'activite'
    when p_type='sommeil_heures' then 'sommeil'
    when p_type in ('douleur_score','humeur_score','cycle_jour','symptome_note') then 'bien_etre'
    when p_type='medicament_pris' then 'traitements'
    else null end;
$$;
revoke all on function public.suivi_measurement_family(text) from public,anon;
grant execute on function public.suivi_measurement_family(text) to authenticated;

comment on function public.suivi_measurement_family(text) is
  'Classe les types de mesure de suivi dans leur famille de consentement, sans interprétation clinique.';


revoke all on public.suivi_clinical_entries,public.suivi_patient_cases,public.suivi_push_outbox,public.suivi_care_links,public.suivi_measurement_schedules from public,anon;
revoke insert,update,delete,truncate,references,trigger on public.suivi_clinical_entries,public.suivi_patient_cases,public.suivi_care_links from authenticated;
revoke truncate,references,trigger on public.suivi_measurement_schedules from authenticated;
do $$begin
if exists(select 1 from pg_class where relnamespace='public'::regnamespace and relname in ('suivi_clinical_entries','suivi_patient_cases','suivi_push_outbox','suivi_care_links','suivi_measurement_schedules') and not relrowsecurity) then raise exception 'RLS missing';end if;
end$$;