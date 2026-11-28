# MiuixReader 书架实时预览试点

这是独立试验 APK，不覆盖正式版或普通调试版。只画一个带三本演示书的搜索页，不读取书库或书籍文件，不需要联网、ADB、Root 或存储管理权限。

## 手机上怎么试

1. 等试验分支的 [Bookshelf Preview Actions](https://github.com/nagiska/miuixreader/actions/workflows/bookshelf-preview.yml) 通过，下载该次运行的 `bookshelf-preview-debug`，解压并安装其中的 APK（需要 Android 13 及以上）。启动「MiuixReader 书架预览」。
2. 在「按书名或作者」示例里，先看搜索框提示，再点「试搜作者『林岚』」：应找到 2 本。
3. 切到「只搜书名」示例，提示应变成「只搜书名」。再次点同一个试搜按钮：应找到 0 本；搜索「星河」仍应找到 1 本。这两个示例加载的是不同的 Kotlin 源码，不是两张截图。
4. 试自动刷新时，把 `src/main/assets/ShelfSearch.kt` 放进手机的下载目录。在试验 App 内点「选择实时预览文件」，选中这一个文件。让 AI **就地修改同一个文件**（不要另存副本），例如改提示和 `matchesShelfBook` 的条件。预览在前台时每 700 毫秒读取一次，切回 App 也会立即重新读取；无需点预览更新按钮或重装。页面的计数只说明有不同的源码被读入。语法有错时会显示提示；如果之前有能解析的版本，会保留上一版画面。重新载入源码可能清空输入，试搜按钮可以再次验证。

## 本试点能证明什么

- 搜索框、按钮、文本和书卡是真正的 Miuix 组件，通过少量显式绑定交给 [Fast Compose 0.3.0](https://github.com/fast-compose/fast-compose/blob/v0.3.0/docs/LIBRARY.md) 渲染。它在运行时解释支持的 Kotlin 片段，包括本示例的输入事件、文案和匹配条件。
- 只监视用户明确选择的文本文件，最大 16 KiB，不取得整个下载目录的权限。切后台停止轮询，不存书库状态；关闭 App 后可重新选择文件。
- 这不是整个 MiuixReader 的 Kotlin 热更新。需要新原生绑定、读取真实书库或更改阅读功能时，要正常改项目并构建。也不保证任意 Kotlin 代码或任意组件都能解释。
- 启用试点仅用于该分支的 GitHub Actions（`-PbookshelfPreview=true`）；其余构建不加载该模块。CI 检查两个实际 Kotlin 片段的匹配结果、源码读入边界、Lint 与安装包构建。上传前还会检查 APK 的独立包名及最终合并的权限，确保没有联网或广泛的共享文件读取权限。实际渲染、文本输入、点击回调和手机刷新速度仍要跑真机验收。
