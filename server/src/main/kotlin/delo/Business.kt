package delo

import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

data class Credentials(val email: String = "", val password: String = "")
data class Session(val token: String, val email: String)
data class Deal(val id: Long = 0, val name: String = "", val amount: Long = 0,
                val due: String = "", val stage: String = "NEW", val note: String = "")
data class Question(val text: String = "")
data class Turn(val question: String, val answer: String)
class Problem(val status: Int, message: String) : RuntimeException(message)
fun checkInput(ok: Boolean, hint: String) { if (!ok) throw Problem(400, hint) }
val zone: ZoneId = ZoneId.of("Europe/Moscow")
fun Deal.valid(): Deal {
    checkInput(name.trim().length in 1..100, "Название должно содержать от 1 до 100 символов")
    checkInput(amount in 1..999_999_999L, "Укажите целую сумму от 1 до 999 999 999 ₽")
    checkInput(stage in setOf("NEW","TALK","WON","LOST"), "Неизвестный этап")
    checkInput(note.length <= 500, "Заметка длиннее 500 символов")
    checkInput(runCatching { LocalDate.parse(due).year in 2000..2100 }.getOrDefault(false),
        "Укажите существующую дату с 2000 по 2100 год")
    return copy(name = name.trim(), note = note.trim())
}
fun money(n: Long) = String.format(Locale.US, "%,d", n).replace(',', ' ') + " ₽"
private fun Deal.line() = name + " · " + money(amount) + " · " +
    LocalDate.parse(due).format(DateTimeFormatter.ofPattern("dd.MM.yyyy"))
private fun report(title: String, rows: List<Deal>): String {
    if (rows.isEmpty()) return "$title — сделок нет."
    return "$title — ${rows.size} на ${money(rows.sumOf { it.amount })}.\n" +
        rows.take(5).joinToString("\n") { it.line() } +
        if (rows.size > 5) "\nЕщё ${rows.size - 5} в разделе «Сделки»." else ""
}
fun answer(raw: String, deals: List<Deal>, today: LocalDate = LocalDate.now(zone)): String {
    val q = raw.trim().lowercase().replace('ё','е')
    val open = deals.filter { it.stage == "NEW" || it.stage == "TALK" }
        .sortedWith(compareBy<Deal> { it.due }.thenByDescending { it.amount })
    val won = deals.filter { it.stage == "WON" }
    val late = open.filter { it.due < today.toString() }
    return when {
        q.startsWith("найди ") || q.startsWith("найти ") -> {
            val key = q.substringAfter(' ').trim()
            report("Поиск «$key»", deals.filter {
                (it.name + " " + it.note).lowercase().replace('ё','е').contains(key)
            })
        }
        "просроч" in q || "опозд" in q -> report("Просрочено", late)
        "сегодня" in q -> report("Контакты на сегодня", open.filter { it.due == today.toString() })
        "завтра" in q -> report("Контакты на завтра", open.filter { it.due == today.plusDays(1).toString() })
        "крупн" in q || "топ" in q -> report("Три крупнейшие открытые сделки",
            open.sortedByDescending { it.amount }.take(3))
        "выигр" in q || "продаж" in q -> report("Выиграно за всё время", won)
        "потер" in q || "проигр" in q -> report("Потеряно", deals.filter { it.stage == "LOST" })
        "открыт" in q || "в работе" in q -> report("В работе", open)
        "свод" in q || "итог" in q || "сколько" in q ->
            "В работе — ${open.size} на ${money(open.sumOf { it.amount })}.\n" +
            "Выиграно — ${won.size} на ${money(won.sumOf { it.amount })}.\n" +
            "Просрочено — ${late.size}. Сроки указаны по Москве."
        else -> "Спросите «Что сегодня?», «Что завтра?», «Что просрочено?», «Крупные сделки», " +
            "«Сводка», «Выиграно», «Потеряно», «В работе» или «Найди Вектор»."
    }
}
