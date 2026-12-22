package io.github.hunter23912.seuwlan;

import android.content.Context;
import android.net.*;
import android.net.wifi.WifiManager;
import java.io.*;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class Portal {
    static final String ENDPOINT="https://w.seu.edu.cn:801/eportal/";
    private static final String STATUS = "https://w.seu.edu.cn/drcom/chkstatus?callback=dr1002";
    private static JSONObject get(Network wifi, String url, Diagnosis.Step step) throws Diagnosis {
        try { return request(wifi,url); }
        catch(Exception e){ throw new Diagnosis(step,e); }
    }
    private static JSONObject request(Network wifi, String url) throws Exception {
        HttpsURLConnection h = (HttpsURLConnection) wifi.openConnection(new URL(url));
        try {
            h.setConnectTimeout(4500);
            h.setReadTimeout(7000);
            h.setUseCaches(false);
            h.setInstanceFollowRedirects(false);
            if (h.getResponseCode() != 200) throw new IOException();
            try (Reader r = new InputStreamReader(h.getInputStream(),"UTF-8")) {
                char[] buf = new char[2048];
                StringBuilder s = new StringBuilder();
                int len;
                while ((len=r.read(buf)) != -1) {
                    s.append(buf,0,len);
                    if (s.length()>65536) throw new IOException();
                }
                return new JSONObject(s.substring(s.indexOf("{"),s.lastIndexOf("}")+1));
            }
        } finally { h.disconnect(); }
    }
    static WifiName name(Context c,Network n) {
        try {
            ConnectivityManager cm=c.getSystemService(ConnectivityManager.class);
            NetworkCapabilities caps=cm.getNetworkCapabilities(n);
            if (caps!=null && caps.getTransportInfo() instanceof android.net.wifi.WifiInfo) {
                android.net.wifi.WifiInfo info=(android.net.wifi.WifiInfo)caps.getTransportInfo();
                WifiName result=WifiName.classify(info.getSSID());
                if (result!=WifiName.UNKNOWN) return result;
            }
            android.net.wifi.WifiInfo info=c.getSystemService(WifiManager.class).getConnectionInfo();
            return info==null ? WifiName.UNKNOWN : WifiName.classify(info.getSSID());
        } catch (SecurityException e) { return WifiName.UNKNOWN; }
    }
    static Network wifi(Context c) {
        ConnectivityManager cm = c.getSystemService(ConnectivityManager.class);
        Network best=null;
        int priority=-1;
        for (Network n:cm.getAllNetworks()) {
            NetworkCapabilities caps=cm.getNetworkCapabilities(n);
            if (caps==null || !caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    || caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) continue;
            int score=(caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL)?4:0)
                    + (n.equals(cm.getActiveNetwork())?2:0)
                    + (caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)?1:0);
            if (score>priority) { best=n; priority=score; }
        }
        return best;
    }
    static boolean online(Context c, Network wifi) {
        if (wifi==null) return false;
        NetworkCapabilities caps=c.getSystemService(ConnectivityManager.class).getNetworkCapabilities(wifi);
        return caps!=null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                && !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL);
    }
    private static String submit(Context c, Network n, String url) throws Exception {
        if (android.os.Build.VERSION.SDK_INT<34)
            return get(n,url,Diagnosis.Step.LOGIN).optString("result");
        try {
            String s=EngineLogin.submit(c,n,url);
            return new JSONObject(s.substring(s.indexOf("{"),s.lastIndexOf("}")+1)).optString("result");
        } catch (InterruptedException e){ throw e; }
        catch (LinkageError | UnsupportedOperationException e){
            throw new Diagnosis(Diagnosis.Step.LOGIN,new Diagnosis.Transport("系统网络引擎不可用"));
        } catch (Exception e){ throw new Diagnosis(Diagnosis.Step.LOGIN,e); }
    }
    static final String PENDING="seu-wlan · 待登录";
    static String check(Context c, Network n, boolean approved, boolean confirmed, JSONArray entered) throws Exception {
        if (online(c,n)) return "Wi-Fi 已联网，无需认证";
        if (!n.equals(wifi(c))) return "Wi-Fi 已变化，请重新检查";
        WifiName id=name(c,n);
        if (!confirmed && id!=WifiName.CAMPUS)
            return id==WifiName.UNKNOWN ? "已连接 Wi-Fi，系统未提供名称。确认是校园网后可手动登录。"
                    : "当前 Wi-Fi 名称与 seu-wlan 不同，请核对后再手动登录。";
        JSONObject state = get(n,STATUS,Diagnosis.Step.STATUS);
        if ("1".equals(state.optString("result"))) return "已认证 · 校园网在线";
        if (!"0".equals(state.optString("result"))) return "网关状态未知，未提交密码";
        String ip = "";
        for (String k:new String[]{"v46ip","v4ip","ss5"}) {
            if (!state.isNull(k) && !state.optString(k).isEmpty()) { ip=state.getString(k); break; }
        }
        if (ip.isEmpty()) return "网关未返回校园网 IP";
        if (Thread.currentThread().isInterrupted() || !n.equals(wifi(c)) || (!confirmed && name(c,n)!=WifiName.CAMPUS))
            return "网络已变化，请重新检查";
        if (online(c,n)) return "Wi-Fi 已联网，无需认证";
        if (!approved) return PENDING;
        JSONArray pair;
        try { pair=entered!=null ? entered : Vault.read(c); }
        catch(Exception e){return "无法读取凭据，请重新填写账号和密码";}
        String login = Uri.parse(ENDPOINT+"?c=Portal&a=login&callback=dr1003&login_method=1")
                .buildUpon().appendQueryParameter("user_account",",0,"+pair.getString(0))
                .appendQueryParameter("user_password",pair.getString(1))
                .appendQueryParameter("wlan_user_ip",ip).build().toString();
        if (Thread.currentThread().isInterrupted() || (!confirmed && name(c,n)!=WifiName.CAMPUS) || !n.equals(wifi(c)))
            return "网络已变化，请重新认证";
        if (online(c,n)) return "Wi-Fi 已联网，无需认证";
        return LoginResult.resolve(()->submit(c,n,login),()->{
            Thread.sleep(600);
            if (!n.equals(wifi(c))) throw new Diagnosis(Diagnosis.Step.VERIFY,
                    new Diagnosis.Transport("Wi-Fi 已变化"));
            return get(n,STATUS,Diagnosis.Step.VERIFY).optString("result");
        });
    }
}
