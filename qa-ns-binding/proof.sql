begin;
do $$
declare
 o uuid:=gen_random_uuid();s uuid:=gen_random_uuid();p uuid:=gen_random_uuid();h uuid:=gen_random_uuid();sale uuid:=gen_random_uuid();ticket uuid:=gen_random_uuid();pay uuid:=gen_random_uuid();
begin
 perform set_config('lab.actor',gen_random_uuid()::text,true);
 perform set_config('lab.site',s::text,true);
 insert into public.ns_customers values(h,o,s);
 insert into public.ns_loyalty_programs values(p,o,true);
 insert into public.ns_sales values(sale,o,s,h,1000,'posted');
 insert into public.ns_pressing_orders values(ticket,o,s,null,800,'ready');
 insert into public.ns_payments values(pay,o,s,sale,null,400,'confirmed',now()),(gen_random_uuid(),o,s,null,ticket,800,'confirmed',now());
 begin perform card_qa.bind_credit(o,s,p,h,'sale',sale,true);raise exception 'partial payment';exception when invalid_parameter_value then null;end;
 begin perform card_qa.bind_credit(o,s,p,h,'order',ticket,true);raise exception 'premature pickup';exception when no_data_found then null;end;
 insert into public.ns_payments values(gen_random_uuid(),o,s,sale,null,600,'confirmed',now());
 update public.ns_pressing_orders set status='picked_up' where id=ticket;
 begin perform card_qa.bind_credit(o,s,p,h,'sale',sale,false);raise exception 'consent';exception when insufficient_privilege then null;end;
 begin perform card_qa.bind_credit(o,gen_random_uuid(),p,h,'sale',sale,true);raise exception 'scope';exception when insufficient_privilege then null;end;
 assert card_qa.bind_credit(o,s,p,h,'sale',sale,true);
 assert not card_qa.bind_credit(o,s,p,h,'sale',sale,true);
 assert card_qa.bind_credit(o,s,p,h,'order',ticket,true);
 begin
  update public.ns_payments set status='refunded' where id=pay;
  assert (select sum(amount) from card_qa.correction)=400;
  raise exception 'rollback';
 exception when raise_exception then if sqlerrm<>'rollback' then raise;end if;end;
 assert not exists(select from card_qa.correction);
 assert (select status from public.ns_payments where id=pay)='confirmed';
 update public.ns_payments set status='refunded' where id=pay;
 update public.ns_sales set status='refunded' where id=sale;
 update public.ns_payments set status='reversed' where sale_id=sale;
 update public.ns_pressing_orders set status='cancelled' where id=ticket;
 assert (select sum(amount) from card_qa.correction where source_id=sale)=1000;
 assert (select sum(amount) from card_qa.correction where source_id=ticket)=800;
 assert (select count(*) from card_qa.correction)=3;
end$$;
rollback;
select 'PASS SERVICES BINDING';
