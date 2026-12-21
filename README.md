# 东南校园网

为东南大学 `seu-wlan` 编写的非官方 Android 10+ 自动认证工具。无需 Root 或 Termux。

## 红米手机安装

1. 打开 [最新版本](https://github.com/hunter23912/seu-wlan-android/releases/latest)，下载并安装 `SEU-WLAN.apk`。
2. 在系统 Wi-Fi 设置连接 `seu-wlan`，开启该网络的自动连接。如果系统提示暂时不能上网，请保持连接。
3. 打开「东南校园网」。若提示需要权限，点「重新检查」，开启系统定位并允许使用应用时的精确位置。
4. 出现「seu-wlan · 待登录」时，首次填写一卡通号和密码，点「保存并连接校园网」。以后看到待登录时留空两栏，点「连接校园网」即可。更换凭据时同时填写两栏。
5. 显示认证成功后可退出。若登录失败，点「重新检查」再试。

v1.2.0 打开应用或重新检查时只查状态。安卓确认 Wi-Fi 已联网就结束。否则仅在 seu-wlan 查询学校网关，确认未登录且有校园网 IP 才显示连接按钮。只有点击连接后再次确认待登录，才会读取保存的凭据并提交。移动数据不影响判断。无后台服务、定时轮询或开机自启，省电策略保持默认即可。

## 隐私

精确位置权限用于读取 Wi-Fi 名称，无坐标采集，不申请后台定位权限。账号密码使用 Android Keystore 密钥和 AES-GCM 加密后存入本机私有目录。点击「清除本机账号和密码」可移除。没有统计或广告 SDK。

仅在识别到 seu-wlan 且学校网关返回未认证状态和 IP 后，才经 Wi-Fi 向学校 HTTPS 接口提交凭据。保留系统证书校验，禁止重定向。学校协议将密码置于 HTTPS 请求的查询参数中，请勿分享请求 URL 或抓包记录。

## 构建

准备 JDK 17、Android SDK Platform 35、Build Tools 35.0.0、zip。设置 ANDROID_HOME，KEYSTORE 指向自行创建的签名文件，KS_PASS 为密钥库和密钥共用的密码。执行 `./build.sh`，在 build 目录取得 APK、校验和。自行签名的版本无法直接覆盖其他签名的版本。

认证流程参考 [LynViii/SEU-WLAN-AUTOLOGIN](https://github.com/LynViii/SEU-WLAN-AUTOLOGIN)，保留上游 MIT 许可。安卓客户端独立实现，尚待校园网真机验证。
