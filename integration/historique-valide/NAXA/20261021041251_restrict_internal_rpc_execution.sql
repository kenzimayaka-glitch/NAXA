REVOKE EXECUTE ON FUNCTION public.naxa_reservation_receipt_snapshot() FROM PUBLIC, anon, authenticated;
REVOKE EXECUTE ON FUNCTION public.can_access_pharmacy(uuid) FROM anon;