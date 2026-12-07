package ru.delo.domain

data class Deal(val id: Long = 0, val name: String = "", val amount: Long = 0,
    val due: String = "", val stage: String = "NEW", val note: String = "") {
    val active get() = stage == "NEW" || stage == "TALK"
}
data class Turn(val question: String, val answer: String)
data class Account(val email: String, val token: String)
interface Repository {
    suspend fun login(email: String, password: String, register: Boolean): Account
    suspend fun logout()
    suspend fun deals(query: String): List<Deal>
    suspend fun save(d: Deal): Deal
    suspend fun remove(id: Long)
    suspend fun chat(): List<Turn>
    suspend fun ask(text: String): Turn
}
fun recent(ids: List<Long>, id: Long) = (listOf(id) + ids.filter { it != id }).take(10)
