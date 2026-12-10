package com.akkaari.swimtimer

import android.graphics.Color as AColor
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.Row
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material3.CenterAlignedTopAppBar
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.akkaari.swimtimer.ui.AnalyticsScreen
import com.akkaari.swimtimer.ui.EntryScreen
import com.akkaari.swimtimer.ui.Palette
import com.akkaari.swimtimer.ui.SwimTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {
    @OptIn(ExperimentalMaterial3Api::class)
    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
            navigationBarStyle = SystemBarStyle.dark(AColor.TRANSPARENT),
        )
        super.onCreate(savedInstanceState)
        setContent {
            SwimTheme {
                val vm: SwimViewModel = viewModel()
                var tab by rememberSaveable { mutableStateOf(0) }
                val snackbar = remember { SnackbarHostState() }
                val scope = rememberCoroutineScope()
                val show: (String) -> Unit = { msg -> scope.launch { snackbar.showSnackbar(msg) } }

                Scaffold(
                    containerColor = Palette.Bg,
                    snackbarHost = { SnackbarHost(snackbar) },
                    topBar = {
                        CenterAlignedTopAppBar(
                            title = {
                                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                                    Text(if (tab == 0) "New Entry" else "Analytics", style = MaterialTheme.typography.titleLarge)
                                    Text("Aryan & Akshat · Swim Timer", style = MaterialTheme.typography.labelSmall, color = Palette.Muted)
                                }
                            },
                            actions = {
                                if (vm.loading) {
                                    CircularProgressIndicator(Modifier.padding(end = 16.dp).size(20.dp), strokeWidth = 2.dp)
                                } else {
                                    IconButton(onClick = { vm.refresh() }) { Icon(Icons.Rounded.Refresh, "Refresh") }
                                }
                            },
                            colors = TopAppBarDefaults.centerAlignedTopAppBarColors(containerColor = Palette.Bg),
                        )
                    },
                    bottomBar = {
                        NavigationBar(containerColor = Palette.Card, tonalElevation = 0.dp) {
                            val itemColors = NavigationBarItemDefaults.colors(
                                selectedIconColor = Palette.Bg,
                                indicatorColor = Palette.Aqua,
                                selectedTextColor = Palette.Aqua,
                                unselectedIconColor = Palette.Muted,
                                unselectedTextColor = Palette.Muted,
                            )
                            NavigationBarItem(
                                selected = tab == 0, onClick = { tab = 0 },
                                icon = { Icon(Icons.Rounded.Timer, null) }, label = { Text("Entry") }, colors = itemColors,
                            )
                            NavigationBarItem(
                                selected = tab == 1, onClick = { tab = 1 },
                                icon = { Icon(Icons.Rounded.Insights, null) }, label = { Text("Analytics") }, colors = itemColors,
                            )
                        }
                    },
                ) { padding ->
                    if (tab == 0) EntryScreen(vm, padding, show) else AnalyticsScreen(vm, padding, show)
                }
            }
        }
    }
}
