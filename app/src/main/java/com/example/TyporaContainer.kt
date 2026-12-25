package com.example

import android.content.Context
import com.example.data.db.TyporaDatabase
import com.example.data.prefs.TyporaPreferences
import com.example.data.repo.TyporaRepository
import com.example.ime.SuggestionEngine
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.launch

class TyporaContainer(context: Context) {
    private val appContext = context.applicationContext
    val database: TyporaDatabase = TyporaDatabase.getInstance(appContext)
    val preferences: TyporaPreferences = TyporaPreferences(appContext)
    val repository: TyporaRepository = TyporaRepository(appContext, database, preferences)
    val suggestionEngine: SuggestionEngine = SuggestionEngine()
    val appScope: CoroutineScope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    init {
        appScope.launch {
            repository.initialize()
        }
    }
}
