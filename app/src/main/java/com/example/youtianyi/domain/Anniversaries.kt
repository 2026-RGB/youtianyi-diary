package com.example.youtianyi.domain

data class Anniv(
    val name: String,
    val month: Int,
    val day: Int,
    val year: Int
) {
    val key: String get() = "%02d-%02d".format(month, day)
}

object AnniversaryText {
    private val regex = Regex("(.{1,20}?)纪念日")

    fun detect(text: String): String? {
        val m = regex.find(text) ?: return null
        var name = m.groupValues[1].trim()
        name = name.replace(Regex("^(今天是|今天是我们的|我们的|我们是|我们|是|今天)"), "").trim()
        return name.ifBlank { "重要日子" }
    }

    fun messagesFor(date: String, annivs: Map<String, Anniv>): List<String> {
        val md = date.substring(5)
        return listOfNotNull(annivs[md]?.let { "${it.name}纪念日" })
    }
}
