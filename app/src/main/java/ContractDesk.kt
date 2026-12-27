package cm.naxa.btp

import androidx.compose.foundation.layout.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import java.math.BigDecimal
import java.math.RoundingMode
import java.time.LocalDate
import java.util.Locale

internal class TradeLedger {
    data class Contract(val lot:String, val company:String, val version:Int, val due:LocalDate, val rate:BigDecimal,
        val ceiling:Long, val retentionEnd:LocalDate, val terms:String, val proof:String)
    data class Work(val contract:Contract, val author:String, val value:Long, val held:Long, val statement:String,
        val date: LocalDate, var reviewer:String?=null, var invoice:String?=null, var decision:String?=null)
    val contracts = linkedMapOf<String, MutableList<Contract>>()
    val work = linkedMapOf<String,Work>()
    val disputes = linkedMapOf<String,String>()
    val closed = linkedSetOf<String>()
    private var lastDate = LocalDate.MIN
    private val documents = mutableSetOf<String>()
    private fun String.code() = uppercase(Locale.ROOT)
    private fun cash(s:String) = s.toLong().also { require(it in 1..999999999999L) }
    fun applyRow(r:List<String>) {
        require(r.all { it.isNotBlank() && it.trim()==it && it.length <= 160 && it.none(Char::isISOControl) })
        val id = r[1].code()
        val ref = r.last().code()
        require(ref !in documents)
        val whenLogged = LocalDate.parse(r[2])
        require(whenLogged <= LocalDate.now() && whenLogged >= lastDate)
        when (r.first()) {
            "terms" -> {
                require(r.size == 11 && id !in closed)
                val due = LocalDate.parse(r[5])
                val heldUntil = LocalDate.parse(r[8])
                require(Regex("[0-9]{1,3}([.,][0-9]{1,4})?").matches(r[6]))
                val rate = BigDecimal(r[6].replace(',', '.'))
                require(rate.scale() in 0..4 && rate >= BigDecimal.ZERO && rate <= BigDecimal(100))
                val limit = cash(r[7])
                val previous = contracts[id].orEmpty()
                require(heldUntil >= due && due >= whenLogged)
                require(previous.all { it.lot == r[3].code() && it.company == r[4].code() })
                require(work.values.filter { it.contract in previous }.sumOf { it.value } <= limit)
                contracts.getOrPut(id) { mutableListOf() }.add(Contract(r[3].code(),r[4].code(),
                    previous.size + 1,due,rate,limit,heldUntil,r[9],ref))
            }
            "progress" -> {
                val c = r[3].code()
                val versions = contracts.getValue(c)
                val current = versions.last()
                require(r.size==7 && id !in work && c !in closed && whenLogged <= current.due)
                val amount = cash(r[5])
                require(work.values.filter { it.contract in versions }.sumOf { it.value } + amount <= current.ceiling)
                val held = BigDecimal(amount).multiply(current.rate).movePointLeft(2)
                    .setScale(0,RoundingMode.HALF_UP).longValueExact()
                work[id] = Work(current,r[4].code(),amount,held,ref,whenLogged)
            }
            "review" -> {
                val w = work.getValue(id)
                require(r.size==5 && w.reviewer == null && r[3].code()!=w.author && whenLogged >= w.date)
                w.reviewer = r[3].code()
            }
            "invoice" -> {
                val w = work.getValue(id)
                require(r.size==5 && w.reviewer!=null && w.invoice==null && cash(r[3]) == w.value && whenLogged >= w.date)
                w.invoice = ref
            }
            "release" -> {
                val w = work.getValue(id)
                require(r.size==6 && w.held>0 && w.invoice!=null && w.decision==null && whenLogged>=w.contract.retentionEnd)
                require(disputes.values.none { w.contract in contracts.getValue(it) })
                require(r[3].code()!=w.author && r[4]==w.contract.terms)
                w.decision = ref
            }
            "dispute" -> {
                val c = r[3].code()
                require(r.size==6 && c in contracts && c !in closed && id !in disputes && id !in resolved)
                disputes[id] = c
            }
            "resolve" -> {
                require(r.size==5 && id in disputes && r[3].length>=6)
                disputes.remove(id)
                resolved.add(id)
            }
            "balance" -> {
                val items = work.values.filter { it.contract in contracts.getValue(id) }
                require(r.size==5 && items.isNotEmpty() && id !in closed && id !in disputes.values)
                require(items.all { it.invoice!=null && (it.held==0L || it.decision!=null) })
                require(cash(r[3])==items.sumOf { it.value })
                closed.add(id)
            }
            else -> error("kind")
        }
        documents.add(ref)
        lastDate = whenLogged
    }
    private val resolved = mutableSetOf<String>()
}

@Composable
internal fun ContractDesk(english:Boolean, history:SiteBookRows, append:(List<String>)->Unit) {
    fun t(fr:String,en:String) = if(english) en else fr
    val book = runCatching { TradeLedger().apply { history.forEach(::applyRow) } }.getOrNull()
    if (book==null) { Text(t("Historique à vérifier","Review history")); return }
    val titles = linkedMapOf("terms" to t("Contrat ou révision","Contract or revision"),
        "progress" to t("Travaux déclarés","Declared work"),"review" to t("Visa déclaré","Recorded review"),
        "invoice" to t("Facture","Invoice"),"dispute" to t("Litige","Dispute"),
        "resolve" to t("Résolution","Resolution"),"release" to t("Décision de libération déclarée","Reported release decision"),
        "balance" to t("Contrôle du décompte","Check final statement"))
    var kind by remember { mutableStateOf("") }
    Text(t("Sous-traitance · XAF · Références déclarées, sans validation de signature ni paiement.",
        "Subcontracts · XAF · Recorded references. No signature verification or payment."))
    book.contracts.forEach { (id,list) ->
        HorizontalDivider()
        Text(id+" · "+list.last().company+" · "+list.last().lot, style = MaterialTheme.typography.titleMedium)
        list.forEach { c -> Text("V"+c.version+" · "+c.ceiling+" XAF · "+c.due+" · "+c.rate+" % · "+c.terms+" · "+c.retentionEnd) }
        book.work.filterValues { it.contract in list }.forEach { (key,w) ->
            Text(key+" · V"+w.contract.version+" · "+w.value+t(" · retenue "," · held ")+w.held+
                t(" · facture "," · invoice ")+(w.invoice ?: "—")+t(" · décision "," · decision ")+(w.decision ?: "—"))
        }
        book.disputes.filterValues { it == id }.forEach { (d,_) -> Text(t("Litige en cours ","Open dispute ")+d) }
        if (id in book.closed) Text(t("Décompte rapproché localement","Statement matched locally"))
    }
    var show by remember { mutableStateOf(false) }
    TextButton(onClick={show=!show}) { Text(t("Pièces et chronologie","Evidence and timeline")) }
    if (show) history.forEach { Text(titles.getValue(it.first())+" · "+it.drop(1).joinToString(" · ")) }
    if (kind.isEmpty()) {
        titles.forEach { (key,title) ->
            OutlinedButton(onClick={kind=key},modifier=Modifier.fillMaxWidth().testTag("trade-$key")){Text(title)}
        }
        return
    }
    TextButton(onClick={kind=""}){Text(t("Changer d’opération","Switch entry"))}
    Text(titles.getValue(kind),style=MaterialTheme.typography.titleMedium)
    val contract=t("Contrat","Contract")
    val clause=t("Clause de libération","Release clause")
    val item = when(kind) {
        "terms","balance" -> contract
        "dispute","resolve" -> t("Référence du litige","Dispute ID")
        else -> t("Référence des travaux","Work ID")
    }
    val fields = listOf(item,t("Date chronologique · AAAA-MM-JJ","Chronological date · YYYY-MM-DD")) + when(kind) {
        "terms" -> listOf(t("Lot","Lot"),t("Entreprise","Company"),t("Fin · AAAA-MM-JJ","End · YYYY-MM-DD"),
            t("Retenue (%)","Retention (%)"),t("Montant du marché","Contract value"),
            t("Fin de retenue · AAAA-MM-JJ","Retention end · YYYY-MM-DD"),clause)
        "progress" -> listOf(contract,t("Auteur","Author"),t("Travaux de la période","Work this period"))
        "review" -> listOf(t("Contrôleur distinct","Independent reviewer"))
        "invoice","balance" -> listOf(t("Montant brut","Gross value"))
        "release" -> listOf(t("Décideur","Decision maker"),clause)
        "dispute" -> listOf(contract,t("Objet","Subject"))
        else -> listOf(t("Motif de résolution","Reason for resolution"))
    } + listOf(t("Référence de la pièce","Evidence reference"))
    var form by remember(kind,history.size) { mutableStateOf(List(fields.size){""}) }
    var bad by remember(kind) { mutableStateOf(false) }
    fields.forEachIndexed { i,label ->
        OutlinedTextField(form[i],{ s -> if(s.length<=160) form=form.toMutableList().apply { this[i]=s }; bad=false },
            singleLine=true,label={Text(label)},modifier=Modifier.fillMaxWidth().testTag("tradeInput$i"))
    }
    if(bad) Text(t("Vérifiez dates, pièces, montants et étapes préalables.","Check dates, references, amounts and prerequisites."),color=MaterialTheme.colorScheme.error)
    Button(enabled=form.none { it.isBlank() },modifier=Modifier.testTag("tradeAdd"),onClick={
        val row = listOf(kind)+form.map { it.trim() }
        bad = runCatching { TradeLedger().apply { history.forEach(::applyRow); applyRow(row) } }.isFailure
        if(!bad) append(row)
    }) { Text(t("Conserver la référence","Save reference")) }
}
