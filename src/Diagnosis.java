package io.github.hunter23912.seuwlan;

import java.io.IOException;
import java.net.*;
import java.security.cert.*;
import javax.net.ssl.*;

final class Diagnosis extends Exception {
    final String summary;
    static final class Transport extends IOException {
        Transport(String label){ super(label); }
    }
    enum Step {
        STATUS("查询状态 · 443","尚未提交密码"),
        LOGIN("提交登录 · 801","登录结果未知，请先重新检查"),
        VERIFY("登录后复查 · 443","网关已接受登录，请先重新检查");
        final String label, hint;
        Step(String label,String hint){this.label=label; this.hint=hint;}
    }

    // Never display nested exception messages. They may contain the login URL.
    Diagnosis(Step step, Exception failure){
        this(step,category(failure));
    }
    private Diagnosis(Step step,String label){
        super(step.label+"\n"+label+"\n"+step.hint);
        summary=step.label+" · "+label;
    }
    static String category(Throwable failure){
        if (failure instanceof Transport) return failure.getMessage();
        boolean cert=false;
        for (Throwable e=failure; e!=null; e=e.getCause()){
            if (e instanceof CertificateExpiredException) return "证书已过期，请核对手机日期";
            if (e instanceof CertificateNotYetValidException) return "证书尚未生效，请核对手机日期";
            if (e instanceof CertPathValidatorException || e instanceof CertificateException) cert=true;
            if (e instanceof UnknownHostException) return "无法解析学校域名";
            if (e instanceof SocketTimeoutException) return "连接或响应超时";
            if (e instanceof ConnectException) return "无法建立网络连接";
        }
        if (cert) return "证书或信任链校验失败";
        if (failure instanceof SSLPeerUnverifiedException) return "服务器身份验证失败";
        if (failure instanceof SSLHandshakeException) return "TLS 握手失败";
        if (failure instanceof SSLException) return "TLS 连接异常";
        if (failure instanceof IOException) return "网关访问异常";
        return "无法识别网关返回的数据";
    }
}
