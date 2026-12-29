package cm.naxa.naxaservices.test;
import android.speech.tts.*;
import android.util.Log;
import android.media.AudioFormat;

// Runs as a separate application, no dependency on the instrumented APK or Kotlin runtime.
public final class LabSpeech extends TextToSpeechService {
    private static final String[][] MATCH={
        {"fr_0","Agenda et rendez-vous"},
        {"fr_1","Liste d’attente"},
        {"fr_2","Nom du client"},
        {"en_0","Repair & troubleshooting"},
        {"en_1","Equipment intake"},
        {"ar_0","الإصلاح والصيانة"},
        {"ar_1","استلام الجهاز وتشخيص العطل"}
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