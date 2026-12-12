package com.studybuddy.core.data.repository

import com.studybuddy.core.data.db.dao.ReadingDao
import com.studybuddy.core.data.db.entity.ReadingPassageEntity
import com.studybuddy.core.data.db.entity.ReadingQuestionEntity
import com.studybuddy.core.data.db.entity.ReadingResultEntity
import com.studybuddy.core.data.network.ReadingContentLoader
import com.studybuddy.core.domain.model.ReadingDictionaryEntry
import com.studybuddy.core.domain.model.ReadingPassage
import com.studybuddy.core.domain.model.ReadingQuestion
import com.studybuddy.core.domain.model.ReadingQuestionType
import com.studybuddy.core.domain.model.ReadingResult
import com.studybuddy.core.domain.model.ReadingTheme
import com.studybuddy.core.domain.repository.ActiveProfileProvider
import com.studybuddy.core.domain.repository.ReadingRepository
import javax.inject.Inject
import javax.inject.Singleton
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.map
import kotlinx.serialization.builtins.ListSerializer
import kotlinx.serialization.builtins.serializer
import kotlinx.serialization.json.Json

private const val TIER_UNLOCK_COUNT = 3
private const val TIER_UNLOCK_ACCURACY = 0.7f

@Singleton
class LocalReadingRepository @Inject constructor(
    private val readingDao: ReadingDao,
    private val contentLoader: ReadingContentLoader,
    private val activeProfile: ActiveProfileProvider,
) : ReadingRepository {

    private val json = Json { ignoreUnknownKeys = true }
    private val dictionaryCache = mutableMapOf<String, List<ReadingDictionaryEntry>>()

    @OptIn(kotlinx.coroutines.ExperimentalCoroutinesApi::class)
    override fun getPassagesByLanguage(language: String): Flow<List<ReadingPassage>> =
        activeProfile.observeActiveProfileId().distinctUntilChanged().flatMapLatest { profileId ->
            readingDao.getPassagesByLanguage(language.uppercase(), profileId).map { rows ->
                rows.map { row ->
                    row.passage.toDomain(row.questions.sortedBy { it.questionIndex }, row.bestScore, row.bestTotal)
                }
            }
        }

    override suspend fun getPassageById(id: String): ReadingPassage? {
        val entity = readingDao.getPassageById(id) ?: return null
        val questions = readingDao.getQuestionsForPassage(id)
        val bestResult = readingDao.getBestResultForPassage(id, activeProfile.currentProfileId())
        return entity.toDomain(questions, bestResult?.score, bestResult?.totalQuestions)
    }

    override suspend fun saveResult(result: ReadingResult) {
        readingDao.insertResult(result.toEntity())
    }

    override suspend fun getBestResult(passageId: String): ReadingResult? =
        readingDao.getBestResultForPassage(passageId, activeProfile.currentProfileId())?.toDomain()

    override fun getAllResults(profileId: String): Flow<List<ReadingResult>> =
        readingDao.getAllResults(profileId).map { entities -> entities.map { it.toDomain() } }

    override suspend fun isNextTierUnlocked(
        currentTier: Int,
        language: String,
    ): Boolean = currentTier in 1..4

    override suspend fun loadContentIfNeeded(language: String) {
        val content = contentLoader.loadPassages(language)
        // The number of passages can stay the same when we fix a prompt or answer key.
        val cached = readingDao.getPassagesByLanguage(language.uppercase(), activeProfile.currentProfileId())
            .first()
            .associateBy { it.passage.id }

        val passageEntities = content.passages.map { passage ->
            ReadingPassageEntity(
                id = passage.id,
                language = passage.language,
                tier = passage.tier,
                theme = passage.theme,
                title = passage.title,
                passage = passage.passage,
                wordCount = passage.wordCount,
                source = passage.source,
                sourceAttribution = passage.sourceAttribution,
            )
        }
        val questionEntities = content.passages.flatMap { passage ->
            passage.questions.mapIndexed { index, question ->
                ReadingQuestionEntity(
                    id = "${passage.id}_q${index + 1}",
                    passageId = passage.id,
                    questionIndex = index,
                    type = question.type,
                    questionText = question.questionText,
                    options = question.options?.let { json.encodeToString(ListSerializer(String.serializer()), it) },
                    correctAnswer = question.correctAnswer,
                    explanation = question.explanation,
                    evidenceSentenceIndex = question.evidenceSentenceIndex,
                )
            }
        }
        val questionsByPassage = questionEntities.groupBy { it.passageId }
        val changed = passageEntities.filter { passage ->
            val row = cached[passage.id]
            row == null || row.passage != passage ||
                row.questions.sortedBy { it.questionIndex } != questionsByPassage[passage.id].orEmpty()
        }
        if (changed.isNotEmpty()) {
            // Replacing only changed bundled passages refreshes their questions, preserving scans and results.
            readingDao.insertPassagesWithQuestions(changed, changed.flatMap { questionsByPassage[it.id].orEmpty() })
        }
    }

    override fun getDictionaryEntries(language: String): List<ReadingDictionaryEntry> =
        dictionaryCache.getOrPut(language.lowercase()) {
            val dictionary = contentLoader.loadDictionary(language)
            dictionary.words.map { word ->
                ReadingDictionaryEntry(
                    word = word.word,
                    language = word.language,
                    definition = word.definition,
                    translations = word.translations,
                    passageIds = word.passageIds,
                )
            }
        }

    override suspend fun saveCustomPassage(passage: ReadingPassage) {
        readingDao.insertPassages(
            listOf(
                ReadingPassageEntity(
                    id = passage.id,
                    language = passage.language.uppercase(),
                    tier = passage.tier,
                    theme = passage.theme.name,
                    title = passage.title,
                    passage = passage.passage,
                    wordCount = passage.wordCount,
                    source = ReadingPassage.SOURCE_USER_SCAN,
                    sourceAttribution = passage.sourceAttribution,
                ),
            ),
        )
    }

    override suspend fun deleteCustomPassage(passageId: String) {
        readingDao.deleteCustomPassage(passageId)
    }

    override suspend fun sync() {
        // Cloud migration hook — no-op for local-first architecture
    }

    private fun ReadingPassageEntity.toDomain(
        questions: List<ReadingQuestionEntity>,
        bestScore: Int?,
        bestTotal: Int?,
    ): ReadingPassage = ReadingPassage(
        id = id,
        language = language,
        tier = tier,
        theme = ReadingTheme.entries.firstOrNull { it.name == theme } ?: ReadingTheme.ANIMALS,
        title = title,
        passage = passage,
        wordCount = wordCount,
        source = source,
        sourceAttribution = sourceAttribution,
        questions = questions.map { it.toDomain() },
        bestScore = bestScore,
        bestTotal = bestTotal,
    )

    private fun ReadingQuestionEntity.toDomain(): ReadingQuestion = ReadingQuestion(
        id = id,
        passageId = passageId,
        questionIndex = questionIndex,
        type = ReadingQuestionType.entries.firstOrNull { it.name == type }
            ?: ReadingQuestionType.MULTIPLE_CHOICE,
        questionText = questionText,
        options = options?.let {
            json.decodeFromString(
                ListSerializer(String.serializer()),
                it,
            )
        },
        correctAnswer = correctAnswer,
        explanation = explanation,
        evidenceSentenceIndex = evidenceSentenceIndex,
    )

    private fun ReadingResultEntity.toDomain(): ReadingResult = ReadingResult(
        profileId = checkNotNull(profileId),
        id = id,
        passageId = passageId,
        score = score,
        totalQuestions = totalQuestions,
        pointsEarned = pointsEarned,
        readingTimeMs = readingTimeMs,
        questionsTimeMs = questionsTimeMs,
        completedAt = completedAt,
        allCorrectFirstTry = allCorrectFirstTry,
    )

    private fun ReadingResult.toEntity(): ReadingResultEntity = ReadingResultEntity(
        profileId = profileId,
        passageId = passageId,
        score = score,
        totalQuestions = totalQuestions,
        pointsEarned = pointsEarned,
        readingTimeMs = readingTimeMs,
        questionsTimeMs = questionsTimeMs,
        completedAt = completedAt,
        allCorrectFirstTry = allCorrectFirstTry,
    )
}
