package com.example

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.viewModels
import androidx.compose.animation.Crossfade
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.automirrored.outlined.Sort
import androidx.compose.material.icons.filled.SimCard
import androidx.compose.material.icons.outlined.SimCard
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.NavigationRailItemDefaults
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Snackbar
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.ui.AppTab
import com.example.ui.ToolLocalViewModel
import com.example.ui.components.MinimalWhiteHeader
import com.example.ui.screens.BatchSimScreen
import com.example.ui.screens.SortScreen
import com.example.ui.theme.ToolLocalTheme
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val viewModel: ToolLocalViewModel by viewModels()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge(
            statusBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
            navigationBarStyle = SystemBarStyle.light(
                android.graphics.Color.TRANSPARENT,
                android.graphics.Color.TRANSPARENT,
            ),
        )
        setContent {
            ToolLocalTheme {
                ToolLocalApp(viewModel = viewModel)
            }
        }
    }
}

@Composable
private fun ToolLocalApp(viewModel: ToolLocalViewModel) {
    val selectedTab by viewModel.selectedTab.collectAsStateWithLifecycle()
    val sortState by viewModel.sortState.collectAsStateWithLifecycle()
    val batchState by viewModel.batchState.collectAsStateWithLifecycle()

    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    val showMessage: (String) -> Unit = { msg ->
        coroutineScope.launch {
            snackbarHostState.currentSnackbarData?.dismiss()
            snackbarHostState.showSnackbar(
                message = msg,
                duration = SnackbarDuration.Short,
            )
        }
    }

    BackHandler(enabled = selectedTab != AppTab.SORT) {
        viewModel.selectTab(AppTab.SORT)
    }

    BoxWithConstraints(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background),
    ) {
        val isWideLayout = maxWidth >= 840.dp

        Scaffold(
            modifier = Modifier.fillMaxSize(),
            containerColor = MaterialTheme.colorScheme.background,
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            topBar = {
                MinimalWhiteHeader()
            },
            bottomBar = {
                if (!isWideLayout) {
                    ToolLocalBottomBar(
                        selectedTab = selectedTab,
                        onSelectTab = viewModel::selectTab,
                    )
                }
            },
            snackbarHost = {
                SnackbarHost(hostState = snackbarHostState) { data ->
                    Snackbar(
                        snackbarData = data,
                        containerColor = MaterialTheme.colorScheme.onBackground,
                        contentColor = MaterialTheme.colorScheme.background,
                        shape = MaterialTheme.shapes.medium,
                    )
                }
            },
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding),
            ) {
                if (isWideLayout) {
                    ToolLocalNavRail(
                        selectedTab = selectedTab,
                        onSelectTab = viewModel::selectTab,
                    )
                }

                Column(modifier = Modifier.weight(1f)) {
                    Crossfade(
                        targetState = selectedTab,
                        animationSpec = tween(durationMillis = 150),
                        label = "tab_crossfade",
                    ) { tab ->
                        when (tab) {
                            AppTab.SORT -> SortScreen(
                                state = sortState,
                                isWideLayout = isWideLayout,
                                onInputChanged = viewModel::onSortInputChanged,
                                onPasteInput = viewModel::onPasteSortInput,
                                onClearInput = viewModel::clearSortInput,
                                onShowMessage = showMessage,
                            )

                            AppTab.BATCH -> BatchSimScreen(
                                state = batchState,
                                isWideLayout = isWideLayout,
                                onStartChanged = viewModel::onBatchStartChanged,
                                onQuantityChanged = viewModel::onBatchQuantityChanged,
                                onEndChanged = viewModel::onBatchEndChanged,
                                onClearAll = viewModel::clearBatchInputs,
                                onShowMessage = showMessage,
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ToolLocalBottomBar(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
) {
    Column {
        HorizontalDivider(
            thickness = 1.dp,
            color = MaterialTheme.colorScheme.outlineVariant,
        )
        NavigationBar(
            containerColor = MaterialTheme.colorScheme.background,
            tonalElevation = 0.dp,
            windowInsets = WindowInsets.navigationBars,
        ) {
            NavigationBarItem(
                selected = selectedTab == AppTab.SORT,
                onClick = { onSelectTab(AppTab.SORT) },
                icon = {
                    Icon(
                        imageVector = if (selectedTab == AppTab.SORT) {
                            Icons.AutoMirrored.Filled.Sort
                        } else {
                            Icons.AutoMirrored.Outlined.Sort
                        },
                        contentDescription = null,
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.tab_sort),
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onBackground,
                    unselectedTextColor = MaterialTheme.colorScheme.onBackground,
                ),
                modifier = Modifier.testTag("nav_tab_sort"),
            )

            NavigationBarItem(
                selected = selectedTab == AppTab.BATCH,
                onClick = { onSelectTab(AppTab.BATCH) },
                icon = {
                    Icon(
                        imageVector = if (selectedTab == AppTab.BATCH) {
                            Icons.Filled.SimCard
                        } else {
                            Icons.Outlined.SimCard
                        },
                        contentDescription = null,
                    )
                },
                label = {
                    Text(
                        text = stringResource(R.string.tab_batch),
                        style = MaterialTheme.typography.labelMedium,
                    )
                },
                colors = NavigationBarItemDefaults.colors(
                    selectedIconColor = Color.White,
                    selectedTextColor = MaterialTheme.colorScheme.primary,
                    indicatorColor = MaterialTheme.colorScheme.primary,
                    unselectedIconColor = MaterialTheme.colorScheme.onBackground,
                    unselectedTextColor = MaterialTheme.colorScheme.onBackground,
                ),
                modifier = Modifier.testTag("nav_tab_batch"),
            )
        }
    }
}

@Composable
private fun ToolLocalNavRail(
    selectedTab: AppTab,
    onSelectTab: (AppTab) -> Unit,
) {
    NavigationRail(
        modifier = Modifier.fillMaxHeight(),
        containerColor = MaterialTheme.colorScheme.background,
        contentColor = MaterialTheme.colorScheme.onBackground,
    ) {
        NavigationRailItem(
            selected = selectedTab == AppTab.SORT,
            onClick = { onSelectTab(AppTab.SORT) },
            icon = {
                Icon(
                    imageVector = if (selectedTab == AppTab.SORT) {
                        Icons.AutoMirrored.Filled.Sort
                    } else {
                        Icons.AutoMirrored.Outlined.Sort
                    },
                    contentDescription = null,
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.tab_sort),
                    style = MaterialTheme.typography.labelMedium,
                )
            },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = Color.White,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primary,
                unselectedIconColor = MaterialTheme.colorScheme.onBackground,
                unselectedTextColor = MaterialTheme.colorScheme.onBackground,
            ),
            modifier = Modifier.testTag("nav_rail_sort"),
        )

        NavigationRailItem(
            selected = selectedTab == AppTab.BATCH,
            onClick = { onSelectTab(AppTab.BATCH) },
            icon = {
                Icon(
                    imageVector = if (selectedTab == AppTab.BATCH) {
                        Icons.Filled.SimCard
                    } else {
                        Icons.Outlined.SimCard
                    },
                    contentDescription = null,
                )
            },
            label = {
                Text(
                    text = stringResource(R.string.tab_batch),
                    style = MaterialTheme.typography.labelMedium,
                )
            },
            colors = NavigationRailItemDefaults.colors(
                selectedIconColor = Color.White,
                selectedTextColor = MaterialTheme.colorScheme.primary,
                indicatorColor = MaterialTheme.colorScheme.primary,
                unselectedIconColor = MaterialTheme.colorScheme.onBackground,
                unselectedTextColor = MaterialTheme.colorScheme.onBackground,
            ),
            modifier = Modifier.testTag("nav_rail_batch"),
        )
    }
}
