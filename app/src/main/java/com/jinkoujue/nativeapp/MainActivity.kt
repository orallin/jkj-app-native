package com.jinkoujue.nativeapp

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Archive
import androidx.compose.material.icons.filled.Build
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import com.jinkoujue.nativeapp.data.Archive
import com.jinkoujue.nativeapp.theme.AppTheme
import com.jinkoujue.nativeapp.ui.*

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            AppTheme {
                val vm = remember { AppViewModel(application) }
                var screen by remember { mutableStateOf("tool") }
                var resultFrom by remember { mutableStateOf("tool") }

                Column(Modifier.fillMaxSize()) {
                    Box(Modifier.weight(1f)) {
                        when (screen) {
                            "tool" -> ToolScreen(vm, onCalculated = { resultFrom = "tool"; screen = "result" })
                            "result" -> ResultScreen(vm, onBack = { screen = resultFrom })
                            "archive" -> ArchiveScreen(vm, onOpen = { _: Archive -> resultFrom = "archive"; screen = "result" })
                        }
                    }
                    if (screen != "result") {
                        NavigationBar {
                            NavigationBarItem(
                                selected = screen == "tool",
                                onClick = { screen = "tool" },
                                icon = { Icon(Icons.Default.Build, null) },
                                label = { Text("起课") }
                            )
                            NavigationBarItem(
                                selected = screen == "archive",
                                onClick = { screen = "archive" },
                                icon = { Icon(Icons.Default.Archive, null) },
                                label = { Text("档案") }
                            )
                        }
                    }
                }
            }
        }
    }
}
