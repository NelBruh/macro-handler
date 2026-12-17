package com.nelbruh.macro_handler

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.tooling.preview.Preview
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Column
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.platform.LocalContext
import com.nelbruh.macro_handler.data.MacroApi
import com.nelbruh.macro_handler.data.SettingsStore
import com.nelbruh.macro_handler.ui.MacroListScreen
import com.nelbruh.macro_handler.ui.SettingsScreen
import com.nelbruh.macro_handler.ui.theme.Macro_handlerTheme

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            Macro_handlerTheme {
                Scaffold(modifier = Modifier.fillMaxSize()) { innerPadding ->
                    val context = LocalContext.current
                    val store = remember { SettingsStore(context) }
                    var settings by remember { mutableStateOf(store.load()) }
                    var editing by rememberSaveable { mutableStateOf(false) }
                    val current = settings

                    if (current == null || editing) {
                        BackHandler(enabled = current != null) { editing = false }
                        SettingsScreen(
                            initial = current,
                            onSave = {
                                store.save(it)
                                settings = it
                                editing = false
                            },
                            modifier = Modifier.padding(innerPadding)
                        )
                    } else {
                        val api = remember(current) { MacroApi(current.baseUrl, current.token) }
                        Column(modifier = Modifier.padding(innerPadding)) {
                            TextButton(
                                onClick = { editing = true },
                                modifier = Modifier.align(Alignment.End)
                            ) {
                                Text("⚙ Ajustes")
                            }
                            MacroListScreen(api = api)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun Greeting(name: String, modifier: Modifier = Modifier) {
    Text(
        text = "Hello $name!",
        modifier = modifier
    )
}

@Preview(showBackground = true)
@Composable
fun GreetingPreview() {
    Macro_handlerTheme {
        Greeting("Android")
    }
}