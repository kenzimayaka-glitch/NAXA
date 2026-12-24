package cm.naxa.tv

import android.content.Context
import android.security.keystore.KeyGenParameterSpec
import android.security.keystore.KeyProperties
import android.util.Base64
import java.io.File
import java.security.KeyStore
import javax.crypto.Cipher
import javax.crypto.KeyGenerator
import javax.crypto.SecretKey
import javax.crypto.spec.GCMParameterSpec
import org.json.JSONArray
import org.json.JSONObject

fun validLease(now:Long,issued:Long,sessionEnd:Long,rightsEnd:Long)=
 now>=issued && now<minOf(sessionEnd,rightsEnd)

class Vault(ctx:Context){
 private val prefs=ctx.getSharedPreferences("tv-session",0)
 val dir=File(ctx.noBackupFilesDir,"licensed")
 private val alias="tv-session-v1"
 private fun key():SecretKey {
  val ks=KeyStore.getInstance("AndroidKeyStore").apply{load(null)}
  (ks.getKey(alias,null) as? SecretKey)?.let{return it}
  return KeyGenerator.getInstance("AES","AndroidKeyStore").apply{
   init(KeyGenParameterSpec.Builder(alias,KeyProperties.PURPOSE_ENCRYPT or KeyProperties.PURPOSE_DECRYPT)
    .setBlockModes("GCM").setEncryptionPaddings("NoPadding").build())
  }.generateKey()
 }
 private fun write(name:String,value:String){
  val cipher=Cipher.getInstance("AES/GCM/NoPadding")
  cipher.init(Cipher.ENCRYPT_MODE,key())
  cipher.updateAAD(name.toByteArray())
  val data=cipher.iv+cipher.doFinal(value.toByteArray())
  check(prefs.edit().putString(name,Base64.encodeToString(data,Base64.NO_WRAP)).commit())
 }
 private fun read(name:String):String?{
  val data=Base64.decode(prefs.getString(name,null)?:return null,Base64.NO_WRAP)
  val cipher=Cipher.getInstance("AES/GCM/NoPadding")
  cipher.init(Cipher.DECRYPT_MODE,key(),GCMParameterSpec(128,data,0,12))
  cipher.updateAAD(name.toByteArray())
  return String(cipher.doFinal(data,12,data.size-12))
 }
 fun expires(token:String):Long=runCatching{
  JSONObject(String(Base64.decode(token.split('.')[1],Base64.URL_SAFE or Base64.NO_WRAP))).getLong("exp")*1000L
 }.getOrDefault(0L)
 fun start(token:String){
  clear()
  write("session",JSONObject().put("token",token).put("since",System.currentTimeMillis()).toString())
 }
 fun restore():String=runCatching{
  val s=JSONObject(read("session")?:return "")
  val token=s.getString("token")
  require(validLease(System.currentTimeMillis(),s.getLong("since"),expires(token),Long.MAX_VALUE))
  token
 }.getOrElse{clear();""}
 fun file(p:Programme)=File(dir,java.util.UUID.fromString(p.id).toString()+"-"+p.hash+".mp4")
 fun store(rows:List<Programme>){
  val data=JSONArray()
  rows.filter{it.kind=="replay" && it.hash.matches(Regex("[a-f0-9]{64}")) && it.bytes>0}.forEach{
   data.put(JSONObject().put("id",it.id).put("name",it.name).put("until",it.until).put("hash",it.hash).put("bytes",it.bytes).put("url",it.url))
  }
  write("licenses",data.toString())
 }
 fun local():List<Programme> = runCatching{
  val data=JSONArray(read("licenses")?:"[]")
  List(data.length()){with(data.getJSONObject(it)){
   Programme(getString("name"),"replay",getString("url"),getLong("until"),getString("id"),false,getLong("bytes"),getString("hash"))
  }}.filter{it.until>System.currentTimeMillis() && file(it).length()==it.bytes}
 }.getOrDefault(emptyList())
 fun clear(){
  prefs.edit().clear().commit()
  dir.deleteRecursively()
 }
}