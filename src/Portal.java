package io.github.hunter23912.seuwlan;

import android.content.Context;
import android.net.*;
import android.net.wifi.WifiManager;
import java.io.*;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;
import org.json.*;

final class Portal {
    private static final String STATUS = "https://w.seu.edu.cn/drcom/chkstatus?callback=dr1002";
    private static JSONObject get(Network wifi, String url) throws Exception {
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
    static boolean campus(Context c) {
        String ssid = c.getSystemService(WifiManager.class).getConnectionInfo().getSSID();
        return "\"seu-wlan\"".equals(ssid) || "seu-wlan".equals(ssid);
    }
    static Network wifi(Context c) {
        ConnectivityManager cm = c.getSystemService(ConnectivityManager.class);
        for (Network n:cm.getAllNetworks()) {
            NetworkCapabilities caps = cm.getNetworkCapabilities(n);
            if (caps!=null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                    && !caps.hasTransport(NetworkCapabilities.TRANSPORT_VPN)) return n;
        }
        return null;
    }
    static boolean online(Context c, Network wifi) {
        if (wifi==null) return false;
        NetworkCapabilities caps=c.getSystemService(ConnectivityManager.class).getNetworkCapabilities(wifi);
        return caps!=null && caps.hasTransport(NetworkCapabilities.TRANSPORT_WIFI)
                && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_INTERNET)
                && caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_VALIDATED)
                && !caps.hasCapability(NetworkCapabilities.NET_CAPABILITY_CAPTIVE_PORTAL);
    }
    static final String PENDING="seu-wlan · 待登录";
    static String check(Context c, Network n, boolean approved) throws Exception {
        if (online(c,n)) return "Wi-Fi 已联网，无需认证";
        JSONObject state = get(n,STATUS);
        if ("1".equals(state.optString("result"))) return "已认证 · 校园网在线";
        if (!"0".equals(state.optString("result"))) return "网关状态未知，未提交密码";
        String ip = "";
        for (String k:new String[]{"v46ip","v4ip","ss5"}) {
            if (!state.isNull(k) && !state.optString(k).isEmpty()) { ip=state.getString(k); break; }
        }
        if (ip.isEmpty()) return "网关未返回校园网 IP";
        if (Thread.currentThread().isInterrupted() || !n.equals(wifi(c)) || !campus(c))
            return "网络已变化，请重新检查";
        if (online(c,n)) return "Wi-Fi 已联网，无需认证";
        if (!approved) return PENDING;
        JSONArray pair;
        try { pair=Vault.read(c); }
        catch(Exception e){return "无法读取凭据，请重新填写账号和密码";}
        String login = Uri.parse("https://w.seu.edu.cn:801/eportal/?c=Portal&a=login&callback=dr1003&login_method=1")
                .buildUpon().appendQueryParameter("user_account",",0,"+pair.getString(0))
                .appendQueryParameter("user_password",pair.getString(1))
                .appendQueryParameter("wlan_user_ip",ip).build().toString();
        if (Thread.currentThread().isInterrupted() || !campus(c) || !n.equals(wifi(c)))
            return "网络已变化，请重新认证";
        if (online(c,n)) return "Wi-Fi 已联网，无需认证";
        if (!"1".equals(get(n,login).optString("result"))) return "认证被拒绝，请核对账号密码";
        for (int i=0;i<3;i++) {
            Thread.sleep(500);
            if ("1".equals(get(n,STATUS).optString("result"))) return "认证成功 · 校园网在线";
        }
        return "尚未确认登录成功";
    }
}
