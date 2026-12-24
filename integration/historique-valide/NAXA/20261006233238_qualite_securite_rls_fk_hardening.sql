-- RLS init-plan fixes
drop policy if exists profiles_promoteur_children on public.profiles;
create policy profiles_promoteur_children on public.profiles for select to public
using ((parent_profile_id = (select auth.uid())) and private.is_promoteur());
drop policy if exists profiles_self on public.profiles;
create policy profiles_self on public.profiles for select to public
using ((id = (select auth.uid())) or private.is_admin() or (parent_profile_id = (select auth.uid())));
drop policy if exists profiles_promoteur_update_children on public.profiles;
create policy profiles_promoteur_update_children on public.profiles for update to public
using ((parent_profile_id = (select auth.uid())) and private.is_promoteur())
with check ((parent_profile_id = (select auth.uid())) and role = 'caisse'::role_type and pharmacie_id = private.my_pharmacie());

drop policy if exists tickets_support_acces on public.tickets_support;
create policy tickets_support_acces on public.tickets_support for select to public
using ((select private.is_admin()) or (auteur_profile_id = (select auth.uid())) or (pharmacie_id = (select private.my_pharmacie())));

drop policy if exists messages_support_acces on public.messages_support;
create policy messages_support_acces on public.messages_support for select to public
using ((select private.is_admin()) or exists (
  select 1 from public.tickets_support t
  where t.id=messages_support.ticket_id
    and ((t.auteur_profile_id = (select auth.uid())) or (t.pharmacie_id = (select private.my_pharmacie())))
));

-- Consolidate permissive policies without changing the intended access semantics
drop policy if exists dico_admin on public.dictionnaire;
drop policy if exists dico_lecture on public.dictionnaire;
drop policy if exists dictionnaire_read on public.dictionnaire;
drop policy if exists dictionnaire_write on public.dictionnaire;
create policy dictionnaire_read on public.dictionnaire for select to public using (true);
create policy dictionnaire_admin_insert on public.dictionnaire for insert to public with check (private.is_admin());
create policy dictionnaire_admin_update on public.dictionnaire for update to public using (private.is_admin()) with check (private.is_admin());
create policy dictionnaire_admin_delete on public.dictionnaire for delete to public using (private.is_admin());

drop policy if exists pharmacies_admin on public.pharmacies;
drop policy if exists pharmacies_read on public.pharmacies;
create policy pharmacies_read on public.pharmacies for select to public using (actif or private.is_admin());
create policy pharmacies_admin_insert on public.pharmacies for insert to public with check (private.is_admin());
create policy pharmacies_admin_update on public.pharmacies for update to public using (private.is_admin()) with check (private.is_admin());
create policy pharmacies_admin_delete on public.pharmacies for delete to public using (private.is_admin());

drop policy if exists profiles_admin on public.profiles;
create policy profiles_admin_insert on public.profiles for insert to public with check (private.is_admin());
create policy profiles_admin_update on public.profiles for update to public using (private.is_admin()) with check (private.is_admin());
create policy profiles_admin_delete on public.profiles for delete to public using (private.is_admin());

drop policy if exists stocks_read on public.stocks;
drop policy if exists stocks_write on public.stocks;
create policy stocks_read on public.stocks for select to public
using ((exists(select 1 from public.pharmacies ph where ph.id=stocks.pharmacie_id and ph.actif))
       or pharmacie_id=private.my_pharmacie() or private.is_admin());
create policy stocks_write_insert on public.stocks for insert to public
with check (pharmacie_id=private.my_pharmacie() or private.is_admin());
create policy stocks_write_update on public.stocks for update to public
using (pharmacie_id=private.my_pharmacie() or private.is_admin())
with check (pharmacie_id=private.my_pharmacie() or private.is_admin());
create policy stocks_write_delete on public.stocks for delete to public
using (pharmacie_id=private.my_pharmacie() or private.is_admin());

-- FK covering indexes
create index if not exists abonnement_paiements_abonnement_id_idx on public.abonnement_paiements(abonnement_id);
create index if not exists abonnement_paiements_enregistre_par_idx on public.abonnement_paiements(enregistre_par);
create index if not exists abonnement_paiements_pharmacie_id_idx on public.abonnement_paiements(pharmacie_id);
create index if not exists abonnements_reactive_par_idx on public.abonnements(reactive_par);
create index if not exists alertes_pharmacie_id_idx on public.alertes(pharmacie_id);
create index if not exists evenements_pharmacie_id_idx on public.evenements(pharmacie_id);
create index if not exists evenements_produit_id_idx on public.evenements(produit_id);
create index if not exists messages_support_ticket_id_idx on public.messages_support(ticket_id);
create index if not exists naxa_architecture_privileges_privilege_code_idx on public.naxa_architecture_privileges(privilege_code);
create index if not exists naxa_custom_role_privileges_privilege_code_idx on public.naxa_custom_role_privileges(privilege_code);
create index if not exists naxa_custom_roles_created_by_idx on public.naxa_custom_roles(created_by);
create index if not exists naxa_profile_privileges_granted_by_idx on public.naxa_profile_privileges(granted_by);
create index if not exists naxa_profile_privileges_privilege_code_idx on public.naxa_profile_privileges(privilege_code);
create index if not exists pharmacie_architectures_assigned_by_idx on public.pharmacie_architectures(assigned_by);
create index if not exists rapports_pharmacie_id_idx on public.rapports(pharmacie_id);
create index if not exists stocks_lots_produit_id_idx on public.stocks_lots(produit_id);
create index if not exists tickets_support_pharmacie_id_idx on public.tickets_support(pharmacie_id);