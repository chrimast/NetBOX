[English](README.md) | 简体中文

# NetBOX

基于 [AsteriskBOX](https://github.com/Asterisk4Magisk/AsteriskBOX) 的 Android sing-box 客户端，支持 XHTTP、VLESS encryption、Vision 和 Reality 扩展。包名为 `org.asterisk.zcc.abox`，安装 NetBOX 前请先卸载官方 AsteriskBOX。[下载 APK](https://github.com/chrimast/NetBOX/releases)。

## 相关仓库

| 仓库 | GitHub fork 自 | 用途 |
|---|---|---|
| [chrimast/NetBOX](https://github.com/chrimast/NetBOX)（`feat/netbox`） | [Asterisk4Magisk/AsteriskBOX](https://github.com/Asterisk4Magisk/AsteriskBOX) | Android 客户端和 APK 打包。 |
| [chrimast/SingBoxOverlay](https://github.com/chrimast/SingBoxOverlay) | 独立私有仓库 | 维护共用客户端协议叠层和内核构建，跟随 reF1nd 标签，用同一个版本钉同时构建 NetBOX 的 `libbox.aar` 和 NetSBX 的 `sing-box` 内核。 |
| [chrimast/AndroidLibBoxLite](https://github.com/chrimast/AndroidLibBoxLite)（`feat/xhttp-overlay`） | [Asterisk4Magisk/AndroidLibBoxLite](https://github.com/Asterisk4Magisk/AndroidLibBoxLite) | 原先构建 `libbox.so` 和 ROOT CLI 的位置。构建已搬到 SingBoxOverlay 的 `netbox/`，这个 fork 留作历史和上游对照。 |
| [chrimast/NetSBX](https://github.com/chrimast/NetSBX) | *不是 GitHub fork* | Magisk 姊妹产品（`id=NetSBX`）。共享 reF1nd 基础和客户端协议扩展，单独构建 `sing-box` 和 `netsbxctl`。 |

### 更新共用内核

SingBoxOverlay 每天检查 reF1nd 的新标签。叠层能干净应用并通过协议测试的标签，会发布成内核 Release（`kernel-<reF1nd 标签>`），附 NetBOX 的 `libbox.aar`、NetSBX 的 `sing-box` 内核和 `SHA256SUMS`。出现冲突或测试失败时任务报错，不发布任何产物。冲突的标签要人工核对差异后合并进 `overlay/`。

NetBOX 把 AAR 固定在 `app/libs/libbox.pin`（本仓公开 Release 的地址和 SHA-256）。运行 `sh scripts/fetch-libbox.sh` 即可下载并校验；CI 也这样做，所以不需要读取私有仓库 SingBoxOverlay 的令牌。升级内核时，从 SingBoxOverlay 的 Release 取 `libbox.aar`，附到 NetBOX 的 Release，再改 `libbox.pin` 的两行。自行构建 AAR 时，在 SingBoxOverlay 运行 `python3 netbox/scripts/build_shared.py --arch arm64 --output libbox.aar`。

[NetBOX `v1.2.2-netbox.2` 发布页](https://github.com/chrimast/NetBOX/releases/tag/v1.2.2-netbox.2) 提供对应的 arm64 AAR 和内核源码。构建该版本无需访问私有叠层仓库。

不要把 Magisk ELF 盖到 `libbox.so`，也不要把 AAR / `linux-arm64` 盖到 NetSBX 的 `bin/sing-box`。不要和 NetSBX 模块同时开 ROOT。

## Telegram 频道

[Asterisk4Magisk](https://t.me/Asterisk4Magisk)

## 运行模式

### VPN Service

- 无需 root 权限。
- 使用 Android `VpnService`。

### TPROXY(ROOT)

- 通过 libsu 直接运行本地 sing-box 可执行文件。
- 使用 iptables 和策略路由处理透明代理流量。

### TUN(ROOT)

- 通过 libsu 直接运行本地 sing-box 可执行文件。
- 使用 sing-box TUN 入站的 `auto_route` 和 `auto_redirect` 管理路由。

### eBPF(ROOT)

- 通过 libsu 直接运行本地 sing-box 可执行文件。
- 使用 sing-box eBPF 入站劫持流量。
- 是否可用取决于设备内核 eBPF 支持情况。

### TUN2SOCKS(ROOT)

- 通过 libsu 直接运行本地 sing-box 可执行文件。
- 使用 `hev-socks5-tunnel` 创建 TUN 设备并将流量送入 sing-box SOCKS5 入站

### BPF2SOCKS(ROOT)

- 通过 libsu 直接运行本地 sing-box 可执行文件。
- 使用 `bpf2socks` 劫持流量并送入 sing-box SOCKS5 入站。
- 是否可用取决于设备内核 eBPF 支持情况。

### asteriskd

- 监听本地 IPv4/IPv6 地址和热点接口变化，并刷新相应的 iptables 规则或 BPF map。
- 服务停止时清理当前 ROOT 模式负责的网络规则。

## 增强模块

[AsteriskEnhance](https://github.com/Asterisk4Magisk/AsteriskEnhance) 是可选的增强模块，可让系统 DNS 按应用名单分流并隔离解析缓存。需要 ROOT 和 Zygisk Next，支持 TPROXY、TUN2SOCKS 和 BPF2SOCKS。可在设置中开启 **应用名单增强** 并按提示安装，安装或更新后需重启设备。

## 资源文件

- 资源文件存储在应用私有的 `files/sing-box` 目录。
- 自定义资源可在本地添加或替换，也可通过配置的 URL 更新。

## 广播控制

在设置中开启 **广播控制** 后，显式指定以下接收器发送广播。Action 前缀为 `org.asterisk.zcc.abox.action.`。

| 操作 | Action 后缀 |
| --- | --- |
| 启动代理 | `PROXY_START` |
| 停止代理 | `PROXY_STOP` |
| 切换代理启停 | `PROXY_TOGGLE` |
| 更新全部 URL 订阅 | `SUBSCRIPTION_UPDATE` |
| 取消广播订阅更新 | `SUBSCRIPTION_UPDATE_CANCEL` |
| 更新全部资源 | `RESOURCE_UPDATE` |
| 取消资源更新 | `RESOURCE_UPDATE_CANCEL` |

```sh
adb shell am broadcast -n org.asterisk.zcc.abox/features.automation.BroadcastControlReceiver -a org.asterisk.zcc.abox.action.SUBSCRIPTION_UPDATE
```

订阅更新跳过本地项，取消时保留已完成结果及定时更新配置。资源更新沿用资源管理中的当前配置，取消资源更新会同时清空其共享队列。同类更新执行期间，重复命令会合并。

更新在后台执行，不会启动代理。广播送达不代表更新完成，结果请查看应用日志的 `BroadcastControl` 标签。

## 开发

构建前初始化 submodule：

```bash
git submodule update --init --recursive
```

使用 Android Studio 或 Gradle wrapper 构建：

```powershell
.\gradlew.bat assembleDebug
```

macOS 或 Linux：

```bash
./gradlew assembleDebug
```

构建前先运行 `sh scripts/fetch-libbox.sh`，把固定版本的定制 arm64 AAR 下载到 `app/libs/libbox.aar`。Gradle 会编译原生子模块并生成 arm64 APK。

debug 版本使用 application id `org.asterisk.zcc.abox.debug`，并使用带 DEV 横幅的启动图标（`app/src/debug/res`），因此可以和 release 版本同时安装。

Android NDK 版本由 [`buildSrc/src/main/kotlin/BuildConfig.kt`](buildSrc/src/main/kotlin/BuildConfig.kt) 中的 `ProjectConfig.NDK_VERSION` 固定。请通过 SDK Manager 安装该版本。

## 许可

[GPL-3.0](LICENSE)

## 致谢

- [@SagerNet/sing-box](https://github.com/SagerNet/sing-box)
- [@reF1nd/sing-box-releases](https://github.com/reF1nd/sing-box-releases)
- [@Asterisk4Magisk/AndroidLibBoxLite](https://github.com/Asterisk4Magisk/AndroidLibBoxLite)（本 fork 用 [chrimast/AndroidLibBoxLite](https://github.com/chrimast/AndroidLibBoxLite) 的 `feat/xhttp-overlay`）
- [@heiher/hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel)
- [@topjohnwu/libsu](https://github.com/topjohnwu/libsu)
- [@android/material3](https://developer.android.com/develop/ui/compose/designsystems/material3)
- [@mayaxcn/china-ip-list](https://github.com/mayaxcn/china-ip-list)
- [@xchacha20-poly1305/husi](https://github.com/xchacha20-poly1305/husi)
