package cm.naxa.naxa360

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDateTime
import java.time.format.DateTimeFormatter
import java.time.format.FormatStyle
import java.time.format.ResolverStyle
import java.util.Locale

private val DealStep.title get() = when(this) {
    DealStep.PROSPECT -> R.string.pb_prospect
    DealStep.QUALIFIED -> R.string.pb_qualified
    DealStep.OFFER -> R.string.pb_offer
    DealStep.CUSTOMER -> R.string.pb_customer
    DealStep.LOST -> R.string.pb_lost
}
private val VisitState.title get() = when(this) {
    VisitState.PLANNED -> R.string.pb_planned
    VisitState.DONE -> R.string.pb_done
    VisitState.CANCELLED -> R.string.pb_cancelled
}

@Composable private fun BookHeading(id: Int, count: String) {
    Column(verticalArrangement=Arrangement.spacedBy(6.dp)) {
        Text(stringResource(id),Modifier.semantics { heading() },style=MaterialTheme.typography.headlineMedium)
        Text(count,style=MaterialTheme.typography.titleMedium,color=MaterialTheme.colorScheme.primary)
        Text(stringResource(R.string.pb_scope),style=MaterialTheme.typography.bodySmall,
            color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

@Composable private fun BookSection(id: Int) {
    Text(stringResource(id),Modifier.semantics { heading() },style=MaterialTheme.typography.titleMedium)
}

@Composable private fun BookError(error: Int?) {
    if (error != null) Text(stringResource(error),Modifier.semantics { liveRegion = LiveRegionMode.Polite },
        color=MaterialTheme.colorScheme.error)
}

private fun BookResult.message(invalid: Int = R.string.pb_invalid) = when(this) {
    BookResult.OK -> null
    BookResult.INVALID -> invalid
    BookResult.DUPLICATE -> R.string.pb_duplicate
    BookResult.RESTRICTED -> R.string.pb_restricted
    BookResult.CONFLICT -> R.string.pb_conflict
    BookResult.STORAGE -> R.string.vault_error
    BookResult.LIMIT -> R.string.pb_limit
}

@Composable private fun BookInput(
    value: String, label: Int, tag: String, max: Int,
    keyboard: KeyboardType = KeyboardType.Text, update: (String) -> Unit
) {
    OutlinedTextField(value, { if(it.length <= max) update(it) },
        Modifier.fillMaxWidth().testTag(tag), singleLine=true, label={ Text(stringResource(label)) },
        keyboardOptions=KeyboardOptions(keyboardType=keyboard))
}

@Composable private fun BookAction(id: Int, tag: String, onClick: () -> Unit) {
    Button(onClick, Modifier.fillMaxWidth().testTag(tag)) { Text(stringResource(id)) }
}

@Composable private fun <T : Any> BookFilters(
    options: List<T>, selected: T?, title: (T) -> Int, change: (T?) -> Unit
) {
    Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement=Arrangement.spacedBy(8.dp)) {
        FilterChip(selected==null,{change(null)},{Text(stringResource(R.string.pb_all))})
        options.forEach { option ->
            FilterChip(selected==option,{change(option)},{Text(stringResource(title(option)))})
        }
    }
}

@Composable private fun BookDialog(
    title: Int, close: () -> Unit, confirm: () -> Unit,
    content: @Composable ColumnScope.() -> Unit
) {
    AlertDialog(onDismissRequest=close,title={ Text(stringResource(title)) },
        text={
            Column(Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement=Arrangement.spacedBy(8.dp),content=content)
        },
        confirmButton={ TextButton(confirm, Modifier.testTag("book-confirm")) { Text(stringResource(R.string.pb_confirm)) } },
        dismissButton={ TextButton(close) { Text(stringResource(R.string.pb_cancel)) } })
}

@Composable private fun ContactEditor(book: PersonalBook, item: BookContact?, close: () -> Unit) {
    var name by remember { mutableStateOf(item?.name.orEmpty()) }
    var ref by remember { mutableStateOf(item?.reference.orEmpty()) }
    var error by remember { mutableStateOf<Int?>(null) }
    BookDialog(if(item==null) R.string.pb_new else R.string.pb_edit,close,{
        error=book.save(item?.key,name,ref).message(R.string.pb_bad_contact)
        if(error==null) close()
    }) {
        BookInput(name,R.string.pb_name,"book-name",80) { name=it }
        BookInput(ref,R.string.pb_reference,"book-ref",40) { ref=it }
        BookError(error)
    }
}

@Composable internal fun ClientsPanel(book: PersonalBook): Unit = key(book) {
    var focus by remember { mutableStateOf<BookKey?>(null) }
    var query by remember { mutableStateOf("") }
    var filter by remember { mutableStateOf<DealStep?>(null) }
    var editing by remember { mutableStateOf(false) }
    val active=focus?.let { book.find(it) }
    val matches=book.visible.filter { item ->
        (filter==null || item.step==filter) && listOfNotNull(item,book.alias(item.key)).any {
            it.name.contains(query.trim(),true) || it.reference.contains(query.trim(),true)
        }
    }
    val listState=androidx.compose.foundation.lazy.rememberLazyListState()
    BackHandler(enabled=active!=null && !editing) { focus=null }
    if(active==null) {
        LaunchedEffect(query,filter) { listState.scrollToItem(0) }
        LazyColumn(Modifier.fillMaxSize().imePadding().testTag("book-list"),state=listState,
            contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
            item { BookHeading(R.string.pb_clients,stringResource(R.string.pb_count,matches.size)) }
            item { BookAction(R.string.pb_new,"book-add") { editing=true } }
            if(book.visible.isNotEmpty()) {
                item { BookInput(query,R.string.pb_search,"book-search",80) { query=it } }
                item { BookFilters(DealStep.entries,filter,{it.title}) { filter=it } }
            }
            if(matches.isEmpty()) item { Text(stringResource(if(book.visible.isEmpty()) R.string.pb_empty else R.string.pb_none)) }
            items(matches) { item ->
                OutlinedCard(onClick={ focus=item.key },modifier=Modifier.fillMaxWidth().testTag("book-contact")) {
                    ListItem(headlineContent={ Text(item.name) },
                        supportingContent={ Text(item.reference) },
                        overlineContent={ Text(stringResource(item.step.title),color=MaterialTheme.colorScheme.primary) })
                }
            }
        }
    } else key(active.key) {
        ContactDetails(book,active,{ focus=null },{ editing=true })
    }
    if(editing) ContactEditor(book,active) { editing=false }
}

@Composable private fun ContactDetails(book: PersonalBook, item: BookContact, back: () -> Unit, edit: () -> Unit) {
    var confirm by remember { mutableStateOf<Int?>(null) }
    var merge by remember { mutableStateOf<BookKey?>(null) }
    var change by remember { mutableStateOf<DealStep?>(null) }
    var error by remember { mutableStateOf<Int?>(null) }
    val linked=book.alias(item.key)
    val candidates=book.visible.filter { it.key!==item.key && it.allowed==item.allowed &&
        it.step==item.step && book.alias(it.key)==null }
    val history=book.timeline(item.key)
    LazyColumn(Modifier.fillMaxSize().testTag("book-details"),contentPadding=PaddingValues(20.dp),
        verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { TextButton(back) { Text(stringResource(R.string.pb_back)) } }
        item {
            Column {
                Text(item.name,Modifier.semantics { heading() },style=MaterialTheme.typography.headlineSmall)
                Text(item.reference,color=MaterialTheme.colorScheme.primary)
                TextButton(edit) { Text(stringResource(R.string.pb_edit)) }
            }
        }
        item { BookSection(R.string.pb_stage) }
        item {
            Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
                DealStep.entries.forEach { next ->
                    FilterChip(item.step==next,{
                        if(next==DealStep.LOST && next!=item.step) {
                            change=next
                            confirm=R.string.pb_lost
                        } else book.advance(item.key,next)
                    },{ Text(stringResource(next.title)) },Modifier.testTag("book-stage-"+next.name))
                }
            }
        }
        item { BookSection(R.string.pb_access) }
        item { Text(stringResource(if(item.allowed) R.string.pb_granted else R.string.pb_denied)) }
        if(item.allowed || linked==null) item {
            val action=if(item.allowed) R.string.pb_revoke else R.string.pb_allow
            OutlinedButton({ confirm=action },Modifier.testTag("book-permission")) { Text(stringResource(action)) }
        }
        if(linked!=null) item {
            Column {
                Text(linked.name+" · "+linked.reference)
                TextButton({ book.split(item.key) },Modifier.testTag("book-split")) { Text(stringResource(R.string.pb_split)) }
            }
        } else if(candidates.isNotEmpty()) item {
            TextButton({ confirm=R.string.pb_merge },Modifier.testTag("book-merge")) { Text(stringResource(R.string.pb_merge)) }
        }
        item { HorizontalDivider() }
        if (item.step==DealStep.CUSTOMER) item { FollowPanel(book.follow,item.key) }
        item { BookSection(R.string.pb_history) }
        if(history.isEmpty()) item { Text(stringResource(R.string.pb_nohistory)) }
        items(history) { VisitSummary(book,it) }
    }
    val close = { confirm=null; merge=null; change=null; error=null }
    confirm?.let { action ->
        BookDialog(action,close,{
            error=when(action) {
                R.string.pb_merge -> merge?.let { book.join(item.key,it) } ?: BookResult.INVALID
                R.string.pb_lost -> book.advance(item.key,DealStep.LOST)
                else -> book.authorize(item.key,!item.allowed)
            }.message(R.string.pb_required)
            if(error==null) close()
        }) {
            Text(item.name+" · "+item.reference)
            if(action==R.string.pb_merge) {
                Text(stringResource(R.string.pb_link))
                candidates.forEach { candidate ->
                    FilterChip(merge===candidate.key,{ merge=candidate.key },{
                        Text(candidate.name+" · "+candidate.reference)
                    })
                }
            } else if(change!=null || item.allowed) Text(stringResource(R.string.pb_warning))
            BookError(error)
        }
    }
}

@Composable private fun VisitSummary(book: PersonalBook, visit: BookVisit) {
    val date=visit.start.atZone(book.zone)
    val fmt=DateTimeFormatter.ofLocalizedDateTime(FormatStyle.MEDIUM,FormatStyle.SHORT)
    Column(verticalArrangement=Arrangement.spacedBy(4.dp)) {
        Text(fmt.format(date),style=MaterialTheme.typography.labelLarge,color=MaterialTheme.colorScheme.primary)
        Text(stringResource(visit.state.title),style=MaterialTheme.typography.labelMedium)
        book.find(visit.owner)?.let {
            Text(it.name+" · "+it.reference,style=MaterialTheme.typography.titleMedium)
        }
        Text(visit.purpose)
        if(visit.outcome.isNotEmpty()) Text(visit.outcome,color=MaterialTheme.colorScheme.onSurfaceVariant)
    }
}

private fun parseVisit(date: String, time: String): LocalDateTime? {
    val digits=(date.trim()+" "+time.trim()).map { it.digitToIntOrNull()?.digitToChar() ?: it }.joinToString("")
    val format=DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm",Locale.ROOT).withResolverStyle(ResolverStyle.STRICT)
    return runCatching { LocalDateTime.parse(digits,format) }.getOrNull()
}

@Composable private fun PlanVisit(book: PersonalBook, options: List<BookContact>, close: () -> Unit) {
    var chosen by remember { mutableStateOf(options.singleOrNull()?.key) }
    var day by remember { mutableStateOf("") }
    var time by remember { mutableStateOf("") }
    var purpose by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<Int?>(null) }
    BookDialog(R.string.pb_plan,close,{
        val key=chosen
        val at=parseVisit(day,time)
        error=when {
            key==null -> R.string.pb_required
            at==null -> R.string.pb_invalid
            else -> book.schedule(key,at,purpose).message()
        }
        if(error==null) close()
    }) {
        BookSection(R.string.pb_who)
        Row(Modifier.horizontalScroll(rememberScrollState()),horizontalArrangement=Arrangement.spacedBy(8.dp)) {
            options.forEach { contact ->
                FilterChip(chosen===contact.key,{ chosen=contact.key },{
                    Text(contact.name+" · "+contact.reference)
                })
            }
        }
        Text(book.zone.id,style=MaterialTheme.typography.labelLarge)
        BookInput(day,R.string.pb_date,"visit-date",10) { day=it }
        BookInput(time,R.string.pb_time,"visit-time",5) { time=it }
        BookInput(purpose,R.string.pb_purpose,"visit-purpose",120) { purpose=it }
        BookError(error)
    }
}

@Composable internal fun FieldPanel(book: PersonalBook): Unit = key(book) {
    var filter by remember { mutableStateOf<VisitState?>(VisitState.PLANNED) }
    var planning by remember { mutableStateOf(false) }
    var reviewing by remember { mutableStateOf<BookVisit?>(null) }
    var cancelling by remember { mutableStateOf(false) }
    val options=book.visible.filter { book.permitted(it.key) }
    val entries=book.visits.filter { filter==null || it.state==filter }.sortedBy { it.start }
    val listState=androidx.compose.foundation.lazy.rememberLazyListState()
    LaunchedEffect(filter) { listState.scrollToItem(0) }
    LazyColumn(Modifier.fillMaxSize().imePadding().testTag("visit-list"),state=listState,
        contentPadding=PaddingValues(20.dp),verticalArrangement=Arrangement.spacedBy(12.dp)) {
        item { BookHeading(R.string.pb_field,stringResource(R.string.pb_visits,entries.size)) }
        if(options.isEmpty()) item { Text(stringResource(R.string.pb_need)) }
        else item { BookAction(R.string.pb_plan,"visit-plan") { planning=true } }
        item { Text(book.zone.id,style=MaterialTheme.typography.labelLarge) }
        item { BookFilters(VisitState.entries,filter,{it.title}) { filter=it } }
        item { PersonalVisitsReport(book) }
        if(entries.isEmpty()) item { Text(stringResource(R.string.pb_nohistory)) }
        items(entries) { visit ->
            OutlinedCard(Modifier.fillMaxWidth().testTag("visit-card")) {
                Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(8.dp)) {
                    VisitSummary(book,visit)
                    if(visit.state==VisitState.PLANNED) {
                        OutlinedButton({ cancelling=false; reviewing=visit },Modifier.testTag("visit-outcome")) {
                            Text(stringResource(R.string.pb_complete))
                        }
                        TextButton({ cancelling=true; reviewing=visit },Modifier.testTag("visit-cancel")) {
                            Text(stringResource(R.string.pb_cancel_visit))
                        }
                    }
                }
            }
        }
    }
    if(planning) PlanVisit(book,options) { planning=false; filter=VisitState.PLANNED }
    reviewing?.let { visit ->
        var notes by remember(visit.key) { mutableStateOf("") }
        var error by remember(visit.key) { mutableStateOf<Int?>(null) }
        BookDialog(if(cancelling) R.string.pb_cancel_visit else R.string.pb_complete,{ reviewing=null },{
            error=book.finish(visit.key,if(cancelling) null else notes).message(R.string.pb_required)
            if(error==null) {
                reviewing=null
                filter=if(cancelling) VisitState.CANCELLED else VisitState.DONE
            }
        }) {
            VisitSummary(book,visit)
            if(!cancelling) BookInput(notes,R.string.pb_outcome,"visit-notes",240) { notes=it }
            BookError(error)
        }
    }
}
