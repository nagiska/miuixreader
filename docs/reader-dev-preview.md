# MiuixReader：开发版书架实时预览

这是现有阅读器在独立应用 ID `io.github.nagiska.miuixreader.preview.dev` 下的调试构建。开发版沿用仓库原有的导入、书架和阅读页，但使用自己的书库和进度；不复制或读取已发布版的数据。默认仍显示编译后的原样书卡。普通 Debug 和 Release 不含预览入口、源码资产和解释器依赖。

## 手机上试用

1. 在试验分支的 [Reader Dev Preview Actions](https://github.com/nagiska/miuixreader/actions/workflows/reader-dev-preview.yml) 中找到成功的构建，装 `reader-dev-preview-debug` 的 APK。打开「MiuixReader 开发版」，用书架的导入按钮选一本自己的书。可以点书卡，按原方式进入阅读页。
2. 回到书架，点设置，滚到底部「书架实时预览」，选择「下载 → DSH-Go → MiuixReader-Dev-Preview → LiveShelfCard.kt」。文件是试验分支同名源码的同步副本。回书架后仍用开发版真实的标题、封面、书库和进度。
3. 让 AI 先启动 `reader-dev` 对应的限时同步，再改 [LiveShelfCard.kt](../app/src/main/kotlin/io/github/nagiska/miuixreader/ui/LiveShelfCard.kt)。切回开发版书架看效果，不用重装。点「关闭预览」就显示原编译版本；授权失效时需重新选择。

这一版实时接入普通书卡、最近阅读卡的内容布局。外层卡片、搜索、导入、编辑/删除确认、点书卡进入阅读页和进度保存仍由原应用执行。解释器只收到布局所需的文字、进度值和状态，不接触书库、书文件路径或导航接口。语法、入口或运行错误时回退到原编译的书卡。阅读页没有接入实时预览；改变原生接入点或不受支持的 Kotlin 仍需走新构建。

## 检查

CI 仅在 `prototype/reader-dev-live-preview` 分支构建这个独立包。核对普通包和开发包 ID、解释器依赖、书卡源码资产与权限；不使用正式签名，不打 Release。普通构建仍然照旧。开发构建用 GitHub runner 的调试签名，跨不同构建不保证能直接覆盖安装；不要为更新而卸载存有测试数据的版本。
