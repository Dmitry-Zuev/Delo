package ru.delo.presentation

import androidx.compose.foundation.clickable
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Shape
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextRange
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.TextFieldValue
import androidx.compose.ui.text.intl.LocaleList
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.DialogProperties

private val russianRows = listOf("йцукенгшщзх", "фывапролджэ", "ячсмитьбюъё")
private val punctuation = listOf(".", ",", "?", "!", "-", "«", "»")

@Composable
internal fun RussianTextField(
    value: String,
    onValueChange: (String) -> Unit,
    modifier: Modifier = Modifier,
    limit: Int = Int.MAX_VALUE,
    label: (@Composable () -> Unit)? = null,
    placeholder: (@Composable () -> Unit)? = null,
    singleLine: Boolean = false,
    minLines: Int = 1,
    maxLines: Int = if (singleLine) 1 else Int.MAX_VALUE,
    shape: Shape = MaterialTheme.shapes.extraSmall,
    leadingIcon: (@Composable () -> Unit)? = null,
    trailingIcon: (@Composable () -> Unit)? = null,
    imeAction: ImeAction = ImeAction.Default,
    keyboardActions: KeyboardActions = KeyboardActions.Default
) {
    val focus = LocalFocusManager.current
    val keyboard = LocalSoftwareKeyboardController.current
    var showRussianKeys by rememberSaveable { mutableStateOf(false) }
    OutlinedTextField(
        value = value,
        onValueChange = { onValueChange(it.take(limit)) },
        modifier = modifier,
        label = label,
        placeholder = placeholder,
        singleLine = singleLine,
        minLines = minLines,
        maxLines = maxLines,
        shape = shape,
        leadingIcon = leadingIcon,
        trailingIcon = {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(
                    onClick = {
                        focus.clearFocus()
                        keyboard?.hide()
                        showRussianKeys = true
                    },
                    modifier = Modifier.semantics { contentDescription = "Русская клавиатура" }
                ) {
                    Text("РУ", style = MaterialTheme.typography.labelLarge)
                }
                trailingIcon?.invoke()
            }
        },
        keyboardOptions = KeyboardOptions(imeAction = imeAction, hintLocales = LocaleList("ru-RU")),
        keyboardActions = keyboardActions
    )
    if (showRussianKeys) {
        RussianKeyboardDialog(
            initial = value,
            limit = limit,
            onDismiss = { showRussianKeys = false },
            onApply = {
                onValueChange(it)
                showRussianKeys = false
            }
        )
    }
}

@Composable
private fun RussianKeyboardDialog(
    initial: String,
    limit: Int,
    onDismiss: () -> Unit,
    onApply: (String) -> Unit
) {
    var draft by rememberSaveable(stateSaver = TextFieldValue.Saver) {
        mutableStateOf(TextFieldValue(initial, TextRange(initial.length)))
    }
    var uppercase by rememberSaveable { mutableStateOf(false) }

    fun insert(value: String) {
        val start = draft.selection.min
        val end = draft.selection.max
        if (draft.text.length - (end - start) + value.length <= limit) {
            val updated = draft.text.replaceRange(start, end, value)
            draft = TextFieldValue(updated, TextRange(start + value.length))
        }
    }

    fun delete() {
        if (!draft.selection.collapsed) {
            insert("")
        } else {
            val end = draft.selection.start
            if (end > 0) {
                val start = draft.text.offsetByCodePoints(end, -1)
                draft = TextFieldValue(draft.text.removeRange(start, end), TextRange(start))
            }
        }
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        modifier = Modifier.widthIn(max = 480.dp).fillMaxWidth(0.96f),
        properties = DialogProperties(usePlatformDefaultWidth = false),
        title = { Text("Русская клавиатура") },
        text = {
            Column(
                Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                OutlinedTextField(
                    value = draft,
                    onValueChange = { draft = it },
                    readOnly = true,
                    label = { Text("Текст") },
                    modifier = Modifier.fillMaxWidth(),
                    maxLines = 2
                )
                russianRows.forEach { row ->
                    Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                        row.forEach { letter ->
                            val key = if (uppercase) letter.uppercase() else letter.toString()
                            CyrillicKey(key, Modifier.weight(1f)) { insert(key) }
                        }
                    }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    punctuation.forEach { key -> CyrillicKey(key, Modifier.weight(1f)) { insert(key) } }
                }
                Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                    CyrillicKey(if (uppercase) "АБВ" else "абв", Modifier.weight(1f),
                        "Переключить регистр") { uppercase = !uppercase }
                    CyrillicKey("Пробел", Modifier.weight(2f)) { insert(" ") }
                    CyrillicKey("⌫", Modifier.weight(1f), "Удалить символ", ::delete)
                }
            }
        },
        confirmButton = { TextButton(onClick = { onApply(draft.text) }) { Text("Готово") } },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Отмена") } }
    )
}

@Composable
private fun CyrillicKey(
    text: String,
    modifier: Modifier,
    description: String? = null,
    action: () -> Unit
) {
    Surface(
        modifier = modifier.height(40.dp),
        shape = RoundedCornerShape(5.dp),
        color = MaterialTheme.colorScheme.secondaryContainer,
        contentColor = MaterialTheme.colorScheme.onSecondaryContainer
    ) {
        Box(
            modifier = Modifier
                .clickable(role = Role.Button, onClick = action)
                .semantics { if (description != null) contentDescription = description },
            contentAlignment = Alignment.Center
        ) {
            Text(text, maxLines = 1, style = MaterialTheme.typography.labelLarge)
        }
    }
}
