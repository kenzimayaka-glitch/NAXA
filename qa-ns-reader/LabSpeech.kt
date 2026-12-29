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
        "fr_dark" to "Mode sombre","fr_light" to "Mode clair",
        "en_dark" to "Dark mode","en_light" to "Light mode",
        "ar_dark" to "الوضع الداكن","ar_light" to "الوضع الفاتح",
        "fr_reader" to "Lecteurs actifs","en_reader" to "Active readers","ar_reader" to "خدمات القراءة النشطة")
    override fun onGetLanguage()=arrayOf("fra","FRA","")
    override fun onIsLanguageAvailable(lang:String?,country:String?,variant:String?)=TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
    override fun onLoadLanguage(lang:String?,country:String?,variant:String?)=TextToSpeech.LANG_COUNTRY_VAR_AVAILABLE
    override fun onStop(){}
    override fun onSynthesizeText(request:SynthesisRequest,callback:SynthesisCallback){
        val origin=packageManager.getPackagesForUid(request.callerUid).orEmpty()
        if("com.android.talkback" in origin) {
            val text=request.charSequenceText.toString()
            for((name,term) in markers)if(text.contains(term,true))Log.i("NsSpeech","spoken "+name)
        }
        callback.start(16000,AudioFormat.ENCODING_PCM_16BIT,1)
        callback.audioAvailable(ByteArray(320),0,320)
        callback.done()
    }
}
