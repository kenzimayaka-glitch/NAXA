set local lock_timeout = '3s';
-- The authenticated HTTP entry points check both accounting RPC permissions.
-- Repeat the mutable office, assignment and writing-right checks at the write
-- boundary, where auth.uid() is not the end user because these RPCs are service-only.
create or replace function private.compta_can_mutate_closure_at_active_office(p_acteur uuid,p_pharmacie uuid)
returns boolean
language sql stable
set search_path = ''
as $function$
  select exists (
    select 1
    from public.profiles p
    join public.pharmacies ph on ph.id=p_pharmacie and ph.actif is true
    join public.naxa_profile_active_roles r on r.profile_id=p.id
      and r.pharmacie_id=ph.id and r.role_code='comptable'
    join public.naxa_professional_assignments a on a.profile_id=p.id
      and a.pharmacie_id=ph.id and a.role_code='comptable' and a.statut='active'
      and a.commence_at<=now() and (a.expire_at is null or a.expire_at>now())
    join public.compta_droits_ecriture d on d.comptable_id=p.id
      and d.pharmacie_id=ph.id and d.autorise is true
    where p.id=p_acteur and p.actif is true
      and private.naxa_scope_allows(p.id,ph.id,'PHARMACIE') is true
  )
$function$;
revoke all on function private.compta_can_mutate_closure_at_active_office(uuid,uuid)
  from public,anon,authenticated,service_role;

-- Change only the obsolete profile home-site predicate. Signatures, service
-- checks, permissions, references, content and audit rules remain intact.
do $patch$
declare
  signature text;
  target regprocedure;
  before_def text;
  is_definer boolean;
  old_guard constant text := $old$if not exists (
    select 1 from public.profiles p
    where p.id = p_acteur and p.actif is true and p.pharmacie_id = p_pharmacie
  ) then$old$;
  new_guard constant text := $new$if not private.compta_can_mutate_closure_at_active_office(p_acteur,p_pharmacie) then$new$;
begin
  foreach signature in array array[
    'public.compta_ouvrir_periode(uuid,date,date,uuid)',
    'public.compta_enregistrer_controle_cloture(uuid,uuid,text,text,text,text,uuid)',
    'public.compta_cloturer_periode(uuid,uuid,uuid)'
  ] loop
    target := to_regprocedure(signature);
    if target is null then raise exception 'Canonical closure RPC missing: %', signature; end if;
    select p.prosecdef, pg_get_functiondef(p.oid) into is_definer,before_def
      from pg_catalog.pg_proc p where p.oid=target;
    if not is_definer
       or has_function_privilege('anon',target,'EXECUTE')
       or has_function_privilege('authenticated',target,'EXECUTE')
       or not has_function_privilege('service_role',target,'EXECUTE')
       or strpos(before_def,'request.jwt.claim.role')=0
       or strpos(before_def,'''service_role''')=0 then
      raise exception 'Canonical closure service-only boundary changed: %',signature;
    end if;
    if cardinality(string_to_array(before_def,old_guard))=1
       and cardinality(string_to_array(before_def,new_guard))=2 then
      continue;
    end if;
    if cardinality(string_to_array(before_def,old_guard))<>2
       or strpos(before_def,new_guard)<>0 then
      raise exception 'Canonical closure office guard changed: %',signature;
    end if;
    execute replace(before_def,old_guard,new_guard);
  end loop;
end $patch$;

