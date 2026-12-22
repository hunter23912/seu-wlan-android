package io.github.hunter23912.seuwlan;

import javax.net.ssl.*;
import java.security.cert.*;
import java.net.*;

public class DiagnosisTest {
    public static void main(String[] args){
        SSLHandshakeException failure=new SSLHandshakeException("private-query");
        failure.initCause(new CertificateExpiredException("private-query"));
        for(Diagnosis.Step step: Diagnosis.Step.values()){
            String text=new Diagnosis(step,failure).getMessage();
            if(text.contains("private-query") || !text.contains(step.label) ||
               !text.contains(step.hint) || !text.contains("过期")) throw new AssertionError(text);
        }
        if (!Diagnosis.category(new SSLHandshakeException("")).contains("握手") ||
            !Diagnosis.category(new SSLPeerUnverifiedException("")).contains("身份") ||
            !Diagnosis.category(new UnknownHostException()).contains("解析") ||
            !Diagnosis.category(new SocketTimeoutException()).contains("超时"))
            throw new AssertionError();
        String[][] cases={
            {"net::ERR_SSL_PROTOCOL_ERROR","TLS 协议错误"},
            {"net::ERR_CERT_AUTHORITY_INVALID","证书信任链验证失败"},
            {"SSL routines:WRONG_VERSION_NUMBER","TLS 版本或响应格式异常"},
            {"net::ERR_EMPTY_RESPONSE","网关未返回响应"},
            {"net::ERR_CERT_COMMON_NAME_INVALID","证书域名不匹配"},
            {"net::ERR_NOT_RECOGNIZED",""}
        };
        for(String[] row:cases){
            Exception wrapped=new Exception("private-query",new SSLException(row[0]+" private-query"));
            if (!row[1].equals(Diagnosis.detail(wrapped))) throw new AssertionError(row[0]);
        }
        System.out.println("Diagnostic stage, classification and redaction tests passed");
    }
}
