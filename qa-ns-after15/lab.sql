-- Disposable Services integration database only. Never a production migration.
begin;
do $lab$ begin
 if current_database() <> 'services_link_lab' or current_setting('listen_addresses') <> ''
     or has_function_privilege('authenticated','public.ns_cards_staff_v1(uuid,jsonb)','EXECUTE')
     or has_function_privilege('service_role','public.ns_cards_holder_v1(uuid,text,jsonb)','EXECUTE')
 then raise exception 'Unexpected environment';end if;
end $lab$;
alter table ns_card_private.invite add constraint invite_site_org foreign key(site,org) references public.ns_sites(id,org_id);
create trigger card_payment after update of status on public.ns_payments for each row execute function ns_card_private.on_reversal();
create trigger card_sale after update of status on public.ns_sales for each row execute function ns_card_private.on_reversal();
create trigger card_order after update of status on public.ns_pressing_orders for each row execute function ns_card_private.on_reversal();
grant execute on function public.ns_cards_staff_v1(uuid,jsonb) to authenticated;
grant execute on function public.ns_cards_holder_v1(uuid,text,jsonb) to service_role;
commit;
