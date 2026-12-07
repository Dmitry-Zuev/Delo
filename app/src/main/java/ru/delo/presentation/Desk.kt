package ru.delo.presentation

import android.content.SharedPreferences
import androidx.compose.runtime.*
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.google.gson.JsonParser
import kotlinx.coroutines.*
import retrofit2.HttpException
import ru.delo.domain.*

enum class Page { SIGN_IN, SIGN_UP, DEALS, EDIT, CHAT, PROFILE }
class Desk(private val repo: Repository, private val prefs: SharedPreferences) : ViewModel() {
    var page by mutableStateOf(Page.SIGN_IN)
    var email by mutableStateOf("")
    var dark by mutableStateOf(prefs.getBoolean("dark", false))
    var items by mutableStateOf(listOf<Deal>())
    var results by mutableStateOf(listOf<Deal>())
    var turns by mutableStateOf(listOf<Turn>())
    var ids by mutableStateOf(listOf<Long>())
    var query by mutableStateOf("")
    var draft by mutableStateOf("")
    var current by mutableStateOf(Deal())
    var error by mutableStateOf("")
    var busy by mutableStateOf(false)
    var searching by mutableStateOf(false)
    private var searchJob: Job? = null
    private fun remember(list: List<Long>) {
        ids = list
        prefs.edit().putString("recent:$email", list.joinToString(",")).apply()
    }
    fun theme(value: Boolean) {
        dark = value
        prefs.edit().putBoolean("dark",value).apply()
    }
    private fun reset() {
        searchJob?.cancel()
        page = Page.SIGN_IN
        email = ""; items = emptyList(); results = emptyList(); ids = emptyList()
        turns = emptyList(); query = ""; draft = ""; current = Deal(); searching = false
    }
    private fun failed(e: Exception) {
        if (e is CancellationException) throw e
        error = if (e is HttpException) {
            if (e.code() == 401 && email.isNotEmpty()) reset()
            runCatching {
                JsonParser.parseString(e.response()?.errorBody()?.string()).asJsonObject["error"].asString
            }.getOrDefault("Сервер отклонил запрос")
        } else "Не удалось связаться с сервером. Проверьте подключение."
    }
    private fun launch(block: suspend () -> Unit) {
        if (busy) return
        busy = true
        error = ""
        viewModelScope.launch {
            try { block() } catch (e: Exception) { failed(e) } finally { busy = false }
        }
    }
    fun auth(mail: String, pass: String) = launch {
        email = repo.login(mail,pass,page == Page.SIGN_UP).email
        ids = prefs.getString("recent:$email","").orEmpty().split(",").mapNotNull { it.toLongOrNull() }
        page = Page.DEALS
        items = repo.deals("")
    }
    fun logout() = launch {
        try { repo.logout() } finally { reset() }
    }
    fun navigate(to: Page) {
        if (busy) return
        searchJob?.cancel()
        searching = false
        page = to
        error = ""
        if (to == Page.CHAT) launch { turns = repo.chat() }
        if (to == Page.DEALS) search(query, true)
    }
    fun edit(deal: Deal, fromSearch: Boolean = false) {
        if (busy) return
        if (fromSearch) remember(recent(ids,deal.id))
        current = deal
        navigate(Page.EDIT)
    }
    fun clearHistory() = remember(emptyList())
    fun search(text: String, now: Boolean = false) {
        query = text.take(120)
        searchJob?.cancel()
        val key = query
        error = ""
        searching = true
        searchJob = viewModelScope.launch {
            try {
                if (!now && key.isNotBlank()) delay(300)
                val found = repo.deals(key)
                ensureActive()
                if (key.isBlank()) items = found else results = found
            } catch (e: Exception) { failed(e) }
            finally { if (isActive) searching = false }
        }
    }
    fun commit(value: Deal, delete: Boolean = false) = launch {
        if (delete) {
            repo.remove(value.id)
            remember(ids - value.id)
            items = items.filterNot { it.id == value.id }
        } else {
            val saved = repo.save(value)
            items = (items.filterNot { it.id == saved.id } + saved).sortedBy { it.due }
        }
        page = Page.DEALS
        search("",true)
    }
    fun send(text: String) = launch {
        val turn = repo.ask(text.trim())
        turns = (turns + turn).takeLast(50)
        draft = ""
    }
}
