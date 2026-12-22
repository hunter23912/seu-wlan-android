package io.github.hunter23912.seuwlan;

import android.content.Context;
import android.net.Network;
import android.net.http.*;
import java.io.*;
import java.nio.ByteBuffer;
import java.util.concurrent.*;

// Keep API 34 types isolated from classes loaded on older phones.
final class EngineLogin implements UrlRequest.Callback {
    private final ByteArrayOutputStream body=new ByteArrayOutputStream();
    private final CountDownLatch done=new CountDownLatch(1);
    private String error="请求已取消";
    private boolean success;

    static String submit(Context c, Network wifi, String url) throws Exception {
        EngineLogin handler=new EngineLogin();
        HttpEngine engine=new HttpEngine.Builder(c.getApplicationContext())
            .setEnableQuic(false).setEnableHttp2(false).build();
        ExecutorService callbacks=Executors.newSingleThreadExecutor();
        UrlRequest req=null;
        try {
            req=engine.newUrlRequestBuilder(url,callbacks,handler)
                    .bindToNetwork(wifi).setCacheDisabled(true).build();
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            req.start();
            if (!handler.done.await(12,TimeUnit.SECONDS)) throw new java.net.SocketTimeoutException();
            if (!handler.success) throw new Diagnosis.Transport(handler.error);
            return handler.body.toString("UTF-8");
        } finally {
            if (req!=null && !req.isDone()) req.cancel();
            try { engine.shutdown(); } catch (RuntimeException ignored) {}
            callbacks.shutdown();
        }
    }

    public void onRedirectReceived(UrlRequest req,UrlResponseInfo info,String target){
        error="网关返回重定向，已停止";
        req.cancel();
    }
    public void onResponseStarted(UrlRequest req,UrlResponseInfo info){
        if (info.getHttpStatusCode()!=200){
            error="HTTP "+info.getHttpStatusCode();
            req.cancel();
            return;
        }
        req.read(ByteBuffer.allocateDirect(4096));
    }
    public void onReadCompleted(UrlRequest req,UrlResponseInfo info,ByteBuffer data){
        data.flip();
        if (body.size()+data.remaining()>65536){
            error="网关响应过长";
            req.cancel();
            return;
        }
        byte[] part=new byte[data.remaining()];
        data.get(part);
        body.write(part,0,part.length);
        data.clear();
        req.read(data);
    }
    public void onSucceeded(UrlRequest req,UrlResponseInfo info){
        success=true;
        done.countDown();
    }
    public void onFailed(UrlRequest req,UrlResponseInfo info,HttpException e){
        error=info==null?"未收到响应头":"读取响应失败";
        String detail=Diagnosis.detail(e);
        if (!detail.isEmpty()) error+=" · "+detail;
        if (e instanceof NetworkException){
            int code=((NetworkException)e).getErrorCode();
            error+="（"+code+"）";
        }
        done.countDown();
    }
    public void onCanceled(UrlRequest req,UrlResponseInfo info){ done.countDown(); }
}
