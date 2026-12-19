package ro.leo.visual;
import ro.leo.i18n.L;

import android.bluetooth.*;
import android.content.*;
import android.net.ConnectivityManager;
import android.net.wifi.*;
import android.os.*;
import android.provider.Settings;
import android.text.InputType;
import android.view.inputmethod.EditorInfo;
import android.widget.*;
import java.lang.reflect.*;
import java.util.*;

/** Oreo connectivity controls with explicit D-pad actions and real service state. */
public final class ConnectivityActivity extends LeoActivity {
    // Oreo's hidden WifiConfiguration.KeyMgmt.WPA2_PSK (SoftApManager mapping).
    private static final int AP_WPA2_PSK=4;
    private static final String WIFI_TITLE="Wi-Fi";
    private static final List<String> WIFI_CONTROLS=Arrays.asList(
            "radio","connection","scan","add","android-settings");
    private static final java.util.regex.Pattern WIFI_PROTECTED=
            java.util.regex.Pattern.compile("WPA|RSN|SAE|OWE|WAPI|DPP|PRIVACY");
    private enum WifiSecurity { OPEN, PSK, WEP, ENTERPRISE, OTHER }
    private WifiManager wifi;
    private BluetoothAdapter bluetooth;
    private BluetoothProfile input,a2dp,headset;
    private String kind;
    private String hotspotResult="";
    private boolean registered, discoveryOwned;
    private final List<BluetoothDevice> devices=new ArrayList<>();
    private List<String> wifiRowKeys=Collections.emptyList();
    private final BroadcastReceiver updates=new BroadcastReceiver() {
        public void onReceive(Context context,Intent intent) {
            if(BluetoothDevice.ACTION_FOUND.equals(intent.getAction())) {
                BluetoothDevice device=intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                if(device!=null && !devices.contains(device)) devices.add(device);
            }
            if(!form) show();
        }
    };
    private final BluetoothProfile.ServiceListener profile=new BluetoothProfile.ServiceListener() {
        public void onServiceConnected(int id,BluetoothProfile value) { if(id==BluetoothProfile.A2DP)a2dp=value;else if(id==BluetoothProfile.HEADSET)headset=value;else input=value; if(!form) show(); }
        public void onServiceDisconnected(int id) { if(id==BluetoothProfile.A2DP)a2dp=null;else if(id==BluetoothProfile.HEADSET)headset=null;else input=null; if(!form) show(); }
    };
    protected void onCreate(Bundle state) {
        super.onCreate(state);
        kind=getIntent().getStringExtra("kind"); if(kind==null) kind="wifi";
        wifi=(WifiManager)getApplicationContext().getSystemService(WIFI_SERVICE);
        bluetooth=BluetoothAdapter.getDefaultAdapter();
        if("bluetooth".equals(kind) && bluetooth!=null){bluetooth.getProfileProxy(this,profile,4);bluetooth.getProfileProxy(this,profile,BluetoothProfile.A2DP);bluetooth.getProfileProxy(this,profile,BluetoothProfile.HEADSET);}
    }
    protected void onResume() {
        super.onResume();
        IntentFilter filter=new IntentFilter();
        filter.addAction(WifiManager.WIFI_STATE_CHANGED_ACTION);
        filter.addAction(WifiManager.NETWORK_STATE_CHANGED_ACTION);
        filter.addAction(WifiManager.SCAN_RESULTS_AVAILABLE_ACTION);
        filter.addAction("android.net.wifi.WIFI_AP_STATE_CHANGED");
        if(!"wifi".equals(kind)) {
            filter.addAction(BluetoothAdapter.ACTION_STATE_CHANGED);
            filter.addAction(BluetoothDevice.ACTION_BOND_STATE_CHANGED);
            filter.addAction(BluetoothDevice.ACTION_FOUND);
            filter.addAction(BluetoothAdapter.ACTION_DISCOVERY_FINISHED);
            filter.addAction("android.bluetooth.input.profile.action.CONNECTION_STATE_CHANGED");filter.addAction(BluetoothA2dp.ACTION_CONNECTION_STATE_CHANGED);filter.addAction(BluetoothA2dp.ACTION_PLAYING_STATE_CHANGED);filter.addAction(BluetoothHeadset.ACTION_CONNECTION_STATE_CHANGED);filter.addAction(BluetoothHeadset.ACTION_AUDIO_STATE_CHANGED);
        }
        registerReceiver(updates,filter); registered=true;
        if(!"wifi".equals(kind) || !form) show();
    }
    protected void onPause() { if(registered) unregisterReceiver(updates); registered=false; super.onPause(); }
    protected void onDestroy() {
        if(bluetooth!=null) {
            if(discoveryOwned) bluetooth.cancelDiscovery();
            if(input!=null) bluetooth.closeProfileProxy(4,input);if(a2dp!=null)bluetooth.closeProfileProxy(BluetoothProfile.A2DP,a2dp);if(headset!=null)bluetooth.closeProfileProxy(BluetoothProfile.HEADSET,headset);
        }
        super.onDestroy();
    }
    private int selection() {
        if(root!=null) for(int i=0;i<root.getChildCount();i++)
            if(root.getChildAt(i) instanceof ListView) return Math.max(0,((ListView)root.getChildAt(i)).getSelectedItemPosition());
        return 0;
    }
    private void show() {
        if(isFinishing() || isDestroyed()) return;
        try {
            if("bluetooth".equals(kind)) showBluetooth();
            else if("hotspot".equals(kind)) showHotspot();
            else showWifi();
        } catch(RuntimeException unavailable) { notice(L.t("Serviciul nu este disponibil")); }
    }
    private void androidPage(String action) {
        try { startActivity(new Intent(action)); } catch(RuntimeException failure) { notice(L.t("Pagina Android este indisponibilă")); }
    }
    private boolean locationReady() {
        if(checkSelfPermission(android.Manifest.permission.ACCESS_COARSE_LOCATION)!=android.content.pm.PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{android.Manifest.permission.ACCESS_COARSE_LOCATION},70); return false;
        }
        if(Settings.Secure.getInt(getContentResolver(),Settings.Secure.LOCATION_MODE,0)==0) {
            notice(L.t("Android 8 cere Localizare activă pentru scanare. Poți adăuga Wi-Fi manual."));
            startActivity(new Intent(this,PrivacySettingsActivity.class)); return false;
        }
        return true;
    }
    private void showWifi() {
        if(wifi==null) { notice(L.t("Wi-Fi indisponibil")); finish(); return; }
        int state=wifi.getWifiState();
        WifiInfo info=wifi.getConnectionInfo();
        String current=info!=null && info.getNetworkId()!=-1?info.getSSID():L.t("Neconectat");
        if(current!=null && current.length()>=2 && current.startsWith("\"") && current.endsWith("\""))
            current=current.substring(1,current.length()-1);
        renderWifi(state,current,state==WifiManager.WIFI_STATE_ENABLED?wifi.getScanResults():null);
    }

    void renderWifi(int state,String current,List<ScanResult> scanResults) {
        String status=state==WifiManager.WIFI_STATE_ENABLED?L.t("Pornit"):state==WifiManager.WIFI_STATE_DISABLED?L.t("Oprit"):state==WifiManager.WIFI_STATE_ENABLING?L.t("Se pornește…"):state==WifiManager.WIFI_STATE_DISABLING?L.t("Se oprește…"):L.t("Eroare");
        final ArrayList<String> rows=new ArrayList<>(Arrays.asList("Wi-Fi · "+status,L.t("Conexiune · ")+current,L.t("Caută rețele"),L.t("Adaugă rețea"),L.t("Setări Android")));
        final List<ScanResult> networks=wifiNetworks(scanResults);
        List<String> keys=new ArrayList<>(WIFI_CONTROLS);
        for(ScanResult scan:networks) {
            WifiSecurity security=wifiSecurity(scan);
            keys.add(wifiRowKey(scan));
            String label=security==WifiSecurity.PSK?"WPA/WPA2":security==WifiSecurity.OPEN?L.t("Deschisă"):L.t("Alte setări");
            rows.add(scan.SSID+" · "+label);
        }

        if(wifiRowKeys.equals(keys) && replaceRows(WIFI_TITLE,rows)) return;
        int previous=selection();
        // The base list restores an existing row by stable identity. If the
        // selected access point disappeared, return to Find networks.
        int fallback=previous>=WIFI_CONTROLS.size() && previous<wifiRowKeys.size()
                && !keys.contains(wifiRowKeys.get(previous))?2:0;
        wifiRowKeys=keys;
        list(WIFI_TITLE,rows,fallback,new Choice() { public void pick(int i) {
            if(i==0) { if(!wifi.isWifiEnabled() && apState()!=11) { notice(L.t("Oprește întâi hotspotul")); return; } if(!wifi.setWifiEnabled(!wifi.isWifiEnabled())) notice(L.t("Cererea Wi-Fi a fost refuzată")); }
            else if(i==1) notice(L.t("Starea conexiunii se actualizează automat"));
            else if(i==2) { if(!wifi.isWifiEnabled()) notice(L.t("Pornește întâi Wi-Fi")); else if(locationReady() && !wifi.startScan()) notice(L.t("Scanarea nu a pornit")); }
            else if(i==3) networkForm("",false);
            else if(i==4) androidPage(Settings.ACTION_WIFI_SETTINGS);
            else {
                ScanResult scan=networks.get(i-WIFI_CONTROLS.size());
                WifiSecurity security=wifiSecurity(scan);
                if(security==WifiSecurity.PSK) networkForm(scan.SSID,true);
                else if(security==WifiSecurity.OPEN) confirmOpenWifi(scan.SSID);
                else {
                    notice(L.t("Această securitate se configurează în Android"));
                    androidPage(Settings.ACTION_WIFI_SETTINGS);
                }
            }
        }},L.t("Actualiz."),new Runnable(){ public void run(){show();}});
    }

    @Override String rowMemoryKey(String title,int index,String label) {
        if(WIFI_TITLE.equals(title) && index<wifiRowKeys.size()) return wifiRowKeys.get(index);
        return super.rowMemoryKey(title,index,label);
    }

    private static WifiSecurity wifiSecurity(ScanResult scan) {
        String caps=scan.capabilities;
        if(caps==null) return WifiSecurity.OTHER;
        if(caps.contains("WEP")) return WifiSecurity.WEP;
        if(caps.contains("EAP")) return WifiSecurity.ENTERPRISE;
        if(caps.contains("PSK") && !caps.contains("WAPI")) return WifiSecurity.PSK;
        return caps.contains("ESS") && !WIFI_PROTECTED.matcher(caps).find()
                ?WifiSecurity.OPEN:WifiSecurity.OTHER;
    }

    private static String wifiRowKey(ScanResult scan) {
        return wifiSecurity(scan).name()+"\u0000"+scan.SSID;
    }

    private static List<ScanResult> wifiNetworks(List<ScanResult> results) {
        Map<String,ScanResult> strongest=new HashMap<>();
        if(results!=null) for(ScanResult scan:results) {
            if(scan==null || scan.SSID==null || scan.SSID.isEmpty()) continue;
            String key=wifiRowKey(scan);
            ScanResult previous=strongest.get(key);
            if(previous==null || previous.level<scan.level) strongest.put(key,scan);
        }
        List<ScanResult> networks=new ArrayList<>(strongest.values());
        Collections.sort(networks,new Comparator<ScanResult>() {
            public int compare(ScanResult a,ScanResult b) {
                int signal=Integer.compare(b.level,a.level);
                return signal!=0?signal:wifiRowKey(a).compareTo(wifiRowKey(b));
            }
        });
        return networks;
    }

    private static String quoted(String value) { return "\""+value.replace("\\","\\\\").replace("\"","\\\"")+"\""; }
    private void networkForm(String name,boolean secured) {
        LinearLayout panel=fields(L.t("Conectare Wi-Fi"));
        final EditText ssid;
        if(secured) {
            ssid=null;
            panel.addView(text(name,18));
        } else {
            ssid=field(panel,L.t("Nume rețea (SSID)"),name,InputType.TYPE_CLASS_TEXT);
            ssid.setImeOptions(EditorInfo.IME_ACTION_NEXT);
        }
        final EditText password=field(panel,secured?L.t("Parolă"):L.t("Parolă · gol pentru deschisă"),
                "",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        password.setImeOptions(EditorInfo.IME_ACTION_DONE|EditorInfo.IME_FLAG_NO_PERSONALIZED_LEARNING);
        password.setSaveEnabled(false);
        back=new Runnable(){public void run(){show();}};
        left=new Runnable(){public void run(){
            final String network=ssid==null?name:ssid.getText().toString(), key=password.getText().toString();
            if(network.isEmpty() || network.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>32) { notice(L.t("SSID: 1–32 octeți")); return; }
            if(secured && key.isEmpty()) { notice(L.t("Rețeaua cere parolă")); return; }
            if(!key.isEmpty() && !(key.length()>=8 && key.length()<=63) && !key.matches("[0-9a-fA-F]{64}")) { notice(L.t("Parolă WPA: 8–63 caractere sau 64 hex")); return; }
            if(key.isEmpty()) confirmOpenWifi(network);
            else connectWifi(network,key);
        }};
        password.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            public boolean onEditorAction(TextView view,int action,android.view.KeyEvent event) {
                if(action!=EditorInfo.IME_ACTION_DONE || !form || view!=getCurrentFocus()) return false;
                left.run();
                return true;
            }
        });
        footer(L.t("Conectare"),L.t("Conectează"),L.t("Înapoi"));
        if(ssid==null) password.requestFocus();
        else ssid.requestFocus();
    }

    private void confirmOpenWifi(final String name) {
        options(L.t("Rețea fără parolă?")+"\n"+name,new String[]{L.t("Conectează"),L.t("Anulează")},
                new Choice(){public void pick(int i){if(i==0) connectWifi(name,"");}});
    }
    private void connectWifi(String name,String password) {
        if(!wifi.isWifiEnabled()) { notice(L.t("Pornește întâi Wi-Fi")); return; }
        WifiConfiguration config=new WifiConfiguration(); config.SSID=quoted(name);
        if(password.isEmpty()) config.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.NONE);
        else { config.allowedKeyManagement.set(WifiConfiguration.KeyMgmt.WPA_PSK); config.preSharedKey=password.matches("[0-9a-fA-F]{64}")?password:quoted(password); }
        List<WifiConfiguration> saved=wifi.getConfiguredNetworks();
        if(saved!=null) for(WifiConfiguration old:saved) if(config.SSID.equals(old.SSID) && config.allowedKeyManagement.equals(old.allowedKeyManagement)) { config.networkId=old.networkId; break; }
        int id=config.networkId>=0?wifi.updateNetwork(config):wifi.addNetwork(config);
        if(id<0 || !wifi.enableNetwork(id,true)) { notice(L.t("Conectarea nu a fost acceptată")); return; }
        wifi.reconnect(); notice(L.t("Conectare solicitată")); show();
    }
    private void showBluetooth() {
        if(bluetooth==null) { notice(L.t("Bluetooth indisponibil")); finish(); return; }
        int selected=selection(),state=bluetooth.getState();
        String status=state==BluetoothAdapter.STATE_ON?L.t("Pornit"):state==BluetoothAdapter.STATE_OFF?L.t("Oprit"):L.t("În schimbare…");
        if(bluetooth.isEnabled()) for(BluetoothDevice device:bluetooth.getBondedDevices()) if(!devices.contains(device)) devices.add(device);
        final List<BluetoothDevice> visible=new ArrayList<>(devices);
        ArrayList<String> rows=new ArrayList<>(Arrays.asList("Bluetooth · "+status,bluetooth.isDiscovering()?L.t("Se caută… · oprește"):L.t("Caută dispozitive"),L.t("Setări Android")));
        for(BluetoothDevice device:visible) {
            String name=device.getName(); if(name==null || name.isEmpty()) name=L.t("Dispozitiv fără nume");
            boolean connected=input!=null && input.getConnectionState(device)==BluetoothProfile.STATE_CONNECTED;
            boolean audioConnected=a2dp!=null&&a2dp.getConnectionState(device)==BluetoothProfile.STATE_CONNECTED;boolean callsConnected=headset!=null&&headset.getConnectionState(device)==BluetoothProfile.STATE_CONNECTED;rows.add(name+" · "+(callsConnected?(audioConnected?L.t("Apeluri HFP + muzică"):L.t("Apeluri HFP conectat")):audioConnected?L.t("Audio A2DP conectat"):connected?L.t("HID conectat"):device.getBondState()==BluetoothDevice.BOND_BONDED?L.t("Asociat"):L.t("Nou")));
        }
        list("Bluetooth",rows,selected,new Choice(){public void pick(int i){
            if(i==0) { boolean accepted=bluetooth.isEnabled()?bluetooth.disable():bluetooth.enable(); if(!accepted) notice(L.t("Cererea Bluetooth a fost refuzată")); }
            else if(i==1) {
                if(bluetooth.isDiscovering()) bluetooth.cancelDiscovery();
                else if(!bluetooth.isEnabled()) notice(L.t("Pornește întâi Bluetooth"));
                else if(locationReady()) { discoveryOwned=bluetooth.startDiscovery(); if(!discoveryOwned) notice(L.t("Căutarea nu a pornit")); }
            } else if(i==2) androidPage(Settings.ACTION_BLUETOOTH_SETTINGS);
            else if(i-3<visible.size()) deviceOptions(visible.get(i-3));
        }},L.t("Actualiz."),new Runnable(){public void run(){show();}});
    }
    private void deviceOptions(final BluetoothDevice device) {
        options(L.t("Dispozitiv Bluetooth"),new String[]{device.getBondState()==BluetoothDevice.BOND_BONDED?L.t("Conectează mouse/taste"):L.t("Asociază"),L.t("Deconectează mouse/taste"),L.t("Setări Android"),L.t("Conectează audio stereo"),L.t("Deconectează audio stereo"),L.t("Conectează apeluri HFP"),L.t("Deconectează apeluri HFP")},new Choice(){public void pick(final int i){
            if(i==2) { androidPage(Settings.ACTION_BLUETOOTH_SETTINGS); return; }
            bluetooth.cancelDiscovery();
            if(i==0 && device.getBondState()!=BluetoothDevice.BOND_BONDED) { if(!device.createBond()) notice(L.t("Asocierea nu a pornit")); return; }
            if((i>=5?headset:i>=3?a2dp:input)==null) { notice(L.t("Profilul selectat nu este pregătit")); return; }
            try {
                BluetoothProfile target=i>=5?headset:i>=3?a2dp:input;if((i==3||i==5)&&device.getBondState()!=BluetoothDevice.BOND_BONDED){if(!device.createBond())notice(L.t("Asocierea nu a pornit"));return;}Object accepted=target.getClass().getMethod(i==0||i==3||i==5?"connect":"disconnect",BluetoothDevice.class).invoke(target,device);
                notice(Boolean.TRUE.equals(accepted)?L.t("Cerere trimisă; așteaptă starea"):L.t("Cererea nu a fost acceptată"));
            } catch(ReflectiveOperationException failure) { notice(L.t("Profilul selectat nu este disponibil")); }
        }});
    }
    private int apState() { return HotspotControl.state(this); }
    private WifiConfiguration apConfig() throws ReflectiveOperationException {
        return (WifiConfiguration)wifi.getClass().getMethod("getWifiApConfiguration").invoke(wifi);
    }
    private void showHotspot() {
        int selected=selection(), state=apState();
        String status=state==13?L.t("Pornit"):state==11?L.t("Oprit"):state==12?L.t("Se pornește…"):state==10?L.t("Se oprește…"):state==14?L.t("Eroare"):L.t("Indisponibil");
        String name=L.t("Neconfigurat");
        try { WifiConfiguration c=apConfig(); if(c!=null) name=c.SSID; } catch(Exception ignored) { }
        ArrayList<String> rows=new ArrayList<>(Arrays.asList("Hotspot · "+status,L.t("Nume · ")+name,L.t("Configurează WPA2"),L.t("Setări Android")));
        if(!hotspotResult.isEmpty()) rows.add(hotspotResult);
        list("Hotspot",rows,selected,new Choice(){public void pick(int i){
            if(i==0) toggleHotspot(); else if(i==1||i==2) hotspotForm(); else if(i==3) androidPage("android.settings.TETHER_SETTINGS"); else notice(hotspotResult);
        }},L.t("Actualiz."),new Runnable(){public void run(){show();}});
    }
    private void hotspotForm() {
        if(apState()!=11) { notice(L.t("Oprește întâi hotspotul")); return; }
        WifiConfiguration old=null; try { old=apConfig(); } catch(Exception ignored) { }
        LinearLayout panel=fields(L.t("Configurare hotspot"));
        final EditText ssid=field(panel,L.t("Nume rețea"),old!=null?old.SSID:"KeyShell",InputType.TYPE_CLASS_TEXT);
        final EditText password=field(panel,L.t("Parolă WPA2 · 8–63 caractere"),old!=null && old.preSharedKey!=null?old.preSharedKey:"",InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_VARIATION_PASSWORD);
        left=new Runnable(){public void run(){
            String name=ssid.getText().toString(),key=password.getText().toString();
            if(name.isEmpty() || name.getBytes(java.nio.charset.StandardCharsets.UTF_8).length>32 || key.length()<8 || key.length()>63) { notice(L.t("Verifică numele și parola")); return; }
            if(!Settings.System.canWrite(ConnectivityActivity.this)) { notice(L.t("Aplicația necesită acces la modificarea setărilor")); return; }
            WifiConfiguration c=new WifiConfiguration(); c.SSID=name; c.preSharedKey=key; c.allowedKeyManagement.set(AP_WPA2_PSK);
            try { if(Boolean.TRUE.equals(wifi.getClass().getMethod("setWifiApConfiguration",WifiConfiguration.class).invoke(wifi,c))) { notice(L.t("Configurație salvată")); show(); } else notice(L.t("Configurația a fost refuzată")); }
            catch(Exception failure) { notice(L.t("Hotspotul nu poate fi configurat")); }
        }};
        back=new Runnable(){public void run(){show();}};
        footer(L.t("Salvează"),"",L.t("Înapoi")); ssid.requestFocus();
    }
    private void toggleHotspot() {
        final ConnectivityManager manager=(ConnectivityManager)getSystemService(CONNECTIVITY_SERVICE);
        try {
            int state=apState();
            if(state==12 || state==10) { notice(L.t("Așteaptă schimbarea stării")); return; }
            if(state==13) { HotspotControl.stop(this); return; }
            WifiConfiguration config=apConfig();
            if(config==null || config.preSharedKey==null || config.preSharedKey.length()<8 || !config.allowedKeyManagement.get(AP_WPA2_PSK)) { notice(L.t("Configurează mai întâi WPA2 și parola")); return; }
            if(wifi.isWifiEnabled()) {
                options(L.t("Hotspot oprește Wi-Fi"),new String[]{L.t("Pornește hotspot"),L.t("Anulează")},new Choice(){public void pick(int i){if(i==0) startHotspot(manager);}});
            } else startHotspot(manager);
        } catch(Exception unavailable) { notice(L.t("Serviciul hotspot nu este disponibil")); }
    }
    private void startHotspot(ConnectivityManager manager) {
        try {
            hotspotResult=L.t("Pornire solicitată");
            HotspotControl.start(this,new ResultReceiver(new Handler(Looper.getMainLooper())) {
                protected void onReceiveResult(int code,Bundle data) { hotspotResult=code==0?L.t("Cerere acceptată"):L.t("Eroare hotspot · cod ")+code; notice(hotspotResult); if(!form) show(); }
            });
        } catch(Exception unavailable) {
            Throwable cause=unavailable instanceof InvocationTargetException?((InvocationTargetException)unavailable).getTargetException():unavailable;
            hotspotResult=L.t("Refuzat · ")+cause.getClass().getSimpleName();
            android.util.Log.w("LeoConnectivity","startTethering failed",cause);
            notice(hotspotResult); show();
        }
    }
}
