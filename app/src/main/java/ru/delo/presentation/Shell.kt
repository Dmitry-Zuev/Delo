package ru.delo.presentation

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.*
import androidx.compose.foundation.shape.*
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.*
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.*
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.*
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.*
import ru.delo.domain.*
import java.time.*
import java.time.format.DateTimeFormatter
import java.util.Locale

val forest = Color(0xFF133D36)
val lime = Color(0xFFCDF68B)
val cardShape = RoundedCornerShape(20.dp)
val stages = mapOf("NEW" to "Новая", "TALK" to "Переговоры", "WON" to "Выиграна", "LOST" to "Потеряна")
fun money(n: Long) = String.format(Locale.US,"%,d",n).replace(',', ' ') + " ₽"
fun today(): LocalDate = LocalDate.now(ZoneId.of("Europe/Moscow"))
fun dateLabel(iso: String): String {
    val date = LocalDate.parse(iso)
    return when (date) {
        today() -> "Сегодня"
        today().plusDays(1) -> "Завтра"
        else -> date.format(DateTimeFormatter.ofPattern("d MMM yyyy",Locale("ru")))
    }
}
@Composable fun Head(title: String) {
    Text(title, fontSize = 30.sp, lineHeight = 36.sp, fontWeight = FontWeight.Bold,
        letterSpacing = (-0.9).sp)
}
@Composable fun Small(s: String) {
    Text(s,style = MaterialTheme.typography.bodyMedium,
        color = MaterialTheme.colorScheme.onSurfaceVariant)
}
@Composable fun Alert(text: String, retry: (() -> Unit)? = null) {
    if (text.isNotBlank()) Surface(shape = cardShape,
        color = MaterialTheme.colorScheme.errorContainer) {
        Column(Modifier.fillMaxWidth().padding(15.dp)) {
            Text(text)
            if (retry != null) TextButton(onClick = retry) { Text("Обновить") }
        }
    }
}
@Composable fun Primary(text: String, enabled: Boolean = true, click: () -> Unit) {
    Button(onClick = click,enabled = enabled,modifier = Modifier.fillMaxWidth().height(54.dp),
        shape = RoundedCornerShape(16.dp)) { Text(text,fontSize = 16.sp) }
}
@Composable fun Delo(vm: Desk) {
    val light = lightColorScheme(primary = forest, background = Color(0xFFF3F5F1),
        surface = Color.White, surfaceContainer = Color.White,
        secondaryContainer = lime, onSecondaryContainer = forest,
        onSurface = Color(0xFF172D28), onBackground = Color(0xFF172D28),
        onSurfaceVariant = Color(0xFF546660), outline = Color(0xFF84958C))
    val dark = darkColorScheme(primary = lime, onPrimary = forest,
        background = Color(0xFF101B19), surface = Color(0xFF1D2D29),
        surfaceContainer = Color(0xFF1D2D29), secondaryContainer = forest,
        onSecondaryContainer = lime, onSurfaceVariant = Color(0xFFB6C7C0))
    MaterialTheme(colorScheme = if (vm.dark) dark else light) {
        val tabs = listOf(Triple(Page.DEALS,"Сделки",Icons.Default.List),
            Triple(Page.CHAT,"Помощник",Icons.Default.Email),
            Triple(Page.PROFILE,"Профиль",Icons.Default.Person))
        BackHandler(vm.page !in listOf(Page.DEALS,Page.SIGN_IN) || vm.busy) {
            vm.navigate(if (vm.email.isBlank()) Page.SIGN_IN else Page.DEALS)
        }
        Scaffold(Modifier.fillMaxSize().imePadding(), bottomBar = {
            if (tabs.any { it.first == vm.page }) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                    tabs.forEach { (p,title,icon) ->
                        NavigationBarItem(vm.page == p, { vm.navigate(p) },
                            { Icon(icon,null) }, label = { Text(title) }, enabled = !vm.busy)
                    }
                }
            }
        }) { inset ->
            Column(Modifier.fillMaxSize().padding(inset).padding(horizontal = 20.dp)) {
                if (vm.busy) LinearProgressIndicator(Modifier.fillMaxWidth())
                when (vm.page) {
                    Page.SIGN_IN,Page.SIGN_UP -> Auth(vm)
                    Page.DEALS -> Deals(vm)
                    Page.EDIT -> Editor(vm)
                    Page.CHAT -> Chat(vm)
                    Page.PROFILE -> Profile(vm)
                }
            }
        }
    }
}
@Composable fun Auth(vm: Desk) {
    val create = vm.page == Page.SIGN_UP
    var mail by rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var again by remember { mutableStateOf("") }
    Column(Modifier.fillMaxSize().verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(15.dp,Alignment.CenterVertically)) {
        Surface(color = forest,shape = RoundedCornerShape(26.dp)) {
            Column(Modifier.fillMaxWidth().padding(24.dp)) {
                Text("Дело",color = lime,fontSize = 38.sp,fontWeight = FontWeight.Bold)
                Spacer(Modifier.height(30.dp))
                Text("Сделки и сроки\nв одном диалоге",fontSize = 23.sp,
                    lineHeight = 28.sp,color = Color.White)
            }
        }
        Head(if (create) "Регистрация" else "Вход")
        OutlinedTextField(mail,{ mail = it },Modifier.fillMaxWidth(),singleLine = true,
            label = { Text("Электронная почта") },keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email))
        OutlinedTextField(password,{ password = it },Modifier.fillMaxWidth(),singleLine = true,
            label = { Text("Пароль") },visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
        if (create) {
            Small("От 8 до 128 символов")
            OutlinedTextField(again,{ again = it },Modifier.fillMaxWidth(),singleLine = true,
                label = { Text("Повторите пароль") },visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password))
        }
        Alert(vm.error)
        Primary(if (create) "Создать аккаунт" else "Войти", !vm.busy) {
            when {
                mail.isBlank() || password.isBlank() -> vm.error = "Укажите почту и пароль"
                create && password != again -> vm.error = "Пароли не совпадают"
                else -> vm.auth(mail,password)
            }
        }
        TextButton({ password = ""; again = ""
            vm.navigate(if (create) Page.SIGN_IN else Page.SIGN_UP)
        },Modifier.fillMaxWidth(),enabled = !vm.busy) {
            Text(if (create) "Уже есть аккаунт? Войти" else "Зарегистрироваться")
        }
    }
}
@Composable fun Profile(vm: Desk) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(vertical = 24.dp),
        verticalArrangement = Arrangement.spacedBy(18.dp)) {
        Head("Профиль")
        Surface(shape = cardShape) {
            Column(Modifier.fillMaxWidth().padding(20.dp),verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Small("Аккаунт")
                Text(vm.email,fontWeight = FontWeight.Bold)
                HorizontalDivider()
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text("Тёмная тема",Modifier.weight(1f))
                    Switch(vm.dark,vm::theme)
                }
            }
        }
        Small("Сроки рассчитываются по московскому времени. Суммы указаны в целых рублях.")
        TextButton(onClick = vm::clearHistory, enabled = vm.ids.isNotEmpty()) { Text("Очистить историю") }
        OutlinedButton(onClick = vm::logout,modifier = Modifier.fillMaxWidth(),enabled = !vm.busy) { Text("Выйти") }
    }
}
