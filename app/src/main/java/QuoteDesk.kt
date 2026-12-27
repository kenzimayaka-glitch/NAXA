package cm.naxa.btp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate

internal class TenderBook(private val day: LocalDate) {
    data class Line(val request: String, val vendor: String, val scope: String,
                    val dimension: String, val amount: BigDecimal, val currency: String,
                    val total: BigDecimal, val arrival: LocalDate, val expiry: LocalDate,
                    val evidence: String, val terms: String, val tax: BigDecimal, val logged: LocalDate)
    val offers = mutableListOf<Line>()
    val choices = mutableMapOf<String, List<String>>()
    private fun decimal(s: String): BigDecimal {
        require(Regex("[0-9]{1,12}([.,][0-9]{1,4})?").matches(s))
        return BigDecimal(s.replace(',', '.'))
    }
    private fun id(s: String) = s.trim().uppercase(java.util.Locale.ROOT)
    fun record(v: List<String>) {
        require(v.all { it.isNotBlank() && it.length <= 160 && it == it.trim() && it.none(Char::isISOControl) })
        val request = id(v[1])
        val vendor = id(v[2])
        require(request !in choices)
        when (v.first()) {
            "offer" -> {
                require(v.size == 14)
                val unit = id(v[4])
                val (dimension, factor) = when (unit) {
                    "T" -> "kg" to 1000
                    "KG" -> "kg" to 1
                    "M3", "M³" -> "L" to 1000
                    "L" -> "L" to 1
                    "U" -> "u" to 1
                    "M" -> "m" to 1
                    "M2", "M²" -> "m²" to 1
                    else -> error("unit")
                }
                val count = decimal(v[5])
                val amount = count * BigDecimal(factor)
                val price = decimal(v[6])
                val tax = decimal(v[7])
                require(price.signum() > 0 && count.signum() > 0 && tax <= BigDecimal(100))
                if (dimension == "u") require(count.stripTrailingZeros().scale() <= 0)
                val currency = id(v[8])
                require(currency in setOf("XAF","XOF","EUR","USD"))
                val arrival = LocalDate.parse(v[9])
                val expiry = LocalDate.parse(v[10])
                val logged = LocalDate.parse(v[13])
                require(logged <= day && arrival >= logged && expiry >= logged)
                require(offers.none { id(it.evidence) == id(v[11]) })
                val same = offers.filter { it.request == request }
                require(same.none { it.vendor == vendor })
                require(same.all { it.scope == id(v[3]) && it.currency == currency &&
                    it.dimension == dimension && it.amount.compareTo(amount) == 0 })
                val total = count * price * (BigDecimal.ONE + tax.movePointLeft(2))
                offers += Line(request,vendor,id(v[3]),dimension,amount,currency,total,arrival,expiry,v[11],v[12],tax,logged)
            }
            "choice" -> {
                require(v.size == 5)
                val decision = LocalDate.parse(v[4])
                require(decision <= day && v[3].length >= 6)
                val eligible = offers.filter { it.request == request && it.logged <= decision && it.expiry >= decision && it.arrival >= decision }
                require(eligible.size >= 2 && eligible.any { it.vendor == vendor })
                choices[request] = v
            }
            else -> error("operation")
        }
    }
}

@Composable
internal fun QuoteDesk(english: Boolean, history: List<List<String>>, append: (List<String>) -> Unit) {
    fun tr(fr: String, en: String) = if (english) en else fr
    val today = LocalDate.now()
    val book = runCatching { TenderBook(today).apply { history.forEach(::record) } }.getOrNull()
    if (book == null) {
        Text(tr("Historique incohérent ou date incorrecte. Saisie suspendue.", "Check history and device date. Entry paused."))
        return
    }
    var decision by remember { mutableStateOf(false) }
    var problem by remember { mutableStateOf(false) }
    val labels = listOf(tr("Consultation", "Request"), tr("Fournisseur ou candidat","Vendor or bidder")) +
        if (decision) listOf(tr("Motif du choix","Reason for selection")) else listOf(
            tr("Lot et périmètre","Lot and scope"),tr("Unité · kg, t, L, m³, m, m², u","Unit · kg, t, L, m³, m, m², u"),
            tr("Quantité","Quantity"),tr("Prix unitaire HT","Net unit price"),tr("Taxe déclarée (%)","Declared tax (%)"),
            tr("Devise · XAF, XOF, EUR, USD","Currency · XAF, XOF, EUR, USD"),
            tr("Livraison · AAAA-MM-JJ","Delivery · YYYY-MM-DD"),tr("Offre valable jusqu’au · AAAA-MM-JJ","Valid until · YYYY-MM-DD"),
            tr("Référence de la pièce","Document reference"),tr("Conditions","Terms"))
    var fields by remember(decision, history.size) { mutableStateOf(List(labels.size) { "" }) }
    Text(tr("Comparaison TTC sur les quantités saisies. Aucun envoi ni commande.",
            "Gross comparison for entered quantities. No messages or orders."))
    book.offers.groupBy { it.request }.forEach { (key, group) ->
        HorizontalDivider()
        val line = group.first()
        Text(key + " · " + line.scope + " · " + line.amount.stripTrailingZeros().toPlainString() + " " + line.dimension,
            style = MaterialTheme.typography.titleMedium)
        for (o in group.sortedWith(compareBy({ it.total }, { it.arrival }))) {
            val scale = if (o.currency in setOf("XAF","XOF")) 0 else 2
            Text(o.vendor + " · " + o.total.setScale(scale,RoundingMode.HALF_UP).toPlainString() + " " + o.currency +
                " · " + o.tax.toPlainString() + " %")
            Text(tr("Livraison ", "Delivery ") + o.arrival + tr(" · validité ", " · valid until ") + o.expiry)
            Text(o.evidence + " · " + o.terms)
            if (o.expiry < today || o.arrival < today) Text(tr("Dates à renouveler","Dates need updating"))
        }
        book.choices[key]?.let { Text(tr("Choix déclaré ", "Recorded choice ") + it[2] + " · " + it[3] + " · " + it[4]) }
    }
    TextButton(onClick = { decision = !decision; problem = false }, modifier = Modifier.testTag("tenderMode")) {
        Text(if (decision) tr("Saisir une offre","Enter bid") else tr("Motiver un choix","Record selection"))
    }
    if (decision) Text(tr("Deux offres comparables et encore valables sont nécessaires.","Two comparable current offers are required."))
    labels.forEachIndexed { i, label ->
        OutlinedTextField(fields[i], { s ->
            if (s.length <= 160) fields = fields.toMutableList().apply { this[i] = s }
            problem = false
        }, label = { Text(label) }, singleLine = true, modifier = Modifier.fillMaxWidth().testTag("tender$i"))
    }
    if (problem) Text(tr("Vérifiez les références, les dates, la devise, la quantité et le périmètre des offres.",
        "Check references, dates, currency, quantity and scope."), color = MaterialTheme.colorScheme.error)
    Button(enabled = fields.all { it.isNotBlank() }, modifier = Modifier.fillMaxWidth().testTag("tenderSave"), onClick = {
        val row = listOf(if (decision) "choice" else "offer") + fields.map { it.trim() } + LocalDate.now().toString()
        problem = runCatching { TenderBook(LocalDate.now()).apply { history.forEach(::record); record(row) } }.isFailure
        if (!problem) append(row)
    }) { Text(if (decision) tr("Conserver le choix","Save choice") else tr("Ajouter au comparatif","Add to comparison")) }
}
