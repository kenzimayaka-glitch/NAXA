import React,{useEffect,useState,useRef} from 'react';
import {identityAction,workspaceAccess,authorizedRequest} from './session.mjs';
import {marker,pack,readPage,verifyLetter} from './mail.mjs';
import {ChatMedia} from './ChatMedia';

const blank = {subject:'',body:'',file:'',signature:'',reply:null};
export function WorkMail({session,base,locale,onBack}) {
  const me = session.member_id;
  const tr = (fr,en)=>locale==='en'?en:fr;
  const [people,setPeople]=useState([]),[peer,to]=useState(''),[mail,list]=useState([]);
  const [draft,edit]=useState(blank),[pending,setPending]=useState(null),[message,note]=useState('');
  const [q,find]=useState(''),[cursor,page]=useState(null),[folder,select]=useState('all');
  const [files,index]=useState([]),[busy,lock]=useState(false),[archived,archive]=useState([]);
  const guard=useRef(false),alive=useRef(false);
  const media=import.meta.env.VITE_WIDEMEET_CHAT_MEDIA_ENABLED==='true';
  const check=()=>{if(!alive.current||!workspaceAccess(session,session.active_workspace_id))throw Error('SCOPE')};
  const req=async(action,data)=>{check();const r=await identityAction(base,session,'center-'+action,data);check();return r};
  const docs=async id=>{
    if(!media)return [];
    check();
    const r=await authorizedRequest(base,'chat-media',{action:'list',data:{peer_id:id}},session.access_token);
    check();return r.items;
  };
  async function task(fn) {
    if(guard.current)return;
    guard.current=true;lock(true);note('');
    try{await fn()}catch{
      list([]);index([]);page(null);
      note(tr("Accès ou résultat à vérifier. Actualisez avant de poursuivre.","Access or result unconfirmed. Refresh to continue."));
    } finally{guard.current=false;lock(false)}
  }
  async function loadContacts(){
    setPeople([]);
    const r=await req('contacts',{query:''});
    setPeople(r.items.filter(x=>x.member_id!==me));
  }
  useEffect(()=>{
    alive.current=true;void task(loadContacts);
    return ()=>{alive.current=false}
  },[]);
  async function read(id,prev=null) {
    const result=await req('thread',{peer_id:id,query:marker,page_size:20,...(prev?{before_id:prev}:{})});
    const rows=readPage(result.items,me,id);
    list(rows);page(result.next_before||null);return rows;
  }
  async function choose(id,keep=false){
    list([]);index([]);page(null);to(id);find('');select('all');
    if(!keep)edit(blank);
    if(id){await read(id);if(media)index(await docs(id))}
  }
  const field=(k,v)=>edit({...draft,[k]:v});
  async function send(){
    const id=peer;
    if(!id||!people.some(x=>x.member_id===id))throw Error("SCOPE");
    const body=draft.body.trim()+(draft.signature.trim()?'\n\n—\n'+draft.signature.trim():'');
    if(!draft.body.trim())throw Error('EMPTY');
    const cmd=pending||{peer_id:id,message_id:crypto.randomUUID(),
      body:pack({subject:draft.subject.trim(),body,file:draft.file}),...(draft.reply?{reply_to:draft.reply}:{})};
    if(cmd.peer_id!==id)throw Error('SCOPE');
    if(!pending){
      if(draft.file&&!(await docs(id)).some(x=>x.id===draft.file))throw Error('REVOKED');
      setPending(cmd);
      try{await req('send',cmd)}catch{/* Resolve uncertain commits by re-reading without resending. */}
    }
    await verifyLetter(()=>read(id),cmd);
    setPending(null);edit(blank);find('');select('sent');
    note(tr('Envoi confirmé par le serveur.','Server confirmed delivery to the outbox.'));
  }
  const shown=mail.filter(m=>(folder==='archive'?archived.includes(m.id):!archived.includes(m.id))&&
    (folder!=='sent'||m.outgoing)&&(folder!=='received'||!m.outgoing)&&
    (m.letter.subject+' '+m.letter.body).toLowerCase().includes(q.toLowerCase()));
  const discard=()=>!(draft.subject||draft.body||draft.file||draft.signature||pending)||
    confirm(tr("Quitter ce brouillon ? Un envoi non confirmé peut déjà avoir été enregistré.","Discard draft? A pending message may already have been stored."));
  return <section className="card" aria-label={tr("Courrier professionnel","Work mail")}>
    <button disabled={busy} onClick={()=>{if(discard())onBack()}}>{tr("Retour","Back")}</button>
    <h2>{tr("Courrier professionnel","Work mail")}</h2>
    <p>{tr("Courrier interne par correspondant. Brouillon et classement conservés pendant cette session de courrier. Les échanges restent visibles dans la conversation privée.","Internal mail by contact. Draft and filing last until this view closes. Mail is also visible in private chat.")}</p>
    <p role="status">{busy?tr("Chargement…","Loading…"):message}</p>
    <fieldset disabled={busy}>
      <label>{tr("Destinataire","Recipient")}<select value={peer} disabled={!!pending} onChange={e=>{
        const id=e.target.value;if(!peer||discard())void task(()=>choose(id,!peer))
      }}><option value="">{tr("Sélectionner","Select")}</option>{people.map(p=><option key={p.member_id} value={p.member_id}>{p.display_name}</option>)}</select></label>
      <button onClick={()=>task(async()=>{await loadContacts();if(peer){await read(peer);index(await docs(peer))}})}>{tr("Actualiser","Refresh")}</button>
      {peer&&<>
        <form onSubmit={e=>{e.preventDefault();void task(send)}}>
          <fieldset disabled={!!pending}>
            <legend>{draft.reply?tr("Réponse","Reply"):tr("Brouillon","Draft")}</legend>
            <label>{tr("Objet","Subject")}<input required maxLength={120} value={draft.subject} onChange={e=>field('subject',e.target.value)}/></label>
            <label>{tr("Texte","Body")}<textarea aria-label={tr("Texte","Body")} required maxLength={2000} value={draft.body} onChange={e=>field('body',e.target.value)}/></label>
            <label>{tr("Signature","Signature")}<input value={draft.signature} maxLength={160} onChange={e=>field('signature',e.target.value)}/></label>
            {media&&<label>{tr("Document déjà partagé","Previously shared file")}<select value={draft.file} onChange={e=>field('file',e.target.value)}>
              <option value="">{tr("Aucun","None")}</option>{files.map(x=><option key={x.id} value={x.id}>{x.name}</option>)}</select></label>}
          </fieldset>
          <button type="submit">{pending?tr("Vérifier sans renvoyer","Check without resending"):tr("Envoyer","Send")}</button>
          <button type="button" onClick={()=>{if(discard()){edit(blank);setPending(null)}}}>{tr("Effacer le brouillon","Discard draft")}</button>
        </form>
        <label>{tr("Dossier","Folder")}<select value={folder} onChange={e=>select(e.target.value)}>
          <option value="all">{tr("Tous","All")}</option><option value="received">{tr("Reçus","Inbox")}</option>
          <option value="sent">{tr("Envoyés","Sent")}</option><option value="archive">{tr("Archives de session","Session archive")}</option>
        </select></label>
        <label>{tr("Rechercher dans cette page","Search this page")}<input type="search" value={q} onChange={e=>find(e.target.value)}/></label>
        {shown.map(m=><article key={m.id}>
          <h3>{m.letter.subject}</h3><small>{m.outgoing?tr("Envoyé","Sent"):tr("Reçu","Received")} · {new Date(m.created_at).toLocaleString(locale)}</small>
          <p style={{whiteSpace:'pre-wrap',overflowWrap:'anywhere'}}>{m.letter.body}</p>
          {m.letter.file&&<p>{files.find(x=>x.id===m.letter.file)?.name||tr("Pièce indisponible","Attachment unavailable")}</p>}
          <button disabled={!!pending} onClick={()=>{if(discard())edit({...blank,subject:('Re: '+m.letter.subject).slice(0,120),reply:m.id})}}>{tr("Répondre","Reply")}</button>
          <button disabled={!!pending} onClick={()=>{if(discard()){void task(()=>choose('',true));edit({...blank,subject:('Fwd: '+m.letter.subject).slice(0,120),body:m.letter.body})}}}>{tr("Transférer le texte","Forward text")}</button>
          <button onClick={()=>archive(archived.includes(m.id)?archived.filter(x=>x!==m.id):[...archived,m.id])}>{archived.includes(m.id)?tr("Désarchiver","Unarchive"):tr("Archiver","Archive")}</button>
          <button disabled={!!pending} onClick={()=>{if(confirm(tr("Supprimer pour moi ?","Delete for me?")))void task(async()=>{await req('delete-self',{peer_id:peer,message_id:m.id});await read(peer)})}}>{tr("Supprimer pour moi","Delete for me")}</button>
        </article>)}
        {cursor&&<button onClick={()=>task(()=>read(peer,cursor))}>{tr("Page précédente","Older mail")}</button>}
      </>}
    </fieldset>
    {media&&peer&&<ChatMedia key={peer} base={base} session={session} locale={locale} peerId={peer}/>}
  </section>;
}
