-- Loyable C03. Préparation interne uniquement. L'échéance et le dédoublonnage restent régis par la fonction métier.
-- Retour arrière : select cron.unschedule('loyable_prepare_72h');
do $job$
begin
 if to_regprocedure('public.ly_bill_prepare_reminders()') is null then
  raise exception 'Loyable billing unavailable';
 end if;
 if exists(select 1 from cron.job where active and command ilike '%ly_bill_prepare_reminders%') then
  raise notice 'Loyable reminders already scheduled';
 else
  perform cron.schedule('loyable_prepare_72h','*/5 * * * *','select public.ly_bill_prepare_reminders();');
 end if;
end
$job$;
