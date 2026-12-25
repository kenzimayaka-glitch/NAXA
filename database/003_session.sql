create function public.logistics_access_check(s uuid) returns boolean
language sql stable security definer set search_path='' as $$
 select auth.uid() is not null and private.logistics_allowed(s)
$$;
revoke all on function public.logistics_access_check(uuid) from public,anon;
grant execute on function public.logistics_access_check(uuid) to authenticated;
