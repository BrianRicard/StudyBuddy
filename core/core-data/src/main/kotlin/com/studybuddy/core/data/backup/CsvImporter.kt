package com.studybuddy.core.data.backup

import com.studybuddy.core.common.constants.AppConstants
import com.studybuddy.core.common.extensions.normalizedSpelling
import com.studybuddy.core.common.locale.SupportedLocale
import com.studybuddy.core.data.db.StudyBuddyDatabase
import com.studybuddy.core.data.db.entity.DicteeListEntity
import com.studybuddy.core.data.db.entity.DicteeWordEntity
import com.studybuddy.core.data.mapper.isRetired
import java.util.UUID
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.datetime.Clock

/**
 * Imports dictée word lists from CSV format.
 *
 * Expected CSV format (with header):
 * ```
 * List,Language,Word,Mastered,Attempts,Correct Count
 * Les Animaux,fr,chat,false,3,1
 * Les Animaux,fr,maison,true,8,8
 * Week 2,en,red,false,0,0
 * ```
 *
 * If `Mastered`, `Attempts`, and `Correct Count` columns are missing,
 * words are imported with default values (not mastered, 0 attempts).
 * Minimal format (just list + words):
 * ```
 * List,Language,Word
 * Les Animaux,fr,chat
 * ```
 */
@Singleton
class CsvImporter @Inject constructor(private val database: StudyBuddyDatabase) {

    /**
     * Parses CSV content and inserts lists and words into the database.
     *
     * @return the number of words imported
     */
    suspend fun importWordLists(
        csvContent: String,
        profileId: String,
    ): Int {
        val lines = csvContent.lines()
            .map { it.trim() }
            .filter { it.isNotBlank() }

        if (lines.size < 2) return 0

        val rows = lines.drop(1).map { parseCsvLine(it) }
        val now = Clock.System.now().toEpochMilliseconds()

        // Group words by case-insensitive (list title, language) so casing differences merge cleanly
        val listsMap = linkedMapOf<Pair<String, String>, ListBucket>()
        for (row in rows) {
            if (row.size < 3) continue
            val listTitle = row[0].trim()
            val language = SupportedLocale.normalizedTag(row[1])
            val word = row[2].trim()
            if (listTitle.isBlank() || word.isBlank()) continue
            if (word.length > AppConstants.MAX_WORD_LENGTH) continue

            val mastered = row.getOrNull(3)?.toBooleanStrictOrNull() ?: false
            val attempts = row.getOrNull(4)?.toIntOrNull() ?: 0
            val correctCount = row.getOrNull(5)?.toIntOrNull() ?: 0

            val normalizedKey = Pair(listTitle.lowercase(), language.lowercase())
            listsMap.getOrPut(normalizedKey) {
                ListBucket(displayTitle = listTitle, displayLanguage = language)
            }.words.add(ParsedWord(word, mastered, attempts, correctCount))
        }

        val dao = database.dicteeDao()
        val existingListsByKey = dao.getAllLists()
            .filter { it.profileId == profileId && !it.isRetired }
            .associateBy {
                Pair(it.title.trim().lowercase(), SupportedLocale.normalizedTag(it.language).lowercase())
            }
        val existingWordsByListId = dao.getAllWords()
            .groupBy { it.listId }
            .mapValues { (_, listWords) ->
                listWords.map { it.word.normalizedSpelling() }.toMutableSet()
            }

        var importedCount = 0

        for ((normalizedKey, bucket) in listsMap) {
            val existingList = existingListsByKey[normalizedKey]

            val listId = if (existingList != null) {
                dao.updateList(existingList.copy(updatedAt = now))
                existingList.id
            } else {
                val newId = UUID.randomUUID().toString()
                dao.insertList(
                    DicteeListEntity(
                        id = newId,
                        profileId = profileId,
                        title = bucket.displayTitle,
                        language = bucket.displayLanguage,
                        createdAt = now,
                        updatedAt = now,
                    ),
                )
                newId
            }

            val seenWords = existingWordsByListId[listId] ?: mutableSetOf()
            for (parsedWord in bucket.words) {
                val normalizedWord = parsedWord.word.normalizedSpelling()
                if (normalizedWord in seenWords) continue
                seenWords.add(normalizedWord)
                dao.insertWord(
                    DicteeWordEntity(
                        id = UUID.randomUUID().toString(),
                        listId = listId,
                        word = parsedWord.word,
                        mastered = parsedWord.mastered,
                        attempts = parsedWord.attempts,
                        correctCount = parsedWord.correctCount,
                    ),
                )
                importedCount++
            }
        }

        return importedCount
    }
}

private data class ListBucket(
    val displayTitle: String,
    val displayLanguage: String,
    val words: MutableList<ParsedWord> = mutableListOf(),
)

private data class ParsedWord(
    val word: String,
    val mastered: Boolean,
    val attempts: Int,
    val correctCount: Int,
)

/**
 * Parses a single CSV line respecting quoted fields.
 */
internal fun parseCsvLine(line: String): List<String> {
    val fields = mutableListOf<String>()
    val current = StringBuilder()
    var inQuotes = false
    var i = 0

    while (i < line.length) {
        val c = line[i]
        when {
            c == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                current.append('"')
                i += 2
            }
            c == '"' -> {
                inQuotes = !inQuotes
                i++
            }
            c == ',' && !inQuotes -> {
                fields.add(current.toString())
                current.clear()
                i++
            }
            else -> {
                current.append(c)
                i++
            }
        }
    }
    fields.add(current.toString())

    return fields
}
