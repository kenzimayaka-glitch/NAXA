package cm.naxa.naxa360

import android.util.Base64
import kotlinx.coroutines.*
import org.json.JSONObject
import java.io.IOException
import java.util.UUID

internal const val BOOK_PATH="/rest/v1/rpc/naxa360_book_sync"
internal enum class BookOutcome { CURRENT, PULLED, SENT, PENDING, CONFLICT, DENIED, UNAVAILABLE, INVALID, LOCAL_FAILURE }
internal enum class Resolution { AUTO, KEEP_DEVICE, USE_REMOTE }
internal data class BookReply(val status:BookOutcome,val revision:Long=0,val replay:Boolean=false)
private class NoBookAccess:Exception()
private class VersionRace:Exception()

internal class BookExchange(private val owner:PersonalConnection,private val book:PersonalBook) {
    private val session=owner.session
    private val access=owner.access
    private val scope=BookScope.personal(session.endpoint,access.actor,access.site)
    private var busy=false
    // A decision about which snapshot to keep never constitutes fresh permission to contact.
    private fun preserveRestrictions(chosen:PersonalBook,other:PersonalBook):Boolean {
        val blocked=other.contacts.filter { !other.permitted(it.key) }.map { it.reference }.toSet()
        val targets=chosen.contacts.filter { it.allowed && it.reference in blocked }
            .mapNotNull { chosen.primary(it.key)?.key }.distinct()
        targets.forEach { check(chosen.authorize(it,false)==BookResult.OK) }
        return targets.isNotEmpty()
    }
    private fun checkAccess() {
        if(!access.bookSync || book.vaultId!=scope.id || session.remaining()<=0 || access.expiry<=System.currentTimeMillis())
            throw NoBookAccess()
    }
    private suspend fun rpc(input:JSONObject):Pair<Long,JSONObject> {
        checkAccess()
        val p=input.put("actor",access.actor).put("site",access.site).put("edition",PERSONAL_EDITION)
        val (status,body)=withContext(Dispatchers.IO) {
            session.post(BOOK_PATH,JSONObject().put("p",p))
        }
        checkAccess()
        if(status==401 || status==403) throw NoBookAccess()
        if(status==409) throw VersionRace()
        if(status!=200 || body==null) throw IOException()
        if(body.get("actor")!=access.actor || body.get("site")!=access.site ||
            body.get("edition")!=PERSONAL_EDITION) throw NoBookAccess()
        val version=body.get("revision")
        require(version is Int || version is Long)
        val rev=(version as Number).toLong()
        require(rev in 0 until Long.MAX_VALUE)
        return rev to body
    }

    private fun store(cursor:BookCursor) {
        checkAccess()
        book.cursor=cursor
        check(book.commit())
    }

    private suspend fun send(pending:BookWrite):BookReply {
        val cursor=book.cursor
        val request=JSONObject().put("action","write").put("expected",cursor.revision)
            .put("operation",pending.operation).put("digest",pending.hash)
            .put("content",Base64.encodeToString(pending.value,Base64.NO_WRAP))
        val (rev,body)=rpc(request)
        require(rev==cursor.revision+1 && body.get("digest")==pending.hash &&
            body.get("operation")==pending.operation && body.get("replayed") is Boolean)
        if(book.cursor!==cursor) return BookReply(BookOutcome.LOCAL_FAILURE)
        store(BookCursor(rev,pending.hash))
        return BookReply(if(bookHash(BookCodec.encode(book))==pending.hash) BookOutcome.SENT
            else BookOutcome.PENDING,rev,body.getBoolean("replayed"))
    }

    suspend fun refresh(resolution:Resolution=Resolution.AUTO,seen:Long?=null):BookReply {
        if(busy) return BookReply(BookOutcome.PENDING)
        busy=true
        try {
            checkAccess()
            if(book.storageFailure) return BookReply(BookOutcome.LOCAL_FAILURE)
            var prior=book.cursor
            val queued=prior.pending
            var receipt:BookReply?=null
            if(queued!=null && resolution==Resolution.AUTO) {
                try {
                    val ack=send(queued)
                    if(ack.status!=BookOutcome.SENT || !ack.replay) return ack
                    // A replay acknowledges an earlier commit, not necessarily the current remote head.
                    receipt=ack
                    prior=book.cursor
                } catch(_:VersionRace) { /* Read the competing version. */ }
            }
            var local=BookCodec.encode(book)
            val localHash=bookHash(local)
            val (rev,remote)=rpc(JSONObject().put("action","read"))
            if(book.cursor!==prior || localHash!=bookHash(BookCodec.encode(book)))
                return BookReply(BookOutcome.PENDING)
            require(rev>=prior.revision)
            val hash=remote.get("digest") as String
            val data=remote.get("content") as String
            val incoming=if(rev==0L) {
                require(hash.isEmpty() && data.isEmpty())
                null
            } else {
                val bytes=Base64.decode(data,Base64.NO_WRAP)
                require(bytes.size in 8..4194304 && bookHash(bytes)==hash)
                BookCodec.decode(bytes)
            }
            if(resolution!=Resolution.AUTO && seen!=rev) return BookReply(BookOutcome.CONFLICT,rev)
            if(hash==localHash) {
                if(prior.pending!=null || prior.revision!=rev || prior.baseline!=hash) store(BookCursor(rev,hash))
                return if(receipt?.revision==rev) requireNotNull(receipt) else BookReply(BookOutcome.CURRENT,rev)
            }
            val fresh=prior.revision==0L && book.contacts.isEmpty() && book.visits.isEmpty() &&
                book.follow.rules.size==1 && book.follow.touches.isEmpty() && book.follow.reviews.isEmpty()
            val dirty=if(prior.revision==0L) !fresh else prior.baseline!=localHash
            if(rev>prior.revision && dirty && resolution==Resolution.AUTO)
                return BookReply(BookOutcome.CONFLICT,rev)
            if(incoming!=null && (resolution==Resolution.USE_REMOTE || (!dirty && rev>prior.revision))) {
                checkAccess()
                val guarded = dirty && preserveRestrictions(incoming,book)
                book.restore(incoming.image())
                book.cursor=BookCursor(rev,if(guarded) hash else bookHash(BookCodec.encode(book)))
                check(book.commit())
                return BookReply(if(guarded) BookOutcome.PENDING else BookOutcome.PULLED,rev,receipt!=null)
            }
            if(!dirty && resolution==Resolution.AUTO) return BookReply(BookOutcome.CURRENT,rev)
            if(resolution==Resolution.USE_REMOTE) return BookReply(BookOutcome.INVALID)
            if(resolution==Resolution.KEEP_DEVICE && incoming!=null) {
                val safe=BookCodec.decode(local)
                if(preserveRestrictions(safe,incoming)) {
                    checkAccess()
                    book.restore(safe.image())
                    local=BookCodec.encode(book)
                }
            }
            val next=BookWrite(UUID.randomUUID().toString(),local)
            store(BookCursor(rev,if(rev==prior.revision) prior.baseline else hash,next))
            return send(next)
        } catch(e:CancellationException) { throw e }
        catch(_:NoBookAccess) {
            session.revoke()
            return BookReply(BookOutcome.DENIED)
        } catch(_:VersionRace) { return BookReply(BookOutcome.CONFLICT) }
        catch(_:IOException) {
            return BookReply(if(book.cursor.pending!=null) BookOutcome.PENDING else BookOutcome.UNAVAILABLE)
        } catch(_:org.json.JSONException) {
            return BookReply(if(book.cursor.pending!=null) BookOutcome.PENDING else BookOutcome.INVALID)
        } catch(_:Exception) {
            return BookReply(if(book.storageFailure) BookOutcome.LOCAL_FAILURE else BookOutcome.INVALID)
        } finally { busy=false }
    }
}
