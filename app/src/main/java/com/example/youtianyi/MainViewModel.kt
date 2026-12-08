package com.example.youtianyi

import android.app.Application
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.youtianyi.data.Backup
import com.example.youtianyi.data.DiaryDatabase
import com.example.youtianyi.data.Entry
import com.example.youtianyi.data.Settings
import com.example.youtianyi.domain.Anniv
import com.example.youtianyi.domain.Dates
import com.example.youtianyi.domain.Holidays
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.net.URL

class MainViewModel(app: Application) : AndroidViewModel(app) {
    private val dao = DiaryDatabase.get(app).entryDao()
    private val settings = Settings(app)

    val entries: StateFlow<List<Entry>> = dao.observeAll().stateIn(
        viewModelScope, SharingStarted.WhileSubscribed(5000), emptyList()
    )

    private val _selectedDate = MutableStateFlow(Dates.today())
    val selectedDate: StateFlow<String> = _selectedDate.asStateFlow()

    private val _span = MutableStateFlow(settings.span)
    val span: StateFlow<Int> = _span.asStateFlow()

    private val _annivs = MutableStateFlow(settings.anniversaries())
    val annivs: StateFlow<Map<String, Anniv>> = _annivs.asStateFlow()

    private val _message = MutableStateFlow<String?>(null)
    val message: StateFlow<String?> = _message.asStateFlow()

    init {
        Holidays.install(settings.holidayJson)
    }

    fun consumeMessage() { _message.value = null }

    fun notify(text: String) { _message.value = text }

    fun selectDate(date: String) {
        if (Dates.year(date) < Dates.START_YEAR) {
            _message.value = "日记从 ${Dates.START_YEAR} 年开始"
            return
        }
        _selectedDate.value = date
    }

    fun setSpan(value: Int) {
        settings.span = value
        _span.value = value
    }

    suspend fun save(entry: Entry) {
        dao.save(entry.copy(updatedAt = System.currentTimeMillis()))
    }

    suspend fun find(date: String): Entry? = dao.find(date)

    fun addAnniv(name: String, month: Int, day: Int, year: Int) {
        val a = Anniv(name.ifBlank { "重要日子" }, month, day, year)
        val updated = _annivs.value.toMutableMap()
        updated[a.key] = a
        settings.saveAnniversaries(updated)
        _annivs.value = updated
    }

    fun removeAnniv(key: String) {
        val updated = _annivs.value.toMutableMap()
        updated.remove(key)
        settings.saveAnniversaries(updated)
        _annivs.value = updated
    }

    suspend fun clearAll() {
        dao.clear()
        settings.seeded = false
        _message.value = "已清空全部记录"
    }

    suspend fun seed() {
        val now = Dates.today()
        val y = Dates.year(now)
        val m = Dates.month(now)
        val d = Dates.day(now)
        val samples = listOf(
            "想做一个自己的日记 App，把每年的今天放在一起看。",
            "今天读完了《三体》，结尾还是让人发愣。",
            "看了《千与千寻》，还是会被那些光吸引。",
            "玩了一会儿《星露谷物语》，种田很治愈。",
            "和朋友聊了很久，关于时间怎么被记住。"
        )
        var index = 0
        for (year in (y - 4)..y) {
            if (year < Dates.START_YEAR || !Dates.validDate(year, m, d)) continue
            val date = Dates.make(year, m, d)
            if (dao.find(date)?.hasAny() == true) continue
            save(
                Entry(
                    date = date,
                    content = samples[index % samples.size],
                    mood = listOf("平静", "开心", "兴奋", "平静", "开心")[index % 5],
                    lucky = "今天天气很好",
                    doing = "整理生活里的小事",
                    watching = if (index % 2 == 0) "《三体》" else "《千与千寻》",
                    watchingFeeling = "值得记下来",
                    playing = if (index % 3 == 0) "《星露谷物语》" else "",
                    playingFeeling = "放松一下",
                    chatting = "和家人聊了近况",
                    updatedAt = System.currentTimeMillis()
                )
            )
            index++
        }
        settings.seeded = true
        _message.value = "已填充示例数据"
    }

    fun exportJsonText(): String = Backup.exportJson(entries.value, _annivs.value, _span.value)

    fun exportMarkdownText(): String = Backup.exportMarkdown(entries.value)

    suspend fun importText(raw: String, replace: Boolean): Int {
        val result = Backup.parseJson(raw)
        if (replace) {
            dao.clear()
            settings.saveAnniversaries(emptyMap())
            _annivs.value = emptyMap()
        }
        result.entries.forEach { dao.save(it.copy(updatedAt = it.updatedAt.takeIf { v -> v > 0 } ?: System.currentTimeMillis())) }
        if (replace) {
            settings.saveAnniversaries(result.annivs)
            _annivs.value = result.annivs
        } else {
            val merged = _annivs.value.toMutableMap()
            result.annivs.forEach { merged[it.key] = it.value }
            settings.saveAnniversaries(merged)
            _annivs.value = merged
        }
        result.span?.let { if (it in listOf(3, 5, 10, 20)) setSpan(it) }
        _message.value = if (replace) "已覆盖导入 ${result.entries.size} 条" else "已合并 ${result.entries.size} 条"
        return result.entries.size
    }

    fun holidayStatus(): String {
        val years = (Dates.START_YEAR..(Dates.START_YEAR + 20)).filter { Holidays.hasTable(it) }
        return if (settings.holidayJson.isBlank()) {
            "内置至 ${years.maxOrNull() ?: Dates.START_YEAR} 年；联网更新未配置"
        } else {
            "已更新至 ${years.maxOrNull() ?: Dates.START_YEAR} 年 · ${settings.holidayUpdatedAt}"
        }
    }

    suspend fun refreshHolidays(url: String): Int = withContext(Dispatchers.IO) {
        val text = URL(url).readText(Charsets.UTF_8)
        val count = Holidays.install(text)
        if (count > 0) {
            settings.holidayJson = text
            settings.holidayUpdatedAt = java.time.Instant.now().toString()
        }
        count
    }

    fun launch(block: suspend () -> Unit) = viewModelScope.launch { block() }
}
