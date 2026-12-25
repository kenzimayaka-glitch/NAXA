import {languages,tr} from '../naxa-portal/i18n.mjs';
import {products} from '../naxa-portal/catalogue.mjs';

// Each row is a whole text node. Never translate routes, catalogue names or asset paths.
const rows=[
 [
  "Business",
  "Business",
  "الأعمال"
 ],
 [
  "ERP & gestion",
  "ERP & management",
  "تخطيط الموارد والإدارة"
 ],
 [
  "Fintech",
  "Financial services",
  "الخدمات المالية"
 ],
 [
  "Edtech & emploi",
  "Education & jobs",
  "التعليم والتوظيف"
 ],
 [
  "Relier le savoir-faire des professionnels aux personnes et aux organisations qui en ont besoin.",
  "Find professionals with the skills your organisation needs.",
  "نربط أصحاب الخبرة بالأفراد والمؤسسات التي تحتاج إلى خدماتهم."
 ],
 [
  "Du comptoir au logement, donner de la continuité à des marchés encore fragmentés.",
  "Keep track of everyday work in shops, restaurants and rental properties.",
  "نساعد على متابعة العمل اليومي في المتاجر والمطاعم والعقارات المؤجرة."
 ],
 [
  "Donner à la finance de proximité et aux solidarités collectives les moyens de mieux s’organiser.",
  "Manage local financial services and group contributions.",
  "تنظيم الخدمات المالية المحلية ومساهمات المجموعات."
 ],
 [
  "Ouvrir des trajectoires, de la vie scolaire à l’autonomie professionnelle.",
  "From the classroom to a first job and beyond.",
  "من مقاعد الدراسة إلى أول وظيفة وما بعدها."
 ],
 [
  "Accéder",
  "Open",
  "فتح"
 ],
 [
  "Se renseigner",
  "Enquire",
  "استفسار"
 ],
 [
  "NAXA construit depuis le Cameroun des solutions numériques pour rapprocher les métiers, les personnes et les opportunités.",
  "Based in Cameroon, NAXA builds digital tools for work, services and education.",
  "تطوّر ناكسا في الكاميرون أدوات رقمية للعمل والخدمات والتعليم."
 ],
 [
  "NAXA — Construire aujourd’hui les solutions de demain",
  "NAXA — Building tomorrow’s tools today",
  "ناكسا — نبني اليوم أدوات الغد"
 ],
 [
  "Aller au contenu",
  "Skip to content",
  "تخطَّ إلى المحتوى"
 ],
 [
  "NAXA — accueil",
  "NAXA — Home",
  "ناكسا — الصفحة الرئيسية"
 ],
 [
  "Navigation principale",
  "Main navigation",
  "التنقل الرئيسي"
 ],
 [
  "Accueil",
  "Home",
  "الرئيسية"
 ],
 [
  "À propos",
  "About",
  "من نحن"
 ],
 [
  "Nos univers",
  "Solutions",
  "حلولنا"
 ],
 [
  "Contact ↗",
  "Contact ↗",
  "اتصل بنا ↗"
 ],
 [
  "Entreprendre depuis le Cameroun",
  "Based in Cameroon",
  "من الكاميرون"
 ],
 [
  "Construire aujourd’hui les",
  "Building",
  "نبني اليوم"
 ],
 [
  "solutions de demain.",
  "tomorrow’s tools today.",
  "أدوات الغد."
 ],
 [
  "Derrière chaque métier, des femmes et des hommes bâtissent leur avenir. Nous concevons des outils qui rapprochent leurs compétences, leurs activités et leurs opportunités.",
  "We build tools that help people manage their work, offer their skills and find opportunities.",
  "نصمّم أدوات تساعد الناس على تنظيم أعمالهم وعرض مهاراتهم والعثور على فرص جديدة."
 ],
 [
  "Explorer nos univers",
  "Explore our solutions",
  "استكشف حلولنا"
 ],
 [
  "Être utile ici. Grandir au-delà de nos frontières.",
  "Serving local needs, growing across borders.",
  "نخدم مجتمعنا ونتوسع خارج الحدود."
 ],
 [
  "Mettre en pause",
  "Pause",
  "إيقاف مؤقت"
 ],
 [
  "Reprendre le défilement",
  "Resume slideshow",
  "استئناف العرض"
 ],
 [
  "Les métiers de l’économie réelle — illustration.",
  "At work in Cameroon. Illustrative image.",
  "من واقع العمل اليومي. صورة توضيحية."
 ],
 [
  "À propos de NAXA",
  "About NAXA",
  "عن ناكسا"
 ],
 [
  "Comprendre le terrain. Puis bâtir.",
  "We start by learning how people work.",
  "نبدأ بفهم طبيعة العمل."
 ],
 [
  "La taille d’une activité ne devrait pas déterminer la qualité des outils auxquels elle a accès. Depuis le Cameroun, NAXA développe des solutions à partir des usages réels, avec une exigence de simplicité, de fiabilité et de respect des responsabilités de chacun.",
  "Every business deserves reliable tools, whatever its size. In Cameroon, we study how teams work so each person can carry out their responsibilities with simple, dependable software.",
  "تحتاج كل مؤسسة، مهما كان حجمها، إلى أدوات موثوقة. ندرس في الكاميرون كيف تعمل الفرق لنطوّر برامج بسيطة تساعد كل فرد على أداء مهامه."
 ],
 [
  "Notre écosystème",
  "Our products",
  "منتجاتنا"
 ],
 [
  "Des écosystèmes qui rapprochent les possibles.",
  "Find tools for your work.",
  "اعثر على أدوات تناسب عملك."
 ],
 [
  "Relier ce qui a longtemps évolué séparément : les personnes, les entreprises et les institutions. Nos solutions sont en développement et en déploiement progressif.",
  "We connect individuals, businesses and institutions. Our products are in development and are being rolled out in stages.",
  "نربط الأفراد والشركات والمؤسسات. ما زالت منتجاتنا قيد التطوير ونتيحها تدريجياً."
 ],
 [
  "Écosystèmes",
  "Product categories",
  "فئات المنتجات"
 ],
 [
  "Tous",
  "All",
  "الكل"
 ],
 [
  "Entrepreneurs, partenaires et institutions",
  "Entrepreneurs, partners and institutions",
  "رواد الأعمال والشركاء والمؤسسات"
 ],
 [
  "Les grandes constructions sont collectives.",
  "Work with us.",
  "تعاون معنا."
 ],
 [
  "Contacter NAXA",
  "Contact NAXA",
  "تواصل مع ناكسا"
 ],
 [
  "NAXA — retour en haut",
  "NAXA — Back to top",
  "ناكسا — العودة إلى الأعلى"
 ],
 [
  "Copyright © 2026 NAXA, All rights reserved.",
  "Copyright © 2026 NAXA. All rights reserved.",
  "جميع الحقوق محفوظة لناكسا © 2026."
 ],
 [
  "Rapprocher les patients des pharmacies participantes et donner aux officines les moyens de mieux organiser leur activité.",
  "Find participating pharmacies and help pharmacy teams manage daily operations.",
  "العثور على الصيدليات المشاركة ومساعدة فرقها على إدارة العمل اليومي."
 ],
 [
  "Faire de la sécurité une capacité d’organisation et de prévention, en rapprochant équipes et équipements compatibles.",
  "Coordinate security teams and compatible equipment to help prevent incidents.",
  "تنسيق عمل فرق الأمن والمعدات المتوافقة للوقاية من الحوادث."
 ],
 [
  "Donner aux établissements indépendants les moyens de mieux maîtriser la chaîne de l’accueil, de la réservation au départ.",
  "Manage guest stays in independent hotels from booking to checkout.",
  "إدارة إقامة النزلاء في الفنادق المستقلة من الحجز إلى المغادرة."
 ],
 [
  "Relier les métiers de service à leurs clients et donner aux professionnels une meilleure lecture de leur activité.",
  "Stay in touch with customers and track service requests.",
  "التواصل مع العملاء ومتابعة طلبات الخدمة."
 ],
 [
  "Réconcilier l’expérience du client et le travail des équipes, du service à la gestion du restaurant.",
  "Coordinate orders, table service and restaurant management.",
  "تنسيق الطلبات وخدمة الطاولات وإدارة المطاعم."
 ],
 [
  "Rendre visible la valeur du métier de braiseur, en facilitant le suivi des ventes, des coûts et des marges.",
  "Track sales, costs and margins at your grill.",
  "تتبّع المبيعات والتكاليف وهوامش الربح في مطعم المشويات."
 ],
 [
  "Rapprocher détaillants et distributeurs pour que l’information puisse circuler au rythme des marchandises.",
  "Keep retailers and distributors informed as goods change hands.",
  "تبادل المعلومات بين تجار التجزئة والموزعين مع انتقال البضائع."
 ],
 [
  "Rapprocher les logements des personnes qui les cherchent et favoriser une relation locative plus claire et mieux suivie.",
  "Find a home and keep rental agreements and payments organised.",
  "البحث عن سكن وتنظيم عقود الإيجار والمدفوعات."
 ],
 [
  "Donner aux réseaux de finance de proximité les outils pour suivre leurs opérations, leurs soldes et leurs commissions.",
  "Track transactions, balances and commissions across local service points.",
  "متابعة العمليات والأرصدة والعمولات في نقاط الخدمة المحلية."
 ],
 [
  "Donner une mémoire commune aux engagements collectifs, sans se substituer aux décisions des membres ni aux dépositaires des fonds.",
  "Keep a shared record of contributions. Members still make the decisions and custodians hold the funds.",
  "تسجيل المساهمات في سجل مشترك. يتخذ الأعضاء القرارات وتبقى الأموال لدى الجهات المؤتمنة عليها."
 ],
 [
  "Rapprocher les familles et les établissements autour de la vie scolaire, sans effacer le rôle des enseignants.",
  "Keep families and schools in touch about pupils’ school life.",
  "ربط الأسر بالمدارس لمتابعة الحياة الدراسية لأبنائهم."
 ],
 [
  "Rapprocher les compétences des opportunités et aider chacun à mieux préparer sa trajectoire professionnelle.",
  "Find opportunities that match your skills and plan your next career move.",
  "العثور على فرص تناسب مهاراتك والتخطيط للخطوة المهنية التالية."
 ],
 [
  "Suivre les demandes des clients, les abonnements et les missions de son équipe.",
  "Track customer requests, subscriptions and team assignments.",
  "متابعة طلبات العملاء والاشتراكات ومهام الفريق."
 ],
 [
  "Retrouver ses contacts, préparer ses visites et suivre ses objectifs commerciaux.",
  "Manage contacts, prepare visits and track sales targets.",
  "تنظيم جهات الاتصال والتحضير للزيارات ومتابعة أهداف المبيعات."
 ],
 [
  "Faire circuler la parole et donner une continuité aux échanges, au-delà des distances et des différences de langue.",
  "Meet across distances and languages and keep a record of discussions.",
  "عقد اجتماعات عبر المسافات واللغات والاحتفاظ بسجل للمناقشات."
 ]
];
const copy=new Map(rows.map(([fr,en,ar])=>[fr,{en,ar}]));
const names={fr:'Français',en:'English',ar:'العربية'};
const fixed=new Set([...products.map(p=>p.name),'NAXA','contact@naxa.cm','↗','↓']);
export function editions(html,esc){
 return languages.map(lang=>{
  const t=s=>{
   const translated=copy.get(s)?.[lang]??tr(s,lang);
   if(lang!=='fr'&&translated===s&&!fixed.has(s)&&!copy.has(s))throw Error('Missing '+lang+' · '+s);
   return esc(translated);
  };
  const file=l=>l==='fr'?'index.html':l+'.html';
  const nav='<nav class="wrap editions" aria-label="'+({fr:'Langues',en:'Languages',ar:'اللغات'})[lang]+'">'+languages.map(l=>'<a href="./'+file(l)+'" hreflang="'+l+'" lang="'+l+'" dir="auto"'+(lang===l?' aria-current="page"':'')+'>'+names[l]+'</a>').join('')+'</nav>';
  const out=html.replace(/>([^<>]+)</gu,(_,s)=>s.trim()?'>'+s.replace(s.trim(),()=>t(s.trim()))+'<':_).replace(/(aria-label="|name="description" content=")([^"]+)"/g,(_,a,v)=>a+t(v)+'"')
    .replace('lang="fr"','lang="'+lang+'" dir="'+(lang==='ar'?'rtl':'ltr')+'"')
    .replace('<header',nav+'<header')
    .replace('class="photo-pause"','class="photo-pause" data-stop="'+t('Mettre en pause')+'" data-start="'+t('Reprendre le défilement')+'"');
  return [file(lang),out];
 });
}
