begin;
create or replace function public.naxa_scope_allows(
  p_profile uuid,
  p_pharmacie uuid,
  p_scope text default 'PHARMACIE'
)
returns boolean
language sql
stable
security definer
set search_path=''
as $function$
  select private.naxa_scope_allows(p_profile,p_pharmacie,p_scope)
$function$;
revoke all on function public.naxa_scope_allows(uuid,uuid,text) from public,anon;
grant execute on function public.naxa_scope_allows(uuid,uuid,text) to authenticated,service_role;
comment on function public.naxa_scope_allows(uuid,uuid,text) is
  'Façade RBAC publique alignée sur le helper privé : les autorisations pharmacie et POSTE_CAISSE suivent le poste actif et les affectations professionnelles valides.';
commit;