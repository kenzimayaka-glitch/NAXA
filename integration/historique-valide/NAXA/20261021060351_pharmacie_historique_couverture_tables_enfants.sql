
do $block$
declare r record;
begin
  for r in
    with recursive covered(relid) as (
      select c.oid
      from pg_class c
      join pg_namespace n on n.oid=c.relnamespace
      where n.nspname='public' and c.relkind='r'
        and (c.relname='pharmacies' or exists (
          select 1 from pg_attribute a
          where a.attrelid=c.oid and a.attname='pharmacie_id'
            and a.attnum>0 and not a.attisdropped
        ))
      union
      select fk.conrelid
      from pg_constraint fk
      join covered p on fk.confrelid=p.relid
      join pg_class child on child.oid=fk.conrelid and child.relkind='r'
      join pg_namespace ns on ns.oid=child.relnamespace and ns.nspname='public'
      where fk.contype='f'
    )
    select n.nspname as schema_name, c.relname as table_name
    from covered cv
    join pg_class c on c.oid=cv.relid
    join pg_namespace n on n.oid=c.relnamespace
    where c.relname <> 'pharmacie_donnees_historique'
      and c.relname not in ('caisse_security_credentials','caisse_security_challenges','caisse_decaissement_auth_grants')
  loop
    execute format('drop trigger if exists naxa_capture_pharmacie_history on %I.%I',
      r.schema_name, r.table_name);
    execute format(
      'create trigger naxa_capture_pharmacie_history after insert or update or delete on %I.%I for each row execute function public.capture_pharmacie_row_history()',
      r.schema_name, r.table_name
    );
  end loop;
end;
$block$;
