package com.nelbruh.macro_handler.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.mutableStateMapOf
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.KeyboardType
import com.nelbruh.macro_handler.data.MacroInfo

@Composable
fun RunDialog(
    macro: MacroInfo,
    onDismiss: () -> Unit,
    onRun: (Map<String, String>) -> Unit,
) {
    val values = remember { mutableStateMapOf<String, String>() }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(macro.name) },
        text = {
            Column {
                macro.args.forEach { arg ->
                    if (arg.type == "bool") {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(arg.name)
                            Switch(
                                checked = values[arg.name] == "true",
                                onCheckedChange = { values[arg.name] = it.toString() },
                            )
                        }
                    } else {
                        OutlinedTextField(
                            value = values[arg.name] ?: "",
                            onValueChange = { values[arg.name] = it },
                            label = { Text("${arg.name} (${arg.type})") },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(
                                keyboardType = when (arg.type) {
                                    "int" -> KeyboardType.Number
                                    "float" -> KeyboardType.Decimal
                                    else -> KeyboardType.Text
                                }
                            ),
                        )
                    }
                }
            }
        },
        confirmButton = {
            TextButton(
                onClick = {
                    val args = macro.args.associate { arg ->
                        arg.name to (values[arg.name] ?: if (arg.type == "bool") "false" else "")
                    }
                    onRun(args)
                }
            ) { Text("Ejecutar") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancelar") }
        },
    )
}
