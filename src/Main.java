package io.github.hunter23912.seuwlan;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.location.LocationManager;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import static android.Manifest.permission.*;

public class Main extends Activity {
    private LinearLayout box;
    private EditText user, password;
    private TextView state;
    private Button start, clear;
    private Thread request;
    private boolean visible;
    private final Handler ui=new Handler(Looper.getMainLooper());
    private final int teal=0xff00685d, ink=0xff123b39;
    private int dp(int x){return Math.round(x*getResources().getDisplayMetrics().density);}
    private <T extends View> T add(T v,int gap) {
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=dp(gap);
        box.addView(v,p);
        return v;
    }
    private GradientDrawable bg(int color){
        GradientDrawable g=new GradientDrawable();
        g.setColor(color);
        g.setCornerRadius(dp(14));
        return g;
    }
    private TextView label(String s,int size,int gap){
        TextView v=add(new TextView(this),gap);
        v.setText(s); v.setTextColor(ink); v.setTextSize(size);
        v.setLineSpacing(dp(3),1);
        return v;
    }
    private EditText field(String hint,int type){
        EditText e=add(new EditText(this),12);
        e.setSingleLine(); e.setInputType(type); e.setHint(hint);
        e.setSaveEnabled(false);
        e.setTextColor(ink); e.setHintTextColor(0xff536e70);
        e.setBackground(bg(Color.WHITE)); e.setPadding(dp(16),dp(16),dp(16),dp(16));
        return e;
    }
    private Button button(String text,boolean primary,View.OnClickListener fn){
        Button b=add(new Button(this),12);
        b.setText(text); b.setAllCaps(false); b.setTextSize(16);
        b.setTextColor(primary?Color.WHITE:teal);
        b.setBackground(bg(primary?teal:0xffdeefeb));
        b.setMinHeight(dp(52)); b.setOnClickListener(fn);
        return b;
    }
    private boolean saved(){return getSharedPreferences("local",0).contains("data");}
    private void refresh(){
        start.setText(saved()?"立即认证":"保存并认证");
        user.setHint(saved()?"已保存账号 · 留空沿用":"一卡通号");
        password.setHint(saved()?"已保存密码 · 留空沿用":"校园网密码");
    }
    public void onCreate(Bundle b){
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
        ScrollView page=new ScrollView(this);
        page.setBackgroundColor(0xfff2f7f5);
        page.setOnApplyWindowInsetsListener((v,i)->{
            v.setPadding(0,i.getSystemWindowInsetTop(),0,i.getSystemWindowInsetBottom()); return i;
        });
        box=new LinearLayout(this); box.setOrientation(LinearLayout.VERTICAL);
        box.setPadding(dp(22),dp(16),dp(22),dp(30));
        page.addView(box); setContentView(page);
        label("SEU   /   seu-wlan",14,6).setTextColor(teal);
        label("东南校园网",30,6).setTypeface(Typeface.DEFAULT_BOLD);
        state=label("连接 seu-wlan 后，填写账号和密码",16,20);
        state.setBackground(bg(0xffc8eee3)); state.setPadding(dp(16),dp(18),dp(16),dp(18));
        label("保存后，每次打开应用会检查一次。已在线时不会重复登录。",15,18);
        button("打开 Wi-Fi 设置",false,v->startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)));
        user=field("一卡通号",1|0x80000);
        password=field("校园网密码",1|0x80);
        label("凭据仅在本机加密保存。识别 Wi-Fi 名称需要精确位置权限和系统定位开关，应用不读取坐标。",14,12);
        start=button("启用",true,v->enable());

        clear=button("清除本机账号和密码",false,v->{
            state.setText("请填写账号和密码");
            try { Vault.clear(this); user.setText(""); password.setText(""); refresh(); toast("已清除"); }
            catch(Exception e){ toast("清除失败，请在系统中清除应用数据"); }
        });
        label("非官方工具   ·   按需登录，无后台轮询",13,18);
        refresh();
    }
    private void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    private boolean skipOnline(){
        if (!Portal.online(this,Portal.wifi(this))) return false;
        state.setText("Wi-Fi 已联网，无需认证");
        return true;
    }
    private void enable(){
        String u=user.getText().toString().trim(), p=password.getText().toString();
        if (!u.isEmpty() || !p.isEmpty() || !saved()) {
            if (u.isEmpty() || p.isEmpty()){toast("请同时填写一卡通号和密码");return;}
            try { Vault.save(this,u,p); user.setText(""); password.setText(""); refresh(); }
            catch(Exception e){ toast("无法加密保存，请检查手机安全设置");return; }
        }
        if (skipOnline()) return;
        if (checkSelfPermission(ACCESS_FINE_LOCATION)!=0){
            requestPermissions(new String[]{ACCESS_COARSE_LOCATION,ACCESS_FINE_LOCATION},1);return;
        }
        if (!getSystemService(LocationManager.class).isLocationEnabled()){
            toast("请打开定位后返回，再点立即认证");
            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));return;
        }
        checkOnce();
    }
    public void onRequestPermissionsResult(int id,String[] names,int[] grants){
        super.onRequestPermissionsResult(id,names,grants);
        if (checkSelfPermission(ACCESS_FINE_LOCATION)==0) enable();
        else state.setText("请允许使用应用时访问精确位置，以识别 seu-wlan");
    }
    private void busy(boolean running){
        start.setEnabled(!running);
        clear.setEnabled(!running);
        user.setEnabled(!running);
        password.setEnabled(!running);
        start.setText(running?"正在检查…":"立即认证");
    }
    private String authenticate(){
        try {
            android.net.Network wifi=Portal.wifi(this);
            if (Portal.online(this,wifi)) return "Wi-Fi 已联网，无需认证";
            if (wifi==null || !Portal.campus(this)) return "请先连接 seu-wlan，再返回应用";
            org.json.JSONArray pair;
            try { pair=Vault.read(this); }
            catch(Exception e){return "无法读取凭据，请重新填写账号和密码";}
            return Portal.check(this,wifi,pair);
        } catch(Exception e){
            return "无法确认网关状态，请检查 Wi-Fi 后重试";
        }
    }
    private void checkOnce(){
        if (!visible || request!=null) return;
        busy(true);
        state.setText("正在检查校园网认证状态…");
        request=new Thread(()->{
            Thread current=Thread.currentThread();
            String result=authenticate();
            ui.post(()->{
                if (request!=current) return;
                request=null;
                busy(false);
                state.setText(result);
            });
        },"campus-login");
        request.start();
    }
    protected void onStart(){
        super.onStart();
        visible=true;
        if (skipOnline()) return;
        if (!saved()) state.setText("连接 seu-wlan 后，填写账号和密码");
        if (!saved() || user.length()!=0 || password.length()!=0) return;
        if (checkSelfPermission(ACCESS_FINE_LOCATION)!=0 ||
                !getSystemService(LocationManager.class).isLocationEnabled()){
            state.setText("点「立即认证」并允许精确位置，保持系统定位开启");
            return;
        }
        checkOnce();
    }
    protected void onStop(){
        visible=false;
        if (request!=null){
            request.interrupt();
            request=null;
            busy(false);
        }
        super.onStop();
    }
}
