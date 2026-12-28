package cm.naxa.naxa360

import android.content.Context
import android.util.AtomicFile
import java.io.ByteArrayOutputStream
import java.io.DataInputStream
import java.io.DataOutputStream
import java.io.File
import java.util.UUID

internal enum class FieldAction { READ, EDIT, APPROVE, EXPORT }
internal data class FieldInput(val product: String = "", val quantity: String = "", val minor: String = "") {
    init {
        require(product.length <= 64 && quantity.length <= 10 && minor.length <= 19)
        require(product.none { it.isISOControl() })
        require(quantity.all { it in '0'..'9' } && minor.all { it in '0'..'9' })
    }
    fun item() = FieldItem(product.trim(), quantity.toInt(), minor.toLong())
}
internal data class FieldPage(
    val generation: Long, val rows: List<FieldInput>, val submitted: Int,
    val editing: Boolean, val approved: Boolean,
    val proof:FieldPhoto?=null, val photoRequired:Boolean=false
)

internal class FieldFormStore(
    context: Context, val scope: String, val record: UUID, private val author: String,
    private val templateVersion: Int,
    private val permits: (String, FieldRef, FieldAction) -> Boolean
) {
    private companion object {
        val lock = Any()
        const val MAX_ROWS = 100
        const val MAX_VERSIONS = 30
        const val SHEET = "type\tname\nbegin_repeat\titems\ntext\tproduct\ninteger\tquantity\ninteger\tunit_minor\nend_repeat\titems"
    }

    // The UI handles only this normalized line-item template. It never strips a
    // required photo from an imported template or accepts user-supplied access data.
    private val template = FieldTemplate.importSurvey(templateVersion, SHEET)
    private val photoTemplate=FieldTemplate.importSurvey(templateVersion,SHEET+"\nimage\tproof")
    private val label = "field.form.v1." + bookHash((scope.length.toString() + ":" + scope + record).toByteArray())
    private val file = AtomicFile(File(context.noBackupFilesDir, label + ".bin"))
    private val images=FieldProofFiles(context.noBackupFilesDir,label)
    private data class State(
        val generation: Long = 0,
        val rows: List<FieldInput> = listOf(FieldInput()),
        val history: List<List<FieldInput>> = emptyList(),
        val editing: Boolean = true,
        val ticket: FieldTicket? = null,
        val photos:Map<Int,StoredProof> = emptyMap(), val requiredFrom:Int?=null
    ) {
        val revision get()=history.size + (if(editing) 1 else 0)
    }
    private fun State.page()=FieldPage(generation,rows.toList(),history.size,editing,ticket!=null,
        photos[revision]?.let { FieldPhoto(ref(revision),"image/png",it.size,it.digest) },requiredFrom!=null)
    init { require(scope.isNotBlank() && author.isNotBlank()) }

    private fun ref(index: Int) = FieldRef(scope, record, maxOf(1, index))
    fun can(actor: String, revision: Int, action: FieldAction): Boolean {
        if (actor.isBlank() || !permits(actor, ref(revision), FieldAction.READ)) return false
        if (action == FieldAction.EDIT && actor != author) return false
        if (action == FieldAction.APPROVE && actor == author) return false
        return permits(actor, ref(revision), action)
    }

    private fun collect(index:Int,rows:List<FieldInput>,state:State):FieldCollection {
        val items=rows.map { it.item() }
        val proof=state.photos[index]
        if(proof!=null)return FieldImports.withPhoto(photoTemplate,ref(index),items,images.load(index,proof))
        require(state.requiredFrom?.let { index<it }!=false)
        return template.collect(ref(index),items,null)
    }

    private fun write(actor: String, action: FieldAction, state: State) {
        val data = ByteArrayOutputStream()
        DataOutputStream(data).use { out ->
            out.writeUTF(author)
            out.writeInt(templateVersion)
            out.writeLong(state.generation)
            fun group(rows: List<FieldInput>) {
                require(rows.size in 1..MAX_ROWS)
                out.writeInt(rows.size)
                for (row in rows) {
                    out.writeUTF(row.product)
                    out.writeUTF(row.quantity)
                    out.writeUTF(row.minor)
                }
            }
            group(state.rows)
            out.writeBoolean(state.editing)
            out.writeInt(state.history.size)
            state.history.forEach { group(it) }
            out.writeBoolean(state.ticket != null)
            state.ticket?.let {
                out.writeUTF(it.reviewer)
                out.writeUTF(it.ticket.toString())
                out.writeUTF(it.activity.toString())
            }
            if(state.photos.isNotEmpty() || state.requiredFrom!=null) {
                out.writeInt(1)
                out.writeInt(state.requiredFrom ?: 0)
                out.writeInt(state.photos.size)
                for((index,proof) in state.photos) {
                    out.writeInt(index)
                    out.writeUTF(proof.key.toString())
                    out.writeInt(proof.size)
                    out.writeUTF(proof.digest)
                }
            }
        }
        val encrypted = BookVault.seal(label, data.toByteArray())
        require(can(actor, state.history.size + (if (state.editing) 1 else 0), action))
        BookVault.replace(file, encrypted)
    }

    private fun read(actor: String): State {
        require(can(actor, 1, FieldAction.READ))
        val state = if (!file.baseFile.exists() && !File(file.baseFile.path + ".bak").exists()) State()
        else {
            val bytes = file.openRead().use {
                require(it.channel.size() in 29L..2097152L)
                it.readBytes()
            }
            DataInputStream(BookVault.unseal(label, bytes).inputStream()).use { input ->
                require(input.readUTF() == author && input.readInt() == templateVersion)
                val generation = input.readLong()
                fun group(): List<FieldInput> {
                    val count = input.readInt()
                    require(count in 1..MAX_ROWS)
                    return List(count) { FieldInput(input.readUTF(), input.readUTF(), input.readUTF()) }
                }
                val rows = group()
                val editing = input.readBoolean()
                val count = input.readInt()
                require(count in 0..MAX_VERSIONS)
                val history = List(count) { group() }
                if (!editing) require(history.isNotEmpty() && history.last() == rows)
                val ticket = if (input.readBoolean()) {
                    require(!editing)
                    FieldTicket(ref(count), input.readUTF(), UUID.fromString(input.readUTF()),
                        UUID.fromString(input.readUTF()), "")
                } else null
                // Legacy records end immediately after the optional ticket.
                val revision=count + (if(editing) 1 else 0)
                var required:Int?=null
                val photos=mutableMapOf<Int,StoredProof>()
                if(input.available()>0) {
                    require(input.readInt()==1)
                    required=input.readInt().also { require(it in 0..revision) }.takeIf { it!=0 }
                    repeat(input.readInt().also { require(it in 0..revision) }) {
                        val index=input.readInt()
                        require(index in 1..revision && index !in photos)
                        val proof=StoredProof(UUID.fromString(input.readUTF()),input.readInt(),input.readUTF())
                        FieldPhoto(ref(index),"image/png",proof.size,proof.digest)
                        photos[index]=proof
                    }
                    required?.let { first -> require((first..count).all { it in photos }) }
                }
                require(input.read() == -1)
                State(generation,rows,history,editing,ticket,photos,required)
            }
        }
        require(can(actor, state.history.size + (if (state.editing) 1 else 0), FieldAction.READ))
        require(!state.editing || actor == author)
        return state
    }

    fun open(actor: String): FieldPage = synchronized(lock) {
        val state=read(actor)
        // An interrupted swap may leave a sealed, unreferenced file. Cleanup
        // only after authenticating an existing archive, under the writer lock.
        if(state.generation>0 && actor==author && can(actor,state.revision,FieldAction.EDIT)) {
            images.cleanup(state.photos.values.map { it.key }.toSet())
        }
        require(can(actor,state.revision,FieldAction.READ))
        state.page()
    }

    private fun update(actor: String, expected: Long, action: FieldAction, edit: (State) -> State): FieldPage =
        synchronized(lock) {
            val state = read(actor)
            require(state.generation == expected && state.ticket == null)
            require(can(actor, state.history.size + (if (state.editing) 1 else 0), action))
            val next = edit(state).copy(generation = Math.incrementExact(expected))
            write(actor, action, next)
            next.page()
        }

    fun save(actor: String, expected: Long, input: List<FieldInput>, submit: Boolean): FieldPage =
        update(actor, expected, FieldAction.EDIT) { old ->
            require(old.editing && old.history.size < MAX_VERSIONS && input.size in 1..MAX_ROWS)
            val rows = input.toList()
            if (submit) {
                collect(old.history.size + 1, rows,old)
                old.copy(rows = rows, history = old.history + listOf(rows), editing = false)
            } else old.copy(rows = rows)
        }

    fun requirePhotoModel(actor:String,expected:Long,bytes:ByteArray):FieldPage =
        update(actor,expected,FieldAction.EDIT) { old ->
            require(old.editing && old.requiredFrom==null)
            FieldAttachment.validateModel(templateVersion,bytes)
            old.copy(requiredFrom=old.revision)
        }

    fun proof(actor:String,expected:Long):ByteArray = synchronized(lock) {
        val state=read(actor)
        require(state.generation==expected)
        val bytes=images.load(state.revision,requireNotNull(state.photos[state.revision]))
        require(can(actor,state.revision,FieldAction.READ))
        bytes
    }

    fun attach(actor:String,expected:Long,bytes:ByteArray?):FieldPage = synchronized(lock) {
        val state=read(actor)
        val revision=state.revision
        fun permitted()=can(actor,revision,FieldAction.EDIT)
        require(permitted() && state.editing && state.ticket==null && state.generation==expected)
        val nextGeneration=Math.incrementExact(expected)
        val previous=state.photos[revision]
        val replacement=bytes?.let {
            images.stage(revision,FieldAttachment.normalize(ref(revision),it),::permitted)
        }
        val photos=state.photos.toMutableMap()
        if(replacement==null)photos.remove(revision) else photos[revision]=replacement
        val next=state.copy(generation=nextGeneration,photos=photos)
        try { write(actor,FieldAction.EDIT,next) }
        catch(e:Exception) {
            replacement?.let(images::delete)
            throw e
        }
        previous?.let(images::delete)
        next.page()
    }

    fun revise(actor: String, expected: Long): FieldPage =
        update(actor, expected, FieldAction.EDIT) { old ->
            require(!old.editing && old.history.size < MAX_VERSIONS)
            old.copy(editing = true)
        }

    fun approve(actor: String, expected: Long): FieldPage =
        update(actor, expected, FieldAction.APPROVE) { old ->
            require(!old.editing)
            val review = FieldReview(scope) { key, reviewer -> can(reviewer, key.revision, FieldAction.APPROVE) }
            old.history.forEachIndexed { index, rows ->
                require(can(actor,index+1,FieldAction.READ))
                review.submit(author,collect(index+1,rows,old))
            }
            old.copy(ticket = review.approve(ref(old.history.size), actor))
        }

    // Deliver the approved TSV to a host-provided private sink. No implicit sharing.
    fun export(actor: String, expected: Long, sink: (FieldTicket) -> Unit) = synchronized(lock) {
        val state = read(actor)
        val ticket = requireNotNull(state.ticket)
        require(state.generation == expected && can(actor, ticket.approved.revision, FieldAction.EXPORT))
        val projection=collect(state.revision,state.rows,state).exportLines()
        require(can(actor,state.revision,FieldAction.EXPORT))
        sink(ticket.copy(export=projection))
    }
}
