# MiuixReader：Glasmio 书架试用

这个分支用 [Glasmio 0.1.4](https://github.com/NEORUAA/Glasmio/releases/tag/v0.1.4) 的原生 Compose 组件重做书架顶栏、搜索和书卡外壳。Glasmio 主题与背景采样只包住书架。导入、搜索规则、开书、书籍进度、编辑与删除确认、设置和阅读页仍走原代码。已读进度条保留红色。

## 手机上试

1. 在 [Reader Glasmio Preview](https://github.com/nagiska/miuixreader/actions/workflows/reader-dev-preview.yml) 的试验分支构建中安装 `reader-glasmio-preview-debug`。它叫「MiuixReader Glasmio」，应用 ID 是 `io.github.nagiska.miuixreader.preview.glasmio`。不用卸载正式版或者上一版开发预览；书与进度独立，先用「＋」导入一本自己的书。
2. 在设置里打开已有的「液态玻璃」，再回书架看玻璃效果。关闭时仍用 Glasmio 的不透明卡片。搜索、关闭搜索和点书卡开读的操作不变；阅读页的显示继续由原设置控制。
3. 保留原来的书卡实时预览：设置底部「书架实时预览」→「选择共享源码」→ 下载 → DSH-Go → MiuixReader-Glasmio-Preview → `LiveShelfCard.kt`。使用单独的 `reader-glasmio` 同步路由，不要选上一版开发包的同名文件。启用之后能继续实时调整已绑定的书卡内容；Glasmio 原生组件、顶栏和输入框本身的编译改动仍需出新包。

此分支使用 Maven Central 的已发布 AAR，不复制 Demo 的字体或素材。试验工作流使用 JDK 21、Android SDK 37，保持原应用的最低 API 33 和 Kotlin/JVM17 目标，验证普通构建不包含开发预览解释器或源码资产。只交付独立调试产物，不发布或覆盖原 App。
