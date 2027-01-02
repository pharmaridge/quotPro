// AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.util

data class PageSlice<T>(
    val items: List<T>,
    val currentPage: Int,
    val totalPages: Int,
    val totalItems: Int,
    val startIndex: Int,
    val endIndex: Int
)

fun <T> paginateItems(items: List<T>, requestedPage: Int, pageSize: Int = 10): PageSlice<T> {
    val safeSize = pageSize.coerceAtLeast(1)
    val total = items.size
    if (total == 0) {
        return PageSlice(
            items = emptyList(),
            currentPage = 1,
            totalPages = 1,
            totalItems = 0,
            startIndex = 0,
            endIndex = 0
        )
    }
    val totalPages = ((total - 1) / safeSize) + 1
    val safePage = requestedPage.coerceIn(1, totalPages)
    val fromIdx = (safePage - 1) * safeSize
    val toIdx = minOf(fromIdx + safeSize, total)
    return PageSlice(
        items = items.subList(fromIdx, toIdx),
        currentPage = safePage,
        totalPages = totalPages,
        totalItems = total,
        startIndex = fromIdx + 1,
        endIndex = toIdx
    )
}
