package org.example.markprobe;
import android.app.*;
import android.os.Bundle;
import android.graphics.*;
import android.graphics.drawable.*;
import android.content.*;
import android.content.pm.*;
import java.io.*;
import java.util.List;

public class Mark extends Instrumentation {
    @Override public void onCreate(Bundle b) { super.onCreate(b);start(); }
    @Override public void onStart() {
        Bundle report=new Bundle();
        try {
            Context app=getTargetContext();
            LauncherApps service=app.getSystemService(LauncherApps.class);
            List<LauncherActivityInfo> list=service.getActivityList(app.getPackageName(),android.os.Process.myUserHandle());
            if(list.size()!=1 || !"Kiosko".contentEquals(list.get(0).getLabel())) throw new Exception("identity");
            Drawable icon=list.get(0).getIcon(320);
            if(!(icon instanceof AdaptiveIconDrawable)) throw new Exception("adaptive");
            Bitmap frame=Bitmap.createBitmap(216,216,Bitmap.Config.ARGB_8888);
            icon.setBounds(0,0,216,216);
            icon.draw(new Canvas(frame));
            int l=216,t=216,r=0,b=0,blue=0,green=0,white=0;
            double max=0;
            for(int y=0;y<216;y++) for(int x=0;x<216;x++){
                int p=frame.getPixel(x,y);
                if(Color.alpha(p)<245)continue;
                int red=Color.red(p), g=Color.green(p), c=Color.blue(p);
                if(red>243 && g>243 && c>243)white++;
                if(red>210 && g>210 && c>210)continue;
                l=Math.min(x,l);t=Math.min(y,t);r=Math.max(x,r);b=Math.max(y,b);
                if(c>red+30)blue++;
                if(g>c+30)green++;
                max=Math.max(max,Math.hypot(x-107.5,y-107.5));
            }
            if(blue<400 || green<300 || white<19500 || r-l<112 || b-t<112 ||
               Math.abs(l+r-215)>6 || Math.abs(t+b-215)>6 || max>=99)
                throw new Exception("geometry "+l+" "+t+" "+r+" "+b+" "+max+" "+blue+" "+green+" "+white);
            try(FileOutputStream out=app.openFileOutput("icon.png",0)){
                if(!frame.compress(Bitmap.CompressFormat.PNG,100,out))throw new Exception("png");
            }
            report.putString("mark","PASS_ICON label=Kiosko box="+l+","+t+","+r+","+b+" radius="+max+" blue="+blue+" green="+green+" white="+white);
            finish(Activity.RESULT_OK,report);
        }catch(Exception e){report.putString("error",e.toString());finish(Activity.RESULT_CANCELED,report);}
    }
}
