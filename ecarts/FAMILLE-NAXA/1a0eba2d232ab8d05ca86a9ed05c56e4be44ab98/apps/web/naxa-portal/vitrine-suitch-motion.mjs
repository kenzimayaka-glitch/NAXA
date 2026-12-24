const quiet=matchMedia('(prefers-reduced-motion: reduce)');
if('IntersectionObserver' in window&&!quiet.matches){
 const observer=new IntersectionObserver((entries)=>{
  for(const entry of entries){
   if(!entry.isIntersecting)continue;
   observer.unobserve(entry.target);
   if(quiet.matches)continue;
   entry.target.animate([{opacity:.94,transform:'translateY(15px)'},{opacity:1,transform:'none'}],{duration:400,easing:'ease',fill:'none'});
  }
 },{threshold:.15});
 document.querySelectorAll('[data-ref-reveal]').forEach(el=>observer.observe(el));
 quiet.addEventListener('change',()=>{if(quiet.matches){observer.disconnect();document.getAnimations().forEach(a=>a.cancel());}});
}
