package com.vimalchaudhary07.neurogenai.ui.home

import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.ChatBubbleOutline
import androidx.compose.material.icons.rounded.FavoriteBorder
import androidx.compose.material.icons.rounded.Insights
import androidx.compose.material.icons.rounded.PersonOutline
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.navigation.NavDestination.Companion.hierarchy
import androidx.navigation.NavGraph.Companion.findStartDestination
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.vimalchaudhary07.neurogenai.interfaces.IChatViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IAuthViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IMoodViewModel
import com.vimalchaudhary07.neurogenai.interfaces.IJournalViewModel
import com.vimalchaudhary07.neurogenai.ui.chat.SessionHomeScreen
import com.vimalchaudhary07.neurogenai.ui.insights.MoodDashboardScreen
import com.vimalchaudhary07.neurogenai.ui.theme.NeuroGenSurface

@Composable
fun MainScaffold(
    chatViewModel: IChatViewModel,
    authViewModel: IAuthViewModel,
    moodViewModel: IMoodViewModel,
    journalViewModel: IJournalViewModel,
    userName: String = "Vimal",
    onStartChat: () -> Unit,
    onSessionSelected: (sessionId: String) -> Unit,
    onAddMoodClick: () -> Unit,
    onAddJournalEntry: () -> Unit,
    onSelectJournalEntry: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val navController = rememberNavController()
    
    val navigationItems = listOf(
        NavigationItem("chat_home", "Talk", Icons.Rounded.ChatBubbleOutline),
        NavigationItem("insights", "Insights", Icons.Rounded.Insights),
        NavigationItem("exercises", "Exercises", Icons.Rounded.FavoriteBorder),
        NavigationItem("me", "Me", Icons.Rounded.PersonOutline)
    )

    Scaffold(
        bottomBar = {
            NavigationBar(containerColor = NeuroGenSurface) {
                val navBackStackEntry by navController.currentBackStackEntryAsState()
                val currentDestination = navBackStackEntry?.destination
                
                navigationItems.forEach { item ->
                    val isSelected = currentDestination?.hierarchy?.any { it.route == item.route } == true
                    NavigationBarItem(
                        selected = isSelected,
                        onClick = {
                            navController.navigate(item.route) {
                                popUpTo(navController.graph.findStartDestination().id) {
                                    saveState = true
                                }
                                launchSingleTop = true
                                restoreState = true
                            }
                        },
                        icon = {
                            Icon(
                                imageVector = item.icon,
                                contentDescription = item.label,
                                modifier = Modifier.size(22.dp)
                            )
                        },
                        label = { Text(text = item.label) },
                        colors = NavigationBarItemDefaults.colors(
                            selectedIconColor = MaterialTheme.colorScheme.primary,
                            selectedTextColor = MaterialTheme.colorScheme.primary,
                            unselectedIconColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f),
                            unselectedTextColor = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.7f)
                        )
                    )
                }
            }
        },
        modifier = modifier
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = "chat_home",
            modifier = Modifier.padding(padding)
        ) {
            composable("chat_home") {
                SessionHomeScreen(
                    viewModel = chatViewModel,
                    userName = userName,
                    onStartChat = onStartChat,
                    onSessionSelected = onSessionSelected
                )
            }
            
            composable("insights") {
                MoodDashboardScreen(
                    viewModel = moodViewModel,
                    journalViewModel = journalViewModel,
                    onAddMoodClick = onAddMoodClick,
                    onAddJournalEntry = onAddJournalEntry,
                    onSelectJournalEntry = onSelectJournalEntry
                )
            }
            
            composable("exercises") {
                // Placeholder Exercise Screen
                Text(text = "Exercise Library Screen (Phase 2)", modifier = Modifier.padding(padding))
            }
            
            composable("me") {
                // Placeholder Profile/Me Screen
                Text(text = "Profile Screen (Phase 2)", modifier = Modifier.padding(padding))
            }
        }
    }
}

private data class NavigationItem(
    val route: String,
    val label: String,
    val icon: androidx.compose.ui.graphics.vector.ImageVector
)
