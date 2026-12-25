import * as XLSX from "xlsx";
import {DsfError} from "./transport";
import {annexSheets,inspectWorkbook,validateAnnexes,type WorkbookTemplate,type ReviewTrace,type ReviewPair} from "./workbook";
type Input={id:string; exercise:number; sha256:string; revision:number; decisions:unknown; sealed:boolean};
function pairRow(p:ReviewPair){
 const delta=p.state==="unverified"||p.left===null||p.right===null?"":String(BigInt(p.left)-BigInt(p.right));
 return [p.from,p.to,p.left===null?"":String(p.left),p.right===null?"":String(p.right),delta,
  p.state==="matched"?"Concordant":p.state==="mismatch"?"Écart":"Non vérifié"];
}

/** Independent, values-only report. Never change the source or record an official submission. */
export async function annexReport(t:WorkbookTemplate,item:Input,bytes:Uint8Array,original:Uint8Array){
 if(item.sealed!==true||!Number.isSafeInteger(item.revision)||item.revision<1)throw new DsfError("DSF_WORKBOOK_REVIEW_REQUIRED",409);
 const decisions=validateAnnexes(t,item.decisions,true);
 const trace:ReviewTrace={links:[],statements:[]};
 const audit=await inspectWorkbook(bytes,t,original,trace);
 if(audit.sha256!==item.sha256)throw new DsfError("DSF_WORKBOOK_INTEGRITY",409);
 if(!audit.arithmetic||!audit.reconciliation||!audit.statementChecks||trace.statements.length!==4||
    trace.links.length!==audit.reconciliation.matched+audit.reconciliation.missing+audit.reconciliation.mismatch)
   throw new DsfError("DSF_WORKBOOK_INTEGRITY",409);
 const out=XLSX.utils.book_new();
 function sheet(title:string,rows:string[][],widths:number[]){
  // String cells preserve exact integers and literal references beginning with "=".
  const page=XLSX.utils.aoa_to_sheet(rows);
  page["!cols"]=widths.map(wch=>({wch}));
  XLSX.utils.book_append_sheet(out,page,title);
 }
 sheet("Relecture",[
  ["Bordereau interne DSF","Relecture locale, sans dépôt ni validation officielle"],
  ["Modèle",t.id],["Exercice",String(item.exercise)],["Import",item.id],["Empreinte SHA-256",item.sha256],
  ["Révision des annexes",String(item.revision)],["Annexes",String(decisions.length)],
  ["Formules modifiées",String(audit.formulaDifferences)],["Erreurs de calcul mémorisées",String(audit.cachedErrors)],
  ["Calculs concordants",String(audit.arithmetic.matched)],["Calculs en écart",String(audit.arithmetic.mismatch)],
  ["Calculs non vérifiés",String(audit.arithmetic.missing)],["Calculs non pris en charge",String(audit.arithmetic.unsupported)],
  ["Liens directs",String(trace.links.length)],["Totaux examinés",String(trace.statements.length)],
  ["Lecture","Les cellules vides ou non vérifiées ne valent pas zéro."],
  ["Portée","Valeurs mémorisées dans le classeur et montants déclarés. Aucun recalcul par Excel."]
 ],[32,88]);
 sheet("Annexes",[["Feuille","Décision","Justificatif","Annexe (FCFA)","Comptabilité (FCFA)","Écart (FCFA)","Rapprochement"],
  ...annexSheets(t).map(name=>{
   const r=decisions.find(x=>x.name===name)!;
   const v="amounts" in r?r.amounts:undefined;
   return [name,r.decision==="excluded"?"Écartée":"Applicable",r.evidence,v?.annex??"",v?.ledger??"",v?.difference??"",
     r.decision==="excluded"?"Sans objet":v?"Concordant":"Non chiffré"];
  })],[28,18,60,22,22,22,22]);
 const columns=["Source","Cible","Source (FCFA)","Cible (FCFA)","Écart (FCFA)","Contrôle"];
 sheet("Totaux",[["État","Période",...columns],...trace.statements.map((p,i)=>{
  const row=audit.statementChecks!.rows[i];
  return [row.kind==="balance"?"Bilan":"Résultat",row.period,...pairRow(p)];
 })],[18,14,32,32,22,22,22,19]);
 sheet("Liens directs",[columns,...trace.links.map(pairRow)],[32,32,22,22,22,19]);
 return new Uint8Array(XLSX.write(out,{type:"array",bookType:"xlsx",compression:true}));
}
