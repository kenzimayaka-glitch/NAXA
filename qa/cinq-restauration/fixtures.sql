-- Isolated workspace: roles, employee directory, availability and time
-- boundaries are fixtures. Stock transitions and awards are real SQL.
create schema auth;
create schema grillad_private;
create function auth.uid() returns uuid language sql as $$select id from public.zp_members limit 1$$;
create function grillad_private.scope(uuid,uuid) returns text language sql as $$select 'owner'::text$$;
create function grillad_private.connect_active(uuid) returns boolean language sql as $$select true$$;
create function grillad_private.planned_employee(uuid,uuid,uuid) returns boolean language sql as $$select $3 is not null$$;
create function grillad_private.service_boundary(uuid,uuid,date) returns timestamptz language sql as $$select $3::timestamp at time zone 'Africa/Douala'$$;
create table grillad_private.cash(id uuid,org uuid,site uuid,closed_at timestamptz);
create table grillad_private.items(id uuid primary key,org uuid,site uuid,active boolean,price bigint,prepared bigint,sold bigint,connect_reserved bigint check(connect_reserved>=0));
create table grillad_private.connect_orders(id uuid primary key,link uuid,org uuid,site uuid,total bigint,status text,updated_at timestamptz);
create table grillad_private.connect_lines(order_id uuid,org uuid,site uuid,item uuid,qty bigint,price bigint,cost bigint);
create table grillad_private.connect_history(order_id uuid,event uuid,actor uuid,status text,request jsonb,primary key(order_id,event));
create table grillad_private.team_bonus_versions(org uuid,site uuid,month_start date,revision int,pool bigint,employees uuid[],changed_by uuid,changed_at timestamptz,primary key(org,site,month_start,revision));
create table grillad_private.payroll_awards(org uuid,site uuid,employee uuid,kind text,period_start date,period_end date,amount bigint,evidence jsonb,event uuid,approved_by uuid,approved_at timestamptz,unique(org,site,event));
create table grillad_private.compensation_rule_versions(org uuid,site uuid,employee uuid,revision int,effective_from date,changed_at timestamptz,fixed_amount bigint,fixed_period text,objective_bonus bigint);
create table grillad_private.monthly_goal_versions(org uuid,site uuid,subject text,month_start date,revision int,amount bigint,work_days date[],changed_at timestamptz);
create table grillad_private.daily_summary(org uuid,site uuid,service_day date,version int,data jsonb);
create table grillad_private.sales(org uuid,site uuid,actor uuid,total bigint,created_at timestamptz,cancelled_at timestamptz);
