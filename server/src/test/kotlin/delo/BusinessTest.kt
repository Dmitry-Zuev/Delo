package delo

import java.time.LocalDate
import kotlin.test.*

class BusinessTest {
    private val date = LocalDate.of(2026,5,15)
    private val rows = listOf(
        Deal(1,"Вектор",125000,"2026-05-14","TALK","Договор"),
        Deal(2,"Маяк",80000,"2026-05-15","NEW","Макет"),
        Deal(3,"Сфера",47000,"2026-05-10","WON"),
        Deal(4,"Берег",30000,"2026-05-01","LOST"),
        Deal(5,"Клён",65000,"2026-05-16","NEW")
    )
    private fun ask(s: String) = answer(s,rows,date)
    @Test fun summary() {
        val s = ask("Сводка")
        assertContains(s,"3 на 270 000 ₽")
        assertContains(s,"1 на 47 000 ₽")
        assertContains(s,"Просрочено — 1")
    }
    @Test fun overdue() {
        val s = ask("Что просрочено?")
        assertContains(s,"Вектор")
        assertFalse(listOf("Сфера","Берег","Маяк").any { it in s })
    }
    @Test fun today() = assertContains(ask("Кому звонить сегодня?"),"Маяк")
    @Test fun tomorrow() = assertContains(ask("Завтра"),"Клён")
    @Test fun rank() {
        val s = ask("Крупные сделки")
        assertTrue(s.indexOf("Вектор") < s.indexOf("Маяк") && s.indexOf("Маяк") < s.indexOf("Клён"))
    }
    @Test fun note() = assertContains(ask("Найди ДОГОВОР"),"Вектор")
    @Test fun yo() = assertContains(ask("найди клен"),"Клён")
    @Test fun unknown() = assertContains(ask("Погода"),"Спросите")
    @Test fun empty() = assertContains(answer("Сегодня",emptyList(),date),"сделок нет")
    @Test fun negative() { assertFailsWith<Problem> { rows[0].copy(amount = -1).valid() } }
    @Test fun invalidDate() { assertFailsWith<Problem> { rows[0].copy(due = "2026-02-29").valid() } }
    @Test fun leapDay() { assertEquals("2028-02-29",rows[0].copy(due = "2028-02-29").valid().due) }
    @Test fun badStage() { assertFailsWith<Problem> { rows[0].copy(stage = "DONE").valid() } }
    @Test fun normalize() { assertEquals("a@b.ru",Credentials(" A@B.RU ","abc12345").normalized().email) }
    @Test fun shortPass() { assertFailsWith<Problem> { Credentials("a@b.ru","123").normalized() } }
}
