
-- Same distributor and retailer fixture as the existing B2B delivery contract.
do $$
declare
 seller uuid:='00000000-0000-0000-0000-000000000001';
 buyer uuid:='00000000-0000-0000-0000-000000000002';
 app uuid:=gen_random_uuid(); purchaser uuid:=gen_random_uuid(); agent uuid:=gen_random_uuid();
 bv uuid:=gen_random_uuid(); sv uuid:=gen_random_uuid(); ba uuid:=gen_random_uuid(); sa uuid:=gen_random_uuid();
 line uuid:=gen_random_uuid(); orders uuid[]:=array[gen_random_uuid(),gen_random_uuid()];
 ord uuid; event uuid:=gen_random_uuid(); body jsonb; accepted jsonb; reviewed jsonb;
begin
 insert into auth.users values(purchaser),(agent);
 insert into bootik.bk_organizations values(seller,app,'Fournisseur témoin'),(buyer,app,'Acheteur témoin');
 insert into bootik.bk_members values(seller,app,agent,'promoteur',true),(buyer,app,purchaser,'promoteur',true);
 insert into bootik.bk_trade_order_lines values(line,'unit');
 insert into bootik.bk_activities values(sa,seller,app,'active','distributor');
 insert into bootik.bk_activity_locations values(sa,seller,app,sv);
 foreach ord in array orders loop
   insert into bootik.bk_trade_orders values(ord,app,buyer,ba,seller,sa,'partially_delivered');
   insert into bootik.bk_trade_fulfillment values(ord,bv,sv,'Produit',10,285,9,2,0,line);
 end loop;
 body:=jsonb_build_object('kind','logistics-discrepancy-report','order_id',orders[1],'request_id',event,'refused_quantity','2.5','reason','Colis percé');
 set local role bootik_runtime;
 accepted:=bootik.bk_b2b_delivery_document(buyer,app,purchaser,bv,ba,body);
 if (accepted->>'discrepancy_id')::uuid is distinct from event then raise exception 'Event not bound';end if;
 if bootik.bk_b2b_delivery_document(buyer,app,purchaser,bv,ba,body) is distinct from accepted then raise exception 'Unstable replay';end if;
 begin
  perform bootik.bk_b2b_delivery_document(buyer,app,purchaser,bv,ba,body||jsonb_build_object('order_id',orders[2]));
  raise exception 'Another order accepted the same event';
 exception when invalid_parameter_value then null;end;
 reviewed:=bootik.bk_b2b_delivery_document(buyer,app,purchaser,bv,ba,jsonb_build_object('kind','order-documents','order_id',orders[1]));
 if (reviewed->>'refusable_quantity')::numeric is distinct from 4.5 or
   jsonb_array_length(reviewed->'logistics_discrepancies') is distinct from 1 or
   (reviewed#>>'{logistics_discrepancies,0,discrepancy_id}')::uuid is distinct from event then
   raise exception 'Remainder or history mismatch';end if;
 begin
  perform bootik.bk_b2b_delivery_document(buyer,app,purchaser,bv,ba,body||jsonb_build_object('request_id',gen_random_uuid(),'refused_quantity','4.500001'));
  raise exception 'Stale stock exceeded';
 exception when invalid_parameter_value then null;end;
 reset role;
 if (select count(*) from bootik.bk_b2b_logistics_discrepancies)<>1 then raise exception 'Duplicate';end if;
 if exists(select from bootik.bk_trade_fulfillment where received is distinct from 2 or shipped is distinct from 9) then raise exception 'Unexpected stock change';end if;
 raise notice 'BOOTIK_REJECTION_CONFIRMED replay=1 records=1 other_order=denied possible=4.5 excess=denied received=2 shipped=9';
end $$;
