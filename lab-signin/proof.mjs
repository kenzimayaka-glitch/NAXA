import {Buffer} from 'node:buffer';
import {createHash,verify} from 'node:crypto';

function check(value){if(!value)throw Error('POSSESSION_DENIED')}
const hex=x=>typeof x==='string'&&/^[a-f0-9]{64}$/.test(x);
const sha=x=>createHash('sha256').update(x).digest('hex');
function binary(text,max){
  check(typeof text==='string' && text.length<=max && /^[A-Za-z0-9_-]+$/.test(text));
  const out=Buffer.from(text,'base64url');
  check(out.toString('base64url')===text);
  return out;
}

// Called only after consuming an issuer ticket. No method or release is read from the reply.
export async function verifyPossession({profile,challenge,identity,proof},release,now=Date.now){
  check(['key-enroll','key-login','key-resume'].includes(profile));
  const {requestHash,expiresAt}=challenge;
  const fresh=()=>{const t=now();check(Number.isSafeInteger(t) && t<expiresAt && expiresAt-t<=90000)};
  check(binary(requestHash,43).length===32 && Number.isSafeInteger(expiresAt));
  fresh();
  const {packageName,versionCode,certificateSha256,apkSha256}=release;
  check(typeof packageName==='string' && /^[a-zA-Z0-9_.]+$/.test(packageName));
  check(Number.isSafeInteger(versionCode) && versionCode>0 && hex(certificateSha256) && hex(apkSha256));
  check(identity.versionCode===versionCode && identity.certificateSha256===certificateSha256 &&
    identity.apkSha256===apkSha256);
  check(proof && typeof proof==='object' && !Array.isArray(proof) &&
    Object.keys(proof).sort().join(',')==='installationSignature,publicKey');
  const der=binary(proof.publicKey,128),signature=binary(proof.installationSignature,96);
  const key=await crypto.subtle.importKey('spki',der,{name:'ECDSA',namedCurve:'P-256'},true,['verify']);
  check(Buffer.from(await crypto.subtle.exportKey('spki',key)).equals(der));
  const fp=sha(der);
  const pem='-----BEGIN PUBLIC KEY-----\n'+der.toString('base64').match(/.{1,64}/g).join('\n')+'\n-----END PUBLIC KEY-----\n';
  if(profile==='key-enroll'){
    check(identity.first===true && identity.pem===undefined);
    check(identity.fingerprint==='new' || (hex(identity.fingerprint) && identity.fingerprint===fp));
  }else{
    check(identity.fingerprint===fp && typeof identity.pem==='string');
    check(identity.pem.trim().replaceAll('\r','')===pem.trim());
  }
  const bytes=Buffer.from(['INSTALLATION-POSSESSION-V1',profile,requestHash,expiresAt,
    packageName,versionCode,certificateSha256,apkSha256,fp].join('\n'));
  check(verify('sha256',bytes,{key:der,format:'der',type:'spki'},signature));
  fresh();
  return {fingerprint:fp,pem,challengeSha256:sha(Buffer.from(requestHash))};
}

// The issuer resolves the actor, installation and immutable release before issuing a one-use ticket.
// This function accepts only decrypted server state, never a request body as state.
export async function completePossession(state,proof,release,ports){
  const {identity,profile,challenge,token,resume,refresh,rememberUntil,rememberNew}=state;
  check(!!token && identity.actor && identity.session && identity.organization && identity.app);
  check((profile==='key-resume')===(resume===true));
  check(!resume || (rememberUntil>Date.now() && !rememberNew && !!refresh));
  const signed=await verifyPossession({identity,profile,challenge,proof},release);
  if(profile==='key-enroll'){
    return ports.hold({token,identity:{...identity,fingerprint:signed.fingerprint,pem:signed.pem},
      ...(rememberNew?{refresh,rememberNew:true}:{})},'key-login');
  }
  check(profile==='key-login'||profile==='key-resume');
  const result=await ports.commit(resume?'renew':'bind',{...identity,proofId:crypto.randomUUID(),
    challengeSha256:signed.challengeSha256,proofExpiresAt:challenge.expiresAt});
  let deadline;
  if(resume){
    check(result?.remember_until===rememberUntil);
    deadline=rememberUntil;
  }else check(result===true);
  const ws=await ports.workspace(token);
  check(ws?.actor===identity.actor && ws.app_id===identity.app && ws.app_code===ports.appCode &&
    Array.isArray(ws.sites) && Array.isArray(ws.billing_orgs));
  if(rememberNew)deadline=(await ports.remember(identity))?.remember_until;
  if(rememberNew||resume)check(typeof refresh==='string' && refresh.length>0 &&
    Number.isSafeInteger(deadline) && deadline>Date.now() && deadline<=Date.now()+86400000);
  return {actor:identity.actor,access_token:token,...(deadline?{refresh_token:refresh,remember_until:deadline}:{})};
}
