package com.example

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Business
import androidx.compose.material.icons.filled.EventNote
import androidx.compose.material.icons.filled.Inventory2
import androidx.compose.material.icons.filled.Notifications
import androidx.compose.material.icons.outlined.Business
import androidx.compose.material.icons.outlined.EventNote
import androidx.compose.material.icons.outlined.Inventory2
import androidx.compose.material.icons.outlined.Notifications
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.alerts.ExpiryNotificationManager
import com.example.media.VoiceRecorderHelper
import com.example.ui.screens.ExpiryMonitorScreen
import com.example.ui.screens.InventoryScreen
import com.example.ui.screens.NotificationCenterScreen
import com.example.ui.screens.ProductDetailScreen
import com.example.ui.screens.ProductFormScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.SuppliersScreen
import com.example.ui.theme.NahbalPharmaTheme
import com.example.ui.viewmodel.NahbalViewModel
import kotlinx.coroutines.flow.collectLatest

object Routes {
    const val INVENTORY = "inventory"
    const val SUPPLIERS = "suppliers"
    const val EXPIRY = "expiry"
    const val NOTIFICATIONS = "notifications"
    const val SETTINGS = "settings"
    const val PRODUCT_DETAIL = "product_detail/{productId}"
    const val PRODUCT_FORM = "product_form?productId={productId}"

    fun detail(productId: Long) = "product_detail/$productId"
    fun addProduct() = "product_form?productId=0"
    fun editProduct(productId: Long) = "product_form?productId=$productId"
}

private data class TopNavItem(
    val route: String,
    val label: String,
    val selectedIcon: ImageVector,
    val unselectedIcon: ImageVector
)

private val topNavItems = listOf(
    TopNavItem(Routes.INVENTORY, "الأصناف", Icons.Filled.Inventory2, Icons.Outlined.Inventory2),
    TopNavItem(Routes.SUPPLIERS, "الموردين", Icons.Filled.Business, Icons.Outlined.Business),
    TopNavItem(Routes.EXPIRY, "الصلاحية", Icons.Filled.EventNote, Icons.Outlined.EventNote),
    TopNavItem(Routes.NOTIFICATIONS, "التنبيهات", Icons.Filled.Notifications, Icons.Outlined.Notifications)
)

class MainActivity : ComponentActivity() {
    private var deepLinkProductId by mutableStateOf<Long?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        extractDeepLink(intent)

        val app = application as NahbalPharmaApp
        val voiceRecorder = VoiceRecorderHelper(this)

        setContent {
            NahbalPharmaTheme {
                val vm: NahbalViewModel = viewModel(
                    factory = NahbalViewModel.Factory(app.repository, voiceRecorder)
                )
                NahbalPharmaRoot(
                    viewModel = vm,
                    deepLinkProductId = deepLinkProductId,
                    onConsumeDeepLink = { deepLinkProductId = null }
                )
            }
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        extractDeepLink(intent)
    }

    private fun extractDeepLink(intent: Intent?) {
        val pid = intent?.getLongExtra(ExpiryNotificationManager.EXTRA_PRODUCT_ID, -1L) ?: -1L
        if (pid > 0L) {
            deepLinkProductId = pid
        }
    }
}

@Composable
private fun NahbalPharmaRoot(
    viewModel: NahbalViewModel,
    deepLinkProductId: Long?,
    onConsumeDeepLink: () -> Unit
) {
    val navController = rememberNavController()
    val snackbarHostState = remember { SnackbarHostState() }
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route
    val unreadCount by viewModel.unreadNotificationCount.collectAsStateWithLifecycle()

    LaunchedEffect(viewModel) {
        viewModel.feedback.collectLatest { fb ->
            snackbarHostState.showSnackbar(fb.messageAr)
        }
    }

    LaunchedEffect(deepLinkProductId) {
        if (deepLinkProductId != null && deepLinkProductId > 0L) {
            navController.navigate(Routes.detail(deepLinkProductId)) {
                launchSingleTop = true
            }
            onConsumeDeepLink()
        }
    }

    val isTopLevel = currentRoute in topNavItems.map { it.route }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavRail = maxWidth >= 600.dp

        Scaffold(
            contentWindowInsets = WindowInsets.safeDrawing,
            snackbarHost = { SnackbarHost(hostState = snackbarHostState) },
            bottomBar = {
                if (isTopLevel && !useNavRail) {
                    NavigationBar(containerColor = MaterialTheme.colorScheme.surface) {
                        topNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationBarItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(item.route) {
                                            popUpTo(Routes.INVENTORY) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (item.route == Routes.NOTIFICATIONS && unreadCount > 0) {
                                                Badge {
                                                    Text(if (unreadCount > 99) "99+" else "$unreadCount")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    }
                                },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (isTopLevel && useNavRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        topNavItems.forEach { item ->
                            val selected = currentRoute == item.route
                            NavigationRailItem(
                                selected = selected,
                                onClick = {
                                    if (!selected) {
                                        navController.navigate(item.route) {
                                            popUpTo(Routes.INVENTORY) { saveState = true }
                                            launchSingleTop = true
                                            restoreState = true
                                        }
                                    }
                                },
                                icon = {
                                    BadgedBox(
                                        badge = {
                                            if (item.route == Routes.NOTIFICATIONS && unreadCount > 0) {
                                                Badge {
                                                    Text(if (unreadCount > 99) "99+" else "$unreadCount")
                                                }
                                            }
                                        }
                                    ) {
                                        Icon(
                                            imageVector = if (selected) item.selectedIcon else item.unselectedIcon,
                                            contentDescription = item.label
                                        )
                                    }
                                },
                                label = { Text(item.label) }
                            )
                        }
                    }
                }

                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(
                        navController = navController,
                        startDestination = Routes.INVENTORY
                    ) {
                        composable(Routes.INVENTORY) {
                            InventoryScreen(
                                viewModel = viewModel,
                                onAddProduct = {
                                    viewModel.startNewProduct()
                                    navController.navigate(Routes.addProduct())
                                },
                                onOpenProductDetail = { id -> navController.navigate(Routes.detail(id)) },
                                onOpenNotifications = {
                                    navController.navigate(Routes.NOTIFICATIONS) {
                                        popUpTo(Routes.INVENTORY) { saveState = true }
                                        launchSingleTop = true
                                        restoreState = true
                                    }
                                },
                                onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                            )
                        }
                        composable(Routes.SUPPLIERS) {
                            SuppliersScreen(
                                viewModel = viewModel,
                                onViewSupplierProducts = { supplierId ->
                                    viewModel.setInventorySupplierFilter(supplierId)
                                    navController.navigate(Routes.INVENTORY) {
                                        popUpTo(Routes.INVENTORY) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                        composable(Routes.EXPIRY) {
                            ExpiryMonitorScreen(
                                viewModel = viewModel,
                                onOpenProductDetail = { id -> navController.navigate(Routes.detail(id)) },
                                onOpenSettings = { navController.navigate(Routes.SETTINGS) }
                            )
                        }
                        composable(Routes.NOTIFICATIONS) {
                            NotificationCenterScreen(
                                viewModel = viewModel,
                                onOpenProductDetail = { id -> navController.navigate(Routes.detail(id)) }
                            )
                        }
                        composable(Routes.SETTINGS) {
                            SettingsScreen(
                                viewModel = viewModel,
                                onNavigateBack = { navController.popBackStack() }
                            )
                        }
                        composable(
                            route = Routes.PRODUCT_DETAIL,
                            arguments = listOf(navArgument("productId") { type = NavType.LongType })
                        ) { entry ->
                            val productId = entry.arguments?.getLong("productId") ?: 0L
                            ProductDetailScreen(
                                productId = productId,
                                viewModel = viewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onEditProduct = { id ->
                                    viewModel.loadProductForEdit(id)
                                    navController.navigate(Routes.editProduct(id))
                                },
                                onViewSupplierProducts = { supplierId ->
                                    viewModel.setInventorySupplierFilter(supplierId)
                                    navController.navigate(Routes.INVENTORY) {
                                        popUpTo(Routes.INVENTORY) { inclusive = false }
                                        launchSingleTop = true
                                    }
                                }
                            )
                        }
                        composable(
                            route = Routes.PRODUCT_FORM,
                            arguments = listOf(
                                navArgument("productId") {
                                    type = NavType.LongType
                                    defaultValue = 0L
                                }
                            )
                        ) { entry ->
                            val productId = entry.arguments?.getLong("productId") ?: 0L
                            ProductFormScreen(
                                isEditing = productId > 0L,
                                viewModel = viewModel,
                                onNavigateBack = { navController.popBackStack() },
                                onSaved = { savedId ->
                                    navController.popBackStack()
                                    if (productId == 0L) {
                                        navController.navigate(Routes.detail(savedId))
                                    }
                                }
                            )
                        }
                    }
                }
            }
        }
    }
}
