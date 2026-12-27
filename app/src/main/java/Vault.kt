package cm.naxa.btp

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.AtomicFile
import org.json.JSONArray
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec

internal class StaleJournal:IllegalStateException()

class Vault(private val context:Context,private val linked:Boolean=false,private val extra:Boolean=false,private val partition:String?=null){
 // All instances of this app share the same process. AtomicFile alone
 // protects a single replacement, not a read followed by a replacement.
 private companion object { val ioLock=Any() }

 internal fun saveChecked(expected:Journal,next:Journal,beforeWrite:()->Unit={}):Journal =
  synchronized(ioLock){
   if(read()!=expected)throw StaleJournal()
   beforeWrite()
   save(next)
   read().also{check(it==next)}
  }

 private val keyName=partition?:"drafts"
 init{require(partition==null || partition.matches(Regex("sync-[a-z0-9-]+")))}
 fun erase()=synchronized(ioLock){
  require(partition!=null)
  file.delete()
  KeyStore.getInstance("AndroidKeyStore").apply{load(null);deleteEntry(keyName)}
  Unit
 }
 private val file=AtomicFile(context.filesDir.resolve(partition?:if(extra)"extra" else if(linked)"linked" else "drafts"))
 fun extraLedger()=Vault(context,true,true,partition=partition?.plus("-extra"))
 fun papers()=Vault(context,partition=requireNotNull(partition)+"-papers")
 fun rejected()=Vault(context,partition=requireNotNull(partition)+"-rejected")
 internal fun siteBooks() = Vault(context, partition = (partition ?: "sync-demo") + "-site-books-v1")
 fun business()=Vault(context,partition=(partition?:"sync-demo")+"-business")
 fun related()=Vault(context,true,partition=partition?.plus("-linked"))
 private fun key():SecretKey{
  val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
  return ks.getKey(keyName,null) as? SecretKey ?: KeyGenerator.getInstance("AES","AndroidKeyStore").run{
   init(KeyGenParameterSpec.Builder(keyName,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
    .setBlockModes("GCM").setEncryptionPaddings("NoPadding").build())
   generateKey()
  }
 }
 fun read():List<List<String>> = synchronized(ioLock){
  if(!file.baseFile.exists())return@synchronized emptyList()
  val data=file.readFully()
  val cipher=Cipher.getInstance("AES/GCM/NoPadding")
  cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,data,0,12))
  val rows=JSONArray(String(cipher.doFinal(data,12,data.size-12),Charsets.UTF_8))
  List(rows.length()){i-> val row=List(rows.getJSONArray(i).length()){rows.getJSONArray(i).getString(it)}; if(partition!=null)row else if(linked)row.also{require(it.size==5+(if(extra)nextPrompts.size else prompts.size))} else migrate(row,i) }
 }
 fun save(rows:List<List<String>>)=synchronized(ioLock){
  val cipher=Cipher.getInstance("AES/GCM/NoPadding")
  cipher.init(Cipher.ENCRYPT_MODE,key())
  val data=cipher.iv+cipher.doFinal(JSONArray(rows).toString().toByteArray())
  val out=file.startWrite()
  try{out.write(data);file.finishWrite(out)}catch(e:Exception){file.failWrite(out);throw e}
 }
}