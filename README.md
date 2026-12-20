# 花信 · 少女巡游 | Hanashin Journey
非支付宝官方项目。基于 4.1 的 Android / Xposed 主题管理器源码发行版：角色图鉴、分页面预览、首页页尾、付款卡头和界面精简。

## 构建
JDK 17、Gradle 7.5、Android SDK Platform 33 和 Build Tools 34.0.0。设置 ANDROID_HOME 后，在项目根目录运行：

    gradle assembleDebug

## 素材与源码的区别
此仓库不含第三方角色、支付宝原始图片、实机截图、签名密钥或预编译 APK。默认可编译，但不重现个人版插画；无素材包时不执行主题替换。不要将图库可下载误当作可再分发许可。

有权使用的美术资源放在 app/src/main/assets 下：
- covers、tickets、footers：每个目录用主题 ID + .png 命名。
- themes/<主题ID>/：主题 meta.json、首页和个人页背景、导航素材及 ltp/ 付款码外观；files.txt 逐行列出包内相对路径。
- ID 见 themes.json。付款页皮肤仅是外观，不改变实际交易或账户权益。

## 使用与兼容性
需要兼容 Xposed 的框架，作用域仅选择支付宝。不同版本可能改变视图或主题接口，未做全版本兼容承诺。此模块使用共享存储传递配置，会替换本机主题缓存；测试前备份自己的主题。可从框架中停用模块，并从支付宝内重新选择官方皮肤。

## 许可与致谢
源代码按 Apache License 2.0 发布，详见 LICENSE。参考上游 nov30th/AlipayHighHeadsomeRichAndroid（Apache-2.0）。个人版角色取自 Dreamer-Paul/Anime-Wallpaper，未纳入此源码发行版。支付宝名称、商标和第三方作品不由本项目授予许可。
