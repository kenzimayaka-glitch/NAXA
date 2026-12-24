package cm.naxa.logistics

val product="NAXA Logistics"
val operation="Demande de transport"
val tabs=listOf("Accueil","Expéditions","Missions","Flotte","Espace")
val labels=listOf("Origine","Destination","Créneau","Service","Poids en kg")
val hint="Deux lieux distincts et un poids positif sont requis."
fun summary(v:List<String>):String?{
 if(v.size!=5 || v.any{it.isBlank()})return null
 val kg=v[4].replace(",",".").toBigDecimalOrNull() ?: return null; if(!v[4].matches(Regex("[0-9]{1,9}([.,][0-9]{1,3})?")) || kg.signum()<=0 || v[0].equals(v[1],true)) return null; return "${v[0]} → ${v[1]} · $kg kg"
}
