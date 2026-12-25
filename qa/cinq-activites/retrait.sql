-- Suite des comptes de test N5 dans une même transaction sans effet persistant.
 update public.ly_bill_subscription set valid_until=now()+interval '1 hour' where org_id=o2;
 p:=jsonb_build_object('event_id',listing,'confirmed',true,'unit_id',vacant,'title','Studio fictif','description','Description synthétique du bien','city','Douala','neighborhood','Akwa','property_type','studio','rent',20000);
 perform pg_temp.expect_state(public.ly_n5_application(owner,o1,own_d,'n5_listing_create',p),'draft','create');
 p:=jsonb_build_object('event_id',e1,'confirmed',true,'record_id',listing,'expected_revision',1,'location_confirmed',true,'gps_lat',4,'gps_lon',9,'gps_mode','approx','caution',20000,'advance_months',2);
 perform pg_temp.expect_state(public.ly_n5_application(owner,o1,own_d,'n5_listing_configure',p),'draft','configure');
 p:=jsonb_build_object('event_id',e2,'confirmed',true,'record_id',listing);
 perform pg_temp.expect_state(public.ly_n5_application(owner,o1,own_d,'n5_listing_publish',p),'published','publish');
 insert into public.ly_n6_media(id,org_id,object_id,kind,actor,mime,bytes,published)
 values(cam,o1,listing,'listing_photo',owner,'image/png',decode('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=','base64'),true);
 if public.ly_n6_public_photo(listing,cam)->>'id' is distinct from cam::text or public.ly_n5_market_detail(listing,msg)->>'id' is distinct from listing::text then raise exception 'missing before withdrawal';end if;
 q:=jsonb_build_object('event_id',quote1,'consent',true,'listing_id',listing,'listing_revision',3,'full_name','Locataire fictif','age',30,'profession','Test','occupants',1,'rent',20000,'advance_months',2,'whatsapp','+12025550145','wait_hours',24);
 if public.ly_n6_market_submit(q)->>'received' is distinct from 'true' then raise exception 'proposal';end if;
 note:=note||jsonb_build_object('confirmed',true,'event_id',mission,'record_id',listing);
 if public.ly_n5_application(owner2,o2,own2_d,'n5_listing_withdraw',note) is not null or public.ly_n5_application(owner,o1,own_d,'n5_listing_withdraw',note||'{"confirmed":false}') is not null then raise exception 'wrong owner or no confirmation';end if;
 r:=public.ly_n5_application(owner,o1,own_d,'n5_listing_withdraw',note);
 perform pg_temp.expect_state(r,'withdrawn','withdraw');
 if r->>'revision' is distinct from '4' or public.ly_n5_application(owner,o1,own_d,'n5_listing_withdraw',note) is distinct from r then raise exception 'withdrawal replay';end if;
 if public.ly_n5_application(owner,o1,own_d,'n5_listing_publish',p) is not null or public.ly_n5_listing_visible(listing) or public.ly_n5_market_detail(listing,msg) is not null or public.ly_n5_market_search(jsonb_build_object('listing_id',listing))->'rows' is distinct from '[]'::jsonb then raise exception 'listing visible';end if;
 if public.ly_n6_public_photo(listing,cam) is not null or public.ly_n6_public_photo(listing)->'rows' is distinct from '[]'::jsonb then raise exception 'photo still public';end if;
 if public.ly_n6_market_submit(q) is not null or public.ly_n6_market_owner(owner,o1,own_d,'n6_market_decide',jsonb_build_object('id',quote1,'confirmed',true,'decision','interested')) is not null then raise exception 'proposal still actionable';end if;
 -- Cas distinct : publication immédiate avant toute lecture de la boîte du bailleur.
 -- Annuler toutes les décisions de comparaison dans leur sous-transaction.
 begin
  r:=public.ly_n5_application(owner,o1,own_d,'n5_listing_publish',p||jsonb_build_object('event_id',gen_random_uuid()));
  if r->>'revision' is distinct from '5' then raise exception 'diagnostic publication';end if;
  r:=jsonb_build_object('id',quote1,'confirmed',true,'decision','interested');
  if pg_temp.owner_by_revision(owner,o1,own_d,'n6_market_decide',r) is not null then raise exception 'temporary guard';end if;
  begin
   if pg_temp.owner_by_revision(owner,o1,own_d,'n6_market_proposals','{}')#>>'{rows,0,state}' is distinct from 'unavailable' then raise exception 'temporary inbox';end if;
   raise sqlstate 'PT002';
  exception when sqlstate 'PT002' then null;end;
  if public.ly_n6_market_owner(owner,o1,own_d,'n6_market_decide',r)->>'state'='interested' then
   raise sqlstate 'PT003';
  end if;
  raise sqlstate 'PT001';
 exception
  when sqlstate 'PT001' then perform set_config('loyable.test_result','PREVIOUS_OFFER_DENIED',true);
  when sqlstate 'PT003' then perform set_config('loyable.test_result','PREVIOUS_OFFER_ACCEPTED',true);
 end;
 if public.ly_n6_market_owner(owner,o1,own_d,'n6_market_proposals','{}')#>>'{rows,0,state}' is distinct from 'unavailable' then raise exception 'pending proposal';end if;
 r:=public.ly_n5_application(owner,o1,own_d,'n5_listing_publish',p||jsonb_build_object('event_id',gen_random_uuid()));
 if r->>'revision' is distinct from '5' or not public.ly_n5_listing_visible(listing) then raise exception 'explicit publication';end if;
 q:=q||jsonb_build_object('event_id',quote2);
 if public.ly_n6_market_submit(q) is not null or public.ly_n6_market_submit(q||'{"listing_revision":5}')->>'received' is distinct from 'true' then raise exception 'stale/new revision';end if;
 if (select count(*) from public.ly_n6_market_proposal where listing_id=listing and state='pending')<>1 then raise exception 'duplicate';end if;
 if pg_temp.owner_by_revision(owner,o1,own_d,'n6_market_decide',jsonb_build_object('id',quote2,'confirmed',true,'decision','interested'))->>'state' is distinct from 'interested' then raise exception 'valid fresh proposal';end if;
end $test$;
select current_setting('loyable.test_result');
rollback;
