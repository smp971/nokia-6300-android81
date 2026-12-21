package ro.leo.visual;
import android.app.Activity;import android.view.*;
/** One native SystemUI bar for Leo windows; real controllers retain their data. */
final class SystemChrome {
 static int darkFlags(int flags){return flags&~(View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR);}
 static int barFlags(int flags,Appearance.Palette palette){
     int icons=View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR|View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR;
     return palette.androidLight()?flags|icons:darkFlags(flags);
 }
 static void apply(Activity activity,Appearance.Palette palette){apply(activity.getWindow(),palette);}
 static void apply(Window window,Appearance.Palette palette){
     window.addFlags(WindowManager.LayoutParams.FLAG_DRAWS_SYSTEM_BAR_BACKGROUNDS);
     window.setStatusBarColor(palette.bar);window.setNavigationBarColor(palette.bar);
     View decor=window.getDecorView();decor.setSystemUiVisibility(barFlags(decor.getSystemUiVisibility(),palette));
 }
 static boolean volte(){return ImsStatus.registered(0)||ImsStatus.registered(1);}
}
