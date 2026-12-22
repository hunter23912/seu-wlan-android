package io.github.hunter23912.seuwlan;

import android.app.Activity;
import android.content.*;
import android.graphics.*;
import android.graphics.drawable.GradientDrawable;
import android.net.Network;
import org.json.JSONArray;
import android.os.*;
import android.provider.Settings;
import android.view.*;
import android.widget.*;
import static android.Manifest.permission.*;

public class Main extends Activity {
    private LinearLayout box;
    private EditText user, password;
    private TextView state;
    private Button start, clear, retry, test;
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
        start.setText(saved()?"手动登录":"手动登录并保存");
        clear.setVisibility(saved()?View.VISIBLE:View.GONE);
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
        test=button("检查登录连接（不提交账号密码）",false,v->testConnection());
        label("首次填写账号和密码，登录成功后自动保存。已保存时可留空，直接点登录。",15,18);
        user=field("一卡通号",1|0x80000);
        password=field("校园网密码",1|0x80);
        label("凭据仅在本机加密保存。无法识别 Wi-Fi 名称时，请先在系统设置中确认已连接校园网。",14,12);
        start=button("连接校园网",true,v->connect());

        retry=button("重新检查",false,v->inspect());
        button("授权识别 Wi-Fi 名称（可选）",false,v->{
            if (checkSelfPermission(ACCESS_FINE_LOCATION)!=0)
                requestPermissions(new String[]{ACCESS_COARSE_LOCATION,ACCESS_FINE_LOCATION},1);
            else startActivity(new Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS));
        });



        clear=button("清除本机账号和密码",false,v->{

            try { Vault.clear(this); user.setText(""); password.setText(""); refresh(); toast("已清除"); }
            catch(Exception e){ toast("清除失败，请在系统中清除应用数据"); }
        });
        label("非官方工具   ·   按需登录，无后台轮询",13,18);
        refresh();
    }
    private void toast(String msg){Toast.makeText(this,msg,Toast.LENGTH_LONG).show();}
    private void inspect(){
        if (!visible || request!=null) return;
        refresh();
        Network wifi=Portal.wifi(this);
        if (wifi==null){state.setText("系统未提供 Wi-Fi 连接，请检查 Wi-Fi 设置");return;}
        runCheck(wifi,false,false,null);
    }
    private void connect(){
        if (!visible || request!=null) return;
        Network wifi=Portal.wifi(this);
        if (wifi==null){state.setText("未检测到 Wi-Fi，请先连接校园网");return;}
        if (Portal.online(this,wifi)){state.setText("Wi-Fi 已联网，无需认证");return;}
        String u=user.getText().toString().trim(), p=password.getText().toString();
        if ((u.isEmpty() || p.isEmpty()) && (!saved() || !u.isEmpty() || !p.isEmpty())){
            toast("请同时填写一卡通号和密码");return;
        }
        JSONArray input=u.isEmpty()?null:new JSONArray().put(u).put(p);
        if (Portal.name(this,wifi)==WifiName.CAMPUS) {
            runCheck(wifi,true,false,input);
            return;
        }
        new android.app.AlertDialog.Builder(this)
            .setTitle("确认已连接校园网？")
            .setMessage("应用未能确认当前 Wi-Fi 是 seu-wlan。请核对系统 Wi-Fi 设置。继续后会先向学校网关检查状态，仅在待登录时提交凭据。")
            .setNegativeButton("取消",null)
            .setPositiveButton("已确认，继续",(dialog,which)->runCheck(wifi,true,true,input))
            .show();
    }
    public void onRequestPermissionsResult(int id,String[] names,int[] grants){
        super.onRequestPermissionsResult(id,names,grants);
        inspect();
    }
    private void busy(boolean running){
        start.setEnabled(!running);
        user.setEnabled(!running);
        password.setEnabled(!running);
        retry.setEnabled(!running);
        test.setEnabled(!running);
        clear.setEnabled(!running);
    }
    private String authenticate(Network wifi,boolean approved,boolean confirmed,JSONArray input){
        try {
            return Portal.check(this,wifi,approved,confirmed,input);
        } catch(Diagnosis e){
            return e.getMessage();
        } catch(Exception e){
            return "无法识别网关响应，请使用系统登录页";
        }
    }
    private void testConnection(){
        Network wifi=Portal.wifi(this);
        if (wifi==null){state.setText("请先连接 SEU-WLAN"); return;}
        runTask("检查 801 安全连接，不读取账号密码…",()->ConnectionCheck.run(wifi),null);
    }
    private void runCheck(Network wifi,boolean approved,boolean confirmed,JSONArray input){
        runTask(approved?"正在复查并连接校园网…":"正在检查校园网认证状态…",
                ()->authenticate(wifi,approved,confirmed,input), input);
    }
    private void runTask(String label,java.util.function.Supplier<String> task,JSONArray input){
        if (!visible || request!=null) return;
        busy(true);
        state.setText(label);
        request=new Thread(()->{
            Thread current=Thread.currentThread();
            String result=task.get();
            ui.post(()->{
                if (request!=current) return;
                request=null;
                busy(false);
                state.setText(result);
                if (LoginResult.SUCCESS.equals(result) && input!=null){
                    try {
                        Vault.save(this,input.getString(0),input.getString(1));
                        user.setText(""); password.setText("");
                    } catch(Exception e){state.setText("已登录，但无法加密保存凭据");}
                }
                refresh();
                if (Portal.PENDING.equals(result))
                    start.setText(saved()?"连接校园网":"保存并连接校园网");
            });
        },"campus-check");
        request.start();
    }
    protected void onStart(){
        super.onStart();
        visible=true;
        inspect();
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
