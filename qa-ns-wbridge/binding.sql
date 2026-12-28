-- Internal prototype against disposable projections. Not a deployment script.
begin;
do $$ begin
 if current_database()<>'services_card_lab' or to_regclass('public.ns_accounts') is not null then raise exception 'lab only';end if;
end $$;
create function card_qa.bind_credit(o uuid,s uuid,p uuid,h uuid,k text,src uuid,agree boolean)
returns boolean language plpgsql set search_path=pg_catalog as $$
declare gross bigint; paid bigint; cust uuid; a uuid; prior card_qa.credit;
begin
 a:=public.ns_current_member_id(o);
 if a is null or public.ns_can_operate_site(o,s) is not true or agree is not true
 or not exists(select from public.ns_customers where org_id=o and site_id=s and id=h)
 or not exists(select from public.ns_loyalty_programs where org_id=o and id=p and active)
 then raise insufficient_privilege; end if;
 if k='sale' then
   select total_xaf,customer_id into strict gross,cust from public.ns_sales where org_id=o and site_id=s and id=src and status='posted' for update;
 elsif k='order' then
   select total_xaf,customer_id into strict gross,cust from public.ns_pressing_orders where org_id=o and site_id=s and id=src and status='picked_up' for update;
 else raise invalid_parameter_value; end if;
 if cust is not null and cust<>h then raise insufficient_privilege; end if;
 select sum(amount_xaf) into paid from public.ns_payments where org_id=o and site_id=s and status='confirmed' and confirmed_at is not null
 and ((k='sale' and sale_id=src and pressing_order_id is null) or (k='order' and pressing_order_id=src and sale_id is null));
 if gross<=0 or paid is distinct from gross then raise invalid_parameter_value; end if;
 select * into prior from card_qa.credit where (org,site,program,kind,source_id)=(o,s,p,k,src);
 if found then
   if prior.holder<>h or prior.amount<>gross or prior.actor<>a then raise insufficient_privilege; end if;
   return false;
 end if;
 insert into card_qa.credit values(o,s,p,h,k,src,gross,now(),a,now());
 return true;
end $$;
revoke all on function card_qa.bind_credit(uuid,uuid,uuid,uuid,text,uuid,boolean) from public;

create function card_qa.on_reversal() returns trigger language plpgsql set search_path=pg_catalog as $$
declare k text; src uuid; c card_qa.credit; left_xaf bigint; a uuid; portion bigint;
begin
 if new.status=old.status then return new; end if;
 if tg_table_name='ns_payments' then
    if old.status<>'confirmed' or new.status not in ('refunded','reversed','cancelled') then return new; end if;
    k:=case when old.sale_id is not null then 'sale' else 'order' end;
    src:=coalesce(old.sale_id,old.pressing_order_id);
    portion:=old.amount_xaf;
 else
    if new.status not in ('voided','refunded','cancelled') then return new; end if;
    k:=case when tg_table_name='ns_sales' then 'sale' else 'order' end;
    src:=old.id;
 end if;
 if k='sale' then perform 1 from public.ns_sales where id=src for update;
 else perform 1 from public.ns_pressing_orders where id=src for update;end if;
 for c in select * from card_qa.credit where (org,site,kind,source_id)=(old.org_id,old.site_id,k,src) order by program for update loop
    a:=public.ns_current_member_id(c.org);
    if a is null or public.ns_can_operate_site(c.org,c.site) is not true then raise insufficient_privilege; end if;
    select c.amount-coalesce(sum(amount),0) into left_xaf from card_qa.correction
     where (org,site,program,kind,source_id)=(c.org,c.site,c.program,k,src);
    if left_xaf>0 then
       perform card_qa.reverse_credit(c.org,c.site,c.program,k,src,old.id,
         case when portion is null then 'void' else 'refund' end,least(left_xaf,portion),a);
    end if;
 end loop;
 return new;
end$$;
revoke all on function card_qa.on_reversal() from public;
create trigger card_payment after update of status on public.ns_payments for each row execute function card_qa.on_reversal();
create trigger card_sale after update of status on public.ns_sales for each row execute function card_qa.on_reversal();
create trigger card_order after update of status on public.ns_pressing_orders for each row execute function card_qa.on_reversal();
commit;
