package cm.naxa.kiosko

import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable

/** Read-only view over the existing scoped journal projection, not a payment proof. */
@Composable internal fun TreasuryJournalReadFields(row: Map<String,String>){
 val labels=listOf(
  "kind" to "Opération",
  "network" to "Réseau",
  "amount" to "Montant enregistré (FCFA)",
  "counted" to "Montant compté (FCFA)",
  "variance" to "Écart (FCFA)",
  "variance_reason" to "Motif de l’écart",
  "status" to "État"
 )
 for((field,label) in labels){
  val value=row[field]?.takeIf{it.isNotBlank()&&it!="—"}?:continue
  Text("$label : $value", style=MaterialTheme.typography.bodyMedium)
 }
}
