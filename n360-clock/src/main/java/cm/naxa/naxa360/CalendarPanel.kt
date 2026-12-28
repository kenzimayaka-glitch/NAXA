package cm.naxa.naxa360

import androidx.compose.foundation.layout.*
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.*
import androidx.compose.ui.unit.dp
import java.time.ZonedDateTime
import java.time.format.DateTimeFormatter
import java.util.Locale

@Composable
internal fun CalendarPanel(english:Boolean){
    fun tr(fr:String,en:String)=if(english)en else fr
    var open by remember{mutableStateOf(false)}
    OutlinedButton(onClick={open=!open},modifier=Modifier.testTag("calendar-open")){
        Text(if(open)tr("Fermer le calendrier","Close calendar")
             else tr("Planifier des relances","Plan follow-ups"))
    }
    if(!open)return
    var draft by remember{mutableStateOf(CalendarDraft())}
    var failure by remember{mutableStateOf<CalendarInvalid?>(null)}
    var result by remember{mutableStateOf<List<CalendarSlot>?>(null)}
    fun edit(next:CalendarDraft){draft=next;result=null;failure=null}
    val form=draft
    ElevatedCard(modifier=Modifier.fillMaxWidth()){
        Column(Modifier.padding(16.dp),verticalArrangement=Arrangement.spacedBy(10.dp)){
            CalendarHeading(tr("Calendrier de relance","Follow-up calendar"))
            Text(tr("Un seul contact par calcul. Utilisez des références sans données personnelles. Aucun envoi. Le calendrier est effacé à la fermeture.",
                "Use one contact per calculation. Enter references without personal details. Nothing is sent. Closing clears the calendar."))
            CalendarInput("zone",tr("Fuseau IANA","IANA time zone"),form.zone){edit(form.copy(zone=it))}
            Text(tr("Toutes les heures sont locales. En cas d’heure répétée, la première occurrence est retenue. La fermeture est exclue.",
                "All times are local. A repeated input time uses the first occurrence. Closing time is excluded."))
            CalendarInput("from",tr("Ouverture HH:mm","Opening HH:mm"),form.start){edit(form.copy(start=it))}
            CalendarInput("until",tr("Fermeture HH:mm","Closing HH:mm"),form.end){edit(form.copy(end=it))}
            Text(tr("Jours ouvrés","Working days"))
            val names=if(english)listOf("Mon","Tue","Wed","Thu","Fri","Sat","Sun")
                else listOf("Lun","Mar","Mer","Jeu","Ven","Sam","Dim")
            for(group in (1..7).chunked(3)){
                Row(Modifier.fillMaxWidth(),horizontalArrangement=Arrangement.spacedBy(6.dp)){
                    for(day in group){
                        val active=day in form.work
                        FilterChip(selected=active,label={Text(names[day-1])},
                            modifier=Modifier.testTag("calendar-day-"+day),onClick={
                                edit(form.copy(work=if(active)form.work-day else form.work+day))
                            })
                    }
                }
            }
            Text(tr("Jours fériés séparés par des virgules. Pour les congés, entrez une date ou une période inclusive, par exemple 2027-01-05..2027-01-10.",
                "Separate holidays with commas. For leave, enter dates or inclusive periods such as 2027-01-05..2027-01-10."))
            CalendarInput("holidays",tr("Fériés AAAA-MM-JJ","Holidays YYYY-MM-DD"),form.holidays,1200){edit(form.copy(holidays=it))}
            CalendarInput("leave",tr("Congés et fermetures","Leave and closures"),form.leave,600){edit(form.copy(leave=it))}
            CalendarHeading(tr("Délais et fréquence","Delays and frequency"))
            CalendarChoices("unit",tr("Unité","Unit"),
                CalendarCadence.values().map{tr(it.fr,it.en)},form.unit.ordinal){
                    edit(form.copy(unit=CalendarCadence.values()[it]))
                }
            Text(tr("Délais depuis chaque déclenchement, séparés par des virgules. Zéro désigne le départ. Les mois gardent le jour d’origine, limité au dernier jour disponible.",
                "Enter comma-separated offsets from each trigger. Zero is the start. Months retain the original day up to the last day available."))
            CalendarInput("sequence",tr("Délais successifs","Offsets from trigger"),form.sequence,90){edit(form.copy(sequence=it))}
            CalendarInput("grace",tr("Jours civils ajoutés à chaque délai","Extra calendar days per step"),form.grace){edit(form.copy(grace=it))}
            CalendarInput("gap",tr("Intervalle minimal en heures","Minimum hours apart"),form.minimumHours){edit(form.copy(minimumHours=it))}
            CalendarInput("limit",tr("Nombre maximal de contacts","Maximum contacts"),form.cap){edit(form.copy(cap=it))}
            CalendarInput("window",tr("Fenêtre glissante en jours de 24 h","Rolling window in 24-hour days"),form.days){edit(form.copy(days=it))}
            Text(tr("Les limites s’appliquent à tous les objets du contact. Saisissez les relances antérieures au premier déclenchement, séparées par des virgules.",
                "Limits apply across this contact’s objects. Enter earlier follow-ups before the first trigger, separated by commas."))
            val format=tr("AAAA-MM-JJ HH:mm","YYYY-MM-DD HH:mm")
            CalendarInput("past",tr("Historique","History")+" · "+format,form.previous,1800){edit(form.copy(previous=it))}
            CalendarHeading(tr("Arrêt pour tous les objets","Stop across all objects"))
            CalendarStopFields("global",form.stop,english){edit(form.copy(stop=it))}
            Text(tr("Un arrêt bloque toute échéance à cet instant ou après, même après report. La séquence se termine au dernier délai.",
                "A stop blocks any slot at or after its time, including rescheduled slots. The sequence ends after the final offset."))
            Text(tr("Le retrait du consentement, l’opposition, la suspension du compte ou la perte d’accès arrêtent tous les objets, même si le motif est saisi sur un seul.",
                "Consent withdrawal, opt-out, account suspension or lost access stop every object even when recorded on a single object."))
            for((index,trigger) in form.triggers.withIndex()){
                HorizontalDivider()
                CalendarHeading(tr("Objet ","Object ")+(index+1))
                Text(tr("Utilisez une référence distincte par fait déclencheur, par exemple DEVIS-12 ou TACHE-8.",
                    "Use a separate reference per triggering event, for example QUOTE-12 or TASK-8."))
                fun change(value:CalendarTrigger)=edit(form.copy(triggers=form.triggers.mapIndexed{i,old->if(i==index)value else old}))
                CalendarInput("code-"+index,tr("Référence","Reference"),trigger.code,32){change(trigger.copy(code=it))}
                CalendarInput("trigger-"+index,tr("Départ","Start")+" · "+format,trigger.start){change(trigger.copy(start=it))}
                CalendarStopFields("local-"+index,trigger.stop,english){change(trigger.copy(stop=it))}
                if(form.triggers.size>1)TextButton(onClick={
                    edit(form.copy(triggers=form.triggers.filterIndexed{i,_->i!=index}))
                },modifier=Modifier.testTag("calendar-remove-"+index)){Text(tr("Retirer cet objet","Remove object"))}
            }
            if(form.triggers.size<5)OutlinedButton(onClick={edit(form.copy(triggers=form.triggers+CalendarTrigger()))},
                modifier=Modifier.testTag("calendar-add")){Text(tr("Ajouter un objet","Add object"))}
            Row(verticalAlignment=androidx.compose.ui.Alignment.CenterVertically){
                Checkbox(checked=form.consent,onCheckedChange={edit(form.copy(consent=it))},
                    modifier=Modifier.testTag("calendar-consent"))
                Text(tr("Le contact autorise les relances au départ.","The contact initially allows follow-ups."))
            }
            Button(onClick={
                try{result=calendarSchedule(form);failure=null}
                catch(e:CalendarInvalid){result=null;failure=e}
            },modifier=Modifier.testTag("calendar-calculate")){Text(tr("Calculer le calendrier","Calculate schedule"))}
            failure?.let{Text(tr(it.fr,it.en),color=MaterialTheme.colorScheme.error,
                modifier=Modifier.testTag("calendar-error").semantics{liveRegion=LiveRegionMode.Polite})}
            result?.let{slots->
                val n=slots.count{it.scheduled}
                val formatter=DateTimeFormatter.ofPattern("uuuu-MM-dd HH:mm xxx",Locale.ROOT)
                fun local(value:ZonedDateTime)=formatter.format(value)
                Text(form.zone+" · "+n+"/"+slots.size+tr(" créneaux retenus"," planned slots"),
                    style=MaterialTheme.typography.titleMedium,
                    modifier=Modifier.testTag("calendar-result").semantics{liveRegion=LiveRegionMode.Polite})
                Text(tr("À échéance égale, la référence détermine l’ordre. Maintenez le texte pour copier.",
                    "Ties are ordered by reference. Press and hold to copy."))
                SelectionContainer{
                    Column(verticalArrangement=Arrangement.spacedBy(10.dp)){
                        slots.forEachIndexed{i,item->
                            val outcome=when{
                                item.scheduled->tr("Prévu · ","Planned · ")+local(item.adjusted)
                                !form.consent->tr("Bloqué · autorisation absente","Blocked · consent missing")
                                else->(if(item.shared)tr("Arrêt global · ","Global stop · ") else tr("Arrêt local · ","Object stop · "))+
                                    tr(item.stop.fr,item.stop.en)
                            }
                            Text(buildString{
                                append(item.code+" · "+item.ordinal+" · "+outcome)
                                append("\n"+tr("Échéance · ","Due · ")+local(item.due))
                                if(item.frequency)append("\n"+tr("Report lié à la fréquence","Frequency delay"))
                                if(item.shifted)append("\n"+tr("Report au prochain créneau ouvré","Moved to working hours"))
                                if(!item.scheduled && item.adjusted!=item.due)
                                    append("\n"+tr("Créneau écarté · ","Excluded slot · ")+local(item.adjusted))
                            },modifier=Modifier.testTag("calendar-slot-"+i))
                        }
                    }
                }
            }
        }
    }
}

@Composable private fun CalendarHeading(title:String){
    Text(title,style=MaterialTheme.typography.titleMedium,modifier=Modifier.semantics{heading()})
}
@Composable private fun CalendarInput(tag:String,label:String,value:String,max:Int=80,onEdit:(String)->Unit){
    OutlinedTextField(value=value,onValueChange={if(it.length<=max)onEdit(it)},singleLine=true,
        label={Text(label)},modifier=Modifier.fillMaxWidth().testTag("calendar-"+tag))
}
@Composable private fun CalendarChoices(tag:String,title:String,options:List<String>,selected:Int,choose:(Int)->Unit){
    var expanded by remember{mutableStateOf(false)}
    Box{
        OutlinedButton(onClick={expanded=true},modifier=Modifier.testTag("calendar-"+tag)){
            Text(title+" · "+options[selected])
        }
        DropdownMenu(expanded=expanded,onDismissRequest={expanded=false}){
            options.forEachIndexed{i,label->
                DropdownMenuItem(text={Text(label)},modifier=Modifier.testTag("calendar-"+tag+"-"+i),
                    onClick={expanded=false;choose(i)})
            }
        }
    }
}
@Composable private fun CalendarStopFields(tag:String,halt:CalendarHalt,english:Boolean,edit:(CalendarHalt)->Unit){
    CalendarChoices(tag,if(english)"Stop reason" else "Motif d’arrêt",
        CalendarStop.values().map{if(english)it.en else it.fr},halt.reason.ordinal){
            val reason=CalendarStop.values()[it]
            edit(CalendarHalt(reason,if(reason==CalendarStop.NONE)"" else halt.at))
        }
    if(halt.reason!=CalendarStop.NONE)CalendarInput(tag+"-at",
        if(english)"Stop YYYY-MM-DD HH:mm" else "Arrêt AAAA-MM-JJ HH:mm",halt.at){
            edit(halt.copy(at=it))
        }
}
