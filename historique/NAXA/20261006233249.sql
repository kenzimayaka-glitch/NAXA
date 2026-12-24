drop policy if exists profiles_promoteur_children on public.profiles;
drop policy if exists profiles_self on public.profiles;
drop policy if exists profiles_admin_update on public.profiles;
drop policy if exists profiles_promoteur_update_children on public.profiles;
create policy profiles_select on public.profiles for select to public
using ((id=(select auth.uid())) or (parent_profile_id=(select auth.uid())) or private.is_admin());
create policy profiles_update on public.profiles for update to public
using (private.is_admin() or ((parent_profile_id=(select auth.uid())) and private.is_promoteur()))
with check (private.is_admin() or ((parent_profile_id=(select auth.uid())) and role='caisse'::role_type and pharmacie_id=private.my_pharmacie()));