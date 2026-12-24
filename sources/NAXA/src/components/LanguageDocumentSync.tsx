"use client";
import { useEffect, useSyncExternalStore } from "react";

export type Language = "fr"|"en"|"ar";
let volatileLanguage: Language | undefined;
export function selectLanguage(language: Language) {
  try {
    localStorage.setItem("naxa-langue",language);
    volatileLanguage=undefined;
  } catch {
    volatileLanguage=language;
  }
  document.documentElement.lang=language;
  document.documentElement.dir=language==="ar"?"rtl":"ltr";
  window.dispatchEvent(new CustomEvent("naxa-language-updated",{detail:{language}}));
}
function current():Language {
  if (volatileLanguage) return volatileLanguage;
  try {
    const value=localStorage.getItem("naxa-langue");
    if(value==="ar"||value==="en"||value==="fr") return value;
  } catch {}
  return "fr";
}
function watch(update:()=>void) {
  window.addEventListener("naxa-language-updated",update);
  window.addEventListener("storage",update);
  return ()=>{
    window.removeEventListener("naxa-language-updated",update);
    window.removeEventListener("storage",update);
  };
}
export function useLanguage() {
  return useSyncExternalStore(watch,current,()=>"fr" as Language);
}
export function LanguageDocumentSync() {
  const lang=useLanguage();
  useEffect(()=>{
    document.documentElement.lang=lang;
    document.documentElement.dir=lang==="ar"?"rtl":"ltr";
  },[lang]);
  return null;
}
export function LanguagePicker() {
  const lang=useLanguage();
  return <select className="ms-auto min-h-12 max-w-28 rounded-full bg-white px-2 py-2 text-sm font-bold text-[#0B3D26]" value={lang}
    aria-label={translate("Langue",lang)} onChange={event=>{
      const language=event.target.value;
      if(language==="fr"||language==="en"||language==="ar") selectLanguage(language);
    }}>
    <option lang="fr" value="fr">Français</option><option lang="en" value="en">English</option><option lang="ar" value="ar">العربية</option>
  </select>;
}
export function translate(fr:string,lang:Language) {
  return lang==="fr"?fr:labels[fr]?.[lang==="ar"?1:0]??fr;
}
export function Label({text}:{text:string}) {
  return <>{translate(text,useLanguage())}</>;
}
const labels:Record<string,string[]>={
  "Photo de": ["Photo of","صورة"],
  "Photo non chargée": ["Photo failed to load","تعذّر تحميل الصورة"],
  "Photo indisponible": ["Photo unavailable","الصورة غير متاحة"],
  "Filtres du catalogue": ["Catalogue filters","تصفية الكتالوج"],
  "Nom, marque, catégorie ou établissement…": ["Name, brand, category or provider…","الاسم أو العلامة التجارية أو الفئة أو المؤسسة…"],
  "Filtrer par catégorie": ["Filter by category","تصفية حسب الفئة"],
  "Produits affichés": ["Products shown","المنتجات المعروضة"],
  "Prix renseigné par": ["Price supplied by","السعر مقدّم من"],
  "Consultation uniquement": ["View only","للعرض فقط"],
  "Ajouter un autre": ["Add another","إضافة وحدة أخرى"],
  "Articles": ["Items","المنتجات"],
  "Ouvrir mon panier principal": ["Open my main basket","فتح سلتي الرئيسية"],
  "Diminuer": ["Decrease","تقليل"],
  "Augmenter": ["Increase","زيادة"],
  "l’unité": ["each","للوحدة"],
  "Ajoutez un produit pour préparer une réservation.": ["Add a product to prepare a reservation.","أضف منتجًا لبدء الحجز."],
  "Le propriétaire de ce stock n’est pas identifié. Ajout impossible.": ["Cannot add this item because its supplier is unknown.","تعذّرت الإضافة لأن الجهة المالكة للمخزون غير معروفة."],
  "Le panier est plein ou la quantité maximale est déjà atteinte.": ["Basket full or quantity limit reached.","السلة ممتلئة أو بلغت الكمية الحد الأقصى."],
  "Aucun produit n’est actuellement publié dans cet univers.": ["No products have been published in this section yet.","لم تُنشر منتجات في هذا القسم بعد."],
  "Aucun produit ne correspond à votre recherche.": ["No products match your search.","لا توجد منتجات تطابق بحثك."],
  "Les articles apparaîtront lorsque les établissements auront publié leurs offres avec prix et disponibilité.": ["Items will appear when providers publish their offers with prices and availability.","ستظهر المنتجات عندما تنشر المؤسسات عروضها مع الأسعار والتوفر."],
  "Modifiez le mot-clé ou choisissez une autre catégorie.": ["Try another keyword or category.","جرّب كلمة أخرى أو اختر فئة مختلفة."],
  "Présentation neutre : informations descriptives, prix et disponibilité. Aucun produit sponsorisé, classement publicitaire ni avantage promotionnel.": ["Descriptions, prices and availability only. No sponsored products, paid rankings or promotions.","نعرض الوصف والسعر والتوفر فقط، دون منتجات ممولة أو ترتيب إعلاني أو عروض ترويجية."],
  "Les articles Bébé & Maman rejoignent le même panier que les médicaments. Les demandes sont ensuite dirigées vers chaque établissement propriétaire.": ["Baby & Mother items share your medicine basket. Each provider receives its own requests.","تُضاف منتجات الأم والطفل إلى سلة الأدوية نفسها، وتُرسل الطلبات إلى كل مؤسسة معنية."],
  "Les offres Pharmacie et Parapharmacie restent séparées par propriétaire. La réservation est envoyée au moteur de stock de l’établissement concerné.": ["Pharmacy and parapharmacy offers are grouped by supplier. Each reservation goes to the relevant supplier’s stock system.","تُفصل عروض الصيدلية وشبه الصيدلية حسب المورّد. يُرسل كل حجز إلى نظام مخزون المؤسسة المعنية."],
  "Pharmacie précédente": ["Previous pharmacy","الصيدلية السابقة"],
  "Pharmacie suivante": ["Next pharmacy","الصيدلية التالية"],
  "Voir les coordonnées publiques de": ["View public contact details for","عرض بيانات الاتصال العامة لـ"],
  "Fermer les informations": ["Close details","إغلاق التفاصيل"],
  "Aucun quartier précis n’est renseigné dans la liste publique.": ["The public listing does not specify a neighbourhood.","لم يُحدّد الحي في القائمة العامة."],
  "Horaires publiés": ["Published hours","ساعات العمل المنشورة"],
  "Appeler": ["Call","اتصال"],
  "Voir la localisation sur la carte": ["View location on map","عرض الموقع على الخريطة"],
  "Notifications de version": [
    "Release notifications",
    "إشعارات الإصدارات"
  ],
  "Mises à jour de l’application": [
    "App updates",
    "تحديثات التطبيق"
  ],
  "Mises à jour NAXA+": [
    "NAXA+ updates",
    "تحديثات NAXA+"
  ],
  "Recevez la version et les nouveautés, même sans compte. Les alertes de votre compte restent indépendantes.": [
    "Get version details and release notes, even without an account. Your account alerts stay separate.",
    "تلقّ تفاصيل الإصدار والمستجدات حتى من دون حساب. تبقى تنبيهات حسابك مستقلة."
  ],
  "Préférence enregistrée sur cet appareil.": [
    "Preference saved on this device.",
    "حُفظ التفضيل على هذا الجهاز."
  ],
  "Préférence non enregistrée.": [
    "Preference not saved.",
    "لم يُحفظ التفضيل."
  ],
  "Autorisation Android refusée.": [
    "Android permission denied.",
    "تم رفض إذن Android."
  ],
  "Les notifications de mise à jour ne sont pas disponibles sur cet appareil.": [
    "Update notifications are unavailable on this device.",
    "إشعارات التحديثات غير متاحة على هذا الجهاز."
  ],
  "Vérifiez les autorisations Android.": [
    "Check Android permissions.",
    "تحقّق من أذونات Android."
  ],
  "Réglages Android": [
    "Android settings",
    "إعدادات Android"
  ],
  "Accueil": [
    "Home",
    "الرئيسية"
  ],
  "Votre pharmacie": [
    "Your pharmacy",
    "صيدليتك"
  ],
  "Recherche": [
    "Search",
    "البحث"
  ],
  "Scanner": [
    "Scan",
    "مسح"
  ],
  "Achats": [
    "Purchases",
    "المشتريات"
  ],
  "Profil": [
    "Profile",
    "الملف الشخصي"
  ],
  "Mes achats": [
    "My purchases",
    "مشترياتي"
  ],
  "Mon panier": [
    "My basket",
    "سلتي"
  ],
  "Notifications": [
    "Notifications",
    "الإشعارات"
  ],
  "Assistance": [
    "Support",
    "الدعم"
  ],
  "Assistance NAXA": [
    "NAXA support",
    "دعم ناكسا"
  ],
  "Accès rapide": [
    "Quick access",
    "الوصول السريع"
  ],
  "Nos univers": [
    "Browse categories",
    "الأقسام"
  ],
  "Pharmacie": [
    "Pharmacy",
    "الصيدلية"
  ],
  "Médicaments et pharmacies": [
    "Medicines and pharmacies",
    "الأدوية والصيدليات"
  ],
  "Centres d’examens": [
    "Diagnostic centres",
    "مراكز الفحوصات"
  ],
  "Parapharmacie": [
    "Personal care",
    "العناية الشخصية"
  ],
  "Bébé & Maman": [
    "Baby & mother",
    "الأم والطفل"
  ],
  "Assistance à domicile": [
    "Home care",
    "الرعاية المنزلية"
  ],
  "Dispositifs connectés": [
    "Connected devices",
    "الأجهزة المتصلة"
  ],
  "Consulter les appareils compatibles": [
    "Browse compatible devices",
    "عرض الأجهزة المتوافقة"
  ],
  "Recherche de médicaments": [
    "Searching for medicines",
    "جارٍ البحث عن الأدوية"
  ],
  "Rechercher un médicament": [
    "Search for a medicine",
    "البحث عن دواء"
  ],
  "Trouver un médicament": [
    "Find a medicine",
    "ابحث عن دواء"
  ],
  "Nom ou substance": [
    "Name or active ingredient",
    "الاسم أو المادة الفعالة"
  ],
  "Rechercher": [
    "Search",
    "بحث"
  ],
  "Résultats": [
    "Results",
    "النتائج"
  ],
  "Suggestions": [
    "Suggestions",
    "الاقتراحات"
  ],
  "Rechercher un appareil": [
    "Find a device",
    "البحث عن جهاز"
  ],
  "Ville, quartier ou pharmacie": [
    "City, district or pharmacy",
    "المدينة أو الحي أو الصيدلية"
  ],
  "Pharmacies de garde": [
    "Pharmacies on duty",
    "الصيدليات المناوبة"
  ],
  "Vérification des gardes…": [
    "Checking duty schedules…",
    "جارٍ التحقق من المناوبات…"
  ],
  "Aucune garde vérifiée en cours.": [
    "No verified duty listings now.",
    "لا توجد مناوبات مؤكدة حاليًا."
  ],
  "Planning de garde indisponible": [
    "Duty schedule unavailable",
    "جدول المناوبات غير متاح"
  ],
  "Aucune garde pour cette recherche.": [
    "No duty listings found.",
    "لم يتم العثور على صيدلية مناوبة."
  ],
  "Appelez avant de vous déplacer.": [
    "Call before travelling.",
    "اتصل قبل التوجه إلى الصيدلية."
  ],
  "Réduire": [
    "Show less",
    "عرض أقل"
  ],
  "Voir tout": [
    "See all",
    "عرض الكل"
  ],
  "Médicaments les plus recherchés": [
    "Most searched medicines",
    "الأدوية الأكثر بحثًا"
  ],
  "Catalogue de médicaments": [
    "Medicine catalogue",
    "دليل الأدوية"
  ],
  "Catalogue indisponible": [
    "Catalogue unavailable",
    "الدليل غير متاح"
  ],
  "Photo vérifiée non disponible": [
    "Verified photo unavailable",
    "لا تتوفر صورة موثقة"
  ],
  "Indications": [
    "Indications",
    "دواعي الاستعمال"
  ],
  "Indications non renseignées": [
    "Indications not provided",
    "دواعي الاستعمال غير مذكورة"
  ],
  "Stock partenaire confirmé": [
    "Partner stock confirmed",
    "المخزون متوفر لدى الشريك"
  ],
  "Aucun stock partenaire confirmé": [
    "No confirmed partner stock",
    "لا يوجد مخزون مؤكد لدى الشركاء"
  ],
  "Disponibilité non vérifiée": [
    "Availability not verified",
    "لم يتم التحقق من التوفر"
  ],
  "En stock": [
    "In stock",
    "متوفر"
  ],
  "Voir la fiche": [
    "View details",
    "عرض التفاصيل"
  ],
  "Fermer la fiche": [
    "Close details",
    "إغلاق التفاصيل"
  ],
  "Centre d’aide": [
    "Help centre",
    "مركز المساعدة"
  ],
  "Trouver un service": [
    "Find a service",
    "البحث عن خدمة"
  ],
  "Se connecter": [
    "Sign in",
    "تسجيل الدخول"
  ],
  "Connexion": [
    "Sign in",
    "تسجيل الدخول"
  ],
  "Continuer en visiteur": [
    "Continue as guest",
    "المتابعة كزائر"
  ],
  "Se connecter pour poursuivre": [
    "Sign in to continue",
    "سجّل الدخول للمتابعة"
  ],
  "Se déconnecter": [
    "Sign out",
    "تسجيل الخروج"
  ],
  "Créer un compte": [
    "Create account",
    "إنشاء حساب"
  ],
  "Mot de passe": [
    "Password",
    "كلمة المرور"
  ],
  "Mot de passe oublié ?": [
    "Forgot password?",
    "نسيت كلمة المرور؟"
  ],
  "Adresse e-mail": [
    "Email address",
    "عنوان البريد الإلكتروني"
  ],
  "Téléphone": [
    "Phone",
    "الهاتف"
  ],
  "Nom": [
    "Name",
    "الاسم"
  ],
  "Prénom": [
    "First name",
    "الاسم الأول"
  ],
  "Langue": [
    "Language",
    "اللغة"
  ],
  "Langue préférée": [
    "Preferred language",
    "اللغة المفضلة"
  ],
  "Retour": [
    "Back",
    "رجوع"
  ],
  "Réessayer": [
    "Try again",
    "إعادة المحاولة"
  ],
  "Annuler": [
    "Cancel",
    "إلغاء"
  ],
  "Fermer": [
    "Close",
    "إغلاق"
  ],
  "Enregistrer": [
    "Save",
    "حفظ"
  ],
  "Ajouter": [
    "Add",
    "إضافة"
  ],
  "Modifier": [
    "Edit",
    "تعديل"
  ],
  "Supprimer": [
    "Delete",
    "حذف"
  ],
  "Confirmer": [
    "Confirm",
    "تأكيد"
  ],
  "Continuer": [
    "Continue",
    "متابعة"
  ],
  "Envoyer": [
    "Send",
    "إرسال"
  ],
  "Valider": [
    "Validate",
    "اعتماد"
  ],
  "Paramètres": [
    "Settings",
    "الإعدادات"
  ],
  "Disponible": [
    "Available",
    "متوفر"
  ],
  "Disponible maintenant": [
    "Available now",
    "متوفر الآن"
  ],
  "Sur rendez-vous": [
    "By appointment",
    "بموعد"
  ],
  "Tarif à confirmer": [
    "Price to be confirmed",
    "السعر غير مؤكد"
  ],
  "Ajouter au panier": [
    "Add to cart",
    "إضافة إلى السلة"
  ],
  "Voir le panier": [
    "View cart",
    "عرض السلة"
  ],
  "Aucun résultat pour cette recherche.": [
    "No results found.",
    "لا توجد نتائج لهذا البحث."
  ],
  "Aucune offre disponible actuellement.": [
    "No offers available now.",
    "لا توجد عروض متاحة حاليًا."
  ],
  "Effacer la recherche": [
    "Clear search",
    "مسح البحث"
  ],
  "Soins de la peau": [
    "Skin care",
    "العناية بالبشرة"
  ],
  "Hygiène": [
    "Hygiene",
    "النظافة"
  ],
  "Bébé": [
    "Baby",
    "الطفل"
  ],
  "Maternité": [
    "Maternity",
    "الأمومة"
  ],
  "Analyses": [
    "Lab tests",
    "التحاليل"
  ],
  "Bilans": [
    "Check-ups",
    "الفحوصات"
  ],
  "Soins": [
    "Nursing care",
    "الرعاية التمريضية"
  ],
  "Consultation": [
    "Consultation",
    "الاستشارة"
  ],
  "Illustration": [
    "Illustration",
    "صورة توضيحية"
  ],
  "Choisissez un type d’appareil pour l’associer en Bluetooth.": [
    "Choose a device type to pair via Bluetooth.",
    "اختر نوع الجهاز للاقتران عبر البلوتوث."
  ],
  "Tensiomètre": [
    "Blood pressure monitor",
    "جهاز قياس ضغط الدم"
  ],
  "Thermomètre": [
    "Thermometer",
    "مقياس الحرارة"
  ],
  "Oxymètre": [
    "Oximeter",
    "مقياس التأكسج"
  ],
  "Glucomètre": [
    "Glucose meter",
    "جهاز قياس السكر"
  ],
  "Fréquence cardiaque": [
    "Heart rate",
    "معدل ضربات القلب"
  ],
  "Balance connectée": [
    "Smart scale",
    "ميزان ذكي"
  ],
  "Montre connectée": [
    "Smartwatch",
    "ساعة ذكية"
  ],
  "Bracelet d’activité": [
    "Activity band",
    "سوار النشاط"
  ],
  "Podomètre": [
    "Pedometer",
    "عداد الخطوات"
  ],
  "Balance impédancemètre": [
    "Body composition scale",
    "ميزان تحليل الجسم"
  ],
  "Me connecter": [
    "Sign in",
    "تسجيل الدخول"
  ],
  "Retrouvez votre espace NAXA+": [
    "Access your NAXA+ account",
    "ادخل إلى حسابك في ناكسا"
  ],
  "E-mail ou identifiant pro": [
    "Email or professional ID",
    "البريد الإلكتروني أو المعرّف المهني"
  ],
  "Adresse e-mail ou identifiant professionnel": [
    "Email address or professional ID",
    "البريد الإلكتروني أو المعرّف المهني"
  ],
  "Mot de passe oublié": [
    "Forgot password",
    "نسيت كلمة المرور"
  ],
  "Continuer avec Google": [
    "Continue with Google",
    "المتابعة باستخدام جوجل"
  ],
  "Créer mon compte": [
    "Create my account",
    "إنشاء حسابي"
  ],
  "Pharmacies proches": [
    "Nearby pharmacies",
    "الصيدليات القريبة"
  ],
  "Rechercher autour de moi": [
    "Search nearby",
    "البحث بالقرب مني"
  ],
  "Livraison proposée": [
    "Delivery available",
    "التوصيل متاح"
  ],
  "De garde": [
    "On duty",
    "مناوبة"
  ],
  "Détails et panier": [
    "Details and cart",
    "التفاصيل والسلة"
  ],
  "Chercher": [
    "Search",
    "بحث"
  ],
  "Disponibilité": [
    "Availability",
    "التوفر"
  ],
  "Stock à confirmer": [
    "Check stock",
    "تأكيد المخزون"
  ],
  "Prix non disponible": [
    "Price unavailable",
    "السعر غير متاح"
  ],
  "Accéder au suivi": [
    "Open tracking",
    "فتح المتابعة"
  ],
  "Quel produit recherchez-vous en pharmacie aujourd'hui?": [
    "What do you need from the pharmacy today?",
    "ما الذي تبحث عنه في الصيدلية اليوم؟"
  ],
  "Commande possible, préparée et livrée rapidement par votre pharmacie vérifiée.": [
    "Order from a verified pharmacy for quick preparation and delivery.",
    "اطلب من صيدلية موثقة للتجهيز والتوصيل السريع."
  ],
  "Mes réservations partenaires": [
    "My bookings",
    "حجوزاتي"
  ],
  "Moyen de paiement": [
    "Payment method",
    "طريقة الدفع"
  ],
  "Aucun appareil compatible trouvé.": [
    "No compatible device found.",
    "لم يتم العثور على جهاز متوافق."
  ],
  "Cet univers est temporairement indisponible.": [
    "This category is temporarily unavailable.",
    "هذا القسم غير متاح مؤقتًا."
  ],
  "Aucune disponibilité pour cette recherche.": [
    "No availability for this search.",
    "لا يوجد توفر لهذا البحث."
  ],
  "Certains écrans restent en français.": [
    "Some screens remain in French.",
    "بعض الشاشات لا تزال باللغة الفرنسية."
  ],
  "Favoris": [
    "Favourites",
    "المفضلة"
  ],
  "Réservations": [
    "Bookings",
    "الحجوزات"
  ],
  "Commandes": [
    "Orders",
    "الطلبات"
  ],
  "Voir": [
    "View",
    "عرض"
  ],
  "Ouvrir la fiche · contact et localisation": [
    "Contact and location",
    "الاتصال والموقع"
  ],
  "Consulter la liste complète": [
    "View full list",
    "عرض القائمة كاملة"
  ],
  "Planning de garde indisponible. Nouvelle tentative automatique.": [
    "Duty schedule unavailable. Retrying automatically.",
    "جدول المناوبات غير متاح. ستتم إعادة المحاولة تلقائيًا."
  ],
  "Aucun médicament publié actuellement.": [
    "No medicines published yet.",
    "لا توجد أدوية منشورة حاليًا."
  ],
  "Catalogue temporairement indisponible.": [
    "Catalogue temporarily unavailable.",
    "الدليل غير متاح مؤقتًا."
  ],
  "Prix à confirmer": [
    "Price to be confirmed",
    "السعر غير مؤكد"
  ],
  "Voir les pharmacies": [
    "View pharmacies",
    "عرض الصيدليات"
  ],
  "Rechercher un produit": [
    "Find a product",
    "البحث عن منتج"
  ],
  "Rechercher (facultatif)": [
    "Search (optional)",
    "بحث اختياري"
  ],
  "Rechercher un examen ou un pack": [
    "Search for tests or packages",
    "البحث عن فحص أو باقة"
  ],
  "Ville / commune": [
    "City / district",
    "المدينة أو البلدية"
  ],
  "Trier par": [
    "Sort by",
    "ترتيب حسب"
  ],
  "Décrivez votre besoin ou recherchez un nom": [
    "Describe your needs or enter a name",
    "صف احتياجك أو ابحث بالاسم"
  ],
  "Filtres": [
    "Filters",
    "عوامل التصفية"
  ],
  "Votre panier": [
    "Your cart",
    "سلة مشترياتك"
  ],
  "Retour à l’accueil": [
    "Back to home",
    "العودة إلى الصفحة الرئيسية"
  ],
  "Pharmacies de garde au Cameroun": [
    "Pharmacies on duty in Cameroon",
    "الصيدليات المناوبة في الكاميرون"
  ],
  "Planning publié. Appelez avant de vous déplacer.": [
    "Published schedule. Call before travelling.",
    "جدول منشور. اتصل قبل التوجه إلى الصيدلية."
  ],
  "Scanner mon ordonnance": [
    "Scan my prescription",
    "مسح وصفتي الطبية"
  ],
  "Votre ordonnance reste privée et traitée en local.": [
    "Your prescription is processed privately on this device.",
    "تُعالج وصفتك الطبية على جهازك بخصوصية."
  ],
  "Sur ordonnance": [
    "Prescription required",
    "بوصفة طبية"
  ],
  "Filtres de recherche": [
    "Search filters",
    "خيارات البحث"
  ],
  "En stock uniquement": [
    "In stock only",
    "المتوفر فقط"
  ],
  "Pharmacies ouvertes / de garde": [
    "Open pharmacies / on duty",
    "الصيدليات المفتوحة أو المناوبة"
  ],
  "Médicament sur ordonnance": [
    "Prescription medicine",
    "دواء بوصفة طبية"
  ],
  "Prix maximum (FCFA)": [
    "Maximum price (FCFA)",
    "السعر الأقصى بالفرنك"
  ],
  "Appliquer les filtres": [
    "Apply filters",
    "تطبيق المرشحات"
  ],
  "Coordonnées publiques": [
    "Public contact details",
    "بيانات الاتصال العامة"
  ],
  "Autres numéros publics": [
    "Other phone numbers",
    "أرقام اتصال أخرى"
  ],
  "Ordre d’affichage": [
    "Sort by",
    "ترتيب العرض"
  ],
  "Ordre du catalogue": [
    "Catalogue order",
    "ترتيب الدليل"
  ],
  "Nom A à Z": [
    "Name A–Z",
    "الاسم أبجديًا"
  ],
  "Prix croissant": [
    "Lowest price first",
    "السعر تصاعديًا"
  ],
  "Prix décroissant": [
    "Highest price first",
    "السعر تنازليًا"
  ],
  "Catégories": [
    "Categories",
    "الفئات"
  ],
  "Panier principal NAXA": [
    "Main NAXA cart",
    "سلة ناكسا الرئيسية"
  ],
  "Panier Parapharmacie": [
    "Personal care cart",
    "سلة العناية الشخصية"
  ],
  "Chargement du panier…": [
    "Loading cart…",
    "جارٍ تحميل السلة…"
  ],
  "Retirer": [
    "Remove",
    "إزالة"
  ],
  "Réserver ce groupe pour retrait": [
    "Reserve for pickup",
    "حجز للاستلام"
  ],
  "Toutes": [
    "All",
    "الكل"
  ],
  "Disponible aujourd’hui": [
    "Available today",
    "متاح اليوم"
  ],
  "Proximité": [
    "Nearby",
    "بالقرب مني"
  ],
  "Toutes les distances": [
    "Any distance",
    "كل المسافات"
  ],
  "Autour de moi (GPS)": [
    "Near me (GPS)",
    "بالقرب مني"
  ],
  "Spécialité": [
    "Specialty",
    "التخصص"
  ],
  "Toutes les spécialités": [
    "All specialties",
    "جميع التخصصات"
  ],
  "Rayon": [
    "Radius",
    "نطاق البحث"
  ],
  "Réinitialiser les filtres": [
    "Reset filters",
    "إعادة ضبط المرشحات"
  ],
  "Fermé aujourd’hui": [
    "Closed today",
    "مغلق اليوم"
  ],
  "Demander cette prestation": [
    "Request this service",
    "طلب هذه الخدمة"
  ],
  "Quartier ou zone souhaitée": [
    "Preferred neighbourhood or area",
    "الحي أو المنطقة المطلوبة"
  ],
  "Adresse exacte": [
    "Exact address",
    "العنوان الدقيق"
  ],
  "Téléphone de contact": [
    "Contact number",
    "رقم الاتصال"
  ],
  "Date et heure souhaitées (facultatif)": [
    "Preferred date and time (optional)",
    "التاريخ والوقت المفضلان (اختياري)"
  ],
  "Précisions utiles (facultatif)": [
    "Additional details (optional)",
    "تفاصيل إضافية (اختياري)"
  ],
  "Partager ma position GPS avec ce professionnel": [
    "Share my location with this provider",
    "مشاركة موقعي مع مقدم الخدمة"
  ],
  "Envoyer la demande": [
    "Send request",
    "إرسال الطلب"
  ],
  "Examens médicaux": [
    "Medical tests",
    "الفحوصات الطبية"
  ],
  "Catégorie": [
    "Category",
    "الفئة"
  ],
  "Toutes les catégories": [
    "All categories",
    "كل الفئات"
  ],
  "Packs d’examens": [
    "Test packages",
    "باقات الفحوصات"
  ],
  "Disponibilité des créneaux": [
    "Available time slots",
    "المواعيد المتاحة"
  ],
  "Effacer": [
    "Clear",
    "مسح"
  ],
  "Centre partenaire": [
    "Partner centre",
    "المركز الشريك"
  ],
  "Créneau": [
    "Time slot",
    "الموعد"
  ],
  "Aucun créneau disponible": [
    "No available appointments",
    "لا توجد مواعيد متاحة"
  ],
  "Choisir un créneau": [
    "Choose a time",
    "اختر موعدًا"
  ],
  "Réserver cet examen": [
    "Book this test",
    "احجز هذا الفحص"
  ],
  "Réserver ce pack": [
    "Book this package",
    "احجز هذه الباقة"
  ],
  "Aucun examen n’est publié pour le moment.": [
    "No tests have been published yet.",
    "لم يتم نشر فحوصات حتى الآن."
  ],
  "Mon profil": [
    "My profile",
    "ملفي الشخصي"
  ],
  "Ouvrir le menu": [
    "Open menu",
    "فتح القائمة"
  ],
  "Plus d’actions": [
    "More actions",
    "إجراءات إضافية"
  ],
  "Menu de navigation": [
    "Navigation menu",
    "قائمة التنقل"
  ],
  "Aucun service trouvé": [
    "No services found",
    "لم يتم العثور على خدمة"
  ],
  "Changer de pharmacie": [
    "Switch pharmacy",
    "تغيير الصيدلية"
  ],
  "Invitation professionnelle": [
    "Professional invitation",
    "دعوة مهنية"
  ],
  "Payer au comptoir": [
    "Pay at the counter",
    "الدفع عند الشباك"
  ],
  "Sauvegarde Google Drive": [
    "Google Drive backup",
    "نسخة احتياطية على Google Drive"
  ],
  "Équipe et messagerie": [
    "Team and messages",
    "الفريق والرسائل"
  ],
  "Services de l’officine": [
    "Pharmacy services",
    "خدمات الصيدلية"
  ],
  "Pilotage et rapports": [
    "Activity and reports",
    "الإدارة والتقارير"
  ],
  "Finances et habilitations": [
    "Finances and permissions",
    "المالية والصلاحيات"
  ],
  "Suivi professionnel": [
    "Professional follow-up",
    "المتابعة المهنية"
  ],
  "Rappels de prestations": [
    "Service reminders",
    "تذكيرات الخدمات"
  ],
  "Centres et rendez-vous": [
    "Centres and appointments",
    "المراكز والمواعيد"
  ],
  "Catalogue et stock": [
    "Catalogue and stock",
    "الكتالوج والمخزون"
  ],
  "Affectations": [
    "Assignments",
    "التكليفات"
  ],
  "Administration et alertes": [
    "Administration and alerts",
    "الإدارة والتنبيهات"
  ],
  "Mes cumuls": [
    "My additional roles",
    "أدواري الإضافية"
  ],
  "Reçus d’abonnement": [
    "Subscription receipts",
    "إيصالات الاشتراك"
  ],
  "Assistant du centre": [
    "Centre assistant",
    "مساعد المركز"
  ],
  "Comptes de règlement": [
    "Settlement accounts",
    "حسابات التسوية"
  ],
  "Règlements promoteurs": [
    "Owner settlements",
    "تسويات المالكين"
  ],
  "Encaissements partenaire": [
    "Partner receipts",
    "مقبوضات الشريك"
  ],
  "Rattachements aux univers": [
    "Service categories",
    "ربط الأقسام"
  ],
  "Vue": [
    "Overview",
    "عرض"
  ],
  "Tableau": [
    "Dashboard",
    "لوحة التحكم"
  ],
  "Vue réseau": [
    "Network",
    "عرض الشبكة"
  ],
  "Pilotage": [
    "Activity",
    "الإدارة"
  ],
  "Synthèse": [
    "Summary",
    "الملخص"
  ],
  "Pharmacies": [
    "Pharmacies",
    "الصيدليات"
  ],
  "Gestion des pharmacies": [
    "Manage pharmacies",
    "إدارة الصيدليات"
  ],
  "Équipe": [
    "Team",
    "الفريق"
  ],
  "Promoteurs": [
    "Owners",
    "المالكون"
  ],
  "Abonnement": [
    "Subscription",
    "الاشتراك"
  ],
  "Mon abonnement": [
    "My subscription",
    "اشتراكي"
  ],
  "Abonnements partenaires": [
    "Partner subscriptions",
    "اشتراكات الشركاء"
  ],
  "Paiements": [
    "Payments",
    "المدفوعات"
  ],
  "Recettes": [
    "Income",
    "الإيرادات"
  ],
  "Dépenses": [
    "Expenses",
    "المصروفات"
  ],
  "Historique": [
    "History",
    "السجل"
  ],
  "Clôture": [
    "Closing",
    "الإقفال"
  ],
  "Clôtures": [
    "Closings",
    "الإقفالات"
  ],
  "Inventaire": [
    "Inventory",
    "الجرد"
  ],
  "Inventaires": [
    "Inventories",
    "عمليات الجرد"
  ],
  "Rangement": [
    "Shelving",
    "ترتيب الرفوف"
  ],
  "Réception": [
    "Receiving",
    "الاستلام"
  ],
  "Réceptions": [
    "Deliveries",
    "عمليات الاستلام"
  ],
  "Opérations": [
    "Operations",
    "العمليات"
  ],
  "Rapports": [
    "Reports",
    "التقارير"
  ],
  "Rapports et sécurité": [
    "Reports and security",
    "التقارير والأمان"
  ],
  "Comptoir": [
    "Counter",
    "الشباك"
  ],
  "Ordonnances": [
    "Prescriptions",
    "الوصفات الطبية"
  ],
  "Dossier": [
    "Record",
    "الملف"
  ],
  "Tickets": [
    "Receipts",
    "الإيصالات"
  ],
  "Péremptions": [
    "Expiry dates",
    "تواريخ انتهاء الصلاحية"
  ],
  "Demandes": [
    "Requests",
    "الطلبات"
  ],
  "Plan comptable": [
    "Chart of accounts",
    "دليل الحسابات"
  ],
  "Caisse": [
    "Till",
    "الصندوق"
  ],
  "Exemple": [
    "Example",
    "مثال"
  ],
  "Exemple photographique · la présentation vendue peut différer.": [
    "Example photo · the supplied product may look different.",
    "صورة توضيحية · قد تختلف العبوة المباعة."
  ],
  "Téléphone non renseigné": [
    "No phone number listed",
    "رقم الهاتف غير متوفر"
  ],
  "Itinéraire": [
    "Directions",
    "الاتجاهات"
  ],
  "Période de garde": [
    "Duty period",
    "فترة المناوبة"
  ],
  "Quartier": [
    "District",
    "الحي"
  ],
  "Appeler la pharmacie": [
    "Call the pharmacy",
    "الاتصال بالصيدلية"
  ],
  "Actualiser": [
    "Refresh",
    "تحديث"
  ],
  "Statut": [
    "Status",
    "الحالة"
  ],
  "Motif": [
    "Reason",
    "السبب"
  ],
  "Retour au tableau de bord": [
    "Back to dashboard",
    "العودة إلى لوحة التحكم"
  ],
  "Date": [
    "Date",
    "التاريخ"
  ],
  "Référence": [
    "Reference",
    "المرجع"
  ],
  "État": [
    "Status",
    "الحالة"
  ],
  "Révoquer": [
    "Revoke",
    "سحب الصلاحية"
  ],
  "Total": [
    "Total",
    "المجموع"
  ],
  "Filtrer": [
    "Filter",
    "تصفية"
  ],
  "Réinitialiser": [
    "Reset",
    "إعادة ضبط"
  ],
  "Précédent": [
    "Previous",
    "السابق"
  ],
  "Suivant": [
    "Next",
    "التالي"
  ],
  "Quantité": [
    "Quantity",
    "الكمية"
  ],
  "NAXA · Comptable": [
    "NAXA · Accountant",
    "NAXA · المحاسب"
  ],
  "Nouveau mot de passe": [
    "New password",
    "كلمة مرور جديدة"
  ],
  "Tous les statuts": [
    "All statuses",
    "جميع الحالات"
  ],
  "Description": [
    "Description",
    "الوصف"
  ],
  "Du": [
    "From",
    "من"
  ],
  "Confirmer le mot de passe": [
    "Confirm password",
    "تأكيد كلمة المرور"
  ],
  "Produit": [
    "Product",
    "المنتج"
  ],
  "Action": [
    "Action",
    "الإجراء"
  ],
  "Brouillon": [
    "Draft",
    "مسودة"
  ],
  "Votre message": [
    "Your message",
    "رسالتك"
  ],
  "Refuser": [
    "Decline",
    "رفض"
  ],
  "Au": [
    "To",
    "إلى"
  ],
  "Chargement…": [
    "Loading…",
    "جارٍ التحميل…"
  ],
  "Référence de transaction": [
    "Transaction reference",
    "مرجع المعاملة"
  ],
  "Choisir une pharmacie": [
    "Choose a pharmacy",
    "اختيار صيدلية"
  ],
  "Politique de confidentialité": [
    "Privacy policy",
    "سياسة الخصوصية"
  ],
  "Univers": [
    "Categories",
    "الأقسام"
  ],
  "Type": [
    "Type",
    "النوع"
  ],
  "Fin": [
    "End",
    "النهاية"
  ],
  "Client": [
    "Customer",
    "العميل"
  ],
  "Ticket": [
    "Receipt",
    "الإيصال"
  ],
  "Archiver": [
    "Archive",
    "أرشفة"
  ],
  "Titre": [
    "Title",
    "العنوان"
  ],
  "Enregistrer en brouillon": [
    "Save as draft",
    "حفظ كمسودة"
  ],
  "Confirmer la remise": [
    "Confirm handover",
    "تأكيد التسليم"
  ],
  "Bénéficiaire": [
    "Recipient",
    "المستفيد"
  ],
  "Paiements marchands": [
    "Merchant payments",
    "مدفوعات التجار"
  ],
  "Période": [
    "Period",
    "الفترة"
  ],
  "Emplacement": [
    "Location",
    "الموقع"
  ],
  "Compté": [
    "Counted",
    "الكمية المحصاة"
  ],
  "Prise / fin de service": [
    "Start or end shift",
    "بدء المناوبة أو إنهاؤها"
  ],
  "Tableau de bord": [
    "Dashboard",
    "لوحة التحكم"
  ],
  "Début": [
    "Start",
    "البداية"
  ],
  "Annulée": [
    "Cancelled",
    "ملغاة"
  ],
  "Canal": [
    "Channel",
    "القناة"
  ],
  "NAXA · Administration": [
    "NAXA · Administration",
    "NAXA · الإدارة"
  ],
  "Tous": [
    "All",
    "الكل"
  ],
  "NAXA · Espace Promoteur": [
    "NAXA · Owner workspace",
    "NAXA · مساحة المالك"
  ],
  "Note facultative": [
    "Optional note",
    "ملاحظة اختيارية"
  ],
  "Clôturer": [
    "Close",
    "إقفال"
  ],
  "Vider le panier": [
    "Empty cart",
    "إفراغ السلة"
  ],
  "Retour aux notifications": [
    "Back to notifications",
    "العودة إلى الإشعارات"
  ],
  "Effacer les filtres": [
    "Clear filters",
    "مسح عوامل التصفية"
  ],
  "Libellé": [
    "Label",
    "التسمية"
  ],
  "Ville": [
    "City",
    "المدينة"
  ],
  "Unité": [
    "Unit",
    "الوحدة"
  ],
  "Précédente": [
    "Previous",
    "السابقة"
  ],
  "Suivante": [
    "Next",
    "التالية"
  ],
  "Enregistrer le brouillon": [
    "Save draft",
    "حفظ المسودة"
  ],
  "Compte rendu": [
    "Report",
    "التقرير"
  ],
  "Latitude": [
    "Latitude",
    "خط العرض"
  ],
  "Longitude": [
    "Longitude",
    "خط الطول"
  ],
  "Sujet": [
    "Subject",
    "الموضوع"
  ],
  "Nom exact du bénéficiaire": [
    "Exact recipient name",
    "اسم المستفيد بالكامل"
  ],
  "Téléphone marchand": [
    "Merchant phone",
    "هاتف التاجر"
  ],
  "Activer ce moyen de paiement": [
    "Enable this payment method",
    "تفعيل طريقة الدفع هذه"
  ],
  "Erreur": [
    "Error",
    "خطأ"
  ],
  "Ouvrir": [
    "Open",
    "فتح"
  ],
  "Annexe": [
    "Appendix",
    "الملحق"
  ],
  "Compte": [
    "Account",
    "الحساب"
  ],
  "Aperçu": [
    "Preview",
    "معاينة"
  ],
  "Marque": [
    "Brand",
    "العلامة التجارية"
  ],
  "Réserver un examen": [
    "Book a test",
    "حجز فحص"
  ],
  "Changer de langue": [
    "Change language",
    "تغيير اللغة"
  ],
  "E-mail": [
    "Email",
    "البريد الإلكتروني"
  ],
  "Adresse": [
    "Address",
    "العنوان"
  ],
  "Déconnexion": [
    "Sign out",
    "تسجيل الخروج"
  ],
  "Sécurité": [
    "Security",
    "الأمان"
  ],
  "Message": [
    "Message",
    "الرسالة"
  ],
  "Envoyer le code": [
    "Send code",
    "إرسال الرمز"
  ],
  "Vérifier": [
    "Verify",
    "تحقق"
  ],
  "Code de vérification": [
    "Verification code",
    "رمز التحقق"
  ],
  "Déjà un compte ?": [
    "Already have an account?",
    "هل لديك حساب؟"
  ],
  "Envoyer un message": [
    "Send message",
    "إرسال رسالة"
  ],
  "Nouveau message": [
    "New message",
    "رسالة جديدة"
  ],
  "Copier": [
    "Copy",
    "نسخ"
  ],
  "Partager": [
    "Share",
    "مشاركة"
  ],
  "Télécharger": [
    "Download",
    "تنزيل"
  ],
  "Imprimer": [
    "Print",
    "طباعة"
  ],
  "Exporter": [
    "Export",
    "تصدير"
  ],
  "Payer": [
    "Pay",
    "دفع"
  ],
  "Paiement": [
    "Payment",
    "الدفع"
  ],
  "Montant": [
    "Amount",
    "المبلغ"
  ],
  "Montant reçu": [
    "Amount received",
    "المبلغ المستلم"
  ],
  "Mode de paiement": [
    "Payment method",
    "طريقة الدفع"
  ],
  "Prix": [
    "Price",
    "السعر"
  ],
  "Prix unitaire": [
    "Unit price",
    "سعر الوحدة"
  ],
  "Stock": [
    "Stock",
    "المخزون"
  ],
  "Stock disponible": [
    "Available stock",
    "المخزون المتاح"
  ],
  "En rupture": [
    "Out of stock",
    "نفد المخزون"
  ],
  "Rupture de stock": [
    "Out of stock",
    "نفد المخزون"
  ],
  "Fournisseur": [
    "Supplier",
    "المورد"
  ],
  "Fournisseurs": [
    "Suppliers",
    "الموردون"
  ],
  "Commande": [
    "Order",
    "الطلب"
  ],
  "Livraison": [
    "Delivery",
    "التوصيل"
  ],
  "Frais de livraison": [
    "Delivery fee",
    "رسوم التوصيل"
  ],
  "Adresse de livraison": [
    "Delivery address",
    "عنوان التوصيل"
  ],
  "Retrait": [
    "Collection",
    "الاستلام"
  ],
  "Patient": [
    "Patient",
    "المريض"
  ],
  "Patients": [
    "Patients",
    "المرضى"
  ],
  "Date de naissance": [
    "Date of birth",
    "تاريخ الميلاد"
  ],
  "Sexe": [
    "Sex",
    "الجنس"
  ],
  "Âge": [
    "Age",
    "العمر"
  ],
  "Ordonnance": [
    "Prescription",
    "وصفة طبية"
  ],
  "Médicament": [
    "Medicine",
    "دواء"
  ],
  "Dosage": [
    "Strength",
    "التركيز"
  ],
  "Forme": [
    "Form",
    "الشكل"
  ],
  "Indisponible": [
    "Unavailable",
    "غير متوفر"
  ],
  "Non renseigné": [
    "Not provided",
    "غير محدد"
  ],
  "Rendez-vous": [
    "Appointments",
    "المواعيد"
  ],
  "Mes rendez-vous": [
    "My appointments",
    "مواعيدي"
  ],
  "Détails": [
    "Details",
    "التفاصيل"
  ],
  "Voir les détails": [
    "View details",
    "عرض التفاصيل"
  ],
  "Voir plus": [
    "See more",
    "عرض المزيد"
  ],
  "Voir moins": [
    "See less",
    "عرض أقل"
  ],
  "Aucun résultat": [
    "No results",
    "لا توجد نتائج"
  ],
  "Aucun résultat.": [
    "No results.",
    "لا توجد نتائج."
  ],
  "En attente": [
    "Pending",
    "قيد الانتظار"
  ],
  "En cours": [
    "In progress",
    "قيد التنفيذ"
  ],
  "Terminé": [
    "Completed",
    "مكتمل"
  ],
  "Terminer": [
    "Finish",
    "إنهاء"
  ],
  "Accepter": [
    "Accept",
    "قبول"
  ],
  "Oui": [
    "Yes",
    "نعم"
  ],
  "Non": [
    "No",
    "لا"
  ],
  "Activer": [
    "Enable",
    "تفعيل"
  ],
  "Désactiver": [
    "Disable",
    "تعطيل"
  ],
  "Sélectionner": [
    "Select",
    "اختيار"
  ],
  "Choisir": [
    "Choose",
    "اختيار"
  ],
  "Créer": [
    "Create",
    "إنشاء"
  ],
  "Mettre à jour": [
    "Update",
    "تحديث"
  ],
  "Répondre": [
    "Reply",
    "رد"
  ],
  "Aujourd’hui": [
    "Today",
    "اليوم"
  ],
  "Hier": [
    "Yesterday",
    "أمس"
  ],
  "Demain": [
    "Tomorrow",
    "غدًا"
  ],
  "Heure": [
    "Time",
    "الوقت"
  ],
  "Région": [
    "Region",
    "المنطقة"
  ],
  "Pays": [
    "Country",
    "البلد"
  ],
  "Nom complet": [
    "Full name",
    "الاسم الكامل"
  ],
  "Nom et prénom": [
    "Full name",
    "الاسم الكامل"
  ],
  "Téléphone du client": [
    "Customer phone",
    "هاتف العميل"
  ],
  "Numéro de téléphone": [
    "Phone number",
    "رقم الهاتف"
  ],
  "Numéro de transaction": [
    "Transaction number",
    "رقم المعاملة"
  ],
  "Code": [
    "Code",
    "الرمز"
  ],
  "QR code": [
    "QR code",
    "رمز الاستجابة السريعة"
  ],
  "Justificatif": [
    "Supporting document",
    "المستند الداعم"
  ],
  "Pièce jointe": [
    "Attachment",
    "المرفق"
  ],
  "Commentaires": [
    "Comments",
    "التعليقات"
  ],
  "Commentaire": [
    "Comment",
    "التعليق"
  ],
  "Note": [
    "Note",
    "ملاحظة"
  ],
  "Notes": [
    "Notes",
    "الملاحظات"
  ],
  "Source": [
    "Source",
    "المصدر"
  ],
  "Documents": [
    "Documents",
    "المستندات"
  ],
  "Rôle": [
    "Role",
    "الدور"
  ],
  "Accès refusé": [
    "Access denied",
    "رُفض الوصول"
  ],
  "Aide": [
    "Help",
    "المساعدة"
  ],
  "Conditions d’utilisation": [
    "Terms of use",
    "شروط الاستخدام"
  ],
  "Politique de sécurité": [
    "Security policy",
    "سياسة الأمان"
  ],
  "Thème": [
    "Theme",
    "المظهر"
  ],
  "Mode sombre": [
    "Dark mode",
    "الوضع الداكن"
  ],
  "Mode clair": [
    "Light mode",
    "الوضع الفاتح"
  ],
  "Hors ligne": [
    "Offline",
    "غير متصل"
  ],
  "En ligne": [
    "Online",
    "متصل"
  ],
  "Synchroniser": [
    "Sync",
    "مزامنة"
  ],
  "Restaurer": [
    "Restore",
    "استعادة"
  ],
  "Sauvegarder": [
    "Back up",
    "نسخ احتياطي"
  ],
  "Sauvegarde": [
    "Backup",
    "النسخ الاحتياطي"
  ]
};
