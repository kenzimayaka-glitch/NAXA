do $inventory$
declare
 o uuid:=(select id from zp_organizations); s uuid:=(select id from zp_sites); item_z uuid:=(select id from zp_menu_items);
 course uuid:=gen_random_uuid(); z uuid:=gen_random_uuid(); z2 uuid:=gen_random_uuid();
 g uuid:=gen_random_uuid(); item_g uuid:=gen_random_uuid(); cancel_event uuid:=gen_random_uuid(); reply jsonb;
begin
 -- Two pre-reserved kitchen orders; the first also has a second course.
 insert into zp_orders(id,org_id,site_id,channel,status) values(z,o,s,'table','received'),(z2,o,s,'table','received');
 update zp_menu_items set available_qty=12,sale_limit=12 where id=item_z;
 insert into zp_order_lines(order_id,org_id,site_id,item_id,qty,post,sale_limit_epoch)
 select z,o,s,item_z,3,'kitchen',sale_limit_epoch from zp_menu_items where id=item_z;
 insert into zp_order_lines(order_id,org_id,site_id,item_id,qty,post,sale_limit_epoch)
 select z2,o,s,item_z,2,'kitchen',sale_limit_epoch from zp_menu_items where id=item_z;
 insert into zp_menu_items(id,org_id,site_id,post,available_qty) values(course,o,s,'bar',10);
 insert into zp_order_lines(order_id,org_id,site_id,item_id,qty,post) values(z,o,s,course,1,'bar');
 insert into grillad_private.items values(item_g,o,s,true,1500,9,1,2);
 insert into grillad_private.connect_orders values(g,gen_random_uuid(),o,s,4500,'submitted',now());
 insert into grillad_private.connect_lines values(g,o,s,item_g,3,1500,300);
 perform grillad_private.connect_transition_method(o,s,g,gen_random_uuid(),'accepted',null,null,'cash');
 perform grillad_private.connect_transition_method(o,s,g,gen_random_uuid(),'preparing',null,null,'cash');
 if (select connect_reserved from grillad_private.items) is distinct from 5 then raise exception 'reserve';end if;
 perform zp_advance_line('staff-fixture',s,z,item_z,'preparing');
 begin
  perform zp_cancel_unprepared_order('staff-fixture',s,z,'Déjà en cuisine');
  raise exception 'unexpected cancellation';
 exception when raise_exception then
  if sqlerrm<>'CANCELLATION_REQUIRES_REVIEW' then raise;end if;
 end;
 -- A new limit replaces the one from the order, but units still return to stock.
 update zp_menu_items set sale_limit_epoch=gen_random_uuid(),sale_limit=4 where id=item_z;
 if zp_cancel_unprepared_order('staff-fixture',s,z2,'Annulation avant cuisson') is distinct from true then raise exception 'cancel';end if;
 if zp_cancel_unprepared_order('staff-fixture',s,z2,'Annulation avant cuisson') is distinct from false then raise exception 'cancel replay';end if;
 if not exists(select 1 from zp_menu_items where id=item_z and available_qty=14 and sale_limit=4) then raise exception 'stale limit';end if;
 if zp_advance_line('staff-fixture',s,z,item_z,'ready') is distinct from 'preparing' then raise exception 'missing course';end if;
 if zp_advance_line('staff-fixture',s,z,item_z,'served') is distinct from 'preparing' then raise exception 'false completion';end if;
 perform zp_advance_line('staff-fixture',s,z,item_z,'served');
 if (select count(*) from zp_order_events where order_id=z and event_type='line_state')<>3 then raise exception 'duplicate';end if;
 for i in 1..2 loop
  reply:=grillad_private.connect_transition_method(o,s,g,cancel_event,'cancelled',null,'Client parti','cash');
  if reply->>'status' is distinct from 'cancelled' then raise exception 'bad reply';end if;
 end loop;
 if not exists(select 1 from grillad_private.items where connect_reserved=2 and prepared-sold-connect_reserved=6 and sold=1)
   or not exists(select 1 from zp_menu_items where id=item_z and available_qty=14 and sale_limit=4)
   or (select count(*) from grillad_private.connect_history where status='cancelled')<>1
 then raise exception 'inventory mismatch';end if;
 raise notice 'INVENTORY_OK ZIPPLE 12->14 limit 4, mixed ticket preparing; GrillaD reserved 2->5->2, free 6, sold 1';
end $inventory$;

do $awards$
declare
 o uuid:=(select id from zp_organizations); s uuid:=(select id from zp_sites);
 a uuid:='00000000-0000-4000-8000-000000000021'; b uuid:='00000000-0000-4000-8000-000000000022';
 event_a uuid:=gen_random_uuid(); upcoming date:=(date_trunc('month',now())+interval '2 months')::date;
 start_day date:='2024-02-01'; end_day date:='2024-02-29'; receipt jsonb;
begin
 receipt:=grillad_private.team_bonus(o,s,upcoming,0,10001,array[b,a]);
 if receipt->'employees' is distinct from to_jsonb(array[a,b]) or receipt->>'revision' is distinct from '1' then raise exception 'bonus order';end if;
 begin
  perform grillad_private.team_bonus(o,s,upcoming,0,10002,array[a,b]);
  raise exception 'overwritten';
 exception when serialization_failure then if sqlerrm<>'GRILLAD_BONUS_CONFLICT' then raise;end if;
 end;
 -- Simulate a closed leap month, one prior sale and one cancelled sale.
 insert into grillad_private.team_bonus_versions values(o,s,start_day,1,10001,array[a,b],auth.uid(),'2024-01-10');
 insert into grillad_private.monthly_goal_versions values(o,s,'site',start_day,1,12000,array[end_day],'2024-01-10');
 insert into grillad_private.daily_summary values(o,s,end_day,1,'{"provisional":true}');
 insert into grillad_private.sales values(o,s,a,11000,'2024-02-29 12:00+01',null),
   (o,s,b,2500,'2024-02-29 13:00+01',now());
 receipt:=grillad_private.payroll_award(o,s,a,'collective_bonus',start_day,end_day);
 if receipt->>'state' is distinct from 'services_unconfirmed' then raise exception 'premature approval';end if;
 insert into grillad_private.daily_summary values(o,s,end_day,2,'{"provisional":false}');
 receipt:=grillad_private.payroll_award(o,s,a,'collective_bonus',start_day,end_day);
 if receipt->>'amount' is distinct from '0' then raise exception 'cancelled sale counted';end if;
 insert into grillad_private.sales values(o,s,b,1000,'2024-02-29 14:00+01',null);
 for i in 1..2 loop
  receipt:=grillad_private.payroll_award(o,s,a,'collective_bonus',start_day,end_day,event_a,5001);
  if receipt->>'state' is distinct from 'approved' or receipt->>'amount' is distinct from '5001'
   or receipt->>'paid' is not null then raise exception 'first beneficiary';end if;
 end loop;
 begin
  perform grillad_private.payroll_award(o,s,b,'collective_bonus',start_day,end_day,gen_random_uuid(),5001);
  raise exception 'excess bonus';
 exception when invalid_parameter_value then if sqlerrm<>'GRILLAD_PAYROLL_REVIEW' then raise;end if;
 end;
 receipt:=grillad_private.payroll_award(o,s,b,'collective_bonus',start_day,end_day,gen_random_uuid(),5000);
 if receipt->>'amount' is distinct from '5000' or (select count(*) from grillad_private.payroll_awards)<>2
  or (select sum(amount) from grillad_private.payroll_awards)<>10001 then raise exception 'sum of awards';end if;
 raise notice 'GOAL_OK provisional refused, cancelled sale ignored, 12000 target, 5001+5000 due, 2 awards, no payment';
end $awards$;
