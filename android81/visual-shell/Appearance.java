package ro.leo.visual;
import ro.leo.i18n.L;
import android.content.*;
import android.graphics.*;
import android.net.Uri;
import android.util.AtomicFile;
import java.io.*;

final class Appearance {
    static float textScale(Context c){return AccessibilityPrefs.scale(c);}
    static final int SLATE_THEME = 18;
    static final int ANDROID_LIGHT_THEME = 19;
    static final int ANDROID_DARK_THEME = 20;
    private static final int SLATE_BACKGROUND = 0xff101c27;
    private static final int ANDROID_LIGHT_BACKGROUND = 0xfff4f7f6;
    private static final int ANDROID_DARK_BACKGROUND = 0xff131917;
    static final String ANDROID_LIGHT_NAME = "Android · Light";
    static final String ANDROID_DARK_NAME = "Android · Dark";
    static final String[] THEMES=L.array(new String[]{"Violet","Apus","Ocean","Pădure","Clasic · Albastru","Coral","S60 · Rubiniu","Electro · Jad","LCD · Chihlimbar","Material · Noapte","Noapte · Turcoaz","Nordic · Albastru","Solar · Chihlimbar","Studio · Grafit","Modern","Sxmo · Pine","Clasic","Material","Ardezie",ANDROID_LIGHT_NAME,ANDROID_DARK_NAME});
    static final int[][] COLORS={{0xff241047,0xff593185,0xffbc6e91},{0xff243959,0xff98707c,0xffedb17c},{0xff081d36,0xff17628b,0xff58b6be},{0xff102d28,0xff3c7657,0xffaac47e},{0xff091a37,0xff205cb4,0xff5fc9ed},{0xff32182c,0xffa44162,0xffffad83},{0xff280d2b,0xff9c255f,0xffff779f},{0xff061f28,0xff08796b,0xff83f1b0},{0xff2e2212,0xff79633a,0xffffd085},{0xff101c20,0xff29474b,0xff61dacc},{0xff141025,0xff30394e,0xff42d5c4},{0xff101c30,0xff355a87,0xff8ebfff},{0xff281e12,0xff6d5030,0xffffcb74},{0xff0e1821,0xff233746,0xff63e1c9},{0xff101923,0xff203445,0xff60e1ce},{0xff242b2e,0xff485653,0xffc3d2b7},{0xff101b2b,0xff153b66,0xff8bc9ff},{0xff141218,0xff1d1b20,0xffd0bcff},{SLATE_BACKGROUND,0xff162632,0xff89e4ce},{ANDROID_LIGHT_BACKGROUND,Color.WHITE,0xff00695c},{ANDROID_DARK_BACKGROUND,0xff1c2321,0xff80cbc4}};
    static boolean isAndroidTheme(int index){return index==ANDROID_LIGHT_THEME||index==ANDROID_DARK_THEME;}
    static final class Palette {
        final int background,bar,card,accent,selection,ink;
        int foreground(){return androidLight()?0xff202724:androidDark()?0xffedf2ef:Color.WHITE;}
        int secondary(){return androidLight()?0xff51635d:androidDark()?0xffafbeb8:mix(background,Color.WHITE,.74f);}
        int divider(){return androidLight()?0xffd2ddd8:androidDark()?0xff38443f:mix(background,Color.WHITE,.16f);}
        int warningText(int darkThemeColor){return androidLight()?0xff9e2838:darkThemeColor;}
        int wallpaperScrim(int darkThemeColor){return androidStyle()?(background&0x00ffffff)|0xdc000000:darkThemeColor;}
        boolean androidLight(){return background==ANDROID_LIGHT_BACKGROUND;}
        boolean androidDark(){return background==ANDROID_DARK_BACKGROUND;}
        boolean androidStyle(){return androidLight()||androidDark();}
        boolean material(){return background==0xff141218;}
        boolean classic(){return background==0xff101b2b;}
        boolean sxmo(){return background==0xff242b2e;}
        boolean slate(){return background==SLATE_BACKGROUND;}
        final int[] gradient;
        Palette(int background,int bar,int card,int accent,int selection,int ink){this.background=background;this.bar=bar;this.card=card;this.accent=accent;this.selection=selection;this.ink=ink;this.gradient=new int[]{background,card,accent};}
        Palette(int[] colors){
            if(colors[0]==ANDROID_LIGHT_BACKGROUND){
                background=colors[0];bar=colors[1];card=Color.WHITE;
                accent=Color.luminance(colors[2])>.16f?mix(colors[2],Color.BLACK,.57f):colors[2];
                selection=mix(card,accent,.16f);ink=0xff17342f;
                gradient=new int[]{0xffedf5f2,0xffe6f0ec,background};
                return;
            }
            if(colors[0]==ANDROID_DARK_BACKGROUND){
                background=colors[0];bar=colors[1];card=0xff252e2b;
                accent=Color.luminance(colors[2])<.37f?mix(colors[2],Color.WHITE,.45f):colors[2];
                selection=mix(card,accent,.19f);ink=0xffedf8f4;
                gradient=new int[]{0xff22322d,0xff1b2924,background};
                return;
            }
            if(colors[0]==SLATE_BACKGROUND){
                gradient=colors;
                background=colors[0];bar=colors[1];card=0xff1b2d3b;accent=colors[2];
                selection=mix(card,accent,.17f);ink=0xfff6fbfb;
                return;
            }
            if(colors[0]==0xff141218){gradient=colors;background=colors[0];bar=colors[1];card=0xff211f26;accent=colors[2];selection=0xff4f378b;ink=0xffeaddff;return;}if(colors[0]==0xff101b2b){gradient=colors;background=colors[0];bar=colors[1];card=0xff192d45;accent=colors[2];selection=0xff2b72bc;ink=Color.WHITE;return;}if(colors[0]==0xff242b2e){gradient=colors;background=colors[0];bar=0xff485653;card=background;accent=colors[2];selection=0xff426449;ink=0xfff1f1df;return;}if(colors[0]==0xff101923){gradient=colors;background=colors[0];bar=0xff0b121b;card=0xff192633;accent=colors[2];selection=mix(card,accent,.26f);ink=Color.WHITE;return;}gradient=colors;background=mix(colors[0],0xff080e19,.48f);bar=mix(colors[0],0xff03070e,.6f);card=mix(colors[0],colors[1],.24f);accent=colors[2];selection=mix(colors[2],Color.WHITE,.84f);ink=mix(colors[0],Color.BLACK,.18f);
        }
    }
    static final int[] ACCENTS={0xff58daca,0xffffbe57,0xff8ebcff,0xffff7b9c,0xffbca2ff,0xffa4df78};
    static String themeOwner(String activity){
        switch(activity){
            case "BrowserHubActivity": case "WebBrowserActivity": return "BrowserActivity";
            case "ContactTimelineActivity": case "ContactExtrasActivity":
            case "ContactDuplicatesActivity": case "PeopleBackupActivity": case "VCardActivity":
                return "ContactsActivity";
            case "MessageTransportActivity": return "MessagesActivity";
            case "PlaylistEditorActivity": case "StreamRadioActivity": return "MusicLibraryActivity";
            case "LyricsActivity": return "MediaActivity";
            case "RecorderLibraryActivity": return "RecorderActivity";
            case "CalendarToolsActivity": case "DailyAgendaActivity": return "CalendarActivity";
            case "PdfReaderActivity": return "ReaderActivity";
            case "CallToolsActivity": case "SpeedDialActivity": return "PhoneActivity";
            case "ZipActivity": case "BluetoothTransfersActivity": return "FilesActivity";
            case "SoundScheduleActivity": case "DiagnosticActivity": case "DailyReadinessActivity":
            case "ThemePacksActivity": case "PersonalizationActivity": return "SettingsActivity";
            case "HomeLayoutActivity": case "VisualProfilesActivity": case "WallpaperActivity":
                return "PersonalizationActivity";
            default:
                if(activity.endsWith("SettingsActivity") || activity.equals("ConnectivityActivity")
                        || activity.equals("UsbTransferActivity") || activity.equals("AppControlActivity"))
                    return "SettingsActivity";
                return activity;
        }
    }
    static Palette palette(Context c){
        if(AccessibilityPrefs.contrast(c))return new Palette(0xff000000,0xff000000,0xff181818,0xffffff00,0xffffffff,0xff000000);
        SharedPreferences p=c.getSharedPreferences("appearance",0);
        String app=c.getClass().getSimpleName();
        int theme=p.getInt("app-theme-"+app,-1);
        String owner=themeOwner(app);
        while(theme<0&&!owner.equals(app)){
            app=owner;
            theme=p.getInt("app-theme-"+app,-1);
            owner=themeOwner(app);
        }
        int global=p.getInt("theme",p.getBoolean("warm",false)?1:0);
        if(theme<0&&!isAndroidTheme(global)&&!p.getBoolean("unified-phone",false)&&(c instanceof PhoneActivity||c instanceof InCallActivity))return PhoneTheme.palette();
        int index=theme<0?global:theme;
        index=Math.max(0,Math.min(COLORS.length-1,index));
        int[] colors=COLORS[index].clone();
        int accent=p.getInt("accent",-1);
        if(accent>=0&&accent<ACCENTS.length)colors[2]=ACCENTS[accent];
        return new Palette(colors);
    }
    static boolean samePalette(Palette a,Palette b){
        return a!=null && b!=null && a.background==b.background && a.bar==b.bar
            && a.card==b.card && a.accent==b.accent && a.selection==b.selection && a.ink==b.ink;
    }
    static int mix(int a,int b,float f){return Color.rgb((int)(Color.red(a)*(1-f)+Color.red(b)*f),(int)(Color.green(a)*(1-f)+Color.green(b)*f),(int)(Color.blue(a)*(1-f)+Color.blue(b)*f));}
    static android.graphics.drawable.GradientDrawable surface(int color,int radius){android.graphics.drawable.GradientDrawable d=new android.graphics.drawable.GradientDrawable();d.setColor(color);d.setCornerRadius(Math.min(radius,10));return d;}
    static android.graphics.drawable.StateListDrawable fieldSurface(Palette p,int radius){
        android.graphics.drawable.GradientDrawable focus=surface(p.card,radius);focus.setStroke(p.slate()||p.androidStyle()?2:3,p.accent);
        android.graphics.drawable.StateListDrawable states=new android.graphics.drawable.StateListDrawable();states.addState(new int[]{android.R.attr.state_focused},focus);states.addState(new int[]{},surface(p.card,radius));return states;
    }
    static Bitmap decode(Context context,Uri uri,int bound) throws IOException {
        BitmapFactory.Options o=new BitmapFactory.Options(); o.inJustDecodeBounds=true;
        try(InputStream stream=context.getContentResolver().openInputStream(uri)) { BitmapFactory.decodeStream(stream,null,o); }
        if(o.outWidth<=0 || o.outHeight<=0 || (long)o.outWidth*o.outHeight>200000000L) throw new IOException(L.t("Imagine invalidă"));
        o.inSampleSize=1; while(o.outWidth/o.inSampleSize>bound || o.outHeight/o.inSampleSize>bound) o.inSampleSize*=2;
        o.inJustDecodeBounds=false; o.inPreferredConfig=Bitmap.Config.RGB_565;
        Bitmap b;
        try(InputStream stream=context.getContentResolver().openInputStream(uri)) { b=BitmapFactory.decodeStream(stream,null,o); if(b==null) throw new IOException(); }
        int orientation=1;
        try(InputStream stream=context.getContentResolver().openInputStream(uri)){orientation=new android.media.ExifInterface(stream).getAttributeInt(android.media.ExifInterface.TAG_ORIENTATION,1);}catch(IOException ignored){}
        Matrix matrix=new Matrix();
        switch(orientation){case 2:matrix.setScale(-1,1);break;case 3:matrix.setRotate(180);break;case 4:matrix.setScale(1,-1);break;case 5:matrix.setRotate(90);matrix.postScale(-1,1);break;case 6:matrix.setRotate(90);break;case 7:matrix.setRotate(270);matrix.postScale(-1,1);break;case 8:matrix.setRotate(270);break;}
        if(orientation>=2&&orientation<=8){Bitmap rotated=Bitmap.createBitmap(b,0,0,b.getWidth(),b.getHeight(),matrix,true);if(rotated!=b)b.recycle();b=rotated;}
        return b;
    }
    static File wallpaper(Context c) { return new File(c.getFilesDir(),"home-wallpaper.png"); }
    static void saveWallpaper(Context c,Uri uri) throws IOException {
        Bitmap source=decode(c,uri,640),output=Bitmap.createBitmap(240,302,Bitmap.Config.RGB_565);
        Canvas canvas=new Canvas(output); float scale=Math.max(240f/source.getWidth(),302f/source.getHeight());
        float w=source.getWidth()*scale,h=source.getHeight()*scale;
        canvas.drawBitmap(source,null,new RectF((240-w)/2,(302-h)/2,(240+w)/2,(302+h)/2),new Paint(Paint.FILTER_BITMAP_FLAG));
        AtomicFile atomic=new AtomicFile(wallpaper(c)); FileOutputStream stream=null;
        try { stream=atomic.startWrite(); if(!output.compress(Bitmap.CompressFormat.PNG,100,stream)) throw new IOException(); atomic.finishWrite(stream); }
        catch(IOException failure) { if(stream!=null) atomic.failWrite(stream); throw failure; }
        finally { source.recycle(); output.recycle(); }
    }
}
