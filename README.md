English | [简体中文](README_zh_CN.md)

# NetBOX

Android sing-box client based on [AsteriskBOX](https://github.com/Asterisk4Magisk/AsteriskBOX), with XHTTP, VLESS encryption, Vision, and Reality extensions. The package ID is `org.asterisk.zcc.abox`. Uninstall official AsteriskBOX before installing NetBOX. [Download the APK](https://github.com/chrimast/NetBOX/releases).

## Related repositories

| Repository | GitHub fork of | Why it exists |
|---|---|---|
| [chrimast/NetBOX](https://github.com/chrimast/NetBOX) (`feat/netbox`) | [Asterisk4Magisk/AsteriskBOX](https://github.com/Asterisk4Magisk/AsteriskBOX) | Android app and APK packaging. |
| [chrimast/SingBoxOverlay](https://github.com/chrimast/SingBoxOverlay) | Standalone private repository | Shared client protocol overlay and kernel builds. It follows reF1nd tags and builds the NetBOX `libbox.aar` and the NetSBX `sing-box` core from one pin. |
| [chrimast/AndroidLibBoxLite](https://github.com/chrimast/AndroidLibBoxLite) (`feat/xhttp-overlay`) | [Asterisk4Magisk/AndroidLibBoxLite](https://github.com/Asterisk4Magisk/AndroidLibBoxLite) | Previous home of the `libbox.so` and ROOT CLI build. The build now lives in SingBoxOverlay `netbox/`; this fork stays as the history and the upstream reference. |
| [chrimast/NetSBX](https://github.com/chrimast/NetSBX) | *(not a GitHub fork)* | Magisk sister product (`id=NetSBX`). Shares the reF1nd base and client protocol extensions, with separate `sing-box` and `netsbxctl` builds. |

### Updating the shared kernel

SingBoxOverlay checks new reF1nd tags every day. A tag whose overlay applies cleanly and passes the protocol tests becomes a kernel release (`kernel-<reF1nd tag>`) that carries the NetBOX `libbox.aar`, the NetSBX `sing-box` core and `SHA256SUMS`. A conflict or a failed test fails the job and publishes nothing. Review the diff of a conflicting tag by hand and merge it into `overlay/`.

NetBOX pins the AAR in `app/libs/libbox.pin` (a public release URL on this repository and its SHA-256). Run `sh scripts/fetch-libbox.sh` to download and verify it; CI does the same, so it needs no token for the private SingBoxOverlay. To move to a new kernel, build or take `libbox.aar` from the SingBoxOverlay release, attach it to a NetBOX release, and update the two lines of `libbox.pin`. To build the AAR yourself, run `python3 netbox/scripts/build_shared.py --arch arm64 --output libbox.aar` in SingBoxOverlay.

For NetBOX `v1.2.2-netbox.2`, the [release](https://github.com/chrimast/NetBOX/releases/tag/v1.2.2-netbox.2) includes the matching arm64 AAR and core source. Building that release does not require access to the private overlay repository.

Do not copy a Magisk ELF onto `libbox.so`, or an AAR / `linux-arm64` binary onto NetSBX `bin/sing-box`. Do not run NetBOX/NG ROOT together with the NetSBX module.

## Telegram Channel

[Asterisk4Magisk](https://t.me/Asterisk4Magisk)

## Run Modes

### VPN Service

- Works without root permission.
- Uses Android `VpnService`.

### TPROXY(ROOT)

- Runs the local sing-box executable directly with libsu.
- Uses iptables and policy routing for transparent proxy traffic.

### TUN(ROOT)

- Runs the local sing-box executable directly with libsu.
- Uses `auto_route` and `auto_redirect` in the sing-box TUN inbound to manage routing.

### eBPF(ROOT)

- Runs the local sing-box executable directly with libsu.
- Uses the sing-box eBPF inbound to capture traffic.
- Availability depends on eBPF support in the device kernel.

### TUN2SOCKS(ROOT)

- Runs the local sing-box executable directly with libsu.
- Uses `hev-socks5-tunnel` to create a TUN device and send traffic to the sing-box SOCKS5 inbound.

### BPF2SOCKS(ROOT)

- Runs the local sing-box executable directly with libsu.
- Uses `bpf2socks` to capture traffic and send it to the sing-box SOCKS5 inbound.
- Availability depends on eBPF support in the device kernel.

### asteriskd

- Watches local IPv4/IPv6 addresses and tethering interfaces, then refreshes the relevant iptables rules or BPF maps.
- Cleans up networking rules owned by the active ROOT mode when the service stops.

## Enhancement Module

[AsteriskEnhance](https://github.com/Asterisk4Magisk/AsteriskEnhance) is an optional module that routes system DNS according to the application list and isolates resolver caches. It requires ROOT and Zygisk Next and supports TPROXY, TUN2SOCKS, and BPF2SOCKS. Enable **Application list enhancement** in settings and follow the installation prompts; reboot after installation or updates.

## Resource Files

- Resource files are stored in the app-private `files/sing-box` directory.
- Custom resources can be added or replaced locally and updated from configured URLs.

## Broadcast Control

Enable **Broadcast Control** in settings, then send an explicit broadcast to the receiver below. Actions use the `org.asterisk.zcc.abox.action.` prefix.

| Operation | Action suffix |
| --- | --- |
| Start proxy | `PROXY_START` |
| Stop proxy | `PROXY_STOP` |
| Toggle proxy | `PROXY_TOGGLE` |
| Update all URL subscriptions | `SUBSCRIPTION_UPDATE` |
| Cancel broadcast subscription update | `SUBSCRIPTION_UPDATE_CANCEL` |
| Update all resources | `RESOURCE_UPDATE` |
| Cancel resource updates | `RESOURCE_UPDATE_CANCEL` |

```sh
adb shell am broadcast -n org.asterisk.zcc.abox/features.automation.BroadcastControlReceiver -a org.asterisk.zcc.abox.action.SUBSCRIPTION_UPDATE
```

Subscription updates skip local entries; cancellation preserves completed results and scheduled update settings. Resources use the current Resource Management configuration; resource cancellation also clears its shared queue. Repeated update commands of the same kind are merged while running.

Updates run in the background without starting the proxy. Broadcast delivery does not mean the update has finished; check the `BroadcastControl` app logs for results.

## Development

Initialize submodules before building:

```bash
git submodule update --init --recursive
```

Build with Android Studio or the Gradle wrapper:

```powershell
.\gradlew.bat assembleDebug
```

On macOS or Linux:

```bash
./gradlew assembleDebug
```

Before running Gradle, run `sh scripts/fetch-libbox.sh` to download the pinned custom arm64 AAR to `app/libs/libbox.aar`. The build compiles the native submodules and produces the arm64 APK.

Debug builds carry the application id `org.asterisk.zcc.abox.debug` and a DEV-badged launcher icon (`app/src/debug/res`), so a debug build installs alongside a release build.

The Android NDK version is pinned by `ProjectConfig.NDK_VERSION` in [`buildSrc/src/main/kotlin/BuildConfig.kt`](buildSrc/src/main/kotlin/BuildConfig.kt). Install that version through SDK Manager.

## License

[GPL-3.0](LICENSE)

## Credits

- [@SagerNet/sing-box](https://github.com/SagerNet/sing-box)
- [@reF1nd/sing-box-releases](https://github.com/reF1nd/sing-box-releases)
- [@Asterisk4Magisk/AndroidLibBoxLite](https://github.com/Asterisk4Magisk/AndroidLibBoxLite) (this fork uses [chrimast/AndroidLibBoxLite](https://github.com/chrimast/AndroidLibBoxLite) `feat/xhttp-overlay`)
- [@heiher/hev-socks5-tunnel](https://github.com/heiher/hev-socks5-tunnel)
- [@topjohnwu/libsu](https://github.com/topjohnwu/libsu)
- [@android/material3](https://developer.android.com/develop/ui/compose/designsystems/material3)
- [@mayaxcn/china-ip-list](https://github.com/mayaxcn/china-ip-list)
- [@xchacha20-poly1305/husi](https://github.com/xchacha20-poly1305/husi)
