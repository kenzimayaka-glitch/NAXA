begin;
create table public.tv_stage (
 room uuid not null references public.tv_catalog(id) on delete cascade,
 viewer uuid not null default auth.uid(),
 state text not null default 'waiting' check(state in ('waiting','live','closed')),
 seat smallint check(seat between 1 and 3),
 requested_at timestamptz not null default now(),
 primary key(room,viewer),
 unique(room,seat),
 check((state='live')=(seat is not null))
);
alter table public.tv_stage enable row level security;
revoke all on public.tv_stage from public,anon,authenticated;
grant select,delete,insert(room) on public.tv_stage to authenticated;
grant select(id) on public.tv_catalog to authenticated;
create policy own_request on public.tv_stage for insert to authenticated
with check(viewer=auth.uid() and exists(select 1 from public.tv_catalog where id=room and kind='tv'));
create policy withdraw on public.tv_stage for delete to authenticated using(viewer=auth.uid());
create policy personal_queue on public.tv_stage for select to authenticated using(viewer=auth.uid());
-- My NAXA authorizes the operator server-side. Never expose service_role to clients.
grant select,update(state,seat) on public.tv_stage to service_role;
create table public.tv_favorites(
 viewer uuid default auth.uid(),
 programme uuid references public.tv_catalog(id) on delete cascade,
 primary key(viewer,programme)
);
alter table public.tv_favorites enable row level security;
revoke all on public.tv_favorites from public,anon,authenticated;
grant select,delete,insert(programme) on public.tv_favorites to authenticated;
create policy personal on public.tv_favorites for all to authenticated
using(viewer=auth.uid()) with check(viewer=auth.uid() and exists(select 1 from public.tv_catalog where id=programme));
commit;