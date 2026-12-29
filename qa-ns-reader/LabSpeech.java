package cm.naxa.naxaservices.test;
import android.speech.tts.*;
import android.util.Log;
import android.media.AudioFormat;

// Runs as a separate application, no dependency on the instrumented APK or Kotlin runtime.
public final class LabSpeech extends TextToSpeechService {
    private static final String[][] MATCH={
        {"card_read","Actualiser la carte"},
        {"card_total","Cumul 4"},
        {"card_cancel","Annuler"},
        {"card_empty","Aucune opération"},
        {"fr_dark","Mode sombre"},
        {"fr_light","Mode clair"},
        {"en_dark","Dark mode"},
        {"en_light","Light mode"},
        {"ar_dark","الوضع الداكن"},
        {"ar_light","الوضع الفاتح"},
        {"fr_reader","Lecteurs actifs"},
        {"en_reader","Active readers"},
        {"ar_reader","خدمات القراءة النشطة"}
    };
    @Override protected String[] onGetLanguage(){return new String[]{"eng","USA",""};}
    @Override protected int onIsLanguageAvailable(String a,String b,String c){return TextToSpeech.LANG_AVAILABLE;}
    @Override protected int onLoadLanguage(String a,String b,String c){return TextToSpeech.LANG_AVAILABLE;}
    @Override public void onCreate(){super.onCreate();Log.i("NsSpeech","engine-ready");}
    @Override protected void onStop(){}
    @Override protected void onSynthesizeText(SynthesisRequest s,SynthesisCallback cb) {
        try {
            if(getPackageManager().getApplicationInfo("com.android.talkback",0).uid==s.getCallerUid()) {
                Log.i("NsSpeech","reader phrase");
                String v=s.getCharSequenceText().toString();
                for(String[] m:MATCH)if(v.contains(m[1]))Log.i("NsSpeech","spoken "+m[0]);
            } else Log.i("NsSpeech","other caller");
        } catch(android.content.pm.PackageManager.NameNotFoundException ignored){Log.i("NsSpeech","reader hidden");}
        cb.start(16000,AudioFormat.ENCODING_PCM_16BIT,1);
        cb.audioAvailable(new byte[320],0,320);
        cb.done();
    }
}