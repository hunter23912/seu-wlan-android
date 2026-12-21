package io.github.hunter23912.seuwlan;

import android.app.*;
import android.content.*;
import android.net.*;
import android.os.*;
import java.util.concurrent.*;
import org.json.JSONArray;

public class Monitor extends Service {
    static volatile String status = "自动认证未开启";
    static volatile boolean active;
    private final ScheduledExecutorService worker = Executors.newSingleThreadScheduledExecutor();
    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ConnectivityManager.NetworkCallback callback = new ConnectivityManager.NetworkCallback() {
        public void onAvailable(Network network) { schedule(); }
        public void onLost(Network network) { schedule(); }
    };
    private ScheduledFuture<?> task;
    private boolean closed, registered;
    private Notification notification(String msg) {
        PendingIntent open = PendingIntent.getActivity(this,0,new Intent(this,Main.class),PendingIntent.FLAG_IMMUTABLE);
        return new Notification.Builder(this,"monitor").setSmallIcon(android.R.drawable.stat_notify_sync)
            .setContentTitle("东南校园网 · 自动认证").setContentText(msg)
            .setOnlyAlertOnce(true).setOngoing(true).setContentIntent(open).build();
    }
    public void onCreate() {
        super.onCreate();
        getSystemService(NotificationManager.class).createNotificationChannel(
                new NotificationChannel("monitor","自动认证",NotificationManager.IMPORTANCE_LOW));
        try {
            startForeground(1,notification("正在检查 Wi-Fi"));
            active=true;
            status="正在检查 Wi-Fi";
            getSystemService(ConnectivityManager.class).registerNetworkCallback(
                    new NetworkRequest.Builder().addTransportType(NetworkCapabilities.TRANSPORT_WIFI).build(),callback);
            registered=true;
        } catch (RuntimeException ex) {
            status="启动失败，请检查精确位置权限和定位开关";
            stopSelf();
        }
    }
    public int onStartCommand(Intent intent,int flags,int id) {
        if (active) schedule();
        return START_NOT_STICKY;
    }
    private synchronized void schedule() {
        if (closed) return;
        if (task!=null) task.cancel(false);
        task=worker.scheduleWithFixedDelay(this::check,1,60,TimeUnit.SECONDS);
    }
    private void check() {
        try {
            Network n=Portal.wifi(this);
            if (n==null || !Portal.campus(this)) {
                report("等待连接 seu-wlan，请保持定位开启",false);
                return;
            }
            JSONArray pair;
            try { pair=Vault.read(this); }
            catch (Exception e) { report("请重新保存账号和密码",true); return; }
            report("正在检查校园网认证状态",false);
            String result=Portal.check(this,n,pair);
            report(result,result.startsWith("认证被拒绝"));
        } catch (Exception e) { report("无法确认网关状态，稍后重试",false); }
    }
    private void report(String msg,boolean stop) {
        ui.post(()->{
            if (closed) return;
            status=msg;
            if (stop) stopSelf();
            else getSystemService(NotificationManager.class).notify(1,notification(msg));
        });
    }
    public synchronized void onDestroy() {
        closed=true;
        active=false;
        if (registered) getSystemService(ConnectivityManager.class).unregisterNetworkCallback(callback);
        worker.shutdownNow();
        stopForeground(STOP_FOREGROUND_REMOVE);
        super.onDestroy();
    }
    public IBinder onBind(Intent i) {return null;}
}
