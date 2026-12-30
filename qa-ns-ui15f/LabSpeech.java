package cm.naxa.naxaservices.test;
import android.speech.tts.*;
import android.util.Log;
import android.media.AudioFormat;

// Runs as a separate application, no dependency on the instrumented APK or Kotlin runtime.
public final class LabSpeech extends TextToSpeechService {
    private static final String[][] MATCH={
        {"fr_0","Réception confirmée"},
        {"fr_1","Espèces"},
        {"fr_2","Afficher le calendrier"},
        {"fr_3","En hausse"},
        {"en_0","Receipt confirmed"},
        {"en_1","Cash"},
        {"en_2","Show calendar"},
        {"en_3","Up"},
        {"ar_0","تم الاستلام"},
        {"ar_1","نقدًا"},
        {"ar_2","عرض التقويم"},
        {"ar_3","ارتفاع"},
        {"ff_0","Heɓaama"},
        {"ff_1","Ceede"},
        {"ff_2","Hollu kalandiriye"},
        {"ff_3","Ɓeydi"}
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