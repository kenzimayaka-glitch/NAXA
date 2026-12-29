package cm.naxa.naxaservices.test

import android.speech.tts.*
import android.util.Log
import android.media.AudioFormat

class Wake: android.app.Activity(){
    override fun onCreate(b:android.os.Bundle?){super.onCreate(b);finish()}
}

// Only fixed event identifiers cross the process boundary. Never log arbitrary speech.
class LabSpeech:TextToSpeechService(){
    private val markers=listOf(
        "card_read" to "Actualiser la carte","card_total" to "Cumul 4","card_cancel" to "Annuler","card_empty" to "Aucune opération",
        "fr_dark" to "Mode sombre","fr_light" to "Mode clair",
        "en_dark" to "Dark mode","en_light" to "Light mode",
        "ar_dark" to "الوضع الداكن","ar_light" to "الوضع الفاتح",
        "fr_reader" to "Lecteurs actifs","en_reader" to "Active readers","ar_reader" to "خدمات القراءة النشطة")
    override fun onGetLanguage()=arrayOf("eng","USA","")
    override fun onIsLanguageAvailable(lang:String?,country:String?,variant:String?)=TextToSpeech.LANG_AVAILABLE
    override fun onLoadLanguage(lang:String?,country:String?,variant:String?)=TextToSpeech.LANG_AVAILABLE
    override fun onCreate(){super.onCreate();Log.i("NsSpeech","engine-ready")}
    override fun onStop(){}
    override fun onSynthesizeText(request:SynthesisRequest,callback:SynthesisCallback){
        val reader=runCatching {packageManager.getApplicationInfo("com.android.talkback",0).uid}.getOrNull()
        Log.i("NsSpeech",if(reader==null)"reader hidden" else if(reader==request.callerUid)"reader phrase" else "other caller")
        if(reader!=null && request.callerUid==reader) {
            val text=request.charSequenceText.toString()
            for((name,term) in markers)if(text.contains(term,true))Log.i("NsSpeech","spoken "+name)
        }
        callback.start(16000,AudioFormat.ENCODING_PCM_16BIT,1)
        callback.audioAvailable(ByteArray(320),0,320)
        callback.done()
    }
}
