package com.nelbruh.macro_handler.ui

import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.nelbruh.macro_handler.data.MacroApi
import com.nelbruh.macro_handler.data.MacroInfo
import com.nelbruh.macro_handler.data.Run
import com.nelbruh.macro_handler.data.RunRequest
import kotlinx.coroutines.launch

sealed interface MacroListState {
    data object Loading : MacroListState
    data class Error(val message: String) : MacroListState
    data class Success(val macros: List<MacroInfo>) : MacroListState
}

@Composable
fun MacroListScreen(api: MacroApi, modifier: Modifier = Modifier) {
    var state by remember { mutableStateOf<MacroListState>(MacroListState.Loading) }
    var attempt by remember { mutableStateOf(0) }
    var selected by remember { mutableStateOf<MacroInfo?>(null) }
    var runs by remember { mutableStateOf<Map<String, Run>>(emptyMap()) }
    var message by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()

    suspend fun loadRuns() {
        runs = api.listRuns().sortedBy { it.startedAt }.associateBy { it.macroId }
    }

    LaunchedEffect(attempt) {
        state = MacroListState.Loading
        state = try {
            loadRuns()
            MacroListState.Success(api.listMacros())
        } catch (e: Exception) {
            MacroListState.Error(e.message ?: "Error desconocido")
        }
    }

    Box(modifier = modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
        when (val current = state) {
            is MacroListState.Loading -> CircularProgressIndicator()
            is MacroListState.Error -> Column(horizontalAlignment = Alignment.CenterHorizontally) {
                Text(current.message)
                Button(onClick = { attempt++ }) { Text("Reintentar") }
            }
            is MacroListState.Success -> MacroList(
                current.macros,
                runs,
                onMacroClick = { selected = it },
                onCancel = { run ->
                    scope.launch {
                        try {
                            api.cancelRun(run.runId)
                            loadRuns()
                        } catch (e: Exception) {
                            message = e.message ?: "Error desconocido"
                        }
                    }
                },
            )
        }
        FloatingActionButton(
            onClick = {
                scope.launch {
                    try {
                        loadRuns()
                    } catch (e: Exception) {
                        message = e.message ?: "Error desconocido"
                    }
                }
            },
            modifier = Modifier.align(Alignment.BottomEnd).padding(16.dp),
        ) {
            Text("↻")
        }
    }

    selected?.let { macro ->
        RunDialog(
            macro = macro,
            onDismiss = { selected = null },
            onRun = { args ->
                val request = RunRequest(macro.id, args)
                selected = null
                scope.launch {
                    message = try {
                        val runId = api.runMacro(request).runId
                        loadRuns()
                        "Lanzado: $runId"
                    } catch (e: Exception) {
                        e.message ?: "Error desconocido"
                    }
                }
            },
        )
    }

    message?.let { text ->
        AlertDialog(
            onDismissRequest = { message = null },
            text = { Text(text) },
            confirmButton = {
                TextButton(onClick = { message = null }) { Text("OK") }
            },
        )
    }
}

@Composable
fun MacroList(
    macros: List<MacroInfo>,
    runs: Map<String, Run>,
    modifier: Modifier = Modifier,
    onMacroClick: (MacroInfo) -> Unit = {},
    onCancel: (Run) -> Unit = {},
) {
    val grouped = macros.groupBy { it.folder }
    var expanded by rememberSaveable { mutableStateOf(setOf("")) }

    LazyVerticalGrid(
        columns = GridCells.Fixed(2),
        modifier = modifier.fillMaxSize(),
    ) {
        grouped.forEach { (folder, folderMacros) ->
            if (folder.isNotEmpty()) {
                item(key = "folder:$folder", span = { GridItemSpan(maxLineSpan) }) {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable {
                                expanded = if (folder in expanded) expanded - folder else expanded + folder
                            }
                            .padding(16.dp),
                        horizontalArrangement = Arrangement.SpaceBetween,
                    ) {
                        Text(folder, fontWeight = FontWeight.Bold)
                        Text(if (folder in expanded) "▼" else "▶")
                    }
                }
            }
            if (folder in expanded) {
                items(folderMacros, key = { it.id }) { macro ->
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(6.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .border(1.dp, MaterialTheme.colorScheme.outline, RoundedCornerShape(12.dp))
                            .clickable(enabled = runs[macro.id]?.status != "running") {
                                onMacroClick(macro)
                            }
                            .padding(12.dp)
                    ) {
                        Text(macro.name)
                        macro.description?.let {
                            Text(it, style = MaterialTheme.typography.bodySmall)
                        }
                        runs[macro.id]?.let { run ->
                            Text(
                                when (run.status) {
                                    "running" -> "⏳ Ejecutando"
                                    "finished" -> "✔ Terminado"
                                    "cancelled" -> "■ Cancelado"
                                    else -> "✖ Falló"
                                },
                                style = MaterialTheme.typography.labelMedium,
                            )
                            if (run.status == "running") {
                                TextButton(onClick = { onCancel(run) }) { Text("Cancelar") }
                            }
                        }
                    }
                }
            }
        }
    }
}
