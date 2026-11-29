// Only fake data and demo controls live here. Search and the empty panel come from the reader's code.
data class DemoBook(val title: String, val author: String)

@Composable
fun SharedBookshelfPreview() {
    val books = listOf(
        DemoBook("浮光之城", "林岚"),
        DemoBook("纸上星河", "陈弦"),
        DemoBook("山间来信", "林岚"),
    )
    var query by remember { mutableStateOf("") }
    val normalized = normalizeBookshelfQuery(query)
    val results = books.filter { book -> matchesBookshelfSearch(book.title, book.author, normalized) }

    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
        ShelfField(value = query, hint = "搜索书名或作者", onValueChange = { query = it })
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            ShelfAction("试搜作者「林岚」") { query = "林岚" }
            ShelfAction("试搜不存在的书") { query = "不存在" }
        }
        ShelfStatus("找到 ${results.size} 本")
        if (results.isEmpty()) {
            BookshelfSearchEmpty(
                message = "没有匹配的书籍",
                clearLabel = "清空搜索",
                contentColor = Color.Unspecified,
                modifier = Modifier.fillMaxWidth(),
                onClear = { query = "" },
            )
        }
        for (book in results) ShelfBook(title = book.title, author = book.author)
    }
}
