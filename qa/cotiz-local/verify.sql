do $$
begin
 if (select count(*) from public.cz_b1_memberships where active)<>1
 or (select count(*) from public.cz_b1_receipts where action='invite_link_accept')<>1
 or (select count(*) from public.cz_b1_invitation_links where accepted_by is not null)<>1
 or (select count(*) from public.cz_b1_audit where action='invite_link_accept')<>1
 or not exists(select 1 from public.cz_b1_invitation_links l join public.cz_b1_memberships m on m.member_id=l.accepted_by and m.group_id=l.group_id and m.active join public.cz_b1_receipts r on r.actor=m.member_id and r.action='invite_link_accept' and r.result->>'id'=l.id::text join public.cz_b1_audit a on a.actor=m.member_id and a.correlation=r.request_id and a.target=l.id)
 then raise exception 'Expected one internally consistent accepted membership'; end if;
end $$;
