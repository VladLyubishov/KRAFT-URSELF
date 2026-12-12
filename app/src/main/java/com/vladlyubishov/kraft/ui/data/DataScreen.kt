package com.vladlyubishov.kraft.ui.data

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vladlyubishov.kraft.domain.model.BackupLimits
import com.vladlyubishov.kraft.ui.components.TechCard
import com.vladlyubishov.kraft.ui.components.TechOutlineButton
import com.vladlyubishov.kraft.ui.components.TechPrimaryButton
import com.vladlyubishov.kraft.ui.theme.AmberPrimary
import com.vladlyubishov.kraft.ui.theme.GreenSuccess
import com.vladlyubishov.kraft.ui.theme.RedDanger
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.IOException
import java.io.Reader
import java.time.LocalDate

@Composable
fun DataScreen(viewModel: DataViewModel) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var pendingImportJson by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.CreateDocument("application/json")
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val json = viewModel.buildExportJson() ?: return@launch
            val success = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openOutputStream(uri)?.bufferedWriter()?.use {
                        it.write(json)
                    } ?: error("No output stream")
                    true
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    false
                }
            }
            viewModel.onFileWriteResult(success)
        }
    }

    val importLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            val text = withContext(Dispatchers.IO) {
                try {
                    context.contentResolver.openInputStream(uri)?.bufferedReader(Charsets.UTF_8)?.use {
                        it.readLimited(BackupLimits.MAX_CHARS)
                    }
                } catch (e: CancellationException) {
                    throw e
                } catch (e: Exception) {
                    null
                }
            }
            if (text == null) {
                viewModel.onFileReadError()
            } else {
                pendingImportJson = text
            }
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        Text(
            text = "ДАННЫЕ",
            style = MaterialTheme.typography.headlineSmall,
            color = AmberPrimary,
            fontWeight = FontWeight.ExtraBold
        )
        Spacer(Modifier.height(16.dp))

        state.message?.let { message ->
            Text(text = message, style = MaterialTheme.typography.bodySmall, color = GreenSuccess)
            Spacer(Modifier.height(8.dp))
        }
        state.errorMessage?.let { message ->
            Text(text = message, style = MaterialTheme.typography.bodySmall, color = RedDanger)
            Spacer(Modifier.height(8.dp))
        }

        TechCard(modifier = Modifier.fillMaxWidth(), cutCorner = 12.dp) {
            Text(
                text = "РЕЗЕРВНАЯ КОПИЯ",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
            Spacer(Modifier.height(8.dp))
            Text(
                text = "Экспорт сохраняет все тренировки, планы, историю, категории и " +
                    "упражнения в JSON-файл. Импорт полностью заменяет текущие данные " +
                    "содержимым файла.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(16.dp))
            TechPrimaryButton(
                text = if (state.isBusy) "Подождите..." else "Экспортировать в файл",
                enabled = !state.isBusy,
                onClick = {
                    viewModel.clearMessages()
                    exportLauncher.launch("kraft-${LocalDate.now()}.json")
                }
            )
            Spacer(Modifier.height(8.dp))
            TechOutlineButton(
                text = "Импортировать из файла",
                enabled = !state.isBusy,
                onClick = {
                    viewModel.clearMessages()
                    importLauncher.launch(arrayOf("application/json", "text/plain"))
                }
            )
            Spacer(Modifier.height(12.dp))
            Text(
                text = "Импорт необратим: перед ним рекомендуется сделать экспорт текущих данных.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }

    val json = pendingImportJson
    if (json != null) {
        AlertDialog(
            onDismissRequest = { pendingImportJson = null },
            title = { Text("Импортировать данные?") },
            text = {
                Text(
                    "Все текущие тренировки, категории и упражнения будут заменены " +
                        "содержимым файла. Это действие нельзя отменить."
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    pendingImportJson = null
                    scope.launch { viewModel.importJson(json) }
                }) {
                    Text("Импортировать", color = RedDanger)
                }
            },
            dismissButton = {
                TextButton(onClick = { pendingImportJson = null }) { Text("Отмена") }
            }
        )
    }
}

/** Reads at most [maxChars] characters; a larger file is rejected before it can exhaust memory. */
private fun Reader.readLimited(maxChars: Int): String {
    val output = StringBuilder()
    val buffer = CharArray(DEFAULT_BUFFER_SIZE)
    while (true) {
        val read = read(buffer)
        if (read == -1) break
        if (output.length + read > maxChars) throw IOException("Backup is too large")
        output.append(buffer, 0, read)
    }
    return output.toString()
}
