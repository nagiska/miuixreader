// This fixture is interpreted by the preview, not compiled into the reader.
// The Shelf* components are backed by native Miuix controls in the preview APK.

data class DemoBook(val title: String, val author: String)

fun matchesShelfBook(title: String, author: String, query: String): Boolean {
    val needle = query.trim().lowercase()
    return needle.isBlank() || title.lowercase().contains(needle) || author.lowercase().contains(needle)
}

@Composable
fun ShelfSearchPreview() {
    val books = listOf(
        DemoBook("浮光之城", "林岚"),
        DemoBook("纸上星河", "陈弦"),
        DemoBook("山间来信", "林岚"),
    )
    var query by remember { mutableStateOf("") }
    val results = books.filter { book -> matchesShelfBook(book.title, book.author, query) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ShelfField(value = query, hint = "搜索书名或作者", onValueChange = { query = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShelfAction("试搜作者「林岚」") { query = "林岚" }
            ShelfAction("清空") { query = "" }
        }
        ShelfStatus("找到 ${results.size} 本")
        if (results.isEmpty()) ShelfStatus("没有匹配的书")
        for (book in results) ShelfBook(title = book.title, author = book.author)
    }
}
