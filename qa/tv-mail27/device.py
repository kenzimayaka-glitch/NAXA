import pexpect,time,re,os,sys,shlex
from pathlib import Path
p=Path(os.environ['LAB'])
assert os.environ['RUNNER_ENVIRONMENT']=='github-hosted'
emu=pexpect.spawn(os.environ['ANDROID_HOME']+'/emulator/emulator',
 ['-avd','mail27','-no-window','-gpu','swiftshader','-feature','-Vulkan','-cores','2','-no-audio','-no-boot-anim','-no-snapshot','-sdcard',str(p/'card.img'),'-shell','-no-metrics'],
 timeout=240,encoding='utf-8',codec_errors='replace',echo=False,dimensions=(50,255))
def call(cmd):
    tag="FIN"+str(time.monotonic_ns())
    emu.sendline(": | ( "+cmd+"; echo "+tag+"=$? ) 2>&1 | cat")
    emu.expect(tag+r"=([0-9]+)")
    out=emu.before.replace("\r","").strip()
    if emu.match.group(1)!="0":raise RuntimeError("Device command")
    return out
def run():
    for i in range(60):
        emu.sendline('if [ "$(getprop sys.boot_completed)" = "1" ]; then echo BOOT_$((55+29)); fi')
        try:
            emu.expect("BOOT_84",timeout=3)
            break
        except pexpect.TIMEOUT:time.sleep(1)
    else:raise RuntimeError("boot")
    time.sleep(7)
    assert '35' in call('getprop ro.build.version.sdk')
    print('TV27_BOOT_35',flush=True)
    call('input keyevent 82')
    call('wm size 1080x2400')
    call('wm density 360')
    for name in ('window_animation_scale','transition_animation_scale','animator_duration_scale'):
        call('settings put global '+name+' 0')
    mount=re.search(r'([A-Fa-f0-9]{4}-[A-Fa-f0-9]{4})',call('ls /storage'))
    assert mount
    for name in ('app','test'):
        apk='/data/local/tmp/'+name+'.apk'
        call('cp /storage/'+mount.group(1)+'/'+name+'.apk '+apk)
        assert 'Success' in call('pm install -t '+apk)
    print('TV27_INSTALLED',flush=True)
    call("am start -n cm.naxa.tv.test/cm.naxa.tv.PilotWindow27")
    foreground=False
    for attempt in range(145):
        time.sleep(1)
        result=call('logcat -d -v brief -s Mail27:I')
        if not foreground and 'MAIL_STAGE_FOREGROUND' in result:
            call('am start -W -n cm.naxa.tv/.HostedWindow')
            foreground=True
        if 'TEST_DONE_' in result or 'TEST_START_false' in result:break
    print(re.findall(r'TEST_(?:START|DONE)_(?:true|false)|MAIL_STAGE_[A-Z_]+|FAIL_[A-Za-z]+_[0-9a-z]+',result),flush=True)
    if "TEST_DONE_true" not in result or 'MAIL_STAGE_CORRECT' not in result:
        traces=call("logcat -d -v brief -s AndroidRuntime:E TestRunner:E AndroidJUnitRunner:E")
        print(re.findall(r'[A-Za-z]+Exception|[A-Za-z]+Error|MailPilot27.kt:[0-9]+',traces)[-18:])
        raise RuntimeError('test failed')
    print('TV27_UI_SUCCESS')
try:
    run()
except BaseException as e:
    print('TV27_AVD_FAILED',type(e).__name__,flush=True)
    if isinstance(e,pexpect.EOF):print([x[:120] for x in emu.before.splitlines() if 'ERROR' in x or 'PANIC' in x][:4])
    sys.exit(1)
finally:
    emu.close(force=True)
