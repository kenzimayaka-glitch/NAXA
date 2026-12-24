package cm.naxa.collect

val product="NAXA Collect"
val operation="Préparer une collecte"
val tabs=listOf("Accueil","Tournées","Collecter","Clients","Plus")
val labels=listOf("Tournée","Code client","Compte","Référence visite","Montant XAF")
val hint="Tous les champs sont requis. Montant entier positif."
fun summary(v:List<String>):String?{
 if(v.size!=5 || v.any{it.isBlank()})return null
 val amount=v[4].toLongOrNull() ?: return null; if(amount<=0) return null; return "$amount XAF · non encaissé"
}
