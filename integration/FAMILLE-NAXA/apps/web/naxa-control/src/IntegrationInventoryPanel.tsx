import React,{useEffect,useRef,useState} from 'react';
import {integrationInventory} from './registry.mjs';
const states:any={active:'Active dans le registre',planned:'Planifiée — accès métier fermé',paused:'Suspendue',retired:'Retirée',unregistered:'Non inscrite'};
const mark=(v:boolean|null)=>v===null?'Non établi':v?'Élément présent':'Aucun élément enregistré';
const indicators:any={rooms:'Réunions',active_accounts:'Comptes actifs',open_tickets:'Tickets ouverts',organizations:'Entreprises',active_subscriptions:'Abonnements actifs',open_support:'Demandes ouvertes'};
function Summary({api,token,code}:any){
 const [row,setRow]=useState<any>(null),[busy,setBusy]=useState(false),[denied,setDenied]=useState(false);
 const seq=useRef(0);
 useEffect(()=>{
  const invalidate=()=>{seq.current++;setRow(null);setBusy(false);setDenied(false)};
  const visibility=()=>{if(document.hidden)invalidate()};
  document.addEventListener('visibilitychange',visibility);
  window.addEventListener('pagehide',invalidate);
  return()=>{document.removeEventListener('visibilitychange',visibility);window.removeEventListener('pagehide',invalidate)};
 },[]);
 useEffect(()=>{setRow(null);setDenied(false);setBusy(false);return()=>{seq.current++}},[api,token,code]);
 async function read(){
  const g=++seq.current;setRow(null);setDenied(false);setBusy(true);
  try{const value=await api.centralOverview(token,code);if(g===seq.current&&!document.hidden)setRow(value)}
  catch{if(g===seq.current)setDenied(true)}
  finally{if(g===seq.current)setBusy(false)}
 }
 useEffect(()=>{if(!row)return;const timeout=setTimeout(()=>setRow(null),60000);return()=>clearTimeout(timeout)},[row]);
 return <div><button disabled={busy} onClick={()=>void read()}>Actualiser les indicateurs {code==='grillad'?'GrillaD':'WideMeet'}</button>
 {denied&&<p role="alert">Accès ou service indisponible. Aucun chiffre affiché.</p>}
 {row&&<dl>{Object.keys(row).map(k=><div key={k}><dt>{indicators[k]}</dt><dd>{row[k].toLocaleString('fr-FR')}</dd></div>)}</dl>}</div>
}
export default function IntegrationInventoryPanel(props:any){
 const key=React.useMemo(()=>crypto.randomUUID(),[props.api,props.token,props.app]);
 if(!props.token)return null;
 return <InventorySession key={key} {...props}/>;
}
function InventorySession({api,token,app}:any){
 const [data,D]=useState<any>(null),[error,E]=useState(false),[busy,B]=useState(false);const generation=useRef(0);
 async function load(){const g=++generation.current;D(null);E(false);B(true);try{const d=integrationInventory(await api.integrationInventory(token));if(g===generation.current)D(app?{...d,items:d.items.filter((r:any)=>r.app_id===app)}:d)}catch{if(g===generation.current)E(true)}finally{if(g===generation.current)B(false)}}
 useEffect(()=>{void load();return()=>{generation.current++}},[api,token]);
 return <section><h3>Raccordement des solutions</h3><p>Diagnostic serveur du registre et des sources. La présence d’une table, d’une politique ou d’un enregistrement ne prouve ni l’intégration complète, ni une vente payée, ni l’accès d’un collaborateur. Une source absente de cette base peut être hébergée ailleurs.</p><button disabled={busy} onClick={()=>void load()}>Actualiser le diagnostic</button>{busy&&<p role="status">Chargement…</p>}{error&&<p role="status">Diagnostic indisponible. Aucun résultat présumé.</p>}{data&&<><p>Observé le {new Date(data.observed_at).toLocaleString('fr-CM',{timeZone:'Africa/Douala'})} · {data.items.length} solutions recensées.</p><div className="table"><table><thead><tr><th>Solution / registre</th><th>Sources natives identifiées</th><th>Éléments de raccordement central</th></tr></thead><tbody>{data.items.map((r:any)=><tr key={r.code??r.product}><td><strong>{r.product}</strong><br/><span>{states[r.registry_status]}</span>{(!app||app===r.app_id)&&r.registry_status==='active'&&['grillad','widemeet'].includes(r.code)&&<Summary api={api} token={token} code={r.code}/>}</td><td>{r.native_sources.length?r.native_sources.map((s:any)=><div key={s.relation}>{s.relation} — {s.present?'structure présente':'structure non observée'}</div>):'Contrat natif non résolu'}</td><td>Politique KYC : {mark(r.kyc_policy_present)}<br/>Tarif central : {mark(r.central_plan_present)}<br/>Mapping BA : {mark(r.ba_mapping_present)}<br/>Projection portefeuille récente : {mark(r.recent_portfolio_projection)}{r.native_provision_record_present!==null&&<><br/>Création native enregistrée : {mark(r.native_provision_record_present)}</>}</td></tr>)}</tbody></table></div></>}</section>
}
