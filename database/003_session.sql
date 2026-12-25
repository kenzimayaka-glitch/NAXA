create function public.collect_access_check(s uuid) returns boolean
language sql stable security definer set search_path='' as $$
 select auth.uid() is not null and private.collect_allowed(s)
$$;
revoke all on function public.collect_access_check(uuid) from public,anon;
grant execute on function public.collect_access_check(uuid) to authenticated;
