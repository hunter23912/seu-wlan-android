# 东南校园网

为东南大学 `seu-wlan` 编写的非官方 Android 10+ 自动认证工具。无需 Root 或 Termux。

## 红米手机安装

1. 打开 [最新版本](https://github.com/hunter23912/seu-wlan-android/releases/latest)，下载并安装 `SEU-WLAN.apk`。
2. 在系统 Wi-Fi 设置连接 `seu-wlan`，开启该网络的自动连接。如果系统提示暂时不能上网，请保持连接。
3. 打开「东南校园网」，填写一卡通号和校园网密码，点「保存并启用自动认证」。打开系统定位，授权使用应用时的精确位置，建议允许通知。
4. 看到「认证成功」或「已认证」后，可以回到桌面。如 HyperOS 清理后台，请在应用信息里把省电策略调成「无限制」。重启或强行停止后需重新打开应用，留空账号密码并点「启用或立即检查」。

系统决定何时连接 Wi-Fi。应用用前台服务监听 Wi-Fi 变化，约每分钟检查一次，Android 休眠或厂商限制可能延迟检查。登录被拒绝时停止服务。停止自动认证不会注销已建立的校园网连接。

## 隐私

精确位置权限用于读取 Wi-Fi 名称，无坐标采集，不申请后台定位权限。账号密码使用 Android Keystore 密钥和 AES-GCM 加密后存入本机私有目录。点击「清除本机账号和密码」可移除。没有统计或广告 SDK。

仅在识别到 seu-wlan 且学校网关返回未认证状态和 IP 后，才经 Wi-Fi 向学校 HTTPS 接口提交凭据。保留系统证书校验，禁止重定向。学校协议将密码置于 HTTPS 请求的查询参数中，请勿分享请求 URL 或抓包记录。

## 构建

准备 JDK 17、Android SDK Platform 35、Build Tools 35.0.0、zip。设置 ANDROID_HOME，KEYSTORE 指向自行创建的签名文件，KS_PASS 为密钥库和密钥共用的密码。执行 `./build.sh`，在 build 目录取得 APK、校验和。自行签名的版本无法直接覆盖其他签名的版本。

认证流程参考 [LynViii/SEU-WLAN-AUTOLOGIN](https://github.com/LynViii/SEU-WLAN-AUTOLOGIN)，保留上游 MIT 许可。安卓客户端独立实现，尚待校园网真机验证。
