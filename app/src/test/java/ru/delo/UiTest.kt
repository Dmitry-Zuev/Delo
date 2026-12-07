package ru.delo

import android.content.Context
import android.graphics.Bitmap
import androidx.activity.ComponentActivity

import androidx.compose.ui.test.*
import androidx.compose.ui.test.junit4.createAndroidComposeRule
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode
import ru.delo.data.Remote
import ru.delo.domain.*
import ru.delo.presentation.*
import java.io.File

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "ru-rRU-w412dp-h892dp-xhdpi")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class UiTest {
    @get:Rule val ui = createAndroidComposeRule<ComponentActivity>()
    private fun shot(name: String) {
        ui.waitForIdle()
        val image = ui.runOnIdle {
            val view = ui.activity.window.decorView
            Bitmap.createBitmap(view.width, view.height, Bitmap.Config.ARGB_8888).also {
                view.draw(android.graphics.Canvas(it))
            }
        }
        val out = File("build/screens/$name.png")
        out.parentFile!!.mkdirs()
        out.outputStream().use { image.compress(Bitmap.CompressFormat.PNG,100,it) }
    }
    @Test fun russianKeyboardEntersCyrillicWithoutSystemLayout() {
        val vm = Desk(Remote(), ui.activity.getSharedPreferences("russian-input", Context.MODE_PRIVATE))
        ui.setContent { Delo(vm) }
        ui.runOnIdle { vm.email = "demo@example.org"; vm.page = Page.CHAT }
        ui.onNodeWithContentDescription("Русская клавиатура").performClick()
        ui.onNodeWithContentDescription("Переключить регистр").performClick()
        ui.onNodeWithText("Ё").performClick()
        ui.onNodeWithContentDescription("Переключить регистр").performClick()
        ui.onNodeWithText("ж").performClick()
        ui.onNodeWithText("Пробел").performClick()
        ui.onNodeWithContentDescription("Удалить символ").performClick()
        ui.onNodeWithText("?").performClick()
        ui.onNodeWithText("Готово").performClick()
        ui.runOnIdle { check(vm.draft == "Ёж?") }

        ui.onNodeWithContentDescription("Русская клавиатура").performClick()
        ui.onNodeWithText("а").performClick()
        ui.onNodeWithText("Отмена").performClick()
        ui.runOnIdle { check(vm.draft == "Ёж?") }
    }

    @Test fun screens() {
        val vm = Desk(Remote(),ui.activity.getSharedPreferences("test",Context.MODE_PRIVATE))
        val date = today()
        val rows = listOf(
            Deal(1,"Вектор",125000,date.minusDays(1).toString(),"TALK","Согласовать договор"),
            Deal(2,"Маяк",80000,date.toString(),"NEW","Отправить макет"),
            Deal(3,"Клён",65000,date.plusDays(1).toString(),"NEW"),
            Deal(4,"Сфера",47000,date.minusDays(4).toString(),"WON"),
            Deal(5,"Берег",30000,date.minusDays(3).toString(),"LOST"))
        ui.setContent { Delo(vm) }
        shot("login")
        ui.onNodeWithText("Зарегистрироваться").performClick()
        ui.onNodeWithText("Регистрация").assertExists()
        shot("register")
        ui.runOnIdle { vm.email = "demo@example.org"; vm.items = rows; vm.page = Page.DEALS }
        ui.onNodeWithText("270 000 ₽").assertExists()
        shot("deals")
        ui.onNodeWithContentDescription("Добавить сделку").performClick()
        shot("new")
        ui.runOnIdle { vm.page = Page.DEALS; vm.query = "век"; vm.results = listOf(rows.first()) }
        ui.onNodeWithContentDescription("Очистить").assertExists()
        shot("search")
        ui.onNodeWithText("Вектор").performClick()
        ui.runOnIdle { check(vm.ids == listOf(1L)) }
        shot("edit")
        ui.runOnIdle { vm.page = Page.DEALS; vm.query = "невозможно"; vm.results = emptyList() }
        ui.onNodeWithText("Ничего не найдено").assertExists()
        shot("empty")
        ui.runOnIdle { vm.error = "Не удалось связаться с сервером. Проверьте подключение." }
        ui.onNodeWithText("Обновить").assertExists()
        shot("error")
        ui.runOnIdle {
            vm.error = ""; vm.query = ""; vm.page = Page.CHAT
            vm.turns = listOf(Turn("Сводка","В работе — 3 на 270 000 ₽.\nВыиграно — 1 на 47 000 ₽.\nПросрочено — 1. Сроки указаны по Москве."),
                Turn("Что сегодня?","Контакты на сегодня — 1 на 80 000 ₽.\nМаяк · 80 000 ₽ · " +
                    date.format(java.time.format.DateTimeFormatter.ofPattern("dd.MM.yyyy"))))
        }
        shot("chat")
        ui.onNodeWithText("Профиль").performClick()
        shot("profile")
        ui.onNode(isToggleable()).performClick()
        ui.runOnIdle { check(vm.dark); vm.page = Page.DEALS }
        shot("dark")
        ui.runOnIdle { vm.theme(false); vm.clearHistory(); check(vm.ids.isEmpty()) }
    }
}

