package ro.leo.visual;
import ro.leo.i18n.L;

import android.app.Activity;
import android.os.Bundle;
import android.text.InputType;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.KeyEvent;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.*;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/** Common keypad lists/forms for the system applications. */
abstract class LeoActivity extends Activity implements UiMemory.Client {
    interface Choice { void pick(int index); }
    final ExecutorService worker=Executors.newSingleThreadExecutor();
    LinearLayout root;
    Runnable left,back;
    boolean form;
    Appearance.Palette palette;
    volatile boolean uiActive;
    private float textScale;
    private LinearLayout softkeyBar;
    private ListView activeList;private final UiRowCache rowCache=new UiRowCache();private final UiListMemory listMemory=new UiListMemory();
    private String listTitle,listBookmarkTitle;private java.util.ArrayList<String> listRows,listMemoryKeys;private BaseAdapter listAdapter;
    private final KeyRelease softkeyRelease=new KeyRelease();
    private final NavigationPace navigationPace=new NavigationPace();
    private TextView heading;private ListPositionDrawable listPosition;
    private final java.util.ArrayList<LinearLayout> tabBars=new java.util.ArrayList<LinearLayout>();
    private static final class RowAppearance {
        final int index;
        final Appearance.Palette palette;
        final float scale;
        RowAppearance(int index,Appearance.Palette palette,float scale){this.index=index;this.palette=palette;this.scale=scale;}
    }
    protected void onCreate(Bundle state) {
        palette=Appearance.palette(this);
        if(palette.androidLight())setTheme(android.R.style.Theme_Material_Light_NoActionBar);
        super.onCreate(state);SystemChrome.apply(this,palette);
        textScale=Appearance.textScale(this);UiMemory.register(this);
        getWindow().setSoftInputMode(android.view.WindowManager.LayoutParams.SOFT_INPUT_ADJUST_RESIZE);
    }
    protected void onResume(){
        super.onResume();
        uiActive=true;
        // Camera and browser pages also run in separate app processes.
        getSharedPreferences("appearance",MODE_MULTI_PROCESS);
        getSharedPreferences("accessibility",MODE_MULTI_PROCESS);
        Appearance.Palette previous=palette;
        palette=Appearance.palette(this);
        updatePlatformTheme(previous);
        SystemChrome.apply(this,palette);
        float nextScale=Appearance.textScale(this);
        boolean scaleChanged=textScale!=nextScale;textScale=nextScale;
        if(!Appearance.samePalette(previous,palette)||scaleChanged){
            refreshAppearance(previous);
            if(root!=null)UiTypography.refresh(root,textScale);
            onAppearanceChanged();
            getWindow().getDecorView().invalidate();
        }
        if(listPosition!=null&&activeList!=null&&listRows!=null)listPosition.position(activeList.getSelectedItemPosition(),listRows.size());
        ContextHelp.current=new java.lang.ref.WeakReference<LeoActivity>(this);
        refreshRows();
    }
    void onAppearanceChanged(){}
    private void updatePlatformTheme(Appearance.Palette previous){
        if(previous.androidLight()!=palette.androidLight())setTheme(palette.androidLight()?
            android.R.style.Theme_Material_Light_NoActionBar:android.R.style.Theme_Material_NoActionBar);
    }
    private void refreshAppearance(Appearance.Palette previous){
        if(root==null)return;
        root.setBackgroundColor(palette.background);
        if(previous.androidStyle()||palette.androidStyle())UiChrome.refreshLabelColors(root,previous,palette);
        if(heading!=null)styleHeading();
        UiChrome.controls(root,palette,dp(8));
        if(softkeyBar!=null)styleSoftkeys();
        for(LinearLayout tabs:tabBars){
            tabs.setBackgroundColor(palette.bar);
            for(int i=0;i<tabs.getChildCount();i++){
                TextView tab=(TextView)tabs.getChildAt(i);
                UiChrome.tab(tab,palette,tab.isSelected(),dp(1));
            }
        }
        if(activeList!=null){
            styleList(heading,activeList);
            listPosition=new ListPositionDrawable(palette,getResources().getDisplayMetrics().density);
            heading.setCompoundDrawables(heading.getCompoundDrawables()[0],null,listPosition,null);
            if(listAdapter!=null)listAdapter.notifyDataSetChanged();
        }
    }
    void registerTabs(LinearLayout tabs){tabBars.add(tabs);}
    private void styleSoftkeys(){
        softkeyBar.setBackground(UiChrome.panel(palette,getResources().getDisplayMetrics().density,true));
        for(int i=0;i<softkeyBar.getChildCount();i++){
            TextView label=(TextView)softkeyBar.getChildAt(i);
            label.setTextColor(palette.foreground());
            label.setBackground(palette.slate()?UiChrome.slateSoftkey(palette,i,dp(1)):null);
        }
        TextView center=(TextView)softkeyBar.getChildAt(1);
        boolean highlight=!palette.sxmo()&&!palette.classic();
        center.setTextColor(highlight?palette.accent:palette.foreground());
        if(!palette.slate()&&!palette.androidStyle())
            center.setBackground(highlight?Appearance.surface(Appearance.mix(palette.bar,palette.accent,.12f),dp(5)):null);
    }
    String helpControls(){if(softkeyBar==null)return "";StringBuilder out=new StringBuilder();for(int n=0;n<softkeyBar.getChildCount();n++){String value=((TextView)softkeyBar.getChildAt(n)).getText().toString();if(!value.isEmpty())out.append(n==0?L.t("Stânga · "):n==1?"OK · ":L.t("Dreapta · ")).append(value).append("\n");}return out.toString().trim();}
    protected void onPause(){uiActive=false;softkeyRelease.reset();rememberList();if(activeList!=null)WorkspaceSessions.record(this,getClass().getSimpleName(),activeList.getSelectedItemPosition());super.onPause();}
    protected void onDestroy() {UiMemory.unregister(this);rowCache.clear();worker.shutdownNow();super.onDestroy();}
    public void trimUiMemory(int level){rowCache.clear();onUiMemoryTrim(level);}
    void onUiMemoryTrim(int level){}
    int dp(int value) { return Math.round(value*getResources().getDisplayMetrics().density); }
    TextView text(String value,int size) {
        TextView view=new TextView(this); view.setText(value);UiTypography.text(view,size);
        view.setTextColor(palette.foreground()); view.setPadding(dp(8),dp(4),dp(8),dp(4)); return view;
    }
    private void rememberList(){listMemory.remember(listBookmarkTitle,listMemoryKeys,activeList);}
    TextView subtitle(String value){TextView view=text(value,15);view.setTextColor(palette.secondary());view.setMaxLines(2);view.setEllipsize(TextUtils.TruncateAt.END);root.addView(view,2,new LinearLayout.LayoutParams(-1,-2));return view;}
    String listMemoryTitle(String title){return title;}
    void headingTitle(String title){if(heading!=null)heading.setText(title);}
    void protectDraft(final Runnable leave,final EditText... fields){
        final String[] original=new String[fields.length];for(int i=0;i<fields.length;i++)original[i]=fields[i].getText().toString();
        back=new Runnable(){public void run(){boolean dirty=false;for(int i=0;i<fields.length;i++)if(!original[i].equals(fields[i].getText().toString()))dirty=true;
            if(!dirty){leave.run();return;}
            options(L.t("Renunți la editare?"),new String[]{L.t("Continuă"),L.t("Renunță")},new Choice(){public void pick(int selected){if(selected==1)leave.run();}});
        }};
    }
    void begin(String title) {
        rememberList();
        form=false; left=null; back=null; softkeyBar=null;
        activeList=null;listTitle=null;listBookmarkTitle=null;listRows=null;listMemoryKeys=null;listAdapter=null;listPosition=null;
        tabBars.clear();
        Appearance.Palette previous=palette;
        palette=Appearance.palette(this);updatePlatformTheme(previous);SystemChrome.apply(this,palette);
        root=new LinearLayout(this); root.setOrientation(1); root.setBackgroundColor(palette.background);
        heading=text(title,22);heading.setGravity(Gravity.CENTER_VERTICAL);heading.setMaxLines(2);heading.setEllipsize(TextUtils.TruncateAt.END);
        styleHeading();
        root.addView(heading,new LinearLayout.LayoutParams(-1,-2));
        View accent=new View(this);accent.setBackgroundColor(palette.background);root.addView(accent,new LinearLayout.LayoutParams(-1,dp(1)));
    }
    private void styleHeading(){
        boolean compact=palette.classic()||palette.material();
        boolean plain=palette.sxmo()||palette.androidStyle();
        int side=palette.androidStyle()?12:compact?6:8,vertical=compact?0:4;
        heading.setTextColor(palette.foreground());
        heading.setTypeface(palette.sxmo()?android.graphics.Typeface.DEFAULT:UiChrome.TITLE);
        heading.setPadding(dp(side),dp(vertical),dp(side),dp(vertical));
        heading.setCompoundDrawablePadding(dp(8));
        heading.setCompoundDrawables(plain?null:new AppBadge(heading.getText().toString(),dp(compact?22:25)),null,listPosition,null);
        heading.setBackground(UiChrome.panel(palette,getResources().getDisplayMetrics().density,false));
        heading.setMinHeight(dp(palette.sxmo()?26:palette.classic()?30:palette.material()?34:UiChrome.HEADER_DP));
    }
    void footer(String a,String b,String c) {
        // Updating labels must not detach the content (especially a camera SurfaceView).
        boolean attach=softkeyBar==null;
        if(attach){softkeyBar=new LinearLayout(this);softkeyBar.setBackground(UiChrome.panel(palette,getResources().getDisplayMetrics().density,true));softkeyBar.setPadding(0,dp(1),0,0);}
        LinearLayout bar=softkeyBar;
        String[] values={a,b,c};
        for(int i=0;i<3;i++) {
            TextView label=attach?text(values[i],12):(TextView)bar.getChildAt(i);
            if(!TextUtils.equals(label.getText(),values[i]))label.setText(values[i]);
            if(attach){label.setSingleLine(true);label.setEllipsize(TextUtils.TruncateAt.END);
            label.setPadding(dp(5),0,dp(5),0);
            UiTypography.fit(label,9,12);
            label.setTypeface(UiChrome.TITLE);
            label.setGravity(i==0?Gravity.LEFT|Gravity.CENTER_VERTICAL:i==1?Gravity.CENTER:Gravity.RIGHT|Gravity.CENTER_VERTICAL);
            if(attach)bar.addView(label,new LinearLayout.LayoutParams(0,dp(UiChrome.FOOTER_DP),1));
            }
        }
        if(attach){styleSoftkeys();root.addView(bar);UiChrome.controls(root,palette,dp(8));setContentView(root);}
        if(attach&&!form) root.post(new Runnable() { public void run() {
            ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(getWindow().getDecorView().getWindowToken(),0);
        }});
    }
    void list(String title,final List<String> values,int selected,final Choice choice,String action,Runnable command) {
        final boolean workspace=getIntent().getBooleanExtra("workspace_resume",false);
        if(workspace){selected=WorkspaceSessions.selection(this,getClass().getSimpleName());getIntent().removeExtra("workspace_resume");}
        begin(title); left=command;
        final java.util.ArrayList<String> memoryKeys=new java.util.ArrayList<String>();for(int i=0;i<values.size();i++)memoryKeys.add(rowMemoryKey(title,i,values.get(i)));UiListMemory.Entry remembered=workspace?null:listMemory.restore(listMemoryTitle(title),memoryKeys);final UiListMemory.Entry bookmark=remembered!=null&&(selected==0||selected==remembered.index)?remembered:null;if(bookmark!=null)selected=bookmark.index;
        listMemoryKeys=memoryKeys;listTitle=title;listBookmarkTitle=listMemoryTitle(title);listRows=new java.util.ArrayList<String>(values);final List<String> rows=listRows;
        final ListView list=new ListView(this);activeList=list;
        list.setFocusableInTouchMode(true);list.setClipToPadding(false);
        styleList(heading,list);
        final int[] focused={Math.max(0,Math.min(selected,values.size()-1))};
        listPosition=new ListPositionDrawable(palette,getResources().getDisplayMetrics().density);
        listPosition.position(focused[0],values.size());
        heading.setCompoundDrawables(heading.getCompoundDrawables()[0],null,listPosition,null);
        final BaseAdapter adapter=new BaseAdapter() {
            public int getCount() { return rows.size(); }
            public Object getItem(int i) { return rows.get(i); }
            public long getItemId(int i) { return i; }
            public View getView(int i,View reuse,android.view.ViewGroup parent) {
                TextView label;
                if(reuse instanceof TextView) label=(TextView)reuse;
                else {
                    label=text("",19);label.setEllipsize(TextUtils.TruncateAt.END);
                    label.setGravity(Gravity.CENTER_VERTICAL);
                }
                CharSequence styled=rowText(rows.get(i));if(!TextUtils.equals(label.getText(),styled))label.setText(styled);
                RowAppearance appearance=label.getTag() instanceof RowAppearance?(RowAppearance)label.getTag():null;
                float scale=Appearance.textScale(LeoActivity.this);
                if(appearance==null||appearance.scale!=scale||!Appearance.samePalette(appearance.palette,palette))styleListRow(label);
                if(!stableRowIcons()||appearance==null||appearance.index!=i||!Appearance.samePalette(appearance.palette,palette)){
                    label.setCompoundDrawables(rowIcon(title,i),null,null,null);
                }
                if(appearance==null||appearance.index!=i||appearance.scale!=scale||!Appearance.samePalette(appearance.palette,palette))
                    label.setTag(new RowAppearance(i,palette,scale));
                paintSelection(label,i==focused[0]); return label;
            }
        };
        listAdapter=adapter;list.setAdapter(adapter);
        list.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            public void onItemSelected(AdapterView<?> p,View v,int i,long id) {
                if(list!=activeList)return;
                int previous=focused[0]; focused[0]=i;
                if(listPosition!=null)listPosition.position(i,rows.size());
                onListSelection(title,i);
                if(previous!=i) paintSelection(list.getChildAt(previous-list.getFirstVisiblePosition()),false);
                paintSelection(v,true);
            }
            public void onNothingSelected(AdapterView<?> p) { }
        });
        list.setOnItemClickListener(new AdapterView.OnItemClickListener() {
            public void onItemClick(AdapterView<?> p,View v,int i,long id) { if(list==activeList)choice.pick(i); }
        });
        if(values.isEmpty()) {
            TextView empty=text(emptyMessage(title),16); empty.setGravity(Gravity.CENTER);
            root.addView(empty,new LinearLayout.LayoutParams(-1,0,1));
        } else root.addView(list,new LinearLayout.LayoutParams(-1,0,1));
        footer(action,values.isEmpty()?"":L.t("Deschide"),L.t("Înapoi"));
        list.requestFocus(); if(bookmark!=null)list.setSelectionFromTop(focused[0],bookmark.top);else list.setSelection(focused[0]);
        ((InputMethodManager)getSystemService(INPUT_METHOD_SERVICE)).hideSoftInputFromWindow(root.getWindowToken(),0);
    }
    String emptyMessage(String title){if(title.startsWith(L.t("Contacte")))return L.t("Niciun contact. Opțiuni pentru adăugare.");if(title.startsWith(L.t("Mesaje")))return L.t("Nicio conversație. Opțiuni pentru un SMS nou.");if(title.startsWith(L.t("Notificări")))return L.t("Nicio notificare.");if(title.equals(L.t("Istoric apeluri")))return L.t("Niciun apel în jurnal.");return L.t("Nicio intrare");}
    void loading(String title){begin(title);LinearLayout line=new LinearLayout(this);line.setGravity(Gravity.CENTER_VERTICAL);line.setPadding(dp(12),dp(12),dp(12),dp(12));line.addView(new ProgressBar(this),new LinearLayout.LayoutParams(dp(22),dp(22)));line.addView(text(L.t("Se încarcă…"),16));root.addView(line,new LinearLayout.LayoutParams(-1,0,1));footer("","",L.t("Înapoi"));}
    void errorPage(String title,String message,Runnable retry){begin(title);ScrollView body=new ScrollView(this);body.addView(text(message,16));root.addView(body,new LinearLayout.LayoutParams(-1,0,1));left=retry;footer(L.t("Reîncearcă"),"",L.t("Înapoi"));}
    boolean replaceRows(String title,List<String> rows){
        if(!title.equals(listTitle)||listRows==null||listAdapter==null||rows.size()!=listRows.size())return false;
        for(int i=0;i<rows.size();i++)if(!TextUtils.equals(listRows.get(i),rows.get(i))){
            listRows.set(i,rows.get(i));listMemoryKeys.set(i,rowMemoryKey(title,i,rows.get(i)));
            // Same row identities/count: rebind only the changed visible view. ListView keeps focus and scroll.
            View visible=activeList.getChildAt(i-activeList.getFirstVisiblePosition());
            if(visible!=null)listAdapter.getView(i,visible,activeList);
        }
        return true;
    }
    void refreshRows(){if(listAdapter!=null)listAdapter.notifyDataSetChanged();}
    private CharSequence rowText(String value){
        return rowCache.get(value);
    }
    void styleList(TextView heading,ListView list){UiChrome.list(this,list);}
    void styleListRow(TextView row){UiChrome.listRow(this,row);}
    android.graphics.drawable.Drawable rowIcon(String title,int index){return null;}
    boolean stableRowIcons(){return false;}
    String rowMemoryKey(String title,int at,String label){return label;}
    void onListSelection(String title,int index){}
    private void paintSelection(View row,boolean selected) {
        if(!(row instanceof TextView)) return;
        row.setSelected(selected);
    }
    LinearLayout fields(String title) {
        begin(title); form=true;
        ScrollView scroll=new ScrollView(this); LinearLayout fields=new LinearLayout(this); fields.setOrientation(1);
        fields.setPadding(dp(6),dp(5),dp(6),dp(6));scroll.setFillViewport(true);
        scroll.addView(fields); root.addView(scroll,new LinearLayout.LayoutParams(-1,0,1)); return fields;
    }
    EditText field(LinearLayout fields,String label,String value,int type) {
        fields.addView(text(label,15)); EditText edit=new EditText(this); edit.setId(View.generateViewId());
        UiTypography.text(edit,19); edit.setTextColor(palette.foreground()); edit.setHintTextColor(palette.secondary());
        edit.setBackground(Appearance.fieldSurface(palette,dp(7)));edit.setPadding(dp(10),dp(8),dp(10),dp(8)); edit.setInputType(type); edit.setText(value);
        if((type&InputType.TYPE_TEXT_FLAG_MULTI_LINE)==0) edit.setSingleLine(true);
        // setSingleLine replaces the transformation; restore masking for password fields.
        if((type&InputType.TYPE_MASK_VARIATION)==InputType.TYPE_TEXT_VARIATION_PASSWORD)
            edit.setTransformationMethod(android.text.method.PasswordTransformationMethod.getInstance());
        edit.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(4096)});
        edit.setOnKeyListener(new View.OnKeyListener() { public boolean onKey(View view,int key,KeyEvent event) {
            if(event.getAction()!=KeyEvent.ACTION_DOWN || (key!=KeyEvent.KEYCODE_DPAD_UP && key!=KeyEvent.KEYCODE_DPAD_DOWN)) return false;
            EditText field=(EditText)view;
            boolean multiline=(field.getInputType()&InputType.TYPE_TEXT_FLAG_MULTI_LINE)!=0;
            if(multiline && field.getLayout()!=null) {
                int line=field.getLayout().getLineForOffset(Math.max(0,field.getSelectionStart()));
                if(key==KeyEvent.KEYCODE_DPAD_UP && line>0) return false;
                if(key==KeyEvent.KEYCODE_DPAD_DOWN && line<field.getLayout().getLineCount()-1) return false;
            }
            View next=view.focusSearch(key==KeyEvent.KEYCODE_DPAD_UP?View.FOCUS_UP:View.FOCUS_DOWN);
            if(next!=null && next!=view && (next instanceof EditText || next instanceof CheckBox || next instanceof Spinner)) { next.requestFocus(); return true; }
            return false;
        }});
        LinearLayout.LayoutParams fieldLayout=new LinearLayout.LayoutParams(-1,-2);fieldLayout.bottomMargin=dp(5);
        fields.addView(edit,fieldLayout); return edit;
    }
    void options(String title,String[] values,final Choice action) {
        new KeypadDialog(this,title,values,new KeypadDialog.Action() { public void select(int i) { action.pick(i); } }).show();
    }
    void notice(String value) { Toast.makeText(this,value,Toast.LENGTH_LONG).show(); }
    void ui(final Runnable action) { runOnUiThread(new Runnable() { public void run() { if(!isFinishing() && !isDestroyed()) action.run(); } }); }
    public boolean dispatchKeyEvent(KeyEvent event) {long start=android.os.SystemClock.elapsedRealtimeNanos();try{return dispatchLeoKey(event);}finally{if(event.getAction()==KeyEvent.ACTION_DOWN)UiMetrics.key(android.os.SystemClock.elapsedRealtimeNanos()-start);}}
    private boolean dispatchLeoKey(KeyEvent event) {
        KeyDiagnostics.record("activity",event);
        if(isJackNavigationNoise(event)) return true;
        if(navigationPace.consume(this,event))return true;
        if(CircularNavigation.dispatch(this,event))return true;
        if(event.getKeyCode()==KeyEvent.KEYCODE_MENU && left!=null) {
            if(softkeyRelease.accept(event)) left.run(); return true;
        }
        return super.dispatchKeyEvent(event);
    }
    // This codec emits BTN_4/BTN_5 during analog route changes. Generic.kcm
    // falls back to DPAD_CENTER, which must never activate a foreground button.
    static boolean isJackNavigationNoise(KeyEvent event) {
        int scan=event.getScanCode();
        android.view.InputDevice device=event.getDevice();
        return (scan==259 || scan==260) && device!=null
            && "msm8909-snd-card Button Jack".equals(device.getName());
    }
    public void onBackPressed() { if(back!=null) back.run(); else finish(); }
}
