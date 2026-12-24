begin;

revoke all on table public.exam_chart_accounts,public.exam_accounting_periods,
 public.exam_journal_entries,public.exam_journal_lines,public.exam_reminder_dispatches
 from public,anon,authenticated;

grant select,insert on table public.exam_chart_accounts to authenticated;
grant select,insert on table public.exam_accounting_periods to authenticated;
grant select on table public.exam_journal_entries,public.exam_journal_lines to authenticated;
grant all on table public.exam_reminder_dispatches to service_role;

alter table public.naxa_delivery_quotes
 validate constraint naxa_delivery_quotes_frais_livraison_check;
alter table public.naxa_delivery_commission_ledger
 validate constraint naxa_delivery_commission_ledger_frais_livraison_client_check;
alter table public.naxa_delivery_commission_ledger
 validate constraint naxa_delivery_commission_ledger_solde_livraison_check;

commit;