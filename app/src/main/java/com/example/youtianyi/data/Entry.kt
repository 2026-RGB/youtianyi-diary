package com.example.youtianyi.data

import androidx.room.ColumnInfo
import androidx.room.Entity
import androidx.room.PrimaryKey

@Entity(tableName = "entries")
data class Entry(
    @PrimaryKey
    @ColumnInfo(name = "date")
    val date: String,
    val content: String = "",
    val mood: String = "",
    val lucky: String = "",
    val doing: String = "",
    @ColumnInfo(name = "doing_feeling") val doingFeeling: String = "",
    val watching: String = "",
    @ColumnInfo(name = "watching_feeling") val watchingFeeling: String = "",
    val playing: String = "",
    @ColumnInfo(name = "playing_feeling") val playingFeeling: String = "",
    val chatting: String = "",
    @ColumnInfo(name = "chatting_feeling") val chattingFeeling: String = "",
    @ColumnInfo(name = "updated_at") val updatedAt: Long = 0L
) {
    fun hasAny(): Boolean = content.isNotBlank() || lucky.isNotBlank() || doing.isNotBlank() ||
        watching.isNotBlank() || playing.isNotBlank() || chatting.isNotBlank() || mood.isNotBlank()
}
