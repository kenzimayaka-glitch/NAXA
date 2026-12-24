create function public.naxa_select_active_role(p_role_code text,p_pharmacie_id uuid,p_partner_id uuid)
returns boolean
language plpgsql
security invoker
set search_path=''
as $compat$
begin
  if auth.uid() is null then
    raise exception 'Connexion requise' using errcode='42501';
  end if;
  if p_role_code is distinct from 'client' or p_pharmacie_id is not null or p_partner_id is not null then
    raise exception 'Ce raccordement est réservé à l’espace Client sans périmètre' using errcode='42501';
  end if;
  return public.naxa_select_active_role(p_role_code,p_pharmacie_id);
end;
$compat$;
revoke execute on function public.naxa_select_active_role(text,uuid,uuid) from public, anon;
grant execute on function public.naxa_select_active_role(text,uuid,uuid) to authenticated;
notify pgrst, 'reload schema';