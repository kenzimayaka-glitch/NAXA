set local lock_timeout='1500ms';
do $$ begin if not exists (select 1 from public.pharmacies where slug='mayaka-pilote-jia' and est_demo and not actif and not visible_recherche) then raise exception 'Dedicated pilot not in expected state'; end if; end $$;
create policy naxa_jia_pilot_anon_read on public.pharmacies as restrictive for select to anon using (slug is distinct from 'mayaka-pilote-jia');
create policy naxa_jia_pilot_member_read on public.pharmacies as restrictive for select to authenticated using (slug is distinct from 'mayaka-pilote-jia' or (select private.is_admin()) or public.naxa_scope_allows((select auth.uid()),id,'PHARMACIE'));
