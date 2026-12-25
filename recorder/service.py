"""Run from the repository root with a trusted feed directory and a dedicated archive."""
import argparse, concurrent.futures, fcntl, logging, os, signal, threading, time
from pathlib import Path
from capture import capture, purge, query, recover

def run(source, destination, workers, retention_hours=24):
    os.umask(0o077)
    destination.mkdir(exist_ok=True,mode=0o700)
    lock=(destination/'.recorder.lock').open('w')
    fcntl.flock(lock,fcntl.LOCK_EX | fcntl.LOCK_NB)
    recover(destination)
    stop=threading.Event()
    for sig in (signal.SIGINT,signal.SIGTERM):
        signal.signal(sig,lambda *_:stop.set())
    tasks=set()
    last=0
    with concurrent.futures.ThreadPoolExecutor(max_workers=workers) as pool:
        while not stop.is_set():
            for task in tuple(tasks):
                if not task.done():continue
                tasks.remove(task)
                if task.exception():logging.error('Capture ended: %s',type(task.exception()).__name__)
            try:
                if time.monotonic()-last>=10:
                    purge(destination,retention_hours*3600)
                    last=time.monotonic()
                if len(tasks)<workers:
                    count=int(query("""select count(distinct event) from public.tv_agenda
                        where kind='record' and status='scheduled' and starts_at<=now()"""))
                    for _ in range(min(count,workers-len(tasks))):
                        tasks.add(pool.submit(capture,source,destination,stop))
            except Exception:
                logging.exception('Scheduler unavailable')
                stop.wait(4)
            stop.wait(.5)
    purge(destination,retention_hours*3600)
    lock.close()

if __name__=='__main__':
    parser=argparse.ArgumentParser()
    parser.add_argument('source',type=Path)
    parser.add_argument('destination',type=Path)
    parser.add_argument('--workers',type=int,choices=range(1,17),default=3)
    parser.add_argument('--quarantine-hours',type=int,choices=range(25),default=24,
                        help='Maximum retention for unsealed captures, 0 for next purge. Revoked rights override this window.')
    args=parser.parse_args()
    run(args.source,args.destination,args.workers,args.quarantine_hours)
