package cm.naxa.naxa360

import java.time.*
import java.util.Locale

// No transport, account data or wall clock. All decisions are reproducible from one form.
internal enum class CalendarCadence(val fr:String,val en:String,val max:Int){
    MONTH("Mois civils","Calendar months",60),
    WORK("Jours ouvrés","Working days",365),
    DAY("Jours civils","Calendar days",1825),
    HOUR("Heures écoulées","Elapsed hours",43800)
}
internal enum class CalendarStop(val fr:String,val en:String){
    NONE("Aucun arrêt","No stop"),
    WITHDRAWN("Consentement retiré","Consent withdrawn"),
    REFUSED("Opposition du client","Customer opt-out"),
    REPLIED("Réponse reçue","Reply received"),
    SETTLED("Règlement confirmé","Payment confirmed"),
    COMPLETED("Tâche ou dossier clos","Task or case closed"),
    CANCELLED("Annulation","Cancellation"),
    EXPIRED("Échéance limite","Expiry"),
    DISPUTE("Litige","Dispute"),
    SUSPENDED("Compte suspendu","Account suspended"),
    ACCESS("Accès retiré","Access revoked"),
    MANUAL("Arrêt manuel","Manual stop");

    val contactWide get()=this==WITHDRAWN || this==REFUSED || this==SUSPENDED || this==ACCESS
}
internal data class CalendarHalt(val reason:CalendarStop=CalendarStop.NONE,val at:String="")
internal data class CalendarTrigger(val code:String="",val start:String="",val stop:CalendarHalt=CalendarHalt())
internal data class CalendarDraft(
    val zone:String="Africa/Douala",val start:String="08:00",val end:String="18:00",
    val work:Set<Int> = (1..5).toSet(),val holidays:String="",val leave:String="",
    val unit:CalendarCadence=CalendarCadence.MONTH,val sequence:String="1,2,3",val grace:String="0",
    val minimumHours:String="24",val cap:String="3",val days:String="7",val previous:String="",
    val consent:Boolean=false,val stop:CalendarHalt=CalendarHalt(),
    val triggers:List<CalendarTrigger> = listOf(CalendarTrigger())
)
internal data class CalendarSlot(
    val code:String,val ordinal:Int,val due:ZonedDateTime,val adjusted:ZonedDateTime,
    val frequency:Boolean,val shifted:Boolean,val stop:CalendarStop,val shared:Boolean
){
    val scheduled get()=stop==CalendarStop.NONE
}
internal class CalendarInvalid(val fr:String,val en:String):IllegalArgumentException(en)

private fun calendarValidate(ok:Boolean,fr:String,en:String){
    if(!ok)throw CalendarInvalid(fr,en)
}
private fun calendarNumber(s:String,min:Int,max:Int):Int {
    val n=s.trim().takeIf{it.matches(Regex("[0-9]{1,5}"))}?.toIntOrNull()
    calendarValidate(n!=null && n in min..max,"Entier requis de $min à $max.","Enter an integer from $min to $max.")
    return requireNotNull(n)
}
private fun calendarDate(s:String):LocalDate {
    val date=runCatching{LocalDate.parse(s.trim())}.getOrNull()
    calendarValidate(date!=null && date.year in 1900..2200,"Date attendue au format AAAA-MM-JJ, de 1900 à 2200.",
        "Use a valid YYYY-MM-DD date from 1900 to 2200.")
    return requireNotNull(date)
}
private fun calendarTime(s:String):LocalTime{
    calendarValidate(s.matches(Regex("([01][0-9]|2[0-3]):[0-5][0-9]")),"Heure attendue au format HH:mm.","Enter time as HH:mm.")
    return LocalTime.parse(s)
}
private fun calendarTokens(raw:String,max:Int):List<String>{
    if(raw.isBlank())return emptyList()
    val entries=raw.split(',').map{it.trim()}
    calendarValidate(entries.size<=max && entries.none{it.isEmpty()},"Liste incomplète ou supérieure à $max valeurs.",
        "Incomplete list or more than $max values.")
    return entries
}

internal fun calendarSchedule(rule:CalendarDraft):List<CalendarSlot>{
    val zone=rule.zone.trim()
    calendarValidate(zone=="UTC" || zone in ZoneId.getAvailableZoneIds(),"Fuseau inconnu. Exemple valide · Africa/Douala.",
        "Unknown time zone. Try Africa/Douala.")
    val tz=ZoneId.of(zone)
    fun moment(text:String):ZonedDateTime{
        val s=text.trim()
        calendarValidate(s.length==16 && s[10]==' ',"Date et heure attendues au format AAAA-MM-JJ HH:mm.",
            "Enter date and time as YYYY-MM-DD HH:mm.")
        val local=calendarDate(s.substring(0,10)).atTime(calendarTime(s.takeLast(5)))
        calendarValidate(tz.rules.getValidOffsets(local).isNotEmpty(),"Heure inexistante dans ce fuseau.",
            "This time does not exist in the selected zone.")
        // In the repeated autumn hour choose the first occurrence for all input dates.
        return local.atZone(tz).withEarlierOffsetAtOverlap()
    }
    fun halt(input:CalendarHalt):Pair<Instant,CalendarStop>?{
        if(input.reason==CalendarStop.NONE){
            calendarValidate(input.at.isBlank(),"Choisissez un motif d’arrêt.","Choose a stop reason.")
            return null
        }
        return moment(input.at).toInstant() to input.reason
    }
    // A consent or access stop raised on one object must also stop its siblings.
    // Resolve the earliest one before ordering requests, regardless of input order.
    val allStops=rule.triggers.map{halt(it.stop)}
    val global=(allStops.filterNotNull().filter{it.second.contactWide}+listOfNotNull(halt(rule.stop)))
        .minByOrNull{it.first}
    val opening=calendarTime(rule.start)
    val closing=calendarTime(rule.end)
    calendarValidate(opening<closing && rule.work.isNotEmpty() && rule.work.all{it in 1..7},
        "Indiquez un jour ouvré et une ouverture avant la fermeture.","Choose a working day and an opening time earlier than closing.")
    val excluded=calendarTokens(rule.holidays,100).map(::calendarDate).toMutableSet()
    for(period in calendarTokens(rule.leave,24)){
        val dates=period.split("..").map(::calendarDate)
        calendarValidate(dates.size<=2 && dates.last()>=dates.first() && dates.last()<=dates.first().plusDays(365),
            "Congé de 1 à 366 jours, début puis fin inclus.","Leave must span 1 to 366 days, inclusive.")
        var day=dates.first()
        while(day<=dates.last()){excluded.add(day);day=day.plusDays(1)}
    }
    fun working(day:LocalDate)=day.dayOfWeek.value in rule.work && day !in excluded &&
        day.atStartOfDay(tz).toLocalDate()==day
    fun nextOpen(at:Instant):ZonedDateTime {
        val candidate=at.atZone(tz)
        var day=candidate.toLocalDate()
        repeat(3660){
            if(working(day)){
                if(day==candidate.toLocalDate() && candidate.toLocalTime()>=opening && candidate.toLocalTime()<closing)
                    return candidate
                val local=day.atTime(opening)
                val offsets=tz.rules.getValidOffsets(local)
                // Opening in a DST gap moves to the first valid instant, not a fixed UTC offset.
                val options=if(offsets.isEmpty())listOf(tz.rules.getTransition(local)!!.instant)
                    else offsets.map{local.toInstant(it)}
                for(instant in options.sorted()){
                    val time=instant.atZone(tz)
                    if(instant>=at && time.toLocalDate()==day && time.toLocalTime()<closing)return time
                }
            }
            day=day.plusDays(1)
        }
        throw CalendarInvalid("Aucun créneau dans les dix prochaines années.","No opening in the next ten years.")
    }
    val steps=calendarTokens(rule.sequence,12).map{calendarNumber(it,0,rule.unit.max)}
    calendarValidate(steps.isNotEmpty() && steps.zipWithNext().all{it.first<it.second},
        "Saisissez de 1 à 12 délais strictement croissants.","Enter 1 to 12 strictly increasing delays.")
    val grace=calendarNumber(rule.grace,0,365).toLong()
    val gap=Duration.ofHours(calendarNumber(rule.minimumHours,1,8760).toLong())
    val limit=calendarNumber(rule.cap,1,100)
    val window=Duration.ofDays(calendarNumber(rule.days,1,365).toLong())
    val prior=calendarTokens(rule.previous,100).map{moment(it).toInstant()}.sorted().toMutableList()
    calendarValidate(rule.triggers.size in 1..5,"De 1 à 5 objets pour un contact.","Use 1 to 5 objects per contact.")
    val ids=mutableSetOf<String>()
    data class Request(val code:String,val step:Int,val due:ZonedDateTime,val local:Pair<Instant,CalendarStop>?)
    val requests=rule.triggers.flatMapIndexed{index,item->
        val code=item.code.trim().uppercase(Locale.ROOT)
        calendarValidate(code.matches(Regex("[A-Z0-9][A-Z0-9._-]{0,31}")) && ids.add(code),
            "Référence unique de 1 à 32 caractères sans espace.","Use a unique reference of 1 to 32 characters without spaces.")
        val trigger=moment(item.start)
        calendarValidate(prior.isEmpty() || prior.last()<=trigger.toInstant(),
            "Les contacts antérieurs doivent précéder tous les déclencheurs.","Prior contacts must precede all triggers.")
        val stop=allStops[index]?.takeUnless{it.second.contactWide}
        // Each anniversary starts at the original local day. February never shifts March.
        steps.mapIndexed{i,n->
            val base=trigger.toLocalDateTime()
            val due=when(rule.unit){
                CalendarCadence.MONTH->base.plusMonths(n.toLong()).atZone(tz)
                CalendarCadence.DAY->base.plusDays(n.toLong()).atZone(tz)
                CalendarCadence.HOUR->trigger.plusHours(n.toLong())
                CalendarCadence.WORK->{
                    var date=base.toLocalDate()
                    repeat(n){do{date=date.plusDays(1)}while(!working(date))}
                    date.atTime(base.toLocalTime()).atZone(tz)
                }
            }
            Request(code,i+1,due.plusDays(grace),stop)
        }
    }.sortedWith(compareBy<Request>{it.due.toInstant()}.thenBy{it.code}.thenBy{it.step})
    return requests.map{entry->
        val due=entry.due.toInstant()
        var lower=due
        if(prior.isNotEmpty())lower=maxOf(lower,prior.last().plus(gap))
        if(prior.size>=limit)lower=maxOf(lower,prior[prior.size-limit].plus(window))
        val adjusted=nextOpen(lower)
        val actual=adjusted.toInstant()
        val local=entry.local
        val shared=global!=null && (local==null || global.first<=local.first)
        val earliest=if(shared)global else local
        val reason=when{
            !rule.consent->CalendarStop.WITHDRAWN
            earliest!=null && actual>=earliest.first->earliest.second
            else->CalendarStop.NONE
        }
        // A blocked item never consumes capacity for another object.
        if(reason==CalendarStop.NONE)prior.add(actual)
        CalendarSlot(entry.code,entry.step,entry.due,adjusted,lower>due,actual>lower,reason,
            !rule.consent || (shared && reason!=CalendarStop.NONE))
    }
}
