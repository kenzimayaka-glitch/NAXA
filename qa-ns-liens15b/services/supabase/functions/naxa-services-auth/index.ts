function anonHeaders(extra: Record<string, string> = {}) {
  return { apikey: ANON_KEY, Authorization: "Bearer " + ANON_KEY, "Content-Type": "application/json", ...extra };
}
async function sha256(value: string) {
  const digest = await crypto.subtle.digest("SHA-256", new TextEncoder().encode(value));
  return Array.from(new Uint8Array(digest)).map((b) => b.toString(16).padStart(2, "0")).join("");
}
async function cardPrograms(authData:Record<string,unknown>, account:Record<string,unknown>,member:Record<string,unknown>,sites:string[]) {
  const token=authData.access_token;
  if(!sites.length||member.role_code!=="promoter"||account.password_change_required!==false||
     !token||typeof token!=="string")return [];
  try {
    const data=await rest("rpc/ns_cards_staff_v1",{method:"POST",redirect:"error",signal:AbortSignal.timeout(1800),
      headers:anonHeaders({Authorization:"Bearer "+token}),
      body:JSON.stringify({p_org:member.org_id,payload:{app:"naxa-services",action:"grants",org:member.org_id}})}) as Record<string,unknown>;
    const grants=data?.connected_card_programs;
    if(!Array.isArray(grants))return [];
    const seen=new Set<string>();
    const out=[];
    for(const row of grants){
      if(!row||!sites.includes(row.site)||!["points","visits","frequency","spend"].includes(row.code)||
        typeof row.program!=="string"||!/^[0-9a-f]{8}(-[0-9a-f]{4}){3}-[0-9a-f]{12}$/.test(row.program))return [];
      const key=row.site+":"+row.code;
      if(seen.has(key))return [];
      seen.add(key);
      out.push({site:row.site,program:row.program,code:row.code});
    }
    return out;
  }catch{return [];}
}
async function sessionPayload(authData: Record<string, unknown>, account: Record<string, unknown>) {
  if (account.status !== "active") throw new Error("ACCOUNT_NOT_ACTIVE");
  const member = await activeMember(String(account.id));
  if (!member) throw new Error("MEMBER_SCOPE_INVALID");
  const scopedSiteIds = await activeSiteIds(String(member.id), String(member.org_id));
  const siteRows = scopedSiteIds.length
    ? await rest(
      "ns_sites?select=id,code,name,address_label,phone_contact&org_id=eq." +
        encodeURIComponent(String(member.org_id)) + "&status=eq.active",
      { headers: serviceHeaders() },
    ) as Record<string, unknown>[]
    : [];
  const activeSites = (siteRows ?? [])
    .filter((site) => scopedSiteIds.includes(String(site.id)))
    .map((site) => ({
      id: String(site.id),
      code: String(site.code ?? ""),
      name: String(site.name ?? ""),
      address_label: String(site.address_label ?? ""),
      phone_contact: String(site.phone_contact ?? ""),
    }));
  // Return only active site records; never expose inactive or workstation-only scopes.
  const sites = activeSites.map((site) => site.id);
  let organizationRows: Record<string, unknown>[];
  try {
    organizationRows = await rest(
      "ns_organizations?select=display_name,business_mode,default_locale,activity_profile&id=eq." +
        encodeURIComponent(String(member.org_id)) + "&status=eq.active&limit=1",
      { headers: serviceHeaders() },
    ) as Record<string, unknown>[];
  } catch {
    // Backward-compatible session response before the v2 activity migration is installed.
    organizationRows = await rest(
      "ns_organizations?select=display_name,business_mode,default_locale&id=eq." +
        encodeURIComponent(String(member.org_id)) + "&status=eq.active&limit=1",
      { headers: serviceHeaders() },
    ) as Record<string, unknown>[];
  }
  const organization = organizationRows?.[0];
  if(!organization||!isNaxaBusinessMode(String(organization.business_mode??"")))throw new Error("ORGANIZATION_MODE_INVALID");
  let legalRows: Record<string, unknown>[] = [];
  try {
    legalRows = await rest(
      "ns_legal_acceptances?select=document_type,document_version&member_id=eq." +
        encodeURIComponent(String(member.id)),
      { headers: serviceHeaders() },
    ) as Record<string, unknown>[];
  } catch {
    // Missing v2 acceptance table means the client must show the legal acceptance flow.
  }
  const acceptedLegalDocuments = (legalRows ?? []).map((item) =>
    String(item.document_type) + ":" + String(item.document_version)
  );
  const sessionId = jwtClaim(String(authData.access_token ?? ""), "session_id");
  const deviceRows = sessionId ? await rest(
    "ns_devices?select=id&account_id=eq." + encodeURIComponent(String(account.id)) +
      "&session_id=eq." + encodeURIComponent(sessionId) + "&revoked_at=is.null&limit=1",
    { headers: serviceHeaders() },
  ) as Record<string, unknown>[] : [];
  const deviceId = String(deviceRows?.[0]?.id ?? "");
  if (!deviceId) throw new Error("DEVICE_SESSION_BINDING_REQUIRED");
  // Optional Services capability. A missing registry must never block login,
  // nor turn a role, a trial or a cached subscription into a grant.
  const programs=await cardPrograms(authData,account,member,sites);
  return {
    device_id: deviceId,
    access_token: authData.access_token,
    refresh_token: authData.refresh_token,
    expires_in: authData.expires_in ?? 3600,
    token_type: authData.token_type ?? "bearer",
    require_password_change: account.password_change_required === true,
    account: {
      member_id: member.id,
      display_name: member.display_name,
      role_code: member.role_code,
      organization_id: member.org_id,
      organization_name: organization.display_name ?? "",
      business_mode: organization.business_mode,
      default_locale: member.preferred_locale ?? organization.default_locale ?? "fr",
      activity_profile: organization.activity_profile ?? null,
      accepted_legal_documents: acceptedLegalDocuments,
      discovery_completed: Boolean(member.discovery_completed_at),
      tour_completed: Boolean(member.tour_completed_at),
      connected_card_programs: programs,
      active_site_ids: sites,
      active_sites: activeSites,
    },
  };
}
function jwtClaim(token: string, claim: string): string {
  try {
    const encoded = token.split(".")[1];
    if (!encoded) return "";
    const normalized = encoded.replace(/-/g, "+").replace(/_/g, "/");
    const padded = normalized + "=".repeat((4 - normalized.length % 4) % 4);
    const payload = JSON.parse(atob(padded)) as Record<string, unknown>;
    return String(payload[claim] ?? "");
  } catch {
    return "";
  }
}
function personalAlias(raw:unknown){
 if(typeof raw!=='string'||raw.length>128||/[\p{Cc}\p{Cf}]/u.test(raw))return null;
 const v=raw.normalize('NFKC').trim().toUpperCase();
 if(v.length<3||v.length>48||!/[A-Z]/.test(v)||!/^[A-Z0-9]+(?:[-._][A-Z0-9]+)*$/.test(v)||
 /^(ADMIN|ROOT|SUPPORT|KIOSKO|NAXA|MYNAXA|SYSTEM|NULL|ANONYMOUS|ANON|SERVICE|AUTHENTICATED|POSTGRES|PUBLIC|DEFAULT|NS|NX|NSEC|NH|GR|LY|BK|ZP|CT|WM|JB|CP|MN|N360|KS)([-._]|$)/.test(v))return null;
 return v;
}
async function personalStep(p_step:string,p_alias:string,p_native:string|null=null,p_lease:string|null=null){
 return await rest("rpc/ns_personal_login_step",{method:"POST",headers:serviceHeaders(),body:JSON.stringify({p_step,p_alias,p_native,p_lease})}) as {native?:string;lease?:string;ok?:boolean};
}
async function nativeLogin(value:unknown){
 const v=typeof value==="string"?value.trim().toUpperCase():"";
 if(/^NS-[A-Z0-9]{4,12}$/.test(v)&&await accountByLoginId(v))return v;
 const name=/^NS-[A-Z]+(?:-[A-Z0-9]+)*$/.test(v)&&v.length<=55?v:personalAlias(value);
 if(!name)return "";
 return (await personalStep('resolve',name)).native||"";
}
async function servicesCodeDigest(key:string,request:string,code:string){
 const utf=new TextEncoder();
 const k=await crypto.subtle.importKey('raw',utf.encode(key),{name:'HMAC',hash:'SHA-256'},false,['sign']);
 const bytes=await crypto.subtle.sign('HMAC',k,utf.encode('naxa-services:promoter:v1:'+request+':'+code));
 return Array.from(new Uint8Array(bytes),b=>b.toString(16).padStart(2,'0')).join('');
}
async function activationStep(p_step:string,p_login:string,p_digest:string|null=null,p_claim:string|null=null){
 return await rest("rpc/ns_control_promoter_activation",{method:"POST",headers:serviceHeaders(),body:JSON.stringify({p_step,p_login,p_digest,p_claim})}) as {ok:boolean; request_id?:string; user_id?:string; claim?:string};
}

async function activatePromoter(body:Record<string,unknown>,request:Request) {
 const identifier=String(body.identifier??'').trim().toUpperCase();
 const code=body.activation_code, personal=body.new_password;
 const denied={status:400,body:{message:"Activation impossible. Vérifiez les données ou contactez votre responsable."}};
 if(!/^NS-[0-9A-F]{12}$/.test(identifier)||typeof code!=="string"||!/^\d{6}$/.test(code)||typeof personal!=="string"||
   Array.from(personal).length<8 || Array.from(personal).length>64 || new TextEncoder().encode(personal).length>72 ||
   !/[a-z]/.test(personal)||!/[A-Z]/.test(personal)||!/[0-9]/.test(personal))return denied;
 const ip=request.headers.get("x-forwarded-for")?.split(",")[0]?.trim()??"unknown";
 const id=await sha256("naxa-services-activate:"+identifier),addr=await sha256("naxa-services-ip:"+ip);
 if(await isLimited(id,addr))return denied;
 const scope=await activationStep('scope',identifier);
 if(!scope?.ok||!scope.request_id){await recordAttempt(id,addr,false);return denied;}
 const digest=await servicesCodeDigest(SERVICE_ROLE_KEY,scope.request_id,code);
 const alias=body.personal_login?personalAlias(body.personal_login):"";
 if(alias===null)return denied;
 const lease=alias?(await personalStep("reserve",alias,identifier)).lease:null;
 if(alias&&!lease)return denied;
 const claim=await activationStep('claim',identifier,digest);
 if(!claim?.ok||!claim.user_id||!claim.claim){if(alias&&lease)await personalStep("cancel",alias,identifier,lease);await recordAttempt(id,addr,false);return denied;}
 const updated=await fetch(SUPABASE_URL+"/auth/v1/admin/users/"+encodeURIComponent(claim.user_id),{
  method:"PUT",headers:serviceHeaders(),redirect:"error",body:JSON.stringify({password:personal})
 });
 if(!updated.ok||(await updated.json()).id!==claim.user_id)throw Error('ACTIVATION_REVIEW');
 if(alias&&lease&&!(await personalStep("finish",alias,identifier,lease)).ok)throw Error("ALIAS_REVIEW");
 const done=await activationStep('finish',identifier,null,claim.claim);
 if(!done?.ok)throw Error('ACTIVATION_REVIEW');
 await recordAttempt(id,addr,true);
 return {status:200,body:{activated:true}};
}

