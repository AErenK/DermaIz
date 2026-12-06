package com.dermaiz.app.ui.screens

import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusDirection
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.LocalSoftwareKeyboardController
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.unit.dp

@Composable
fun SymptomFormScreen(
    isSubmitting: Boolean = false,
    errorMessage: String? = null,
    onBack: () -> Unit = {},
    onSubmit: (duration: String, hasBleeding: Boolean, changes: String) -> Unit
) {
    var duration by remember { mutableStateOf("") }
    var hasBleeding by remember { mutableStateOf(false) }
    var changes by remember { mutableStateOf("") }

    val focusManager = LocalFocusManager.current
    val keyboardController = LocalSoftwareKeyboardController.current

    Column(
        modifier = Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
            .pointerInput(Unit) {
                detectTapGestures(onTap = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                })
            }
            .padding(24.dp)
            .verticalScroll(rememberScrollState()),
        horizontalAlignment = Alignment.Start,
        verticalArrangement = Arrangement.Top
    ) {
        TextButton(
            onClick = {
                focusManager.clearFocus()
                keyboardController?.hide()
                onBack()
            },
            enabled = !isSubmitting,
            contentPadding = PaddingValues(0.dp)
        ) {
            Text("← Fotoğraf Seçimine Dön")
        }

        Text(
            text = "Belirti ve Şikayetler",
            style = MaterialTheme.typography.headlineMedium,
            modifier = Modifier.padding(bottom = 24.dp, top = 8.dp)
        )

        // 1. Şikayet Süresi
        Text(
            text = "Bu lezyonu ne zamandır fark ediyorsunuz?",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        OutlinedTextField(
            value = duration,
            onValueChange = { duration = it },
            placeholder = { Text("Örn: Yaklaşık 3 aydır") },
            enabled = !isSubmitting,
            singleLine = true,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
            keyboardActions = KeyboardActions(
                onNext = { focusManager.moveFocus(FocusDirection.Down) }
            ),
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
        )

        // 2. Kanama Durumu
        Row(
            verticalAlignment = Alignment.CenterVertically,
            modifier = Modifier.fillMaxWidth().padding(bottom = 24.dp)
        ) {
            Checkbox(
                checked = hasBleeding,
                onCheckedChange = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                    hasBleeding = it
                },
                enabled = !isSubmitting
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
                text = "Lezyonda kanama veya sızıntı var mı?",
                style = MaterialTheme.typography.bodyLarge
            )
        }

        // 3. Değişim Durumu
        Text(
            text = "Zaman içinde boyutu, rengi veya şeklinde bir değişiklik oldu mu?",
            style = MaterialTheme.typography.bodyLarge,
            modifier = Modifier.padding(bottom = 8.dp)
        )
        OutlinedTextField(
            value = changes,
            onValueChange = { changes = it },
            placeholder = { Text("Örn: Son bir ayda rengi koyulaştı ve büyüdü") },
            enabled = !isSubmitting,
            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Done),
            keyboardActions = KeyboardActions(
                onDone = {
                    focusManager.clearFocus()
                    keyboardController?.hide()
                }
            ),
            modifier = Modifier.fillMaxWidth().height(120.dp).padding(bottom = 16.dp),
            maxLines = 4
        )

        if (errorMessage != null) {
            Text(
                text = errorMessage,
                color = MaterialTheme.colorScheme.error,
                style = MaterialTheme.typography.bodySmall,
                modifier = Modifier.padding(bottom = 16.dp)
            )
        }

        Button(
            onClick = {
                focusManager.clearFocus()
                keyboardController?.hide()
                onSubmit(duration.trim(), hasBleeding, changes.trim())
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(56.dp),
            enabled = !isSubmitting && duration.isNotBlank() && changes.isNotBlank()
        ) {
            if (isSubmitting) {
                CircularProgressIndicator(
                    color = MaterialTheme.colorScheme.onPrimary,
                    modifier = Modifier.size(22.dp)
                )
            } else {
                Text("Kaydet ve Gönder")
            }
        }
    }
}
