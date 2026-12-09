# SuperVOOC

<img src="src/res/drawable-nodpi/supervooc.jpg" width="96" height="96" alt="SuperVOOC 模块图标">

SuperVOOC 是适配 ColorOS 原生充电岛的 LSPosed 模块。简体中文系统下也能显示原生英文充电样式，保留系统的胶囊布局、扫光动画、电量百分比和电池图标。

普通有线充电、有线快充和普通无线充电分别显示 `Charging`、`Fast charging` 和 `Wireless`。VOOC、SUPERVOOC 和 AIRVOOC 调用 ColorOS 自带的标志，其中 SUPERVOOC 显示原生绿色标志。

模块作者为酷安 @傻瓜我爱你呀喵。[酷安主页](https://www.coolapk.com/u/33802586)

## 安装

1. 下载并安装 `SuperVOOC-v1.0.1.apk`。若下载的是 ZIP，解压后安装其中的 APK。[GitHub Releases](https://github.com/AaTempSpoof/SuperVOOC/releases/latest)
2. 在 LSPosed 中启用 **SuperVOOC**，勾选 `com.oplus.battery` 和 `com.oplus.athena` 两个作用域。
3. 重启后接入充电器，在状态栏查看充电岛。

## 充电样式

| 充电类型 | 状态栏截图 |
| --- | --- |
| 普通有线充电 | ![Charging](assets/screenshots/01-Charging.png) |
| 有线快充 | ![Fast charging](assets/screenshots/02-Fast-charging.png) |
| VOOC 闪充 | ![VOOC](assets/screenshots/03-VOOC.png) |
| SUPERVOOC 超级闪充 | ![SUPERVOOC](assets/screenshots/04-SUPERVOOC.png) |
| AIRVOOC 无线闪充 | ![AIRVOOC](assets/screenshots/05-AirVOOC.png) |
| 普通无线充电 | ![Wireless](assets/screenshots/06-Wireless.png) |

## 从源码构建

Windows 构建需要 PowerShell、JDK 17、Android SDK 平台 `platforms/android-37.0`、Build Tools `37.0.0`、Android 调试密钥库和 Xposed API 82。将 JDK 的 `bin` 目录加入 `PATH`。[下载 Xposed API 82](https://api.xposed.info/de/robv/android/xposed/api/82/api-82.jar)

```powershell
.\build.ps1 -SdkRoot 'C:\Android\Sdk' -XposedApiJar 'C:\Dependencies\api-82.jar'
```

脚本使用 `%USERPROFILE%\.android\debug.keystore` 签名，也可以用 `-DebugKeystore` 指定本机调试密钥库。构建结果为项目根目录下的 `SuperVOOC-v1.0.1.apk`。覆盖安装要求新旧 APK 的签名证书一致。

## 实现与许可

模块在 `com.oplus.athena` 中加载 `com.oplus.battery` 后，对充电卡片的英文文案和标志资源引用做转换。充电岛继续使用系统的 Seedling 渲染。

模块源码和构建脚本采用 MIT 许可。截图中的商标归各自权利人所有。[MIT License](LICENSE)
