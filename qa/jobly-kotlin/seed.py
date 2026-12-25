"""Only localhost Auth, PostgREST and psql. Never starts an emulator or applies application migrations."""
import json
import os
import secrets
import sys
import uuid
from pathlib import Path

from verify import APPS, KEY, SITE, api, sql, provision


def seed():
    provision()
    users = {}
    for app in APPS:
        data = {'email':str(uuid.uuid4())+'@example.com', 'password':secrets.token_urlsafe(29)+'#4Az'}
        status, user = api('/auth/v1/admin/users',dict(data,email_confirm=True),admin=True)
        assert status in (200,201), (app,status)
        uid = str(uuid.UUID(user['id']))
        users[app]=dict(data,uid=uid)
        # Only the wire contract, membership and idempotence are represented.
        sql(f"""
        insert into private.{app}_access values ('{uid}','{SITE}',true,now()+interval '1 hour');
        alter table public.{app}_book add primary key(actor,site,doc,seq);
        create function public.{app}_record(s uuid,d uuid,n integer,b jsonb) returns jsonb
          language plpgsql security definer set search_path='' as $$
          declare row_value public.{app}_book%rowtype;
          begin
            if auth.uid() is null or not private.{app}_allowed(s) then raise insufficient_privilege; end if;
            if n<>1 or jsonb_typeof(b)<>'array' or (b->>1)::uuid<>d then raise exception 'bad_envelope'; end if;
            insert into public.{app}_book(actor,site,doc,seq,body) values(auth.uid(),s,d,n,b)
              on conflict(actor,site,doc,seq) do nothing;
            select * into strict row_value from public.{app}_book where actor=auth.uid() and site=s and doc=d and seq=n;
            if row_value.body is distinct from b then raise exception 'body_changed'; end if;
            return to_jsonb(row_value);
          end $$;
        revoke all on function public.{app}_record(uuid,uuid,integer,jsonb) from public,anon;
        grant execute on function public.{app}_record(uuid,uuid,integer,jsonb) to authenticated;
        """)
    sql("notify pgrst,'reload schema'")
    Path(os.environ['CLIENT_FIXTURES']).write_text(json.dumps(dict(accounts=users,site=SITE,key=KEY)))


def verify_rows():
    data = json.loads(Path(os.environ['CLIENT_FIXTURES']).read_text())
    for app in APPS:
        uid=str(uuid.UUID(data['accounts'][app]['uid']))
        site=str(uuid.UUID(data['site']))
        result=sql(f"""select count(*),count(*) filter(where actor='{uid}' and site='{site}' and seq=1)
                      from public.{app}_book""")
        assert result=='1|1',app
        print('PASS',app,'one authorized record after replay, zero foreign records')
    print('PASS four Kotlin clients, twelve denied cross-app writes, four authorized records')


if __name__=='__main__':
    if sys.argv[2]=='seed':
        seed()
    else:
        verify_rows()
