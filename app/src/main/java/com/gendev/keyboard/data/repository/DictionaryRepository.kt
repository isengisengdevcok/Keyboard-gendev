package com.gendev.keyboard.data.repository

import android.content.Context
import com.gendev.keyboard.data.db.GendevDatabase
import com.gendev.keyboard.data.db.UserWordDao
import com.gendev.keyboard.data.db.UserWordEntry
import com.gendev.keyboard.model.KeyboardLanguage
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch
import java.io.BufferedReader
import java.io.InputStreamReader
import java.util.concurrent.ConcurrentHashMap

class DictionaryRepository private constructor(
    private val appContext: Context,
    private val userWordDao: UserWordDao
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val spellEngine = SpellEngine()

    private val baseDictionaries = ConcurrentHashMap<KeyboardLanguage, Map<String, Int>>()
    private val userCaches = ConcurrentHashMap<KeyboardLanguage, Map<String, Int>>()

    @Volatile
    private var initialized = false

    val allUserWords: Flow<List<UserWordEntry>> = userWordDao.observeAll()

    init {
        ensureLoaded()
        observeUserWords()
    }

    fun ensureLoaded() {
        if (initialized) return
        initialized = true
        scope.launch {
            baseDictionaries[KeyboardLanguage.INDONESIAN] = loadAssetDict("dict_id.txt")
            baseDictionaries[KeyboardLanguage.ENGLISH] = loadAssetDict("dict_en.txt")
        }
    }

    private fun observeUserWords() {
        scope.launch {
            userWordDao.observeAll().collect { entries ->
                val idMap = HashMap<String, Int>()
                val enMap = HashMap<String, Int>()
                for (entry in entries) {
                    when (KeyboardLanguage.fromCode(entry.language)) {
                        KeyboardLanguage.INDONESIAN -> idMap[entry.word] = entry.frequency
                        KeyboardLanguage.ENGLISH -> enMap[entry.word] = entry.frequency
                    }
                }
                userCaches[KeyboardLanguage.INDONESIAN] = idMap
                userCaches[KeyboardLanguage.ENGLISH] = enMap
            }
        }
    }

    private fun loadAssetDict(fileName: String): Map<String, Int> {
        val result = HashMap<String, Int>(1024)
        runCatching {
            appContext.assets.open(fileName).use { input ->
                BufferedReader(InputStreamReader(input)).useLines { lines ->
                    lines.forEach { raw ->
                        val line = raw.trim()
                        if (line.isNotEmpty() && !line.startsWith("#")) {
                            val parts = line.split(",")
                            val word = parts[0].trim().lowercase()
                            val freq = parts.getOrNull(1)?.trim()?.toIntOrNull() ?: 50
                            if (word.isNotEmpty()) {
                                val prev = result[word]
                                if (prev == null || freq > prev) {
                                    result[word] = freq
                                }
                            }
                        }
                    }
                }
            }
        }
        return result
    }

    fun getSuggestions(
        prefix: String,
        language: KeyboardLanguage,
        includeCorrections: Boolean
    ): List<WordSuggestion> {
        val base = baseDictionaries[language].orEmpty()
        val user = userCaches[language].orEmpty()
        return spellEngine.suggest(
            rawPrefix = prefix,
            baseWords = base,
            userWords = user,
            includeCorrections = includeCorrections,
            maxSuggestions = 3
        )
    }

    fun getAutoCorrection(word: String, language: KeyboardLanguage): String? {
        val base = baseDictionaries[language].orEmpty()
        val user = userCaches[language].orEmpty()
        return spellEngine.findAutoCorrection(
            rawWord = word,
            baseWords = base,
            userWords = user
        )
    }

    suspend fun learnWord(rawWord: String, language: KeyboardLanguage) {
        val clean = rawWord.trim().lowercase()
        if (clean.length !in 2..32) return
        if (!clean.all { it.isLetter() || it == '-' || it == '\'' }) return

        val existing = userWordDao.findWord(clean, language.code)
        val now = System.currentTimeMillis()
        if (existing != null) {
            userWordDao.incrementFrequency(existing.id, now)
        } else {
            userWordDao.insert(
                UserWordEntry(
                    word = clean,
                    language = language.code,
                    frequency = 1,
                    lastUsedAt = now
                )
            )
        }
    }

    suspend fun addCustomWord(word: String, language: KeyboardLanguage) {
        val clean = word.trim().lowercase()
        if (clean.length < 2) return
        val existing = userWordDao.findWord(clean, language.code)
        if (existing == null) {
            userWordDao.insert(
                UserWordEntry(
                    word = clean,
                    language = language.code,
                    frequency = 10,
                    lastUsedAt = System.currentTimeMillis()
                )
            )
        }
    }

    suspend fun deleteUserWord(id: Long) {
        userWordDao.deleteById(id)
    }

    suspend fun clearUserDictionary() {
        userWordDao.clearAll()
    }

    companion object {
        @Volatile
        private var INSTANCE: DictionaryRepository? = null

        fun getInstance(context: Context): DictionaryRepository {
            return INSTANCE ?: synchronized(this) {
                val db = GendevDatabase.getInstance(context)
                INSTANCE ?: DictionaryRepository(context.applicationContext, db.userWordDao())
                    .also { INSTANCE = it }
            }
        }
    }
}
