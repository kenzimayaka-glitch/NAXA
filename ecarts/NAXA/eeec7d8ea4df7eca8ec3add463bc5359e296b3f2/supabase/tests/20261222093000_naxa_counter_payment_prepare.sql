begin;
do $test$
declare v text;
begin
  if has_function_privilege('anon','public.naxa_counter_payment_prepare(uuid,text)','execute')
     or not has_function_privilege('authenticated','public.naxa_counter_payment_prepare(uuid,text)','execute') then
    raise exception 'ACL préparation POS incorrecte';
  end if;
  v := pg_get_functiondef('public.naxa_counter_payment_prepare(uuid,text)'::regprocedure);
  if v not ilike '%naxa_caisse_actor_for_pharmacy%'
     or v not ilike '%created_by is distinct from auth.uid()%'
     or v not ilike '%settlement_available'',false%'
     or v not ilike '%merchant_code'',null%' then
    raise exception 'Préparation POS ne garantit pas le périmètre et le refus de débit';
  end if;
  begin
    perform public.naxa_counter_payment_prepare('11111111-1111-4111-8111-111111111111','mtn_momo');
    raise exception using errcode='XX001',message='Préparation non autorisée acceptée';
  exception when sqlstate 'P0001' then null;
  end;
end
$test$;
rollback;
select 'PASS — ACL et refus opérateur, aucun paiement réel';
