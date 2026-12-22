# 东南校园网

为东南大学 `SEU-WLAN` 编写的非官方 Android 10+ 自动认证工具。无需 Root 或 Termux。

## 红米手机安装

1. 打开 [最新版本](https://github.com/hunter23912/seu-wlan-android/releases/latest)，下载并安装 `SEU-WLAN.apk`。
2. 在系统 Wi-Fi 设置连接 `SEU-WLAN`。系统提示待登录时保持连接，打开「东南校园网」。
3. 首次填写一卡通号和密码，点击登录。应用会在认证成功后加密保存凭据。以后两栏留空即可沿用。
4. 若系统隐藏网络名称，可直接点「手动登录」，核对系统 Wi-Fi 设置后再确认。也可以点「授权识别 Wi-Fi 名称（可选）」，允许使用时访问精确位置并开启系统定位，再点「重新检查」。
5. 显示认证成功后即可退出。若无法访问或验证学校网关，请从手机系统的 Wi-Fi 待登录提示进入认证页。

v1.3.0 支持 SEU-WLAN、seu-wlan 及混合大小写。打开或重新检查只查状态，输入框和手动登录入口始终可见。Wi-Fi 已联网时跳过认证。无后台服务、定时轮询或开机自启。

## 隐私

精确位置权限仅用于读取 Wi-Fi 名称，无坐标采集。账号密码使用 Android Keystore 密钥和 AES-GCM 加密后存入本机私有目录。点击「清除本机账号和密码」可移除。没有统计或广告 SDK。

只有点击登录、识别校园网名称或经用户手动确认，且学校网关返回未认证状态和 IP 后，才通过所选 Wi-Fi 向固定的学校 HTTPS 接口提交凭据。保留系统证书校验，禁止重定向。学校协议将密码置于 HTTPS 请求的查询参数中，请勿分享请求 URL 或抓包记录。

## 构建

准备 JDK 17、Android SDK Platform 35、Build Tools 35.0.0、zip。设置 ANDROID_HOME，KEYSTORE 指向自行创建的签名文件，KS_PASS 为密钥库和密钥共用的密码。执行 `./build.sh`，在 build 目录取得 APK、校验和。自行签名的版本无法直接覆盖其他签名的版本。

认证流程参考 [LynViii/SEU-WLAN-AUTOLOGIN](https://github.com/LynViii/SEU-WLAN-AUTOLOGIN)，保留上游 MIT 许可。安卓客户端独立实现，尚待校园网真机验证。
