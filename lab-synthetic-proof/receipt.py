"""Independent lab only. Fake records and synthetic application identity, never an admission service."""
from dataclasses import dataclass, replace, asdict
import hashlib, os, pathlib, re, tempfile, subprocess, secrets, shutil
from concurrent.futures import ThreadPoolExecutor

def digest(data):
    return hashlib.sha256(data).hexdigest()

def token():
    return secrets.token_hex(32)

def run(*args):
    return subprocess.run(args, check=True, capture_output=True, text=True, timeout=35).stdout.strip()

def measured_metadata(badging, verify):
    # Parse constrained Android CLI evidence. The parser alone is never a trust source.
    package_lines=[s for s in badging.splitlines() if s.startswith('package:')]
    if len(package_lines)!=1:
        raise ValueError()
    p=re.fullmatch(r"package: name='([\w.]+)' versionCode='([1-9][0-9]*)' versionName='([^']+)'(?: [A-Za-z]+='[^']*')*",package_lines[0].strip(),flags=re.ASCII)
    if not p or re.search(r'\bsplit=|\bversionCodeMajor=|application-debuggable|application-testOnly',badging):
        raise ValueError()
    lines=[s.strip() for s in verify.splitlines()]
    certs=[s for s in lines if 'certificate SHA-256 digest:' in s]
    if len(certs)!=1 or lines.count("Verifies")!=1 or lines.count("Number of signers: 1")!=1:
        raise ValueError()
    if not any(s.startswith("Verified using v2 scheme ") and s.endswith(": true") for s in lines):
        raise ValueError()
    if any(s.startswith(("ERROR","WARNING","DOES NOT VERIFY","Signer #2 ")) for s in lines):
        raise ValueError()
    signer=re.fullmatch(r"Signer #1 certificate SHA-256 digest: ([0-9a-f]{64})",certs[0])
    if not signer:
        raise ValueError()
    return (p[1], int(p[2]),p[3],signer[1])

def read_local_artifact(path, tools):
    # Future offline measurement ONLY, no state changes, no keys or signing.
    def sha():
        with path.open("rb") as f:
            return hashlib.file_digest(f,'sha256').hexdigest()
    if path.is_symlink() or not path.is_file():
        raise ValueError()
    first=sha()
    verify=run(str(tools/"apksigner"),"verify","--verbose","--print-certs","--min-sdk-version","26","--max-sdk-version","35","-Werr",str(path))
    manifest=run(str(tools/"aapt2"),"dump","badging",str(path))
    meta=measured_metadata(manifest,verify)
    if sha()!=first:
        raise ValueError()
    return meta+(first,)

@dataclass(frozen=True)
class Receipt:
    app:str
    code:int
    name:str
    signer:str
    apk:str
    source:str
    inventory:str
    flow:str
    build:str
    archive:str
    decision:str
    expires:int

# Simulation of independent, server-side evidence, not assertions provided by a device.
class LabEvidence:
    def __init__(self):
        self.certificate=token()
        self.artifact=secrets.token_bytes(256)
        self.history={v:token() for v in (8,9,10,11,12,13,14)}
        self.lock=Receipt("org.example.isolation",19,"0.1.18",self.certificate,digest(self.artifact),
                          secrets.token_hex(20),token(),token(),token(),token(),token(),500)
        self.origin=self.lock
        self.reviewer=self.lock
        self.archive=self.artifact
        self.tools=(self.lock.app,19,self.lock.name,self.certificate)
        self.fresh=True
        self.revoked=set()
        self.independent=True
        self.edge_a=self.lock
        self.edge_b=self.lock
        self.tick=100
    def eligible(self,e):
        if type(e) is not Receipt or type(e.code) is not int or type(e.expires) is not int:
            return False
        if not (e==self.lock==self.origin==self.reviewer==self.edge_a==self.edge_b):
            return False
        return (self.independent is True and self.fresh is True and self.tick<e.expires and
                self.tools==(e.app,e.code,e.name,e.signer) and e.code==19 and e.app=="org.example.isolation"
                and e.name=="0.1.18" and e.signer==self.certificate and
                digest(self.artifact)==digest(self.archive)==e.apk and e.apk not in self.history.values()
                and not {e.apk,e.signer,e.build,e.decision,e.flow}.intersection(self.revoked))

def test_evidence(tools,base):
    lab=LabEvidence()
    e=lab.lock
    assert lab.eligible(e)
    passed=0
    for k,value in asdict(e).items():
        altered=replace(e,**{k:(value+1 if type(value) is int else token())})
        assert not lab.eligible(altered)
        passed+=1
    for code in (True,19.0,"19",None,18,20):
        assert not lab.eligible(replace(e,code=code))
        passed+=1
    for field,value in [('edge_a',None),('edge_b',None),('reviewer',None),('origin',None),('tools',None),
                        ('artifact',b'changed'),('archive',b'changed'),('independent',False),
                        ('tick',e.expires),('fresh',False),('fresh',None),('certificate',token())]:
        old=getattr(lab,field)
        setattr(lab,field,value)
        assert not lab.eligible(e)
        setattr(lab,field,old)
        passed+=1
    for value in (e.apk,e.signer,e.build,e.decision,e.flow):
        lab.revoked.add(value)
        assert not lab.eligible(e)
        lab.revoked.clear()
        passed+=1
    lab.history[8]=e.apk
    assert not lab.eligible(e)
    print("RECEIPT denials",passed+1,"synthetic_only")
    a=f"package: name='{e.app}' versionCode='19' versionName='0.1.18'"
    b=f"Verifies\nVerified using v2 scheme (APK Signature Scheme v2): true\nNumber of signers: 1\nSigner #1 certificate SHA-256 digest: {e.signer}"
    assert measured_metadata(a,b)==lab.tools
    n=0
    for x,y in [(a+"\n"+a,b),(a+" split='feature'",b),(a+" versionCodeMajor='1'",b),(a+"\napplication-debuggable",b),
                (a.replace("19","019"),b),(a,b.replace("true","false")),(a,b.replace("signers: 1","signers: 2")),
                (a,b+"\nSigner #2 certificate SHA-256 digest: "+token()),(a,b+"\nWARNING: test"),(a,"")]:
        try: measured_metadata(x,y)
        except ValueError: n+=1
        else: raise AssertionError()
    assert n==10
    # Real negative verification with the official SDK, never read a product APK.
    broken=base/"invalid.apk"
    broken.write_bytes(b"invalid synthetic payload")
    try: read_local_artifact(broken,tools)
    except subprocess.CalledProcessError as exc:
        assert exc.cmd[1]=="verify" and "zip" in (exc.stdout+exc.stderr).lower()
    else: raise AssertionError()
    print("METADATA parser_denials",n,"SDK_invalid_rejected=1","real_positive=0")

def test_store(folder):
    lab=LabEvidence()
    e=lab.lock
    pg=pathlib.Path(run("pg_config","--bindir"))
    data=folder/"store"
    env=dict(HOME=str(folder),PATH="/usr/bin:/bin",LANG="C",LC_ALL="C")
    def psql(s):
        job=subprocess.run([pg/"psql","-XqtA","-h",str(folder),"-U","lab","-d","postgres","-v","ON_ERROR_STOP=1"],
            input=s,text=True,capture_output=True,env=env,timeout=25)
        if job.returncode:
            print(job.stderr[:360])
            raise AssertionError("local SQL")
        return job.stdout.strip()
    def ctl(*args):
        subprocess.run([pg/"pg_ctl","-D",data,*args],env=env,check=True,timeout=30,stdout=subprocess.DEVNULL)
    subprocess.run([pg/"initdb","--auth-local=trust","--auth-host=reject","-U","lab","-D",data],
        env=env,check=True,timeout=30,stdout=subprocess.DEVNULL)
    ctl("-o",f"-k {folder} -c listen_addresses='' -c unix_socket_permissions=0700","-l",folder/"pg.log","-w","start")
    try:
        assert psql("show listen_addresses;")==""
        print("DATABASE",psql("show server_version_num;"),"socket restricted")
        psql(pathlib.Path("schema.sql").read_text())
        def q(x):
            assert type(x) is str and re.fullmatch("[a-z0-9.]+",x)
            return "'"+x+"'"
        def put(v,h,receipt):
            return f"insert into registry values({v},{q(e.app)},{q('0.1.'+str(v-1))},{q(e.signer)},{q(h)},{q(receipt)},false);"
        psql("".join(put(v,h,token()) for v,h in lab.history.items()))
        history="select row_to_json(r) from registry r where v<19 order by v;"
        baseline=psql(history)
        arms=('enrol','known','resume','action')
        def test_allowed(v=19,app=e.app,name=e.name,cert=e.signer,h=e.apk,action='enrol'):
            assert type(v) is int
            return f"select allowed({v},{q(app)},{q(name)},{q(cert)},{q(h)},{q(action)});"
        def outcomes(cases,expected):
            assert psql(''.join(cases)).splitlines()==[expected]*len(cases)
        def validate_old():
            assert psql(history)==baseline
            outcomes([test_allowed(k,name="0.1."+str(k-1),h=v,action=m)
                       for k,v in lab.history.items() for m in arms if k>=10],"t")
            outcomes([test_allowed(k,name="0.1."+str(k-1),h=v,action=m)
                       for k,v in lab.history.items() for m in arms if k<10],"f")
        def all19(expect):
            outcomes([test_allowed(action=mode) for mode in arms],expect)
        def event(t,s,v,op):
            assert all(type(x) is int for x in [t,s,v])
            return f"insert into pending values({t},{s},{v},{q(op)},false);"
        def use(t,s,v,op,auth='true',proof='true'):
            return f"select finish_once({t},{s},{v},{q(op)},{auth},{proof});"
        validate_old()
        all19("f")
        psql(f"update checks set gate_a={q(e.decision)},gate_b={q(e.decision)};")
        all19("f")
        assert lab.eligible(e)
        psql("begin;update checks set gate_a=null,gate_b=null;"+put(19,e.apk,e.decision)+"commit;")
        all19("f")
        for a,b in [(e.decision,token()),(token(),e.decision)]:
            psql(f"update checks set gate_a={q(a)},gate_b={q(b)};")
            all19("f")
        psql(f"update checks set gate_a={q(e.decision)},gate_b={q(e.decision)};")
        all19("t")
        validate_old()
        wrong=[test_allowed(app='org.different'),test_allowed(cert=token()),test_allowed(h=token()),
               test_allowed(name='0.1.19'),test_allowed(action='unknown')]
        wrong.extend(test_allowed(v=code) for code in [0,8,9,10,11,12,13,14,15,16,17,18,20,21])
        outcomes(wrong,"f")
        for mode in ("trust=false","trust=null","minimum=20"):
            psql(f"update checks set {mode};")
            all19("f")
            psql("update checks set trust=true,minimum=1;")
        print("PARITY closed_stages=5 modes=4 exact=4 tuple_denials",len(wrong),"unavailable_or_floor=12")
        for ticket,actor,version,op in [(1,50,14,'known'),(2,51,19,'enrol'),(3,52,19,'known'),
                                       (4,53,14,'known'),(5,53,19,'resume'),(6,53,14,'resume')]:
            assert psql(event(ticket,actor,version,op)+use(ticket,actor,version,op))=='t'
        for t,auth,proof in [(10,'false','true'),(11,'true','false'),(12,'true','null')]:
            assert psql(event(t,t,19,'known')+use(t,t,19,'known',auth,proof))=='f'
            assert psql(use(t,t,19,'known'))=='f'
        psql(event(15,55,19,'known'))
        with ThreadPoolExecutor(max_workers=6) as pool:
            results=list(pool.map(lambda _:psql(use(15,55,19,'known')),range(6)))
        assert results.count('t')==1 and results.count('f')==5
        print("CONCURRENT submissions=6 accepted=1 invalid_proof_or_rights=3 replay_denied=3")
        # A receipt withdrawal may target sessions currently presenting an older approved version.
        psql(event(16,52,14,'resume')+event(17,56,19,'enrol')+event(18,50,19,'resume'))
        assert psql("select bool_and(can_read(sid)) from grants_lab;")=="t"
        def withdraw(dig=e.apk,issuer=e.signer,decision=e.decision):
            return f"select withdraw({q(dig)},{q(issuer)},{q(decision)});"
        outcomes([withdraw(token()),withdraw(issuer=token()),withdraw(decision=token())],"f")
        assert psql("begin;"+withdraw()+"rollback;")=="t"
        all19("t")
        assert psql("select bool_and(can_read(sid)) from grants_lab;")=="t"
        # Counterexample: checking only the presented version lets a prior session survive.
        assert psql("begin; update registry set dead=true where v=19;"
            "select active and remembered and last_v=14 from grants_lab where sid=53;"
            "select can_read(53);rollback;")=="t\nf"
        assert psql(withdraw())=="t"
        assert psql(withdraw())=="f"
        validate_old()
        all19("f")
        assert psql("select count(*) from grants_lab where not active and not remembered and not can_read(sid);")=="4"
        assert psql("select can_read(50);")=="t"
        outcomes([use(16,52,14,'resume'),use(17,56,19,'enrol'),use(18,50,19,'resume')],"f")
        for n,sid in enumerate((51,52,53,55),start=30):
            assert psql(event(n,sid,14,'resume')+use(n,sid,14,'resume'))=="f"
        assert psql(event(40,50,14,'resume')+use(40,50,14,'resume'))=="t"
        psql(f"update checks set gate_a={q(e.decision)},gate_b={q(e.decision)};")
        all19("f")
        assert psql("select count(*) from registry where v=19 and dead;")=="1"
        validate_old()
        print("WITHDRAW mismatches=3 rollback=1 stale_edge_denied=4 closed_sessions=4 inflight=3 cross_resume_denied=4 legacy_session=1 history_preserved=7")
    finally:
        ctl("-m","fast","-w","stop")

if __name__=="__main__":
    assert __debug__ and os.getenv("GITHUB_ACTIONS")=="true"
    tools=pathlib.Path(os.environ['ANDROID_HOME'])/"build-tools"/"35.0.0"
    with tempfile.TemporaryDirectory(prefix="decision-",dir="/tmp") as tmp:
        base=pathlib.Path(tmp)
        test_evidence(tools,base)
        test_store(base)
    print("FINISHED ephemeral_store_removed",not base.exists(),"NO_REAL_ADMISSION")
