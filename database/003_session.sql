create function public.finance_access_check(s uuid) returns boolean
language sql stable security definer set search_path='' as $$
 select auth.uid() is not null and private.finance_allowed(s)
$$;
revoke all on function public.finance_access_check(uuid) from public,anon;
grant execute on function public.finance_access_check(uuid) to authenticated;
