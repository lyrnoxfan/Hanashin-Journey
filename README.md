# 花信 · 少女巡游

一个面向支付宝的 Android / Xposed 美化模块与主题管理器。项目包含可运行源码、六套二次元主题素材、角色图鉴式 App 界面、首页页尾插画、付款码卡头与界面精简功能。

> 非支付宝官方项目。模块仅修改本机视觉资源与界面，不改变支付、账户或交易逻辑。

## 预览

![六套主题主视觉](docs/previews/journey-4.png)

| 首页与个人页排版 | 付款卡头与付款码排版 |
| --- | --- |
| ![首页排版](docs/previews/home-layout.jpg) | ![付款码排版](docs/previews/payment-layout.jpg) |

更多预览见 [`docs/previews/`](docs/previews/)，脱敏实机截图见 [`docs/screenshots/payment-masked.png`](docs/screenshots/payment-masked.png)。

## 功能

- **六套二次元主题**：樱色始发站、海风列车、紫夜天文台、银月山径、落日屋顶、薄荷温室。
- **角色图鉴 App**：单屏浏览角色，切换首页 / 我的 / 付款卡头预览；浏览不会修改当前主题，点「使用此主题」才应用。
- **首页**：按剩余空间等比展示角色插画，页尾从底色渐变到主题色；空间不足时自动隐藏。
- **我的**：独立大幅角色页头与分镜排版。
- **付款码**：随主题切换的卡头装饰和付款码背景，条码/二维码区域保持清晰。
- **界面精简**：可隐藏首页 AI 抽屉、理财入口、消息入口。
- **主题资源**：`app/src/main/assets/themes/` 内包含完整主题与 `ltp/` 付款码皮肤素材。

## 下载与安装

- 在 [Releases](../../releases) 下载最新 APK。
- 设备需安装兼容 Xposed 的框架（如 LSPosed / Vector），作用域勾选支付宝。
- **只浏览无需存储权限**。切换站点、预览场景或旋转屏幕都不会应用主题。
- 首次保存前，点击「开启文件权限」：Android 6–10 允许存储访问，Android 11 及以上开启「所有文件访问权限」，用于读写共享配置。
- 从系统设置返回后，确认预览，点击「使用此主题」或「重新应用」，再重新进入支付宝。单独保存「界面设置」不会应用预览中的站点。

## 构建

需要 JDK 17、Android SDK Platform 33、Build Tools 34.0.0。

```bash
./gradlew lintDebug testDebugUnitTest assembleDebug
```

本地单元测试无需设备，覆盖配置兼容性、异常写入、站点与资源目录对应关系、PNG 文件头和各主题的 `files.txt` 清单。图鉴站点、配色和预览路径集中在 [`Station.java`](app/src/main/java/im/hoho/alipaybeautify/Station.java)。

Release 构建：

```bash
KEYSTORE_PATH=keystore/release.jks \
KEYSTORE_PASSWORD=*** KEY_ALIAS=hanashin KEY_PASSWORD=*** \
./gradlew assembleRelease
```

本地没有配置签名密钥时会使用 debug 签名。仓库不包含签名密钥。

## 版本与发布

版本不写死在源码里：

- `versionName` 来自 `git describe --tags --always --dirty`
- `versionCode` 来自提交数 `git rev-list --count HEAD`

GitHub Actions 在主分支和 PR 上先运行测试再构建 APK。PR 构建不读取签名密钥。手动运行 `Build and Release APK` 可生成构建产物。

推送 `v*` 标签时才创建 GitHub Release。请预先配置 `KEYSTORE_BASE64`、`KEYSTORE_PASSWORD`、`KEY_PASSWORD` 和可选的 `KEY_ALIAS`（默认 `hanashin`）；签名配置不完整时标签构建会停止，避免误发 debug 签名包。

```bash
git tag v4.1.0
git push origin v4.1.0
```

## 素材与许可

- 源代码采用 [Apache License 2.0](LICENSE)。
- 角色素材来自 [Dreamer-Paul/Anime-Wallpaper](https://github.com/Dreamer-Paul/Anime-Wallpaper)，用于个人主题展示；素材权利归原作者所有，详见 [`docs/ASSETS.md`](docs/ASSETS.md)。
- 参考上游：[nov30th/AlipayHighHeadsomeRichAndroid](https://github.com/nov30th/AlipayHighHeadsomeRichAndroid)。
- 支付宝名称、商标及第三方素材不随本项目授予额外许可。

## 开发工具

`tools/` 中保留了主题素材生成与预览脚本（Python / Java），用于重新生成六套主题、封面、角色票根、页尾和排版预览。
