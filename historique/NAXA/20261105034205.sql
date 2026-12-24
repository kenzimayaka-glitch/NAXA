begin;
revoke all on function public.can_manage_profile(uuid) from public, anon;
grant execute on function public.can_manage_profile(uuid) to authenticated, service_role;
commit;