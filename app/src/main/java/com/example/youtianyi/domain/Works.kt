package com.example.youtianyi.domain

data class WorkItem(
    val title: String,
    val type: String,
    val source: String,
    val date: String,
    val feeling: String
)

object Works {
    private val known = mapOf(
        "三体" to "书", "百年孤独" to "书", "活着" to "书", "人类简史" to "书",
        "千与千寻" to "电影", "星际穿越" to "电影", "肖申克的救赎" to "电影", "阿甘正传" to "电影",
        "漫长的季节" to "剧集", "繁花" to "剧集", "西部世界" to "剧集",
        "塞尔达传说" to "游戏", "塞尔达" to "游戏", "星露谷物语" to "游戏", "巫师3" to "游戏", "原神" to "游戏"
    )

    private val bracketRegex = Regex("《([^》]+)》")

    fun parse(text: String, fromPlaying: Boolean): List<String> {
        val bracketed = bracketRegex.findAll(text).map { it.groupValues[1].trim() }.filter { it.isNotBlank() }.toList()
        if (bracketed.isNotEmpty()) return bracketed
        return text.split(Regex("[、,，;；\n]+"))
            .map { it.trim().replace(Regex("^(在读|在看|在玩|读完|看完|通关)"), "").trim() }
            .filter { it.isNotBlank() && it.length <= 30 }
    }

    fun guessType(title: String, fromPlaying: Boolean): String {
        known[title]?.let { return it }
        if (title.contains("游戏") || title.contains("通关")) return "游戏"
        if (title.contains("电影") || title.contains("影")) return "电影"
        if (title.contains("剧") || title.contains("集")) return "剧集"
        if (title.contains("书") || title.contains("小说")) return "书"
        return if (fromPlaying) "游戏" else "其他"
    }

    fun buildLibrary(entries: List<com.example.youtianyi.data.Entry>): List<WorkItem> {
        val result = mutableListOf<WorkItem>()
        for (e in entries) {
            if (e.watching.isNotBlank()) {
                parse(e.watching, false).forEach {
                    result.add(WorkItem(it, guessType(it, false), "看", e.date, e.watchingFeeling))
                }
            }
            if (e.playing.isNotBlank()) {
                parse(e.playing, true).forEach {
                    result.add(WorkItem(it, guessType(it, true), "玩", e.date, e.playingFeeling))
                }
            }
        }
        return result
    }
}
