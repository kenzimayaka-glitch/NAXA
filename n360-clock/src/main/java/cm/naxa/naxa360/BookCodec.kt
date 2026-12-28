package cm.naxa.naxa360

import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId

internal data class BookImage(
    val contacts: List<BookContact>, val visits: List<BookVisit>, val rules: List<FollowRule>,
    val touches: List<Touch>, val reviews: List<FollowReview>
)

internal object BookCodec {
    private const val SCHEMA=1
    private const val MAX=4*1024*1024
    fun encode(book:PersonalBook):ByteArray {
        val state=book.image()
        val index=state.contacts.mapIndexed { i,c -> c.key to i }.toMap()
        val bytes=ByteArrayOutputStream()
        DataOutputStream(bytes).use { out ->
            fun ref(k:BookKey)=out.writeInt(index.getValue(k))
            fun day(d:LocalDate)=out.writeLong(d.toEpochDay())
            fun event(t:Touch) {
                ref(t.contact)
                day(t.day)
                out.writeUTF(t.source.name)
            }
            out.writeInt(SCHEMA)
            out.writeUTF(book.zone.id)
            out.writeInt(state.contacts.size)
            state.contacts.forEach {
                out.writeUTF(it.name)
                out.writeUTF(it.reference)
                out.writeUTF(it.step.name)
                out.writeBoolean(it.allowed)
                out.writeInt(it.linkedTo?.let(index::getValue) ?: -1)
            }
            out.writeInt(state.visits.size)
            state.visits.forEach {
                ref(it.owner)
                out.writeLong(it.start.epochSecond)
                out.writeUTF(it.purpose)
                out.writeUTF(it.state.name)
                out.writeUTF(it.outcome)
            }
            out.writeInt(state.rules.size)
            state.rules.forEach {
                out.writeBoolean(it.months)
                out.writeInt(it.riskDays)
                out.writeInt(it.dormancy)
                out.writeInt(it.inactive)
            }
            out.writeInt(state.touches.size)
            state.touches.forEach(::event)
            out.writeInt(state.reviews.size)
            state.reviews.forEach {
                val s=it.snapshot
                ref(s.owner)
                out.writeInt(s.rule.version)
                event(requireNotNull(s.touch))
                out.writeUTF(s.status.name)
                out.writeBoolean(s.canContact)
                day(it.day)
            }
        }
        return bytes.toByteArray().also { require(it.size<=MAX) }
    }

    fun decode(bytes:ByteArray):PersonalBook = DataInputStream(ByteArrayInputStream(bytes)).use { data ->
        require(bytes.size<=MAX && data.readInt()==SCHEMA)
        val book=PersonalBook(ZoneId.of(data.readUTF()))
        fun count(max:Int)=data.readInt().also { require(it in 0..max) }
        val keys=List(count(250)){BookKey()}
        fun ref()=keys[data.readInt()]
        fun day()=LocalDate.ofEpochDay(data.readLong())
        fun event()=Touch(ref(),day(),ContactEvidence.valueOf(data.readUTF()))
        fun validText(value:String,limit:Int)=value.isNotBlank() && value.length<=limit &&
            value.none { it.isISOControl() || it in '\u202a'..'\u202e' || it in '\u2066'..'\u2069' }
        val contacts=keys.map { key ->
            val name=data.readUTF()
            val code=data.readUTF()
            require(validText(name,80) && validText(code,40) && code==code.trim().uppercase(java.util.Locale.ROOT))
            val step=DealStep.valueOf(data.readUTF())
            val allowed=data.readBoolean()
            val link=data.readInt()
            BookContact(key,name,code,step,allowed,if(link == -1)null else keys[link])
        }
        require(contacts.distinctBy { it.reference }.size==contacts.size)
        val links=contacts.mapNotNull { it.linkedTo }
        require(links.distinct().size==links.size && contacts.none { it.linkedTo!=null && it.key in links })
        val visits=List(count(500)){
            BookVisit(BookKey(),ref(),Instant.ofEpochSecond(data.readLong()),data.readUTF(),
                VisitState.valueOf(data.readUTF()),data.readUTF())
        }
        require(visits.all { v ->
            validText(v.purpose,120) && (if(v.state==VisitState.DONE) validText(v.outcome,240) else v.outcome.isEmpty())
        })
        val rules=List(count(100)){ i ->
            FollowRule(i+1,data.readBoolean(),data.readInt(),data.readInt(),data.readInt())
        }
        require(rules.isNotEmpty())
        val touches=List(count(1000)){event()}
        val reviews=List(count(1000)){
            val owner=ref()
            val rule=rules[data.readInt()-1]
            val last=event()
            val status=Health.valueOf(data.readUTF())
            val allowed=data.readBoolean()
            FollowReview(FollowSnapshot(owner,rule,last,status,rule.due(last.day,rule.dormancy),
                rule.due(last.day,rule.inactive),allowed),day())
        }
        require(data.read()==-1)
        book.restore(BookImage(contacts,visits,rules,touches,reviews))
        book
    }
}
