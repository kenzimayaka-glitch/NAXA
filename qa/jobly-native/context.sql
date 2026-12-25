-- Isolated client and role data only. No real dispensing, appointments or email.
create table public.exam_staff_assignments (id uuid primary key default gen_random_uuid(), user_id uuid, center_id uuid, role_key text, active_role boolean, is_active boolean, revoked_at timestamptz);
create table public.partner_members(user_id uuid,partner_id uuid);
create table public.exam_centers(id uuid primary key default gen_random_uuid(),status text,reader uuid);
alter table public.exam_staff_assignments enable row level security;
alter table public.partner_members enable row level security;
alter table public.exam_centers enable row level security;
create policy assignments_self on public.exam_staff_assignments for select to authenticated using (user_id=(select auth.uid()));
create policy partners_self on public.partner_members for select to authenticated using (user_id=(select auth.uid()));
create policy centers_self on public.exam_centers for select to authenticated using (reader=(select auth.uid()));
grant all on public.exam_staff_assignments,public.partner_members,public.exam_centers to service_role;
grant select on public.exam_staff_assignments,public.partner_members,public.exam_centers to authenticated;
notify pgrst,'reload schema';
