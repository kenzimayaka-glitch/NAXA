import React,{useEffect,useRef,useState} from "react";
import {createRoot} from "react-dom/client";
import {createRecoveryClient} from "./zipple-recovery.mjs";
import "./recovery.css";
const env=import.meta.env;
let client=null;try{client=createRecoveryClient({url:env.VITE_ADMIN_SUPABASE_URL,key:env.VITE_ADMIN_PUBLIC_KEY})}catch{}
function App(){
 const [stage,setStage]=useState("login"),[email,setEmail]=useState(""),[password,setPassword]=useState(""),[factors,setFactors]=useState([]),[factor,setFactor]=useState(""),[code,setCode]=useState(""),[requests,setRequests]=useState([]),[selected,setSelected]=useState(null),[reason,setReason]=useState(""),[replacement,setReplacement]=useState(""),[confirmed,setConfirmed]=useState(false),[busy,setBusy]=useState(false),[message,setMessage]=useState("");
 const token=useRef(""),epoch=useRef(0),timer=useRef(null);
 const clear=()=>{epoch.current++;const old=token.current;token.current="";if(timer.current)clearTimeout(timer.current);setStage("login");setEmail("");setPassword("");setCode("");setFactors([]);setFactor("");setRequests([]);setSelected(null);setReason("");setReplacement("");setConfirmed(false);setBusy(false);return old};
 useEffect(()=>()=>{epoch.current++;if(timer.current)clearTimeout(timer.current);token.current=""},[]);
 const closeWorkspace=(message)=>{
   const old=clear();
   setMessage(message);
   if(old)client.logout(old).catch(()=>{});
 };
 const armTimer=()=>{
   const current=epoch.current;
   if(timer.current)clearTimeout(timer.current);
   timer.current=setTimeout(()=>{
     if(epoch.current===current)closeWorkspace("Session administrative expirée. Reconnectez-vous.")
   },9*60*1000);
 };
 const resetSelection=()=>{setSelected(null);setConfirmed(false);setReplacement("");setReason("")};
 const run=async(fn)=>{if(busy||!client)return;const generation=epoch.current;setBusy(true);setMessage("");try{await fn(generation)}catch(e){if(generation===epoch.current)setMessage(e?.message==="MFA_ENROLLMENT_REQUIRED"?"Aucun authentificateur TOTP vérifié. Contactez l’administration habilitée.":"Accès refusé ou opération indisponible. Vérifiez vos droits et votre session.")}finally{if(generation===epoch.current)setBusy(false)}};
 const signIn=e=>{e.preventDefault();const pw=password;setPassword("");run(async g=>{const s=await client.login(email,pw);if(g!==epoch.current){await client.logout(s.token).catch(()=>{});return}token.current=s.token;armTimer();setFactors(s.factors);setFactor(s.factors[0].id);setStage("mfa")})};
 const verify=e=>{e.preventDefault();const entered=code;setCode("");run(async g=>{const next=await client.verify(token.current,factor,entered);if(g!==epoch.current){await client.logout(next).catch(()=>{});return}token.current=next;try{const rows=await client.list(next);if(g!==epoch.current)return;setRequests(rows);setStage("workspace");armTimer()}catch{if(g!==epoch.current)return;const old=clear();if(old)await client.logout(old).catch(()=>{});setMessage("Ce compte ne dispose pas des droits ZIPPLE requis.")}})};
 const refresh=()=>run(async g=>{
   resetSelection();
   setRequests([]);
   try{
     const rows=await client.list(token.current);
     if(g===epoch.current)setRequests(rows)
   }catch{
     if(g===epoch.current)closeWorkspace("Session ou habilitation indisponible. Reconnectez-vous.")
   }
 });
 const complete=e=>{
   e.preventDefault();
   if(busy||!selected||!confirmed||!requests.includes(selected)||selected.state==="processing")return;
   const next=replacement;
   const id=selected.id;
   resetSelection();
   setRequests([]);
   run(async g=>{
     try{
       const latest=await client.list(token.current);
       if(g!==epoch.current)return;
       const target=latest.find(row=>row.id===id);
       if(!target || !["pending","failed"].includes(target.state) ||
          ["org_id","login_id","member_id","state","created_at"].some(key=>target[key]!==selected[key])){
         setRequests(latest);
         setMessage("La demande a changé. Vérifiez la liste avant de reprendre.");
         return;
       }
       await client.complete(token.current,id,reason,next);
       if(g!==epoch.current)return;
       const rows=await client.list(token.current);
       if(g!==epoch.current)return;
       setRequests(rows);
       setMessage(rows.some(row=>row.id===id)
         ?"Demande encore présente. Vérifiez son statut avant de poursuivre."
         :"Récupération résolue. Le serveur a confirmé la révocation des anciennes sessions.")
     }catch{
       if(g===epoch.current)closeWorkspace("Résultat non confirmé. Reconnectez-vous pour vérifier la demande avant toute reprise.")
     }
   })
 };
 const logout=()=>{const old=clear();setMessage("");const closed=epoch.current;if(old)client.logout(old).catch(()=>{if(epoch.current===closed)setMessage("Session locale fermée. Révocation distante non confirmée.")})};
 return <main className="console"><header><div><small>FAMILLE NAXA • ADMINISTRATION CENTRALE</small><h1>ZIPPLE | Récupération des comptes</h1><p>Accès réservé aux opérateurs habilités. Les autres applications restent indépendantes.</p></div>{stage!=="login"&&<button onClick={logout} className="secondary">Déconnexion</button>}</header>
 {!client?<section role="status"><h2>Configuration requise</h2><p>Le serveur et la clé publique Auth doivent être configurés. Aucun accès sans configuration.</p></section>:stage==="login"?<form onSubmit={signIn}><h2>Connexion opérateur</h2><label>Adresse technique de l’opérateur<input type="email" autoComplete="username" value={email} onChange={e=>setEmail(e.target.value)} required/></label><label>Mot de passe opérateur<input type="password" autoComplete="current-password" value={password} onChange={e=>setPassword(e.target.value)} required/></label><button disabled={busy||!email||!password}>Se connecter</button></form>:stage==="mfa"?<form onSubmit={verify}><h2>Authentification renforcée</h2><label>Authentificateur<select value={factor} onChange={e=>setFactor(e.target.value)}>{factors.map(f=><option key={f.id} value={f.id}>{f.name}</option>)}</select></label><label>Code de l’authentificateur<input inputMode="numeric" autoComplete="one-time-code" value={code} onChange={e=>setCode(e.target.value.replace(/\D/g,"").slice(0,6))} required/></label><button disabled={busy||code.length!==6}>Vérifier</button></form>:<section><div className="toolbar"><h2>Demandes de récupération</h2><button className="secondary" onClick={refresh} disabled={busy}>Actualiser</button></div>{requests.length===0?<p>Aucune demande ouverte.</p>:<div className="tableWrap"><table><thead><tr><th>Identifiant</th><th>Organisation</th><th>État</th><th>Reçue le</th><th>Action</th></tr></thead><tbody>{requests.map(q=><tr key={q.id}><td>{q.login_id}</td><td>{q.org_id}</td><td>{q.state==="failed"?"Échec — reprise contrôlée":q.state==="processing"?"En cours — intervention requise":"En attente"}</td><td>{new Date(q.created_at).toLocaleString("fr-FR")}</td><td><button disabled={busy||q.state==="processing"} onClick={()=>{setSelected(q);setReason("");setReplacement("");setConfirmed(false)}}>Traiter</button></td></tr>)}</tbody></table></div>}{selected&&<form onSubmit={complete}><h2>Traiter {selected.login_id}</h2><p>Vérifiez l’identité hors bande avant toute réinitialisation. Ne saisissez ni document d’identité ni secret dans le motif.</p><label>Motif vérifié (10 caractères minimum)<textarea value={reason} onChange={e=>setReason(e.target.value)} minLength={10} maxLength={500} required/></label><label>Nouveau mot de passe temporaire<input type="password" autoComplete="new-password" value={replacement} onChange={e=>setReplacement(e.target.value)} minLength={12} maxLength={128} required/></label><label className="check"><input type="checkbox" checked={confirmed} onChange={e=>setConfirmed(e.target.checked)}/> Identité vérifiée et canal de remise sécurisé convenu.</label><button disabled={busy||!confirmed||reason.trim().length<10||replacement.length<12}>Confirmer la récupération</button><button type="button" className="secondary" onClick={()=>{setSelected(null);setReplacement("");setReason("");setConfirmed(false)}}>Annuler</button></form>}</section>}
 {message&&<p role="status" className="notice">{message}</p>}<footer>Les codes TOTP et mots de passe ne sont pas conservés dans le navigateur. L’autorisation effective est vérifiée sur le serveur.</footer></main>
}
createRoot(document.getElementById("root")!).render(<App/>);
