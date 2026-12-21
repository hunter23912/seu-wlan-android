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
    private Button start;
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
        start.setText(saved()?"启用或立即检查":"保存并启用自动认证");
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
        state=label("",16,20);
        state.setBackground(bg(0xffc8eee3)); state.setPadding(dp(16),dp(18),dp(16),dp(18));
        label("先在系统 Wi-Fi 设置中连接 seu-wlan 并打开自动连接。",15,18);
        button("打开 Wi-Fi 设置",false,v->startActivity(new Intent(Settings.ACTION_WIFI_SETTINGS)));
        user=field("一卡通号",1|0x80000);
        password=field("校园网密码",1|0x80);
        label("凭据仅在本机加密保存。识别 Wi-Fi 名称需要精确位置权限和系统定位开关，应用不读取坐标。",14,12);
        start=button("启用",true,v->enable());
        button("停止自动认证",false,v->halt());
        button("清除本机账号和密码",false,v->{
            halt();
            try { Vault.clear(this); user.setText(""); password.setText(""); refresh(); toast("已清除"); }
            catch(Exception e){ toast("清除失败，请在系统中清除应用数据"); }
        });
        label("非官方工具   ·   重启手机后请重新启用",13,18);
        refresh();
    }
    private void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    private void halt(){
        stopService(new Intent(this,Monitor.class));
        Monitor.status="自动认证已停止";
    }
    private void enable(){
        String u=user.getText().toString().trim(), p=password.getText().toString();
        if (!u.isEmpty() || !p.isEmpty() || !saved()) {
            if (u.isEmpty() || p.isEmpty()){toast("请同时填写一卡通号和密码");return;}
            try { Vault.save(this,u,p); user.setText(""); password.setText(""); refresh(); }
            catch(Exception e){ toast("无法加密保存，请检查手机安全设置");return; }
        }
        if (checkSelfPermission(ACCESS_FINE_LOCATION)!=0){
            requestPermissions(new String[]{ACCESS_COARSE_LOCATION,ACCESS_FINE_LOCATION},1);return;
        }
        if (!getSystemService(LocationManager.class).isLocationEnabled()){
            toast("请打开定位后返回，再点启用");
            startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));return;
        }
        if (Build.VERSION.SDK_INT>=33 && checkSelfPermission(POST_NOTIFICATIONS)!=0 &&
                !getPreferences(0).getBoolean("asked",false)){
            getPreferences(0).edit().putBoolean("asked",true).apply();
            requestPermissions(new String[]{POST_NOTIFICATIONS},2);return;
        }
        try { startForegroundService(new Intent(this,Monitor.class)); }
        catch(RuntimeException e){toast("请允许应用在前台运行后重试");}
    }
    public void onRequestPermissionsResult(int id,String[] names,int[] grants){
        super.onRequestPermissionsResult(id,names,grants);
        if (checkSelfPermission(ACCESS_FINE_LOCATION)==0) enable();
        else toast("请在应用权限中开启精确位置，选择使用时允许");
    }
    private final Runnable tick=new Runnable(){
        public void run(){
            state.setText((Monitor.active?"●  运行中\n":"○  ")+Monitor.status);
            ui.postDelayed(this,700);
        }
    };
    protected void onResume(){super.onResume(); tick.run();}
    protected void onPause(){ui.removeCallbacks(tick);super.onPause();}
}
