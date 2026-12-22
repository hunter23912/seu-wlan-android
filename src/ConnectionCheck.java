package io.github.hunter23912.seuwlan;

import android.net.Network;
import java.net.URL;
import javax.net.ssl.HttpsURLConnection;

final class ConnectionCheck {
    // Same fixed HTTPS service as login. No query parameters or response body.
    static String run(Network wifi) {
        HttpsURLConnection connection=null;
        try {
            connection=(HttpsURLConnection)wifi.openConnection(new URL(Portal.ENDPOINT));
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(7000);
            connection.setInstanceFollowRedirects(false);
            connection.setUseCaches(false);
            connection.connect();
            connection.getServerCertificates();
            return "801 · 系统 HTTPS 连接和证书验证通过。尚未测试登录请求。";
        } catch (Exception e) {
            return "801 · 系统 HTTPS 检查失败\n"+Diagnosis.category(e);
        } finally {
            if (connection!=null) connection.disconnect();
        }
    }
}
