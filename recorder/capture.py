"""One job per call. Input is an operator-provisioned MPEG-TS feed per channel."""
from pathlib import Path
import os,sys,uuid,subprocess as sp,time,hashlib,stat,math
def query(sql):
    return sp.check_output(['psql','-XAtq','-v','ON_ERROR_STOP=1','-c',sql],text=True,timeout=8).strip()
def expire():
    query("update public.tv_agenda set status='failed' where kind='record' and ((status='scheduled' and ends_at<=now()) or (status='recording' and ends_at<now()-interval '5 minutes'))")

def recover(destination):
    # Only process claims journalled by the owner of this locked directory.
    for marker in destination.glob('*.claim'):
        try: job=str(uuid.UUID(marker.stem))
        except ValueError: continue
        if marker.name!=job+'.claim' or marker.is_symlink() or not marker.is_file():continue
        if marker.read_bytes()!=b'naxa-tv-v1':continue
        state=query(f"""with lost as (
            update public.tv_agenda set status='failed'
            where event='{job}' and kind='record' and status='recording'
            and not exists(select from tv_internal.captures where event='{job}')
            returning event)
            select exists(select from tv_internal.captures where event='{job}')""")
        if state not in ('t','f'):raise RuntimeError('unknown capture state')
        if state=='f':
            for suffix in ('.part','.mp4'):
                src=destination/(job+suffix)
                if src.is_symlink():raise RuntimeError('invalid recovery path')
                if src.is_file():
                    src.chmod(0o600)
                    with src.open('rb') as fp:
                        digest=hashlib.file_digest(fp,'sha256').hexdigest()
                    src.rename(destination/(job+suffix+'.'+str(int(time.time()))+'.'+digest+'.quarantine'))
        marker.unlink()

def unchanged(path, original):
    # Reading the digest can itself update atime. Detect changes to the inode or content.
    def key(s):
        return (s.st_dev,s.st_ino,s.st_mode,s.st_nlink,s.st_size,s.st_mtime_ns,s.st_ctime_ns)
    return key(path.lstat())==key(original)

def purge_quarantine(destination,now=None,retention_seconds=86400):
    if not 0<=retention_seconds<=86400:raise ValueError('invalid retention window')
    # Only remove single-link regular files created and fingerprinted by recover().
    now=time.time() if now is None else now
    for file in destination.glob('*.quarantine'):
        pieces=file.name.split('.')
        if len(pieces)!=5:continue
        job,suffix,stamp,digest,_=pieces
        try:
            if str(uuid.UUID(job))!=job or suffix not in ('mp4','part'):continue
            if not stamp.isdecimal() or len(stamp)>12 or len(digest)!=64:continue
            meta=file.lstat()
            if not stat.S_ISREG(meta.st_mode) or meta.st_nlink!=1:continue
            if now<int(stamp)+retention_seconds:
                licensed=query(f"""select exists(select from public.tv_schedule s
                   join tv_internal.licenses l on l.programme=s.channel
                   where s.id='{job}' and l.recording and l.begins<=now() and l.expires>now())""")
                if licensed!='f':continue
            with file.open('rb') as fp:
                if hashlib.file_digest(fp,'sha256').hexdigest()!=digest:continue
            if unchanged(file,meta):file.unlink()
        except (ValueError,FileNotFoundError):continue

def purge(destination,retention_seconds=86400):
    purge_quarantine(destination,retention_seconds=retention_seconds)
    expire()
    jobs=query("""select event,checksum from tv_internal.captures f where not exists(
    select from tv_agenda a where a.event=f.event and a.kind='record' and a.status in ('review','ready'))""")
    for line in jobs.splitlines():
        event,digest=line.split('|')
        event=str(uuid.UUID(event))
        file=destination/(event+'.mp4')
        if file.is_symlink():raise RuntimeError('invalid archive path')
        if file.exists():
            identity=file.lstat()
            if not stat.S_ISREG(identity.st_mode) or identity.st_nlink!=1:raise RuntimeError('not a private archive')
            with file.open('rb') as fp:
                if hashlib.file_digest(fp,'sha256').hexdigest()!=digest:
                    raise RuntimeError('archive identity changed')
            if not unchanged(file,identity):raise RuntimeError('archive changed during purge')
            file.unlink()
        query(f"delete from tv_internal.captures where event='{event}' and checksum='{digest}'")
def capture(source,destination,stop=None):
    destination.mkdir(exist_ok=True,mode=0o700)
    job=query("select tv_internal.claim_recording()")
    if not job:return
    job=str(uuid.UUID(job))
    tmp=destination/(job+'.part')
    output=destination/(job+'.mp4')
    proc=None
    sealed=False
    moved=False
    marker=destination/(job+'.claim')
    with marker.open('xb') as journal:
        journal.write(b'naxa-tv-v1')
        journal.flush()
        os.fsync(journal.fileno())
    try:
        channel,remaining=query(f"select channel,extract(epoch from ends_at-clock_timestamp()) from tv_schedule where id='{job}'").split('|')
        stream=source/(str(uuid.UUID(channel))+'.ts')
        if not stat.S_ISFIFO(stream.lstat().st_mode):raise RuntimeError('dedicated local FIFO required')
        seconds=float(remaining)
        if not math.isfinite(seconds) or seconds<=0:raise RuntimeError('slot ended')
        end=time.monotonic()+seconds
        proc=sp.Popen(['ffmpeg','-nostdin','-v','error','-n','-protocol_whitelist','file,pipe','-f','mpegts','-i',str(stream),'-map','0:v:0','-map','0:a?','-t',str(seconds),'-c','copy','-movflags','+faststart','-f','mp4',str(tmp)])
        while proc.poll() is None:
            if stop and stop.is_set():raise RuntimeError('stopped')
            if time.monotonic()>end+5:raise TimeoutError('feed timeout')
            if query(f"select exists(select from tv_agenda where event='{job}' and status='recording')")!='t':
                raise RuntimeError('capture cancelled')
            time.sleep(.3)
        if proc.returncode:raise RuntimeError('feed failed')
        duration=float(sp.check_output(['ffprobe','-v','error','-show_entries','format=duration','-of','csv=p=0',str(tmp)],timeout=8))
        if not math.isfinite(duration) or duration<=0 or abs(duration-seconds)>min(seconds*.15,2):raise RuntimeError('incomplete capture')
        with tmp.open('rb') as fp:digest=hashlib.file_digest(fp,'sha256').hexdigest()
        delay=max(0,end-time.monotonic())
        if stop is None:time.sleep(delay)
        elif stop.wait(delay):raise RuntimeError('stopped')
        tmp.chmod(0o600)
        tmp.rename(output)
        moved=True
        query(f"select tv_internal.seal_capture('{job}','{digest}',{output.stat().st_size})")
        sealed=True
    finally:
        if proc and proc.poll() is None:
            proc.kill()
            proc.wait()
        tmp.unlink(missing_ok=True)
        if not sealed:
            if moved:output.unlink(missing_ok=True)
            query(f"update tv_agenda set status='failed' where event='{job}' and kind='record' and status='recording'")
        marker.unlink(missing_ok=True)
if __name__=='__main__':
    os.umask(0o077)
    destination=Path(sys.argv[2])
    purge(destination)
    try:capture(Path(sys.argv[1]),destination)
    finally:purge(destination)
