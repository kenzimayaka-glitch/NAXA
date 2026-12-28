package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import java.time.LocalDate
import java.time.OffsetDateTime
import java.util.UUID
import kotlinx.coroutines.*

@Composable internal fun ConnectedPersonalCockpit(owner:PersonalConnection,english:Boolean,disconnect:()->Unit,book:PersonalBook,settings:@Composable ()->Unit){
    val arabic=androidx.compose.ui.platform.LocalConfiguration.current.locales[0].language=="ar"
    fun tr(fr:String,en:String,ar:String)=if(arabic)ar else if(english)en else fr
    val scope=rememberCoroutineScope()
    var date by remember{mutableStateOf(owner.access.today.toString())}
    var loaded by remember{mutableStateOf<PersonalDay?>(null)}
    var draft by remember{mutableStateOf(PersonalEdit())}
    var busy by remember{mutableStateOf(false)}
    var alert by remember{mutableStateOf("")}
    var history by remember{mutableStateOf(false)}
    var hidden by remember{mutableStateOf(false)}
    var retry by remember{mutableStateOf<String?>(null)}
    var conflict by remember{mutableStateOf(false)}
    val selected=runCatching{calendarDay(date)}.getOrNull()
    val current=loaded
    val initial=current?.latest?.edit()?:PersonalEdit()
    val dirty=initial!=draft
    fun request(day:LocalDate,save:Boolean=false){
        if(busy)return
        val prior=loaded
        val edit=if(save)draft else null
        val event=if(save)retry?:UUID.randomUUID().toString() else ""
        busy=true
        alert=""
        history=false
        if(!save){
            loaded=null
            date=day.toString()
            draft=PersonalEdit()
            retry=null
        }
        scope.launch{
            try{
                val result=withContext(Dispatchers.IO){owner.load(day,prior,edit,event)}
                if(owner.session.remaining()<=0L)throw PersonalRefused()
                loaded=result
                date=result.day.toString()
                draft=result.latest?.edit()?:PersonalEdit()
                retry=null
                conflict=false
                if(save)alert=tr("Version enregistrée et relue sur le serveur.","Saved and verified on the server.","تم الحفظ والتحقق من النسخة على الخادم.")
            }catch(e:CancellationException){throw e}
             catch(e:PersonalRefused){disconnect()}
             catch(e:PersonalConflict){
                conflict=true
                alert=tr("Une autre version existe. Comparez votre saisie avant de recharger.","A different version exists. Review your input before reloading.","توجد نسخة أخرى. قارن بياناتك قبل إعادة التحميل.")
             }
             catch(e:Exception){
                if(save)retry=event
                alert=if(save)tr("Enregistrement incertain. Réessayez à l’identique ou relisez la journée.","Save not confirmed. Retry unchanged or reload this day.","تعذر تأكيد الحفظ. أعد المحاولة بنفس القيم أو اقرأ اليوم من جديد.")
                else tr("Lecture indisponible. Vérifiez la connexion et réessayez.","Read unavailable. Check your connection and retry.","تعذرت القراءة. تحقق من الاتصال وحاول مجددًا.")
             }
             finally{busy=false}
        }
    }
    LaunchedEffect(owner){request(owner.access.today)}
    val nav = remember(owner) { PersonalNavigator() }
    val todayScroll = rememberScrollState()
    Surface(Modifier.fillMaxSize()){
        PersonalShell(nav,book,hidden,{hidden=!hidden},disconnect,settings=settings,today={
            Column(Modifier.fillMaxSize().verticalScroll(todayScroll).padding(horizontal=20.dp,vertical=12.dp),
                verticalArrangement=Arrangement.spacedBy(12.dp)){
            Text(tr("Mon cockpit","My dashboard","لوحة اليوم"),style=MaterialTheme.typography.headlineMedium,modifier=Modifier.semantics{heading()})
            Text(tr("Un objectif par jour · heure de Douala. Vos déclarations restent indépendantes des résultats d’entreprise.","One daily goal · Douala time. Declarations are independent of enterprise results.","هدف يومي بتوقيت دوالا. لا تدخل بياناتك في نتائج المؤسسة."))
            OutlinedTextField(date,{if(it.length<=10)date=it},singleLine=true,enabled=!busy && !dirty,
                isError=selected==null,label={Text(tr("Jour AAAA-MM-JJ","Day YYYY-MM-DD","التاريخ بصيغة YYYY-MM-DD"))},
                modifier=Modifier.fillMaxWidth().testTag("personal-date"))
            OutlinedButton(enabled=!busy && selected!=null,onClick={selected?.let{request(it)}},modifier=Modifier.testTag("personal-reload")){
                Text(if(dirty)tr("Abandonner la saisie et relire","Discard input and reload","تجاهل التعديلات وإعادة القراءة") else tr("Lire cette journée","Load this day","عرض هذا اليوم"))
            }
            if(busy)LinearProgressIndicator(Modifier.fillMaxWidth())
            if(alert.isNotEmpty())Text(alert,modifier=Modifier.testTag("personal-feedback").semantics{liveRegion=LiveRegionMode.Polite})
            if (book.visible.isNotEmpty()) {
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(12.dp)) {
                    listOf(Triple(Section.CLIENTS,R.string.today_clients,book.visible.size),
                        Triple(Section.FIELD,R.string.today_visits,book.visits.count{it.state==VisitState.PLANNED})).forEach { (tab,label,total) ->
                        OutlinedCard(onClick={nav.select(tab)},modifier=Modifier.weight(1f)) {
                            Column(Modifier.padding(12.dp)) {
                                Text(androidx.compose.ui.res.stringResource(label),style=MaterialTheme.typography.labelLarge)
                                Text(total.toString(),style=MaterialTheme.typography.headlineSmall)
                            }
                        }
                    }
                }
            }
            if(current==null || current.day!=selected)return@Column
            val item=current.latest
            val stats=item?.values?.indicators()
            Card(Modifier.fillMaxWidth(),colors=CardDefaults.cardColors(containerColor=MaterialTheme.colorScheme.primaryContainer,contentColor=MaterialTheme.colorScheme.onPrimaryContainer)){
                Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(6.dp)){
                    Text(current.day.toString()+" · "+(item?.values?.label?:tr("Aucun objectif","No goal recorded","لا يوجد هدف")),style=MaterialTheme.typography.titleMedium)
                    if(item!=null){
                        val v=item.values
                        Text(tr("Objectif · ","Target · ","الهدف · ")+v.target+" "+v.unit)
                        if(stats==null)Text(tr("Réalisation non renseignée. Taux indisponible.","Actual not supplied. Rate unavailable.","لا توجد نتيجة مسجلة. النسبة غير متاحة."))
                        else{
                            val fraction = (v.actual ?: 0L).toDouble() / v.target
                            val progress by androidx.compose.animation.core.animateFloatAsState(
                                targetValue=fraction.coerceIn(0.0,1.0).toFloat(),
                                animationSpec=androidx.compose.animation.core.tween(360),label="achievement")
                            LinearProgressIndicator(progress={progress},modifier=Modifier.fillMaxWidth(),
                                color=MaterialTheme.colorScheme.primary,trackColor=MaterialTheme.colorScheme.surface)
                            Text(stats.percent(english),style=MaterialTheme.typography.headlineMedium,modifier=Modifier.testTag("personal-rate"))
                            Text(tr("Réalisation · ","Actual · ","المنجز · ")+v.actual+" "+v.unit)
                            Text(when{
                                stats.excess>0L->tr("Dépassement · ","Above target · ","الزيادة · ")+stats.excess+" "+v.unit
                                stats.attained->tr("Objectif atteint","Goal met","تحقق الهدف")
                                else->tr("Reste à réaliser · ","Remaining · ","المتبقي · ")+stats.remaining+" "+v.unit
                            })
                        }
                        Text(tr("Version ","Revision ","الإصدار ")+item.revision+" · "+OffsetDateTime.parse(item.at).toInstant().toString(),style=MaterialTheme.typography.bodySmall)
                    }
                }
            }
            Text(if(item==null)tr("Définir mon objectif","Set my goal","تحديد هدفي") else tr("Compléter ou corriger","Update or correct","إكمال أو تصحيح"),
                style=MaterialTheme.typography.titleLarge)
            fun change(v:PersonalEdit){draft=v;retry=null;alert=""}
            @Composable fun field(tag:String,title:String,value:String,max:Int,number:Boolean=false,set:(String)->Unit){
                OutlinedTextField(value,{if(it.length<=max)set(it)},label={Text(title)},singleLine=true,enabled=!busy && !conflict && retry==null,
                    keyboardOptions=KeyboardOptions(keyboardType=if(number)KeyboardType.Number else KeyboardType.Text),
                    modifier=Modifier.fillMaxWidth().testTag("personal-"+tag))
            }
            field("label",tr("Libellé","Goal name","الاسم"),draft.label,60){change(draft.copy(label=it))}
            field("unit",tr("Unité","Unit","الوحدة"),draft.unit,20){change(draft.copy(unit=it))}
            field("target",tr("Cible entière positive","Positive whole target","الهدف عدد صحيح موجب"),draft.target,12,true){change(draft.copy(target=it))}
            field("actual",tr("Réalisation facultative","Actual, optional","المنجز اختياري"),draft.actual,12,true){change(draft.copy(actual=it))}
            Text(tr("Laissez vide si inconnu. Saisissez 0 uniquement si mesuré. Une réalisation future est refusée.","Leave blank if unknown. Enter 0 only when measured. Future results are refused.","اترك الحقل فارغًا إن لم تكن القيمة معروفة. أدخل صفرًا إذا تم قياسه فقط. لا يمكن تسجيل إنجاز مستقبلي."))
            if(item!=null)field("reason",tr("Motif de la révision","Revision reason","سبب التعديل"),draft.reason,120){change(draft.copy(reason=it))}
            val edit=PersonalEdit(draft.label.trim(),draft.unit.trim(),draft.target.trim(),draft.actual.trim(),draft.reason.trim())
            val valid=runCatching{
                val v=edit.values(current.day,current.today,item?.values)
                if(v.unit=="prospects" && v.label.startsWith("CV7:")){
                    val parts=v.label.split(':')
                    require(parts.size==4)
                    val canonical=intake(current.day,current.today,parts[1],parts[2],parts[3]).edit(edit.reason)
                    require(canonical==edit)
                }
            }.isSuccess
            if(dirty && !valid)Text(tr("Vérifiez les champs, la date et le motif de toute modification.","Check the fields, date and revision reason.","راجع الحقول والتاريخ وسبب التعديل."))
            if(item?.values?.actual!=null && draft.actual.isBlank())
                Text(tr("Cette version retirera la réalisation. La version précédente restera au journal.","This revision will remove the actual. Its earlier value remains in history.","سيُحذف الإنجاز من هذه النسخة وتبقى النسخة السابقة في السجل."))
            Button(onClick={draft=edit;request(current.day,true)},enabled=valid && !busy && !conflict,
                modifier=Modifier.fillMaxWidth().testTag("personal-save")){
                Text(if(retry!=null)tr("Réessayer à l’identique","Retry unchanged","إعادة المحاولة بنفس القيم") else tr("Enregistrer et vérifier","Save and verify","حفظ وتحقق"))
            }
            if(current.rows.isNotEmpty()){
                TextButton(onClick={history=!history},modifier=Modifier.testTag("personal-history")){
                    Text(tr("Journal · 30 dernières versions","History · latest 30 revisions","السجل · آخر 30 إصدارًا"))
                }
                if(history)current.rows.forEach{row->
                    HorizontalDivider()
                    Text("v"+row.revision+" · "+row.at+"\n"+row.values.label+" · "+(row.values.actual?.toString()?:tr("Inconnu","Unknown","غير معروف"))+
                        " / "+row.values.target+" "+row.values.unit+"\n"+row.reason)
                }
            }
            if(current.days.isNotEmpty()){
                Text(tr("Dernières journées enregistrées","Recent days","آخر الأيام المسجلة"),style=MaterialTheme.typography.titleMedium)
                current.days.forEach{day->
                    TextButton(enabled=!busy && !dirty && day!=current.day,onClick={request(day)}){Text(day.toString())}
                }
            }
            }
        },analysis={ view ->
            if (busy) LinearProgressIndicator(Modifier.fillMaxWidth())
            else if (current==null || current.day!=selected || dirty || conflict || retry!=null) {
                Text(androidx.compose.ui.res.stringResource(R.string.view_unavailable))
                OutlinedButton(onClick={nav.select(Section.TODAY)}) {
                    Text(androidx.compose.ui.res.stringResource(R.string.nav_today))
                }
            } else {
                Text(current.day.toString(),style=MaterialTheme.typography.labelLarge)
                when(view) {
                    Analysis.WEEK -> PersonalTrendPanel(current,english,read={day->owner.load(day)},disconnect=disconnect)
                    Analysis.PACE -> WeekdayPanel(current,english,read={day->owner.load(day)},disconnect=disconnect)
                    Analysis.REMINDERS -> CalendarPanel(english)
                    Analysis.REVENUE -> RevenuePanel(english)
                    Analysis.METRICS -> {
                        key(owner,current.day,current.latest?.revision) {
                            current.latest?.values?.let { GoalComparison(it.actual,it.target,it.unit) }
                        }
                        KpiStudioPanel(english,owner,current,disconnect)
                    }
                    Analysis.CAPACITY -> CapacityPanel(current,english,read={day->owner.load(day)},disconnect=disconnect)
                    Analysis.CONVERSION -> ConversionPanel(current,english,read={day->owner.load(day)},disconnect=disconnect){entry->
                        nav.select(Section.TODAY)
                        draft=entry
                        request(current.day,true)
                    }
                }
            }
        })
    }
}
