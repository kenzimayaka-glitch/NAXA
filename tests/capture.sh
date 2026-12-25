set -euo pipefail
mkdir -p feeds captures
channel=$(psql -XAtqc "select id from tv_catalog where valid_until>now() and worldwide_family_free and kind='tv' order by valid_until limit 1")
second=$(psql -XAtqc "select id from tv_catalog where valid_until>now() and worldwide_family_free and kind='tv' and id<>'$channel' order by valid_until desc limit 1")
test -n "$second"
mkfifo "feeds/$channel.ts" "feeds/$second.ts"
psql -X -v ON_ERROR_STOP=1 <<SQL
insert into tv_internal.licenses(programme,source_url,kind,reference,proof_sha256,reviewed_by,begins,expires,family_worldwide,recording)
select id,url,kind,rights_reference,repeat('c',64),'00000000-0000-4000-8000-000000000009',valid_from,valid_until,true,true from tv_catalog where id in ('$channel','$second');
update tv_catalog set published=true where id in ('$channel','$second');
SQL
function schedule_capture(){
 psql -Xq -v ON_ERROR_STOP=1 <<SQL
insert into tv_schedule(channel,title,starts_at,ends_at,published,recordable) values('$channel','$1',now()+interval '2 seconds',now()+interval '9 seconds',true,true) returning id as event \gset
set app.viewer='00000000-0000-4000-8000-000000000009';
insert into tv_agenda(event,kind) values(:'event','record');
SQL
 sleep 2.1
 ffmpeg -v error -y -re -f lavfi -i testsrc2=size=320x180:rate=25 -t 10 -an -c:v libx264 -g 25 -preset ultrafast -f mpegts "feeds/$channel.ts" 2>/dev/null &
 feeder=$!
}
python3 recorder/service.py feeds captures --workers 2 &
service=$!
trap 'kill "$service" 2>/dev/null || true' EXIT
(
 channel=$second
 schedule_capture 'Parallel'
 wait "$feeder" || true
) &
parallel=$!
schedule_capture 'OK'
sleep 2
test "$(psql -XAtqc "select count(*) from tv_agenda where title in ('OK','Parallel') and status='recording'")" = 2
for i in {1..30}; do
 if test "$(psql -XAtqc "select count(*) from tv_agenda where title in ('OK','Parallel') and status='review'")" = 2; then break; fi
 sleep .5
done
kill "$feeder" 2>/dev/null || true
wait "$feeder" || true
test "$(psql -XAtqc "select count(*) from tv_agenda where title in ('OK','Parallel') and status='review'")" = 2
test "$(psql -XAtqc "select count(*) from tv_internal.captures")" = 2
test "$(find captures -name '*.mp4' | wc -l)" = 2
wait "$parallel"
kill -TERM "$service"
wait "$service"
# Recreate the precise on-disk boundary between a claim and a sealed archive.
lost=$(psql -XAtq -v ON_ERROR_STOP=1 <<SQL
insert into tv_schedule(channel,title,starts_at,ends_at,published,recordable) values('$channel','Interrupted',now()+interval '2 seconds',now()+interval '10 seconds',true,true) returning id as event \gset
set app.viewer='00000000-0000-4000-8000-000000000009';
insert into tv_agenda(event,kind) values(:'event','record');
select pg_sleep(2.1);
select tv_internal.claim_recording();
SQL
)
lost=$(echo "$lost" | tail -1)
test -n "$lost"
printf naxa-tv-v1 > "captures/$lost.claim"
printf incomplete > "captures/$lost.part"
sealed=$(psql -XAtqc 'select event from tv_internal.captures limit 1')
printf naxa-tv-v1 > "captures/$sealed.claim"
python3 recorder/service.py feeds captures --workers 2 &
service=$!
for i in {1..30}; do
 if test ! -e "captures/$lost.claim" && test ! -e "captures/$sealed.claim"; then break; fi
 sleep .25
done
test -s "captures/$sealed.mp4"
test ! -e "captures/$lost.part"
test "$(find captures -name "$lost.part.*.quarantine" | wc -l)" = 1
test "$(psql -XAtqc "select status from tv_agenda where title='Interrupted'")" = failed
python3 - "$lost" <<'PY'
from recorder.capture import purge_quarantine
import sys,time,hashlib
from pathlib import Path
base=Path("captures")
digest=hashlib.sha256(b"sample").hexdigest()
def sample(suffix):
    return base/(sys.argv[1]+suffix+".1."+digest+".quarantine")
expired=sample(".part")
modified=sample(".mp4")
unknown=base/"manual.quarantine"
expired.write_bytes(b"sample")
modified.write_bytes(b"other")
unknown.write_bytes(b"sample")
purge_quarantine(base)
assert not expired.exists()
assert modified.read_bytes()==b"other" and unknown.exists()
assert len(list(base.glob(sys.argv[1]+".part.*.quarantine")))==1
pending=next(base.glob(sys.argv[1]+".part.*.quarantine"))
stamp=int(pending.name.split('.')[2])
purge_quarantine(base,now=stamp+3599,retention_seconds=3600)
assert pending.exists()
sample_file=base/(sys.argv[1]+".mp4."+str(stamp)+"."+digest+".quarantine")
sample_file.write_bytes(b"sample")
purge_quarantine(base,now=stamp+3600,retention_seconds=3600)
assert not sample_file.exists() and not pending.exists()
pending.write_bytes(b"incomplete")
try:
    purge_quarantine(base,retention_seconds=86401)
    raise AssertionError('unsafe retention')
except ValueError:pass
assert pending.exists()
modified.unlink()
unknown.unlink()
PY
psql -X -v ON_ERROR_STOP=1 -c "delete from tv_internal.licenses where programme='$second'"
schedule_capture 'Withdraw'
sleep 2
test "$(psql -XAtqc "select status from tv_agenda where title='Withdraw'")" = recording
psql -X -v ON_ERROR_STOP=1 -c "delete from tv_internal.licenses where programme='$channel'"
for i in {1..30}; do
 if test -z "$(find captures -name '*.part')" && test -z "$(find captures -name '*.mp4')"; then break; fi
 sleep .5
done
kill -TERM "$service"
wait "$service"
trap - EXIT
kill "$feeder" 2>/dev/null || true
test "$(psql -XAtqc "select status from tv_agenda where title='Withdraw'")" = withdrawn
test -z "$(find captures -name '*.part')"
test "$(find captures -name '*.mp4' | wc -l)" = 0
test "$(psql -XAtqc 'select count(*) from tv_internal.captures')" = 0

test -z "$(find captures -name '*.quarantine')"
