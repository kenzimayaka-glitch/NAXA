package cm.naxa.btp

val product="NAXA BTP"
val operation="Journal de chantier"
val tabs=listOf("Accueil","Chantiers","Terrain","Ressources","Espace")
val labels=listOf("Chantier","Lot","Travaux réalisés","Effectif","Heures par personne")
val hint="Indiquez un effectif positif et 1 à 24 heures."
fun summary(v:List<String>):String?{
 if(v.size!=5 || v.any{it.isBlank()})return null
 val n=v[3].toLongOrNull() ?: return null; val h=v[4].toLongOrNull() ?: return null; if(n !in 1L..100000L || h !in 1L..24L) return null; return "${n*h} h-personnes"
}
