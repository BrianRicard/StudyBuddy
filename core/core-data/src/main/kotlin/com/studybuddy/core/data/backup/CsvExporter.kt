package com.studybuddy.core.data.backup

import com.studybuddy.core.data.db.StudyBuddyDatabase
import com.studybuddy.core.data.mapper.isRetired
import com.studybuddy.core.data.mapper.toDomain
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
class CsvExporter @Inject constructor(private val database: StudyBuddyDatabase) {
    suspend fun exportWordLists(profileId: String): String {
        val lists = database.dicteeDao().getAllLists().filter { it.profileId == profileId && !it.isRetired }
        val allWords = database.dicteeDao().getAllWords()

        val sb = StringBuilder()
        sb.appendLine("List,Language,Word,Mastered,Attempts,Correct Count")

        lists.forEach { list ->
            val wordsInList = allWords.filter { it.listId == list.id }
            wordsInList.forEach { stored ->
                val word = stored.toDomain()
                sb.appendLine(
                    "${escapeCsv(list.title)},${list.language},${escapeCsv(word.word)}," +
                        "${word.mastered},${word.attempts},${word.correctCount}",
                )
            }
        }

        return sb.toString()
    }

    private fun escapeCsv(value: String): String =
        if (value.contains(",") || value.contains("\"") || value.contains("\n")) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }
}
