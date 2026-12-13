# SuperVOOC

<img src="src/res/drawable-nodpi/supervooc.jpg" width="96" height="96" alt="SuperVOOC 模块图标">

**【LSPosed】SuperVOOC v1.0.5｜ColorOS 原生充电岛与锁屏充电标志**

系统继续用简体中文，充电岛显示原厂英文样式。普通充电、快充和无线充电分别显示 `Charging`、`Fast charging`、`Wireless`；VOOC、SUPERVOOC、AIRVOOC 保留原厂标志。胶囊布局、电量百分比和动画照旧。

**v1.0.5 锁屏样式：** 在兼容的 ColorOS 锁屏充电动画中，底部标志和对应的瓦数背景使用原厂英文样式。上方智能快充提示仍跟随系统语言，功率数值、显隐和动画由系统决定。

**v1.0.4 更新：** 扩大不同 ColorOS 固件的适配范围，修复充电岛刚弹出时先显示中文、刷新后才变英文的问题。Battery 1.3.7 已在真机上通过六种原生充电预览，Battery 1.2.8 已通过静态核对和离线回归。

模块只改显示，不改变充电功率，也不会给原本没有原生充电岛的固件新增充电岛。

模块作者为酷安 @傻瓜我爱你呀喵。[酷安主页](https://www.coolapk.com/u/33802586)

## 安装

1. 下载并安装 SuperVOOC 的 APK。若下载的是 ZIP，解压后安装其中的 APK。[GitHub Releases](https://github.com/AaTempSpoof/SuperVOOC/releases/latest)
2. 在 LSPosed 中启用 **SuperVOOC**。状态栏充电岛勾选 `com.oplus.battery` 和 `com.oplus.athena`。锁屏充电标志另勾选 **系统界面**（`com.android.systemui`），从旧版升级也要检查这个新增作用域。
3. 重启后接入充电器。锁屏时查看充电动画，解锁后重新插线查看状态栏充电岛。

## 固件兼容

模块在 `com.oplus.battery` 加载时，按参数类型定位 Seedling 的发布与更新接口，适配不同的电池服务进程和构建器类名。首次发布支持 `SeedlingIntent.options` 与 `data` 中的充电卡片，也会在两个已核实的构建器生成卡片时提前转换。已静态核对 Battery 1.2.8、1.3.7 的首发和更新数据、六种充电文案资源及九个原生标志资源。其他固件的适配取决于系统是否提供兼容的原生 Seedling 充电岛和卡片资源。

## 充电样式

| 充电类型 | 状态栏截图 | 锁屏动画截图（v1.0.5） |
| --- | --- | --- |
| 普通有线充电 | ![Charging](assets/screenshots/01-Charging.png) | [<img src="assets/lockscreen-screenshots/01-Charging.png" width="240" alt="普通有线充电锁屏动画">](assets/lockscreen-screenshots/01-Charging.png) |
| 有线快充 | ![Fast charging](assets/screenshots/02-Fast-charging.png) | [<img src="assets/lockscreen-screenshots/02-Fast-charging.png" width="240" alt="有线快充锁屏动画">](assets/lockscreen-screenshots/02-Fast-charging.png) |
| VOOC 闪充 | ![VOOC](assets/screenshots/03-VOOC.png) | [<img src="assets/lockscreen-screenshots/03-VOOC.png" width="240" alt="VOOC 闪充锁屏动画">](assets/lockscreen-screenshots/03-VOOC.png) |
| SUPERVOOC 超级闪充 | ![SUPERVOOC](assets/screenshots/04-SUPERVOOC.png) | [<img src="assets/lockscreen-screenshots/04-SUPERVOOC.png" width="240" alt="SUPERVOOC 超级闪充锁屏动画">](assets/lockscreen-screenshots/04-SUPERVOOC.png) |
| AIRVOOC 无线闪充 | ![AIRVOOC](assets/screenshots/05-AirVOOC.png) | [<img src="assets/lockscreen-screenshots/05-AirVOOC.png" width="240" alt="AIRVOOC 无线闪充锁屏动画">](assets/lockscreen-screenshots/05-AirVOOC.png) |
| 普通无线充电 | ![Wireless](assets/screenshots/06-Wireless.png) | [<img src="assets/lockscreen-screenshots/06-Wireless.png" width="240" alt="普通无线充电锁屏动画">](assets/lockscreen-screenshots/06-Wireless.png) |

锁屏截图在一加 15 安装 v1.0.5 后，以测试事件触发 ColorOS 原厂动画并直接截屏，仅裁剪动画区域。上方「智能极速充电中」保留原厂中文；图中瓦数是测试输入，并非实测充电功率。

## 从源码构建

Windows 构建需要 PowerShell、JDK 17、Android SDK 平台 `platforms/android-37.0`、Build Tools `37.0.0`、Android 调试密钥库和 Xposed API 82。将 JDK 的 `bin` 目录加入 `PATH`。[下载 Xposed API 82](https://api.xposed.info/de/robv/android/xposed/api/82/api-82.jar)

```powershell
.\build.ps1 -SdkRoot 'C:\Android\Sdk' -XposedApiJar 'C:\Dependencies\api-82.jar'
```

脚本使用 `%USERPROFILE%\.android\debug.keystore` 签名，也可以用 `-DebugKeystore` 指定本机调试密钥库。构建结果为项目根目录下的 `SuperVOOC-v1.0.5.apk`。覆盖安装要求新旧 APK 的签名证书一致。

## 实现与许可

模块按充电卡片的字段、资源名称和原生标志路径识别充电模式，仅转换显示文案与标志引用。胶囊布局、电量和动画继续由 ColorOS 渲染。

模块源码和构建脚本采用 MIT 许可。截图中的商标归各自权利人所有。[MIT License](LICENSE)
