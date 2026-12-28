package cm.naxa.naxa360

import android.content.Context
import android.util.AtomicFile
import java.io.File
import java.nio.ByteBuffer

internal data class FieldSegment(val photo: FieldPhoto, val chunkSize: Int,
                                val number: Int, val hash: String)
internal data class FieldPacket(val segment: FieldSegment, val content: ByteArray)

// A receiver must accept an identical segment key only once and check the digest.
// The last acknowledgment is not evidence of the server assembling the whole photo.
internal class FieldTransfer(
    private val photo: FieldPhoto, original: ByteArray, private val size: Int,
    resumed: Int, private val allowed: (FieldRef) -> Boolean,
    private val commit: (expected: Int, next: Int) -> Unit
) {
    private val bytes = original.copyOf()
    val count: Int
    var next = resumed
        private set
    init {
        require(size in 1..262144 && photo == FieldPhoto.inspect(photo.ref, photo.mime, bytes))
        count = (bytes.size + size - 1) / size
        require(next in 0..count && allowed(photo.ref))
    }

    @Synchronized fun packet(): FieldPacket? {
        require(allowed(photo.ref))
        if (next == count) return null
        val begin = next * size
        val part = bytes.copyOfRange(begin, minOf(begin + size, bytes.size))
        return FieldPacket(FieldSegment(photo, size, next, bookHash(part)), part)
    }

    @Synchronized fun acknowledge(receipt: FieldSegment) {
        require(receipt == requireNotNull(packet()).segment)
        commit(next, next + 1)
        next++
    }
}

// Store a single immutable image and its acknowledged prefix under a separate label.
// The book's format and session are unchanged. The caller supplies a fresh grant check.
internal object FieldTransferStore {
    private const val SIZE = 65536
    private fun label(photo: FieldPhoto): String {
        val ref = photo.ref
        return "field.v1." + bookHash(listOf(ref.scope, ref.record, ref.revision, photo.mime,
            photo.length, photo.digest, SIZE).joinToString("|").toByteArray())
    }

    private fun file(context: Context, photo: FieldPhoto) =
        AtomicFile(File(context.noBackupFilesDir, label(photo) + ".bin"))

    @Synchronized fun open(context: Context, photo: FieldPhoto, initial: ByteArray?,
                           allowed: (FieldRef) -> Boolean): FieldTransfer {
        require(allowed(photo.ref))
        val id = label(photo)
        val disk = file(context, photo)
        fun read(): ByteArray = disk.openRead().use {
            require(it.channel.size() == photo.length.toLong() + 4 + 28)
            it.readBytes()
        }
        fun write(position: Int, bytes: ByteArray): String {
            val raw = ByteBuffer.allocate(4 + bytes.size).putInt(position).put(bytes).array()
            val sealed = BookVault.seal(id, raw)
            require(allowed(photo.ref))
            BookVault.replace(disk, sealed)
            return bookHash(sealed)
        }

        val bytes: ByteArray
        val position: Int
        var stamp: String
        if (initial != null) {
            val path = disk.baseFile
            require(!path.exists() && !File(path.path + ".bak").exists())
            bytes = initial.copyOf()
            require(FieldPhoto.inspect(photo.ref, photo.mime, bytes) == photo)
            position = 0
            stamp = write(position, bytes)
        } else {
            val sealed = read()
            stamp = bookHash(sealed)
            val decoded = ByteBuffer.wrap(BookVault.unseal(id, sealed))
            position = decoded.int
            bytes = ByteArray(photo.length)
            decoded.get(bytes)
        }
        return FieldTransfer(photo, bytes, SIZE, position, allowed) { previous, next ->
            synchronized(FieldTransferStore) {
                require(allowed(photo.ref) && next == previous + 1)
                check(bookHash(read()) == stamp)
                stamp = write(next, bytes)
            }
        }
    }

    @Synchronized fun remove(context: Context, photo: FieldPhoto, allowed: (FieldRef) -> Boolean) {
        require(allowed(photo.ref))
        file(context, photo).delete()
    }
}
