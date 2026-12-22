package io.github.hunter23912.seuwlan;

// A single submission may have reached the server even if its response was lost.
final class LoginResult {
    interface Submit { String once() throws Exception; }
    interface Query { String status() throws Exception; }
    static final String SUCCESS="认证成功 · 校园网在线";
    static final String RECOVERED="登录响应异常，复查确认校园网已在线";
    static String resolve(Submit submit, Query query) throws Exception {
        String failure=null;
        try {
            String code=submit.once();
            if ("0".equals(code)) return "认证被拒绝，请核对账号密码";
            if (!"1".equals(code)) failure="提交登录 · 801 返回未知状态";
        } catch (Diagnosis e){
            failure=e.summary;
        }
        boolean pending=false;
        for(int i=0;i<3;i++){
            if (Thread.currentThread().isInterrupted()) throw new InterruptedException();
            String code;
            try { code=query.status(); }
            catch(Diagnosis e){
                if (failure==null) throw e;
                return failure+"\n"+e.summary+"\n登录结果未知，请用系统登录页";
            }
            if ("1".equals(code)) return failure==null ? SUCCESS : RECOVERED;
            pending="0".equals(code);
        }
        String status=pending?"复查仍待登录":"未能确认登录状态";
        return (failure==null?"":failure+"\n")+status+"，请用系统登录页";
    }
}
