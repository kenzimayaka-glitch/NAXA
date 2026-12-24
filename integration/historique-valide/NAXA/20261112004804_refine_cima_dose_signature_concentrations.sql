create or replace function private.cima_dose_signature(p_text text)
returns text
language sql
immutable
parallel safe
set search_path = pg_catalog, extensions
as $$
  select string_agg(
    regexp_replace(
      regexp_replace(
        replace(lower((m.parts)[1]), ',', '.'),
        'microgrammes?|mcg|µg|μg', 'ug', 'g'
      ),
      '[[:space:]]+', '', 'g'
    ),
    '|' order by m.ord
  )
  from regexp_matches(
    extensions.unaccent(coalesce(p_text, '')),
    '([0-9]+([.,][0-9]+)?[[:space:]]*(microgrammes?|mcg|µg|μg|ug|mg|g|ml|ui|%)([[:space:]]*/[[:space:]]*([0-9]+([.,][0-9]+)?[[:space:]]*)?(ml|g|h|heures?))?)',
    'gi'
  ) with ordinality as m(parts, ord);
$$;
revoke all on function private.cima_dose_signature(text) from public, anon, authenticated;