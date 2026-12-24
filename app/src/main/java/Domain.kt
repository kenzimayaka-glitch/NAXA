package cm.naxa.finance

val product="NAXA Finance"
val operation="Écriture simple"
val tabs=listOf("Accueil","Pièces","Saisir","Trésorerie","Rapports")
val labels=listOf("Référence pièce","Compte débit","Compte crédit","Débit XAF","Crédit XAF")
val hint="Deux comptes distincts et montants entiers positifs égaux."
fun summary(v:List<String>):String?{
 if(v.size!=5 || v.any{it.isBlank()})return null
 val d=v[3].toLongOrNull() ?: return null; if(d<=0 || d!=v[4].toLongOrNull() || v[1]==v[2] || !v.slice(1..2).all{it.matches(Regex("[1-9][0-9]{1,11}"))}) return null; return "$d XAF · équilibré, non comptabilisé"
}
