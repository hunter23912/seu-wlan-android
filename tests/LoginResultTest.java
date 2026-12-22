package io.github.hunter23912.seuwlan;

public class LoginResultTest {
    static void scenario(String reply,String statuses,String expected,int checks) throws Exception {
        int[] counts={0,0};
        String result=LoginResult.resolve(()->{
            counts[0]++;
            if (reply==null) throw new Diagnosis(Diagnosis.Step.LOGIN,new javax.net.ssl.SSLException("private"));
            return reply;
        },()->{
            char s=statuses.charAt(counts[1]++);
            if (s=='E') throw new Diagnosis(Diagnosis.Step.VERIFY,new java.io.IOException("private"));
            return String.valueOf(s);
        });
        if (counts[0]!=1 || counts[1]!=checks || !result.contains(expected) || result.contains("private"))
            throw new AssertionError(result);
    }
    public static void main(String[] args) throws Exception {
        scenario("1","01",LoginResult.SUCCESS,2);
        scenario("0","","拒绝",0);
        scenario(null,"001",LoginResult.RECOVERED,3);
        scenario(null,"000","复查仍待登录",3);
        scenario(null,"E","登录结果未知",1);
        scenario("unknown","1",LoginResult.RECOVERED,1);
        System.out.println("6 single-submit and verification scenarios passed");
    }
}
