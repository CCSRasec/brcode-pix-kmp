package dev.ccsrasec.brcode.android.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DateRange
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector

private enum class Tab(
    val label: String,
    val icon: ImageVector,
) {
    GENERATE("Gerar", Icons.Filled.Add),
    READ("Ler", Icons.Filled.Search),
    HISTORY("Histórico", Icons.Filled.DateRange),
}

@Composable
fun BrCodeApp() {
    var tab by rememberSaveable { mutableTabState() }
    val snackbar = remember { SnackbarHostState() }
    Scaffold(
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            NavigationBar {
                Tab.entries.forEach { item ->
                    NavigationBarItem(
                        selected = tab == item,
                        onClick = { tab = item },
                        icon = { Icon(item.icon, contentDescription = null) },
                        label = { Text(item.label) },
                    )
                }
            }
        },
    ) { padding ->
        val modifier = Modifier.padding(padding)
        when (tab) {
            Tab.GENERATE -> GenerateScreen(snackbar, modifier)
            Tab.READ -> ReadScreen(modifier)
            Tab.HISTORY -> HistoryScreen(snackbar, modifier)
        }
    }
}

private fun mutableTabState() = androidx.compose.runtime.mutableStateOf(Tab.GENERATE)
