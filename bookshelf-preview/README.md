# MiuixReader 共享书架预览

试验 App 只用三本演示书，有单独的包名，不覆盖正式版、普通调试版或第一版预览。

- 阅读器直接编译 [BookshelfSearch.kt](../app/src/main/kotlin/io/github/nagiska/miuixreader/ui/BookshelfSearch.kt)，其中有搜索规则和无结果时的 Miuix 界面。搜索仍按书名或作者匹配，不改变原有空格和大小写规则。
- GitHub Actions 构建时，将这同一个文件原样打进试验 APK，并在上传前逐字节比对。预览用 Fast Compose 解释它，只补了三个适配：原生 Miuix 文本、按钮和 Kotlin 的忽略大小写匹配。假书、输入框和试搜按钮只在预览里。

## 手机上怎么试

1. 在 [Bookshelf Preview Actions](https://github.com/nagiska/miuixreader/actions/workflows/bookshelf-preview.yml) 找到 `prototype/bookshelf-shared-preview` 的成功构建，下载 `bookshelf-preview-debug` 里的 APK。安装并打开「MiuixReader 共享预览」（Android 13 及以上）。
2. 点「试搜不存在的书」，应显示 0 本和「清空搜索」。点「清空搜索」，输入会清空，恢复 3 本。点「试搜作者『林岚』」仍应找到 2 本。
3. 试免重装时，点「选择共享源码」，选手机本地「下载 / DSH-Go / MiuixReader-Shared-Preview / BookshelfSearch.kt」。这是项目源码的同步副本，不是第二份手写规则。让 AI 改项目里的文件，再把内容同步到**已选中的同一个文件**；不用自己改代码或重装。不要点「恢复内置版」，那会停止监听。

预览在前台每 700 毫秒检查文件，切回来也会重新读取。重载可能清空输入；计数表示读到了不同版本，不等同于成功渲染。脚本语法不完整时会保留上一版可解析画面；文件授权失效时请重新选择。试验 App 不联网、不读真实书库，也没有全盘读取权限。

只有共享文件中解释器支持的写法可以这样更新。正式 App 仍然要走 GitHub Actions 构建和安装；完整书架、数据库、阅读器和新组件接法不在这次热预览范围内。
