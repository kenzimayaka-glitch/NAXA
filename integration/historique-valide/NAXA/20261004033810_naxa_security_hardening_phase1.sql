drop policy if exists produits_update on public.produits;
create policy produits_update on public.produits for update using (public.is_admin()) with check (public.is_admin());

create or replace function public.reserve_stock(p_pharmacie uuid,p_items jsonb)
returns uuid
language plpgsql
security definer
set search_path=public
as $$
declare
  v_id uuid;
  it jsonb;
  v_total int:=0;
  v_prix int;
  v_q int;
begin
  if auth.uid() is null then raise exception 'Connexion requise'; end if;
  if jsonb_typeof(p_items) <> 'array' or jsonb_array_length(p_items) < 1 or jsonb_array_length(p_items) > 10 then
    raise exception 'Panier invalide';
  end if;
  if exists (
    select 1
    from (
      select value->>'produit_id' pid, count(*) n
      from jsonb_array_elements(p_items)
      group by value->>'produit_id'
      having count(*) > 1
    ) x
  ) then raise exception 'Produit dupliqué dans le panier'; end if;
  if not exists(select 1 from pharmacies where id=p_pharmacie and actif) then raise exception 'Pharmacie indisponible'; end if;

  insert into reservations(client_id,pharmacie_id,expires_at)
  values(auth.uid(),p_pharmacie,now()+interval '3 hours')
  returning id into v_id;

  for it in select * from jsonb_array_elements(p_items) loop
    v_q:=coalesce((it->>'quantite')::int,1);
    if v_q<1 or v_q>10 then raise exception 'Quantité invalide'; end if;
    update stocks
      set quantite=quantite-v_q
      where pharmacie_id=p_pharmacie
        and produit_id=(it->>'produit_id')::uuid
        and quantite>=v_q
      returning prix into v_prix;
    if not found then raise exception 'Stock insuffisant pour un des produits'; end if;
    insert into reservation_items values(v_id,(it->>'produit_id')::uuid,v_q,v_prix);
    v_total:=v_total+v_prix*v_q;
  end loop;

  update reservations set total=v_total where id=v_id;
  return v_id;
end
$$;

revoke execute on function public.restore_stock(uuid) from public,anon,authenticated;
revoke execute on function public.expire_reservations() from public,anon,authenticated;