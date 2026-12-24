
create table if not exists public.pharmacie_donnees_historique (
  historique_id bigint generated always as identity primary key,
  pharmacie_id uuid,
  table_source text not null,
  operation text not null check (operation in ('INSERT','UPDATE','DELETE')),
  cle_source jsonb not null default '{}'::jsonb,
  ancienne_ligne jsonb,
  nouvelle_ligne jsonb,
  acteur_id uuid,
  transaction_id bigint not null default txid_current(),
  horodatage timestamptz not null default clock_timestamp()
);

comment on table public.pharmacie_donnees_historique is
'Journal technique append-only des changements sur les données liées aux pharmacies. Accès réservé au rôle serveur; ne remplace pas les sauvegardes indépendantes.';

alter table public.pharmacie_donnees_historique enable row level security;
revoke all on table public.pharmacie_donnees_historique from anon, authenticated;
revoke all on sequence public.pharmacie_donnees_historique_historique_id_seq from anon, authenticated;

create or replace function public.capture_pharmacie_row_history()
returns trigger
language plpgsql
security definer
set search_path = pg_catalog, public
as $function$
declare
  v_old jsonb;
  v_new jsonb;
  v_row jsonb;
  v_pharmacie_id uuid;
  v_pk jsonb := '{}'::jsonb;
  v_pk_col text;
begin
  if TG_OP <> 'INSERT' then v_old := to_jsonb(OLD); end if;
  if TG_OP <> 'DELETE' then v_new := to_jsonb(NEW); end if;
  v_row := coalesce(v_new, v_old);

  if TG_TABLE_NAME = 'pharmacies' then
    v_pharmacie_id := nullif(v_row->>'id','')::uuid;
  else
    v_pharmacie_id := nullif(v_row->>'pharmacie_id','')::uuid;
  end if;

  select a.attname into v_pk_col
  from pg_catalog.pg_index i
  join pg_catalog.pg_attribute a
    on a.attrelid = i.indrelid and a.attnum = i.indkey[0]
  where i.indrelid = TG_RELID and i.indisprimary
  order by a.attnum
  limit 1;

  if v_pk_col is not null then
    v_pk := jsonb_build_object(v_pk_col, v_row->v_pk_col);
  else
    v_pk := jsonb_build_object('row', v_row);
  end if;

  insert into public.pharmacie_donnees_historique
    (pharmacie_id, table_source, operation, cle_source, ancienne_ligne, nouvelle_ligne, acteur_id)
  values
    (v_pharmacie_id, TG_TABLE_SCHEMA || '.' || TG_TABLE_NAME, TG_OP, v_pk,
     v_old, v_new, auth.uid());

  if TG_OP = 'DELETE' then return OLD; else return NEW; end if;
end;
$function$;

revoke all on function public.capture_pharmacie_row_history() from public, anon, authenticated;

do $block$
declare r record;
begin
  for r in
    select c.table_schema, c.table_name
    from information_schema.columns c
    join information_schema.tables t
      on t.table_schema = c.table_schema and t.table_name = c.table_name
    where c.table_schema = 'public'
      and t.table_type = 'BASE TABLE'
      and (c.column_name = 'pharmacie_id' or c.table_name = 'pharmacies')
      and c.table_name <> 'pharmacie_donnees_historique'
  loop
    execute format('drop trigger if exists naxa_capture_pharmacie_history on %I.%I',
                   r.table_schema, r.table_name);
    execute format(
      'create trigger naxa_capture_pharmacie_history after insert or update or delete on %I.%I for each row execute function public.capture_pharmacie_row_history()',
      r.table_schema, r.table_name
    );
  end loop;
end;
$block$;

create index if not exists pharmacie_donnees_historique_pharmacie_date_idx
  on public.pharmacie_donnees_historique (pharmacie_id, horodatage desc);
create index if not exists pharmacie_donnees_historique_source_date_idx
  on public.pharmacie_donnees_historique (table_source, horodatage desc);
