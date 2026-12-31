# NekoWear

**适用于国行 OPPO Watch X（OWW231，ColorOS Watch，Android 11 / API 30，466×466 圆屏）的应用隐藏工具。**

作者：**一只狐**  
仓库：https://github.com/FOXcode-sys/oppo-watch-x-btguard

<p align="center">
  <img src="docs/icon.png" width="144" alt="NekoWear icon">
</p>

NekoWear 不是 Wear OS 应用。它使用 Android **Device Owner** 隐藏指定 App 的桌面图标，不需要 Shizuku。打开应用时显示仿系统页面的“蓝牙已断开”，按住文字达到设定时长后进入隐藏应用列表。

![伪装页](docs/main.png)

## 功能

- 打开应用列表里的 **NekoWear**，显示“**蓝牙已断开**”；不会读取或修改真实蓝牙状态。
- **长按“蓝牙已断开”这行文字**（不是长按整个屏幕）达到设定时长，进入隐藏应用列表。
- 长按时长可在 **设置 → 长按时长** 中调整：**1–30 秒，默认 10 秒**，步进 1 秒。
- 界面大小可在 **设置 → 界面大小** 中调整：**80%–120%，默认 100%**，步进 5%；返回上一级后生效。
- 在隐藏列表点 **管理**，逐个隐藏/恢复指定 App 的桌面图标。
- 点击隐藏列表中的 App 可临时取消隐藏并启动；返回桌面后，无障碍服务会自动重新隐藏它。
- 支持 **全部取消隐藏**。
- **关于软件 & 使用教程** 页面，内含作者“一只狐”。
- Device Owner 和无障碍服务在重启后保持，不需要每次重启后重新用电脑激活。
- 应用无网络权限，不联网、不上传数据。

<p align="center">
  <img src="docs/settings.png" width="210" alt="Settings">
  <img src="docs/about.png" width="210" alt="About and tutorial">
</p>

## 使用方法

1. 按手表右上导航键打开应用列表（ADB 中对应 `input keyevent 131`）。
2. 点击 **NekoWear**（角色头像图标）。
3. 看到“蓝牙已断开”后，按住这行文字直到设定时长（默认 10 秒）。短按无效果。
4. 进入隐藏应用列表后：
   - **管理**：在 App 列表中点击右侧开关切换隐藏状态；
   - **设置**：调整长按时长和界面大小、打开“关于软件 & 使用教程”、查看作者“一只狐”；设置页的“返回”会回到隐藏应用列表；
   - **返回**：回到“蓝牙已断开”伪装页。
5. 在隐藏列表中点击某个 App 可启动它；按 Home 回到桌面后会自动重新隐藏。
6. 卸载前进入 **管理 → 退出设备管理…**，先恢复全部隐藏 App 再退出 Device Owner。

## 工作方式与注意事项

- 隐藏通过 `DevicePolicyManager.setApplicationHidden()` 实现。被隐藏的 App 会停止运行、图标消失，**数据保留**；隐藏期间一般收不到通知，直到从隐藏列表启动。
- 隐藏列表和 App 启动组件保存在本软件私有数据中。**不要在有隐藏 App 时清除本软件数据**，否则会丢失隐藏列表记录。
- 隐藏列表、设置页和关于页都只在本软件的私密界面中显示。离开本软件后，隐藏列表界面会结束。
- 自动重新隐藏依赖无障碍服务“**自动隐藏辅助**”，请保持开启。
- 为防止误操作，启动器、系统设置、SystemUI、拨号/电话/紧急呼叫、安装器和权限控制器不会出现在隐藏候选列表中。其他 OPPO 系统应用（表盘商店、查找、电池管家、放松等）会列出，隐藏它们可能影响对应功能。
- 卸载前必须先退出设备管理。`退出设备管理` 使用 Android 标准 `clearDeviceOwnerApp` / `removeActiveAdmin` 接口；本次发布没有在真机上实际执行退出。
- 仅适配国行 ColorOS Watch；海外版运行 Wear OS 的 OPPO Watch X 不适用。
- 应用图标由用户提供的“甘城猫猫”图片裁剪制作，版权归原作者所有。公开仓库包含 `tools/icon-source.jpg`，如权利人要求可删除或替换图标素材。

## 安装 / 重新激活

前提：USB 调试已开启；手表当前没有账号，且没有其他 Device Owner。

```powershell
powershell -ExecutionPolicy Bypass -File .\install-watch.ps1
```

脚本会安装 `out\nekowear-1.2fix.apk`、检查并设置 Device Owner、启用无障碍服务、启动应用。脚本优先使用 PATH 中的 `adb`，找不到时尝试本地 Android 工具目录；也可以用 `-Adb <路径>` 指定。

手动命令：

```bash
adb install -r out\nekowear-1.2fix.apk
adb shell dpm set-device-owner com.btguard.watch/.AdminReceiver
adb shell settings put secure enabled_accessibility_services com.btguard.watch/com.btguard.watch.AppWatchService
adb shell settings put secure accessibility_enabled 1
adb shell am start -n com.btguard.watch/.MainActivity
```

如果手表已经启用了其他无障碍服务，请在 `enabled_accessibility_services` 的冒号分隔列表后追加本软件的服务，不要覆盖原有服务。

卸载步骤：

1. 打开伪装页并长按进入隐藏列表；
2. **管理 → 退出设备管理** → 确认；
3. 在手表或电脑上卸载 `com.btguard.watch`。

## 从源码构建

```
app/                 Android 工程（纯 framework API，无第三方依赖）
  src/.../           Java 源码
  res/               布局、资源、图标
  AndroidManifest.xml
tools/IconGen.java   从图片生成各密度圆形图标
tools/icon-source.jpg 图标源图片
build.ps1            一键构建（aapt2 + javac + d8 + zipalign + apksigner）
install-watch.ps1    安装 / 激活脚本
out/nekowear-1.2fix.apk 已签名 APK
docs/                README 截图与图标预览
```

构建：

```powershell
$env:BTGUARD_KS_PASS = '<你的签名口令>'
powershell -ExecutionPolicy Bypass -File .\build.ps1
```

也可以传入自己的密钥：

```powershell
powershell -ExecutionPolicy Bypass -File .\build.ps1 -Keystore .\my-release.jks -KsPass '<口令>' -KeyAlias mykey
```

**签名私钥不包含在本仓库中。** `out/nekowear-1.2fix.apk` 是用作者本地密钥签名的发布版本；更新安装和卸载重装应使用同一签名密钥，或换新包名/卸载后重新安装。`build.ps1` 中的 Android SDK、JDK、build-tools 路径是本机环境，换电脑时请修改顶部变量。

## 版本

- **v1.2fix**：Material 3 风格界面；弹簧回弹动画；重排按钮；设置页“返回”回到隐藏应用列表；新增界面大小调节（80%–120%，默认 100%，退出设置后生效）。
- **v1.1**：应用名改为 NekoWear；新角色图标；新增设置入口；长按时长可调（1–30 秒）；新增“关于软件 & 使用教程”；标注作者“一只狐”。
- **v1.0**：Device Owner 隐藏、伪装蓝牙断开页、10 秒长按、隐藏应用列表、自动重新隐藏。
