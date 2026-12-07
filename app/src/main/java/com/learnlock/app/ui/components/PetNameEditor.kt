package com.learnlock.app.ui.components

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.unit.dp
import com.learnlock.app.data.PetNames

@Composable
fun PetNameEditor(petId: String, name: String?, defaultName: String, enabled: Boolean, onSave: (String) -> Unit) {
    var editing by remember(petId) { mutableStateOf(false) }
    var draft by remember(petId, name) { mutableStateOf(name.orEmpty()) }
    val keyboard = LocalSoftwareKeyboardController.current
    val valid = PetNames.valid(draft)
    val focus = remember { FocusRequester() }
    LaunchedEffect(editing) { if (editing) focus.requestFocus() }
    val save = {
        if (enabled && valid) {
            onSave(draft.trim())
            keyboard?.hide()
            editing = false
        }
    }
    if (!editing) {
        Row(Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            Text("Кличка: ${name ?: defaultName}", Modifier.weight(1f), style = MaterialTheme.typography.titleMedium)
            IconButton(enabled = enabled, onClick = { draft = name.orEmpty(); editing = true }) {
                Icon(Icons.Outlined.Edit, contentDescription = "Изменить кличку питомца")
            }
        }
    } else {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            OutlinedTextField(
                value = draft,
                onValueChange = { draft = PetNames.clean(it) },
                label = { Text("Кличка питомца") },
                placeholder = { Text(defaultName) },
                enabled = enabled,
                singleLine = true,
                isError = !valid,
                supportingText = {
                    Text(if (!valid) "Введите не менее двух букв" else "Можно оставить пустым")
                },
                modifier = Modifier.fillMaxWidth().focusRequester(focus),
                keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Words, imeAction = ImeAction.Done),
                keyboardActions = KeyboardActions(onDone = { save() })
            )
            LlPrimaryButton("Сохранить кличку", onClick = { save() }, enabled = enabled && valid)
            LlGhostButton("Отмена", onClick = { editing = false; keyboard?.hide() }, enabled = enabled)
        }
    }
}
