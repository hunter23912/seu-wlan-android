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
    // Return only fixed labels. System messages can contain query parameters.
    static String detail(Throwable failure){
        for (Throwable e=failure; e!=null; e=e.getCause()){
            String raw=e.getMessage();
            if (raw==null) continue;
            String s=raw.toUpperCase(java.util.Locale.ROOT);
            if (s.contains("ERR_CERT_AUTHORITY_INVALID") || s.contains("TRUST ANCHOR"))
                return "证书信任链验证失败";
            if (s.contains("ERR_CERT_COMMON_NAME_INVALID") || s.contains("HOSTNAME MISMATCH"))
                return "证书域名不匹配";
            if (s.contains("ERR_CERT_DATE_INVALID")) return "证书日期异常";
            if (s.contains("ERR_CERT_")) return "证书验证异常";
            if (s.contains("WRONG_VERSION_NUMBER")) return "TLS 版本或响应格式异常";
            if (s.contains("ERR_SSL_VERSION_OR_CIPHER_MISMATCH") || s.contains("PROTOCOL_VERSION"))
                return "TLS 协商不兼容";
            if (s.contains("ERR_SSL_PROTOCOL_ERROR")) return "TLS 协议错误";
            if (s.contains("HANDSHAKE_FAILURE")) return "TLS 握手被拒绝";
            if (s.contains("CONNECTION RESET") || s.contains("ERR_CONNECTION_RESET")) return "连接被重置";
            if (s.contains("UNEXPECTED EOF") || s.contains("ERR_CONNECTION_CLOSED")
                    || s.contains("CONNECTION CLOSED") || s.contains("READ ERROR: SSL=0X") && s.contains("I/O ERROR DURING SYSTEM CALL, SUCCESS"))
                return "连接意外结束";
            if (s.contains("ERR_EMPTY_RESPONSE")) return "网关未返回响应";
            if (s.contains("ERR_INVALID_HTTP_RESPONSE")) return "响应格式异常";
            if (s.contains("ERR_NETWORK_ACCESS_DENIED")) return "网络访问被拒绝";
        }
        return "";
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
        String extra=detail(failure);
        if (!extra.isEmpty()) return extra;
        if (failure instanceof SSLHandshakeException) return "TLS 握手失败";
        if (failure instanceof SSLException) return "TLS 连接异常";
        if (failure instanceof IOException) return "网关访问异常";
        return "无法识别网关返回的数据";
    }
}
