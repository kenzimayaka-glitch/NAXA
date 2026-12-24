drop view if exists public.profile_privileges;
create view public.profile_privileges with (security_invoker=true) as
select id,profile_id,privilege_code,granted_by,granted_at,revoked_at
from public.naxa_profile_privileges;
revoke all on public.profile_privileges from anon,authenticated;
grant select on public.profile_privileges to authenticated;