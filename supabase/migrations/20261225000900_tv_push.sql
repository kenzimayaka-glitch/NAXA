begin;
create table tv_internal.web_devices(
 id uuid primary key default gen_random_uuid(),
 viewer uuid not null references auth.users(id) on delete cascade,
 endpoint text not null unique check(length(endpoint)<=1800 and endpoint ~ '^https://(fcm[.]googleapis[.]com|updates[.]push[.]services[.]mozilla[.]com|web[.]push[.]apple[.]com)/[A-Za-z0-9_:/=-]+$'),
 keys jsonb not null,
 locale text not null check(locale in ('fr','en','ar')),
 since timestamptz not null default now()
);
create table tv_internal.release_delivery(
 device uuid references tv_internal.web_devices(id) on delete cascade,
 version_code integer references public.tv_releases(version_code) on delete cascade,
 attempts integer not null default 0,
 retry_after timestamptz not null default now(),
 sent_at timestamptz, lease uuid,
 primary key(device,version_code)
);
revoke all on tv_internal.web_devices,tv_internal.release_delivery from public,anon,authenticated,service_role;
create function public.tv_subscribe(p_subscription jsonb,p_locale text,p_enable boolean)
returns boolean language plpgsql security definer set search_path='' as $$
declare u uuid:=auth.uid(); target text:=p_subscription->>'endpoint';
begin
 if u is null or target is null then raise insufficient_privilege;end if;
 if not p_enable then
  delete from tv_internal.web_devices where viewer=u and endpoint=target;
  return true;
 end if;
 if p_enable is null or coalesce(p_subscription#>>'{keys,p256dh}','') !~ '^[a-zA-Z0-9_-]{87}$'
 or coalesce(p_subscription#>>'{keys,auth}','') !~ '^[a-zA-Z0-9_-]{22}$' then raise exception 'invalid subscription';end if;
 perform 1 from auth.users where id=u for update;
 if not exists(select from tv_internal.web_devices where viewer=u and endpoint=target)
 and (select count(*) from tv_internal.web_devices where viewer=u)>=12 then raise exception 'limit';end if;
 insert into tv_internal.web_devices(viewer,endpoint,keys,locale)
 values(u,target,jsonb_build_object('p256dh',p_subscription#>>'{keys,p256dh}','auth',p_subscription#>>'{keys,auth}'),p_locale)
 on conflict(endpoint) do update set keys=excluded.keys,locale=excluded.locale
 where tv_internal.web_devices.viewer=u;
 if not found then raise insufficient_privilege;end if;
 return true;
end $$;
revoke all on function public.tv_subscribe(jsonb,text,boolean) from public,anon,service_role;
grant execute on function public.tv_subscribe(jsonb,text,boolean) to authenticated;
create function tv_internal.next_release() returns jsonb language plpgsql set search_path='' as $$
declare payload jsonb;
begin
 insert into tv_internal.release_delivery(device,version_code)
 select d.id,r.version_code from tv_internal.web_devices d cross join lateral
 (select version_code from public.tv_releases where published_at<=now() and withdrawn_at is null and published_at>=d.since order by version_code desc limit 1) r
 on conflict do nothing;
 with picked as (
 select q.device,q.version_code from tv_internal.release_delivery q join public.tv_releases r using(version_code)
 where q.sent_at is null and q.retry_after<=now() and q.attempts<5 and r.withdrawn_at is null and r.published_at<=now()
 and not exists(select from public.tv_releases v where v.version_code>r.version_code and v.published_at<=now() and v.withdrawn_at is null)
 order by q.retry_after limit 1 for update of q skip locked
 ), claimed as (
 update tv_internal.release_delivery q set attempts=attempts+1,lease=gen_random_uuid(),retry_after=now()+interval '2 minutes'*(1+attempts)
 from picked p where q.device=p.device and q.version_code=p.version_code returning q.*
 )
 select jsonb_build_object('device',q.device,'lease',q.lease,'code',r.version_code,'subscription',jsonb_build_object('endpoint',d.endpoint,'keys',d.keys),
 'notice',jsonb_build_object('version',r.version_name,'size',r.apk_bytes,'locale',d.locale,'notes',r.notes->d.locale))
 into payload from claimed q join tv_internal.web_devices d on d.id=q.device join public.tv_releases r using(version_code);
 return payload;
end $$;
revoke all on function tv_internal.next_release() from public,anon,authenticated,service_role;
commit;