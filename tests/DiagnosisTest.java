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
        System.out.println("Diagnostic stage, classification and redaction tests passed");
    }
}
