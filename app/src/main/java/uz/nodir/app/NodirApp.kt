package uz.nodir.app

import androidx.compose.animation.EnterTransition
import androidx.compose.animation.ExitTransition
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.consumeWindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AccountBalanceWallet
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Inbox
import androidx.compose.material.icons.rounded.People
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.ReceiptLong
import androidx.compose.material.icons.rounded.Storefront
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import uz.nodir.app.studio.BasicsScreen
import uz.nodir.app.studio.ChatScreen
import uz.nodir.app.studio.DesignCardScreen
import uz.nodir.app.studio.EditScreen
import uz.nodir.app.studio.GeneratingScreen
import uz.nodir.app.studio.MastersForDesignScreen
import uz.nodir.app.studio.MyDesignsScreen
import uz.nodir.app.studio.QuotesRequestedScreen
import uz.nodir.app.studio.ResultsScreen
import uz.nodir.app.studio.StudioStartScreen
import uz.nodir.app.studio.StudioViewModel
import uz.nodir.app.studio.UploadScreen
import uz.nodir.app.ui.customer.CategoryScreen
import uz.nodir.app.ui.customer.FriendsScreen
import uz.nodir.app.ui.customer.HomeScreen
import uz.nodir.app.ui.customer.MasterProfileScreen
import uz.nodir.app.ui.customer.NotificationsScreen
import uz.nodir.app.ui.customer.OrderDetailScreen
import uz.nodir.app.ui.customer.OrdersScreen
import uz.nodir.app.ui.customer.PieceDetailScreen
import uz.nodir.app.ui.customer.ProfileScreen
import uz.nodir.app.ui.master.MasterEarningsScreen
import uz.nodir.app.ui.master.MasterOrderDetailScreen
import uz.nodir.app.ui.master.MasterOrdersScreen
import uz.nodir.app.ui.master.MasterProfileTabScreen
import uz.nodir.app.ui.master.MasterRequestsScreen
import uz.nodir.app.ui.master.MasterShopScreen
import uz.nodir.app.ui.onboarding.IntroScreen
import uz.nodir.app.ui.onboarding.LanguageScreen
import uz.nodir.app.ui.onboarding.NameScreen
import uz.nodir.app.ui.onboarding.OtpScreen
import uz.nodir.app.ui.onboarding.PhoneScreen
import uz.nodir.app.ui.onboarding.RoleScreen
import uz.nodir.app.ui.onboarding.SplashScreen
import uz.nodir.app.ui.theme.NodirColors
import uz.nodir.app.ui.theme.NodirType

object Routes {
    const val Splash = "splash"
    const val Language = "language"
    const val Intro = "intro"
    const val RoleChoice = "role"
    const val Phone = "phone"
    const val Otp = "otp"
    const val Name = "name"

    const val Home = "home"
    const val Orders = "orders"
    const val Friends = "friends"
    const val Profile = "profile"
    const val Category = "category/{type}"
    const val Piece = "piece/{id}"
    const val Master = "master/{id}"
    const val Order = "order/{id}"
    const val MyDesigns = "mydesigns"
    const val Notifications = "notifications"

    const val Studio = "studio"
    const val Upload = "studio/upload"
    const val Basics = "studio/basics"
    const val Generating = "studio/generating"
    const val Results = "studio/results"
    const val Edit = "studio/edit"
    const val Chat = "studio/chat"
    const val Card = "studio/card"
    const val Masters = "studio/masters"
    const val Quotes = "studio/quotes"

    const val MOrders = "m/orders"
    const val MRequests = "m/requests"
    const val MShop = "m/shop"
    const val MEarnings = "m/earnings"
    const val MProfile = "m/profile"
    const val MOrder = "m/order/{id}"

    fun category(type: String) = "category/$type"
    fun piece(id: String) = "piece/$id"
    fun master(id: String) = "master/$id"
    fun order(id: String) = "order/$id"
    fun mOrder(id: String) = "m/order/$id"
}

enum class UserRole { Customer, Master }

/** App-wide state for the prototype: chosen role, language and name. */
class AppState {
    var role by mutableStateOf(UserRole.Customer)
    var language by mutableStateOf("English")
    var userName by mutableStateOf("Malika")
    var signedIn by mutableStateOf(false)
}

private val customerTabs = listOf(Routes.Home, Routes.Orders, Routes.Friends, Routes.Profile)
private val masterTabs = listOf(Routes.MOrders, Routes.MRequests, Routes.MShop, Routes.MEarnings, Routes.MProfile)

@Composable
fun NodirApp() {
    val nav = rememberNavController()
    val app = remember { AppState() }
    val studio: StudioViewModel = viewModel()
    val studioState by studio.state.collectAsStateWithLifecycle()
    val snackbar = remember { SnackbarHostState() }
    val backStack by nav.currentBackStackEntryAsState()
    val route = backStack?.destination?.route

    LaunchedEffect(app.language) { studio.setLanguage(app.language) }
    LaunchedEffect(studioState.notice) {
        studioState.notice?.let {
            snackbar.showSnackbar(it)
            studio.consumeNotice()
        }
    }

    Scaffold(
        containerColor = NodirColors.Background,
        snackbarHost = { SnackbarHost(snackbar) },
        bottomBar = {
            when (route) {
                in customerTabs -> CustomerBottomBar(route, nav) { studio.startNew(); nav.navigate(Routes.Studio) }
                in masterTabs -> MasterBottomBar(route, nav)
                else -> Unit
            }
        },
    ) { padding ->
        NavHost(
            navController = nav,
            startDestination = Routes.Splash,
            modifier = Modifier.fillMaxSize().padding(padding).consumeWindowInsets(padding),
            enterTransition = { fadeIn(tween(220)) },
            exitTransition = { fadeOut(tween(200)) },
            popEnterTransition = { fadeIn(tween(220)) },
            popExitTransition = { fadeOut(tween(200)) },
        ) {
            // Onboarding
            composable(Routes.Splash, enterTransition = { EnterTransition.None }, exitTransition = { ExitTransition.None }) {
                SplashScreen { nav.navigate(Routes.Language) { popUpTo(Routes.Splash) { inclusive = true } } }
            }
            composable(Routes.Language) { LanguageScreen(app.language, { app.language = it }) { nav.navigate(Routes.Intro) } }
            composable(Routes.Intro) { IntroScreen { nav.navigate(Routes.RoleChoice) } }
            composable(Routes.RoleChoice) {
                RoleScreen(
                    onCustomer = { app.role = UserRole.Customer; nav.navigate(Routes.Phone) },
                    onMaster = { app.role = UserRole.Master; nav.navigate(Routes.Phone) },
                    onGuest = { app.role = UserRole.Customer; goHome(nav, app) },
                )
            }
            composable(Routes.Phone) { PhoneScreen(onBack = { nav.popBackStack() }) { nav.navigate(Routes.Otp) } }
            composable(Routes.Otp) { OtpScreen(onBack = { nav.popBackStack() }) { nav.navigate(Routes.Name) } }
            composable(Routes.Name) {
                NameScreen(app.userName, { app.userName = it }, onBack = { nav.popBackStack() }) { app.signedIn = true; goHome(nav, app) }
            }

            // Customer
            composable(Routes.Home) {
                HomeScreen(
                    nav = nav, userName = app.userName, studio = studio,
                    onDesignWithAi = { studio.startNew(); nav.navigate(Routes.Studio) },
                )
            }
            composable(Routes.Orders) { OrdersScreen(nav) { studio.startNew(); nav.navigate(Routes.Studio) } }
            composable(Routes.Friends) { FriendsScreen() }
            composable(Routes.Profile) {
                ProfileScreen(nav, app.userName, studioState.saved.size, onSwitchRole = { app.role = UserRole.Master; goHome(nav, app) })
            }
            composable(Routes.Category, arguments = listOf(navArgument("type") { type = NavType.StringType })) {
                CategoryScreen(it.arguments?.getString("type").orEmpty(), nav) { type -> studio.startNew(type); nav.navigate(Routes.Studio) }
            }
            composable(Routes.Piece, arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                PieceDetailScreen(it.arguments?.getString("id").orEmpty(), nav)
            }
            composable(Routes.Master, arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                MasterProfileScreen(it.arguments?.getString("id").orEmpty(), nav) { studio.startNew(); nav.navigate(Routes.Studio) }
            }
            composable(Routes.Order, arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                OrderDetailScreen(it.arguments?.getString("id").orEmpty(), nav)
            }
            composable(Routes.Notifications) { NotificationsScreen(nav) }
            composable(Routes.MyDesigns) { MyDesignsScreen(studio, nav) }

            // AI design studio
            composable(Routes.Studio) { StudioStartScreen(studio, nav) }
            composable(Routes.Upload) { UploadScreen(studio, nav) }
            composable(Routes.Basics) { BasicsScreen(studio, nav) }
            composable(Routes.Generating) { GeneratingScreen(studio, nav) }
            composable(Routes.Results) { ResultsScreen(studio, nav) }
            composable(Routes.Edit) { EditScreen(studio, nav) }
            composable(Routes.Chat) { ChatScreen(studio, nav) }
            composable(Routes.Card) { DesignCardScreen(studio, nav) }
            composable(Routes.Masters) { MastersForDesignScreen(studio, nav) }
            composable(Routes.Quotes) { QuotesRequestedScreen(studio, nav) }

            // Master
            composable(Routes.MOrders) { MasterOrdersScreen(nav) }
            composable(Routes.MRequests) { MasterRequestsScreen() }
            composable(Routes.MShop) { MasterShopScreen() }
            composable(Routes.MEarnings) { MasterEarningsScreen() }
            composable(Routes.MProfile) { MasterProfileTabScreen(onSwitch = { app.role = UserRole.Customer; goHome(nav, app) }) }
            composable(Routes.MOrder, arguments = listOf(navArgument("id") { type = NavType.StringType })) {
                MasterOrderDetailScreen(it.arguments?.getString("id").orEmpty(), nav)
            }
        }
    }
}

private fun goHome(nav: NavHostController, app: AppState) {
    val home = if (app.role == UserRole.Master) Routes.MOrders else Routes.Home
    nav.navigate(home) { popUpTo(0) { inclusive = true }; launchSingleTop = true }
}

private fun NavHostController.switchTab(route: String) {
    val root = if (route in masterTabs) Routes.MOrders else Routes.Home
    navigate(route) {
        popUpTo(root) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@Composable
private fun TabItem(icon: ImageVector, label: String, selected: Boolean, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier
            .clip(CircleShape)
            .clickable(onClick = onClick)
            .semantics { role = Role.Tab }
            .padding(vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Icon(icon, contentDescription = null, tint = if (selected) NodirColors.Primary else NodirColors.TextSecondary)
        Spacer(Modifier.height(2.dp))
        Text(
            label,
            style = NodirType.Caption.copy(fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium),
            color = if (selected) NodirColors.Primary else NodirColors.TextSecondary,
        )
    }
}

@Composable
private fun CustomerBottomBar(route: String?, nav: NavHostController, onCreate: () -> Unit) {
    Column(Modifier.background(NodirColors.Surface).windowInsetsPadding(WindowInsets.navigationBars)) {
        HorizontalDivider(color = NodirColors.Border)
        Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
            TabItem(Icons.Rounded.Home, "Home", route == Routes.Home, Modifier.weight(1f)) { nav.switchTab(Routes.Home) }
            TabItem(Icons.Rounded.ReceiptLong, "Orders", route == Routes.Orders, Modifier.weight(1f)) { nav.switchTab(Routes.Orders) }
            // Create: the raised accent button that opens the AI design studio.
            Box(Modifier.weight(1f), contentAlignment = Alignment.Center) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.offset(y = (-10).dp)) {
                    Box(
                        Modifier
                            .size(58.dp)
                            .shadow(8.dp, CircleShape)
                            .clip(CircleShape)
                            .background(NodirColors.Primary)
                            .clickable(onClick = onCreate)
                            .semantics { role = Role.Button },
                        contentAlignment = Alignment.Center,
                    ) { Icon(Icons.Rounded.AutoAwesome, contentDescription = "Create with AI", tint = Color.White) }
                    Text("Create", style = NodirType.Caption.copy(fontWeight = FontWeight.Bold), color = NodirColors.Primary)
                }
            }
            TabItem(Icons.Rounded.People, "Friends", route == Routes.Friends, Modifier.weight(1f)) { nav.switchTab(Routes.Friends) }
            TabItem(Icons.Rounded.Person, "Profile", route == Routes.Profile, Modifier.weight(1f)) { nav.switchTab(Routes.Profile) }
        }
    }
}

@Composable
private fun MasterBottomBar(route: String?, nav: NavHostController) {
    Column(Modifier.background(NodirColors.Surface).windowInsetsPadding(WindowInsets.navigationBars)) {
        HorizontalDivider(color = NodirColors.Border)
        Row(Modifier.fillMaxWidth().height(64.dp), verticalAlignment = Alignment.CenterVertically) {
            TabItem(Icons.Rounded.ReceiptLong, "Orders", route == Routes.MOrders, Modifier.weight(1f)) { nav.switchTab(Routes.MOrders) }
            TabItem(Icons.Rounded.Inbox, "Requests", route == Routes.MRequests, Modifier.weight(1f)) { nav.switchTab(Routes.MRequests) }
            TabItem(Icons.Rounded.Storefront, "Shop", route == Routes.MShop, Modifier.weight(1f)) { nav.switchTab(Routes.MShop) }
            TabItem(Icons.Rounded.AccountBalanceWallet, "Earnings", route == Routes.MEarnings, Modifier.weight(1f)) { nav.switchTab(Routes.MEarnings) }
            TabItem(Icons.Rounded.Person, "Profile", route == Routes.MProfile, Modifier.weight(1f)) { nav.switchTab(Routes.MProfile) }
        }
    }
}
