create function public.btp_access_check(s uuid) returns boolean
language sql stable security definer set search_path='' as $$
 select auth.uid() is not null and private.btp_allowed(s)
$$;
revoke all on function public.btp_access_check(uuid) from public,anon;
grant execute on function public.btp_access_check(uuid) to authenticated;
