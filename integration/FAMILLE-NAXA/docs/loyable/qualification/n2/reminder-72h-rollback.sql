begin;
create temporary table ly_auth_orgs as select i id,i<>5 active from generate_series(1,6)i;
create temporary table ly_bill_subscription as select id org_id,now()+case id when 1 then interval '72 hours' when 2 then interval '72 hours 1 second' when 3 then interval '0' else interval '1 hour' end valid_until,id=4 administratively_suspended,2 room_count,'legacy'::text paid_plan,'monthly'::text cadence,false annual_eligible from pg_temp.ly_auth_orgs;
create temporary table ly_bill_reminder(org_id int,deadline timestamptz,rooms int,amount bigint,state text default 'prepared',primary key(org_id,deadline));
create function pg_temp.check_72h() returns integer language plpgsql as $test$
declare n integer;
begin
 update pg_temp.ly_bill_reminder r set state='cancelled' where r.state in ('prepared','sent') and not exists(select 1 from pg_temp.ly_bill_subscription s join pg_temp.ly_auth_orgs o on o.id=s.org_id where s.org_id=r.org_id and o.active and not s.administratively_suspended and s.valid_until=r.deadline and s.valid_until>now());
 insert into pg_temp.ly_bill_reminder(org_id,deadline,rooms,amount) select s.org_id,s.valid_until,s.room_count,public.ly_bill_plan_amount(s.paid_plan,greatest(s.room_count,1),case when s.cadence='annual' and s.annual_eligible then 'annual' else 'monthly' end,s.annual_eligible)*case when s.room_count=0 then 0 else 1 end from pg_temp.ly_bill_subscription s join pg_temp.ly_auth_orgs o on o.id=s.org_id where o.active and s.valid_until>now() and s.valid_until<=now()+interval '72 hours' and not s.administratively_suspended on conflict(org_id,deadline) do update set state='prepared',rooms=excluded.rooms,amount=excluded.amount where ly_bill_reminder.state='cancelled';
 get diagnostics n=row_count;return n;
end$test$;
do $$
begin
 if (select prosrc from pg_proc where oid='public.ly_bill_prepare_reminders()'::regprocedure) is distinct from $src$
declare n integer;
begin
 update public.ly_bill_reminder r set state='cancelled' where r.state in ('prepared','sent') and not exists(select 1 from public.ly_bill_subscription s join public.ly_auth_orgs o on o.id=s.org_id where s.org_id=r.org_id and o.active and not s.administratively_suspended and s.valid_until=r.deadline and s.valid_until>now());
 insert into public.ly_bill_reminder(org_id,deadline,rooms,amount) select s.org_id,s.valid_until,s.room_count,public.ly_bill_plan_amount(s.paid_plan,greatest(s.room_count,1),case when s.cadence='annual' and s.annual_eligible then 'annual' else 'monthly' end,s.annual_eligible)*case when s.room_count=0 then 0 else 1 end from public.ly_bill_subscription s join public.ly_auth_orgs o on o.id=s.org_id where o.active and s.valid_until>now() and s.valid_until<=now()+interval '72 hours' and not s.administratively_suspended on conflict(org_id,deadline) do update set state='prepared',rooms=excluded.rooms,amount=excluded.amount where ly_bill_reminder.state='cancelled';
 get diagnostics n=row_count;return n;
end$src$ then raise exception 'Source changed';end if;
 if pg_temp.check_72h()<>2 then raise exception 'Boundary';end if;
 if (select array_agg(org_id order by org_id) from pg_temp.ly_bill_reminder where amount=2000) is distinct from array[1,6] then raise exception 'Recipients';end if;
 if pg_temp.check_72h()<>0 then raise exception 'Duplicate';end if;
 update pg_temp.ly_bill_subscription set valid_until=now()+interval '30 days' where org_id=1;
 perform pg_temp.check_72h();
 if not exists(select from pg_temp.ly_bill_reminder where org_id=1 and state='cancelled') then raise exception 'Renewal';end if;
end $$;
select state,count(*) from pg_temp.ly_bill_reminder group by state;
rollback;
