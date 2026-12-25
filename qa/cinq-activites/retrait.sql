-- Suite des comptes de test N5 dans une même transaction sans effet persistant.
 update public.ly_bill_subscription set valid_until=now()+interval '1 hour' where org_id=o2;
 p:=jsonb_build_object('event_id',listing,'confirmed',true,'unit_id',vacant,'title','Studio fictif','description','Description synthétique du bien','city','Douala','neighborhood','Akwa','property_type','studio','rent',20000);
 if public.ly_n5_application(owner,o1,own_d,'n5_listing_create',p)->>'state' is distinct from 'draft' then raise exception 'create';end if;
 p:=jsonb_build_object('event_id',e1,'confirmed',true,'record_id',listing,'expected_revision',1,'location_confirmed',true,'gps_lat',4,'gps_lon',9,'gps_mode','approx','caution',20000,'advance_months',2);
 if public.ly_n5_application(owner,o1,own_d,'n5_listing_configure',p)->>'state' is distinct from 'draft' then raise exception 'configure';end if;
 p:=jsonb_build_object('event_id',e2,'confirmed',true,'record_id',listing);
 if public.ly_n5_application(owner,o1,own_d,'n5_listing_publish',p)->>'state' is distinct from 'published' then raise exception 'publish';end if;
 insert into public.ly_n6_media(id,org_id,object_id,kind,actor,mime,bytes,published)
 values(cam,o1,listing,'listing_photo',owner,'image/png',decode('iVBORw0KGgoAAAANSUhEUgAAAAEAAAABCAQAAAC1HAwCAAAAC0lEQVR42mNk+A8AAQUBAScY42YAAAAASUVORK5CYII=','base64'),true);
 if public.ly_n6_public_photo(listing,cam)->>'id' is distinct from cam::text or public.ly_n5_market_detail(listing,msg)->>'id' is distinct from listing::text then raise exception 'missing before withdrawal';end if;
 q:=jsonb_build_object('event_id',quote1,'consent',true,'listing_id',listing,'listing_revision',3,'full_name','Locataire fictif','age',30,'profession','Test','occupants',1,'rent',20000,'advance_months',2,'whatsapp','+12025550145','wait_hours',24);
 if public.ly_n6_market_submit(q)->>'received' is distinct from 'true' then raise exception 'proposal';end if;
 note:=note||jsonb_build_object('confirmed',true,'event_id',mission,'record_id',listing);
 if public.ly_n5_application(owner2,o2,own2_d,'n5_listing_withdraw',note) is not null or public.ly_n5_application(owner,o1,own_d,'n5_listing_withdraw',note||'{"confirmed":false}') is not null then raise exception 'wrong owner or no confirmation';end if;
 r:=public.ly_n5_application(owner,o1,own_d,'n5_listing_withdraw',note);
 if r->>'state' is distinct from 'withdrawn' then raise exception 'withdraw';end if;
 if r->>'revision' is distinct from '4' or public.ly_n5_application(owner,o1,own_d,'n5_listing_withdraw',note) is distinct from r then raise exception 'withdrawal replay';end if;
 if public.ly_n5_application(owner,o1,own_d,'n5_listing_publish',p) is not null or public.ly_n5_listing_visible(listing) or public.ly_n5_market_detail(listing,msg) is not null or public.ly_n5_market_search(jsonb_build_object('listing_id',listing))->'rows' is distinct from '[]'::jsonb then raise exception 'listing visible';end if;
 if public.ly_n6_public_photo(listing,cam) is not null or public.ly_n6_public_photo(listing)->'rows' is distinct from '[]'::jsonb then raise exception 'photo still public';end if;
 if public.ly_n6_market_submit(q) is not null or public.ly_n6_market_owner(owner,o1,own_d,'n6_market_decide',jsonb_build_object('id',quote1,'confirmed',true,'decision','interested')) is not null then raise exception 'proposal still actionable';end if;
 -- Republication avant toute lecture des candidatures. Aucun rafraîchissement ne doit être nécessaire.
 r:=public.ly_n5_application(owner,o1,own_d,'n5_listing_publish',p||jsonb_build_object('event_id',gen_random_uuid()));
 if r->>'revision' is distinct from '5' or not public.ly_n5_listing_visible(listing) then raise exception 'republication';end if;
 r:=jsonb_build_object('id',quote1,'confirmed',true,'decision','interested');
 if public.ly_n6_market_owner(owner,o1,own_d,'n6_market_decide',r) is not null then raise exception 'interest in obsolete proposal';end if;
 if public.ly_n6_market_owner(owner,o1,own_d,'n6_market_decide',r||'{"decision":"declined"}') is not null then raise exception 'obsolete decline';end if;
 q:=q||jsonb_build_object('event_id',quote2);
 if public.ly_n6_market_submit(q) is not null then raise exception 'obsolete revision';end if;
 q:=q||'{"listing_revision":5}'::jsonb;
 r:=public.ly_n6_market_submit(q);
 if r->>'received' is distinct from 'true' or public.ly_n6_market_submit(q) is distinct from r then raise exception 'current proposal or replay';end if;
 if public.ly_n6_market_submit(q||jsonb_build_object('event_id',gen_random_uuid())) is not null then raise exception 'duplicate current proposal';end if;
 r:=public.ly_n6_market_owner(owner,o1,own_d,'n6_market_proposals','{}');
 if jsonb_array_length(r->'rows') is distinct from 2
    or not exists(select 1 from jsonb_array_elements(r->'rows') x where x->>'id'=quote1::text and x->>'state'='unavailable')
    or not exists(select 1 from jsonb_array_elements(r->'rows') x where x->>'id'=quote2::text and x->>'state'='pending')
 then raise exception 'owner inbox';end if;
 p:=jsonb_build_object('id',quote2,'confirmed',true,'decision','interested');
 r:=public.ly_n6_market_owner(owner,o1,own_d,'n6_market_decide',p);
 if r->>'state' is distinct from 'interested' or public.ly_n6_market_owner(owner,o1,own_d,'n6_market_decide',p) is distinct from r then raise exception 'current decision replay';end if;
 if (select count(*) from public.ly_n6_market_proposal where listing_id=listing and decision_at is not null)<>1 then raise exception 'decision count';end if;
end $test$;
rollback;
