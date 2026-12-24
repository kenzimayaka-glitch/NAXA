import {products} from './vitrine-copy.mjs';
const reduce=matchMedia('(prefers-reduced-motion: reduce)');
const filters=document.querySelector('[data-filters]');
if(filters){
 filters.hidden=false;
 let running, trace;
 const select=(value,event)=>{
  const former=filters.querySelector('label[data-previous]');
  const chosen=[...filters.querySelectorAll('input')].find(input=>input.value===value);
  if(!chosen)return;
  chosen.checked=true;
  document.querySelectorAll('.catalog-group').forEach(group=>{ group.hidden=value!=='all'&&group.dataset.sector!==value; });
  const start=former?.getBoundingClientRect(),end=chosen.parentElement.getBoundingClientRect();
  former?.removeAttribute('data-previous'); chosen.parentElement.dataset.previous='';
  running?.cancel();trace?.remove();
  if(reduce.matches||!event||!start||start.top!==end.top||start.left===end.left)return;
  trace=document.createElement('div');trace.className='filter-trace';trace.setAttribute('aria-hidden','true');
  Object.assign(trace.style,{top:(end.bottom-2)+'px',left:'0px',width:'1px',transformOrigin:'left'});
  document.body.append(trace);
  const render=(x,w)=>`translateX(${x}px) scaleX(${w})`;
  const lead=Math.min(start.left,end.left), span=Math.max(start.right,end.right)-lead;
  const node=trace;
  running=node.animate([{transform:render(start.left,start.width)},{transform:render(lead,span),offset:.42},{transform:render(end.left,end.width)}],{duration:240,easing:'cubic-bezier(.2,.8,.2,1)'});
  running.onfinish=()=>node.remove();
 };
 filters.addEventListener('change',e=>{if(e.target.matches('input'))select(e.target.value,true)});
 select('all',false);
 const showHash=()=>{
  const id=location.hash.slice(1);if(!/^[a-z0-9-]+$/.test(id))return;
  const target=document.getElementById(id);if(!target)return;
  if(target.closest('[hidden]'))select('all',false);
  const details=target.querySelector('details');if(details)details.open=true;
  if(target.matches('.product,.catalog-group'))requestAnimationFrame(()=>target.scrollIntoView({block:'start'}));
 };
 showHash();addEventListener('hashchange',showHash);
 document.querySelectorAll('.product details').forEach(details=>{
   const summary=details.querySelector('summary'),panel=details.querySelector('.product-detail');
   let current;
   summary.addEventListener('click',()=>{details.dataset.userAction='1';});
   details.addEventListener('toggle',()=>{
     current?.cancel();
     if(details.open&&details.dataset.userAction&&!reduce.matches)current=panel.animate([{opacity:0,transform:'translateY(-4px)'},{opacity:1,transform:'none'}],{duration:170,easing:'ease-out'});
     delete details.dataset.userAction;
   });
 });
}
const email=document.querySelector('[data-email]');
const specified=products.find(([slug])=>slug===new URL(location.href).searchParams.get('solution'));
if(email&&specified){
 const url=new URL(email.href);url.searchParams.set('subject',url.searchParams.get('subject')+' — '+specified[1]);email.href=url.href;
}
