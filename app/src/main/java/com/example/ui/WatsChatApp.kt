package com.example.ui

import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Chat
import androidx.compose.material.icons.automirrored.outlined.Chat
import androidx.compose.material.icons.filled.AddComment
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Call
import androidx.compose.material.icons.filled.Contacts
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.PersonAdd
import androidx.compose.material.icons.filled.Settings
import androidx.compose.material.icons.outlined.Call
import androidx.compose.material.icons.outlined.Contacts
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material3.Badge
import androidx.compose.material3.BadgedBox
import androidx.compose.material3.FloatingActionButton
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
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.auth.signOut
import com.example.data.firebase.ChatDataSource
import com.example.data.firebase.WatsChatRepository
import com.example.data.local.LocalChatDataSource
import com.example.data.model.ThemeMode
import com.example.data.model.UiState
import com.example.data.model.UserProfile
import com.example.data.network.WebSocketChatClient
import com.example.data.preferences.ThemePreferences
import com.example.ui.auth.AuthScreen
import com.example.ui.screens.ActiveCallDialog
import com.example.ui.screens.CallsScreen
import com.example.ui.screens.ChatDetailScreen
import com.example.ui.screens.ChatsListScreen
import com.example.ui.screens.ContactsScreen
import com.example.ui.screens.NewChatSheet
import com.example.ui.screens.SettingsAndProfileScreen
import com.example.ui.screens.UpdatesScreen
import com.example.ui.theme.WatsChatTheme
import com.example.ui.viewmodel.ChatDetailViewModel
import com.example.ui.viewmodel.MainViewModel
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.launch

private object Routes {
    const val CHATS = "chats"
    const val CONTACTS = "contacts"
    const val UPDATES = "updates"
    const val CALLS = "calls"
    const val SETTINGS = "settings"
    const val CHAT_DETAIL = "chat/{chatId}"
    fun chatDetail(chatId: String) = "chat/$chatId"
}

@Composable
fun WatsChatRootApp() {
    val context = LocalContext.current
    val themePreferences = remember(context) { ThemePreferences(context) }
    val themeMode by themePreferences.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.SYSTEM)
    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> androidx.compose.foundation.isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val localSession by themePreferences.localSessionProfile.collectAsStateWithLifecycle(initialValue = null)
    val scope = rememberCoroutineScope()

    WatsChatTheme(darkTheme = darkTheme) {
        var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }
        DisposableEffect(Unit) {
            val listener = FirebaseAuth.AuthStateListener { auth ->
                currentUser = auth.currentUser
            }
            Firebase.auth.addAuthStateListener(listener)
            onDispose { Firebase.auth.removeAuthStateListener(listener) }
        }

        when {
            currentUser != null -> {
                val uid = currentUser!!.uid
                key("cloud_$uid") {
                    AuthenticatedWatsChatShell(
                        currentUserId = uid,
                        localSessionProfile = null,
                        themePreferences = themePreferences
                    )
                }
            }
            localSession != null -> {
                val session = localSession!!
                key("local_${session.uid}") {
                    AuthenticatedWatsChatShell(
                        currentUserId = session.uid,
                        localSessionProfile = session,
                        themePreferences = themePreferences
                    )
                }
            }
            else -> {
                AuthScreen(
                    onAuthSuccess = {
                        currentUser = Firebase.auth.currentUser
                    },
                    onInstantRegister = { profile ->
                        scope.launch {
                            themePreferences.saveLocalSession(profile)
                        }
                    },
                    onSavePendingRegistration = { name, phone, photo ->
                        themePreferences.savePendingRegistration(name, phone, photo)
                    }
                )
            }
        }
    }
}

@Composable
private fun AuthenticatedWatsChatShell(
    currentUserId: String,
    localSessionProfile: UserProfile?,
    themePreferences: ThemePreferences
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val snackbarHostState = remember { SnackbarHostState() }

    val dataSource: ChatDataSource = remember(currentUserId, localSessionProfile == null) {
        if (localSessionProfile == null) {
            val db = FirebaseFirestore.getInstance(context.getString(R.string.firestore_database_id))
            WatsChatRepository(db = db, themePreferences = themePreferences)
        } else {
            LocalChatDataSource(
                context = context,
                themePreferences = themePreferences,
                initialProfile = localSessionProfile
            )
        }
    }

    val webSocketClient = remember(currentUserId) { WebSocketChatClient() }
    DisposableEffect(webSocketClient) {
        onDispose { webSocketClient.close() }
    }
    val webSocketStatus by webSocketClient.status.collectAsStateWithLifecycle()

    val mainViewModel: MainViewModel = viewModel(
        key = "${currentUserId}_${localSessionProfile == null}",
        factory = viewModelFactory {
            initializer {
                MainViewModel(
                    repository = dataSource,
                    themePreferences = themePreferences,
                    currentUserId = currentUserId
                )
            }
        }
    )

    val userProfileState by mainViewModel.userProfile.collectAsStateWithLifecycle()
    val contactsState by mainViewModel.contacts.collectAsStateWithLifecycle()
    val chatsState by mainViewModel.chats.collectAsStateWithLifecycle()
    val statusesState by mainViewModel.statuses.collectAsStateWithLifecycle()
    val callsState by mainViewModel.calls.collectAsStateWithLifecycle()
    val activeCall by mainViewModel.activeCall.collectAsStateWithLifecycle()
    val isActionBusy by mainViewModel.isActionBusy.collectAsStateWithLifecycle()
    val themeMode by mainViewModel.themeMode.collectAsStateWithLifecycle()
    val readReceiptsEnabled by mainViewModel.readReceiptsEnabled.collectAsStateWithLifecycle()
    val enterToSend by mainViewModel.enterToSend.collectAsStateWithLifecycle()
    val webSocketUrl by mainViewModel.webSocketUrl.collectAsStateWithLifecycle()
    val webSocketEnabled by mainViewModel.webSocketEnabled.collectAsStateWithLifecycle()

    val profile = (userProfileState as? UiState.Success)?.data
    LaunchedEffect(webSocketEnabled, webSocketUrl, currentUserId, profile?.displayName) {
        if (webSocketEnabled && webSocketUrl.isNotBlank()) {
            webSocketClient.connect(
                rawUrl = webSocketUrl,
                userId = currentUserId,
                displayName = profile?.displayName ?: localSessionProfile?.displayName ?: "أنا"
            )
        } else {
            webSocketClient.disconnect()
        }
    }

    LaunchedEffect(Unit) {
        mainViewModel.events.collect { message ->
            snackbarHostState.showSnackbar(message)
        }
    }

    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: Routes.CHATS
    val isTopLevelRoute = currentRoute in setOf(Routes.CHATS, Routes.CONTACTS, Routes.UPDATES, Routes.CALLS, Routes.SETTINGS)

    var showNewChatSheet by remember { mutableStateOf(false) }
    var newChatInitialGroupMode by remember { mutableStateOf(false) }
    var showStatusComposer by remember { mutableStateOf(false) }
    var showAddContactDialog by remember { mutableStateOf(false) }

    val contactsList = (contactsState as? UiState.Success)?.data.orEmpty()
    val totalUnreadChats = remember(chatsState, currentUserId) {
        (chatsState as? UiState.Success)?.data?.count {
            currentUserId !in it.archivedBy && it.unreadCountFor(currentUserId) > 0
        } ?: 0
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useNavigationRail = maxWidth >= 680.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            contentWindowInsets = WindowInsets(0, 0, 0, 0),
            bottomBar = {
                if (isTopLevelRoute && !useNavigationRail) {
                    NavigationBar {
                        NavigationBarItem(
                            selected = currentRoute == Routes.CHATS,
                            onClick = {
                                navController.navigate(Routes.CHATS) {
                                    popUpTo(Routes.CHATS) { inclusive = false }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                BadgedBox(
                                    badge = {
                                        if (totalUnreadChats > 0) {
                                            Badge { Text(totalUnreadChats.toString()) }
                                        }
                                    }
                                ) {
                                    Icon(
                                        imageVector = if (currentRoute == Routes.CHATS) Icons.AutoMirrored.Filled.Chat else Icons.AutoMirrored.Outlined.Chat,
                                        contentDescription = stringResource(R.string.tab_chats)
                                    )
                                }
                            },
                            label = { Text(stringResource(R.string.tab_chats)) },
                            modifier = Modifier.testTag("nav_chats")
                        )
                        NavigationBarItem(
                            selected = currentRoute == Routes.CONTACTS,
                            onClick = {
                                navController.navigate(Routes.CONTACTS) {
                                    popUpTo(Routes.CHATS)
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == Routes.CONTACTS) Icons.Filled.Contacts else Icons.Outlined.Contacts,
                                    contentDescription = stringResource(R.string.tab_contacts)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_contacts)) },
                            modifier = Modifier.testTag("nav_contacts")
                        )
                        NavigationBarItem(
                            selected = currentRoute == Routes.UPDATES,
                            onClick = {
                                navController.navigate(Routes.UPDATES) {
                                    popUpTo(Routes.CHATS)
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = Icons.Filled.AutoAwesome,
                                    contentDescription = stringResource(R.string.tab_updates)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_updates)) },
                            modifier = Modifier.testTag("nav_updates")
                        )
                        NavigationBarItem(
                            selected = currentRoute == Routes.CALLS,
                            onClick = {
                                navController.navigate(Routes.CALLS) {
                                    popUpTo(Routes.CHATS)
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == Routes.CALLS) Icons.Filled.Call else Icons.Outlined.Call,
                                    contentDescription = stringResource(R.string.tab_calls)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_calls)) },
                            modifier = Modifier.testTag("nav_calls")
                        )
                        NavigationBarItem(
                            selected = currentRoute == Routes.SETTINGS,
                            onClick = {
                                navController.navigate(Routes.SETTINGS) {
                                    popUpTo(Routes.CHATS)
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == Routes.SETTINGS) Icons.Filled.Settings else Icons.Outlined.Settings,
                                    contentDescription = stringResource(R.string.tab_settings)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_settings)) },
                            modifier = Modifier.testTag("nav_settings")
                        )
                    }
                }
            },
            floatingActionButton = {
                when (currentRoute) {
                    Routes.CHATS -> {
                        FloatingActionButton(
                            onClick = {
                                newChatInitialGroupMode = false
                                showNewChatSheet = true
                            },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.testTag("new_chat_fab")
                        ) {
                            Icon(Icons.Filled.AddComment, contentDescription = stringResource(R.string.new_chat))
                        }
                    }
                    Routes.CONTACTS -> {
                        FloatingActionButton(
                            onClick = { showAddContactDialog = true },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.testTag("contacts_add_fab")
                        ) {
                            Icon(Icons.Filled.PersonAdd, contentDescription = stringResource(R.string.add_by_handle))
                        }
                    }
                    Routes.UPDATES -> {
                        FloatingActionButton(
                            onClick = { showStatusComposer = true },
                            shape = RoundedCornerShape(16.dp),
                            containerColor = MaterialTheme.colorScheme.secondary,
                            contentColor = MaterialTheme.colorScheme.onSecondary,
                            modifier = Modifier.testTag("new_status_fab")
                        ) {
                            Icon(Icons.Filled.Edit, contentDescription = "حالة جديدة")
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
                if (isTopLevelRoute && useNavigationRail) {
                    NavigationRail {
                        NavigationRailItem(
                            selected = currentRoute == Routes.CHATS,
                            onClick = {
                                navController.navigate(Routes.CHATS) {
                                    popUpTo(Routes.CHATS)
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(Icons.AutoMirrored.Filled.Chat, contentDescription = stringResource(R.string.tab_chats))
                            },
                            label = { Text(stringResource(R.string.tab_chats)) }
                        )
                        NavigationRailItem(
                            selected = currentRoute == Routes.CONTACTS,
                            onClick = {
                                navController.navigate(Routes.CONTACTS) {
                                    popUpTo(Routes.CHATS)
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == Routes.CONTACTS) Icons.Filled.Contacts else Icons.Outlined.Contacts,
                                    contentDescription = stringResource(R.string.tab_contacts)
                                )
                            },
                            label = { Text(stringResource(R.string.tab_contacts)) }
                        )
                        NavigationRailItem(
                            selected = currentRoute == Routes.UPDATES,
                            onClick = {
                                navController.navigate(Routes.UPDATES) {
                                    popUpTo(Routes.CHATS)
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(Icons.Filled.AutoAwesome, contentDescription = stringResource(R.string.tab_updates))
                            },
                            label = { Text(stringResource(R.string.tab_updates)) }
                        )
                        NavigationRailItem(
                            selected = currentRoute == Routes.CALLS,
                            onClick = {
                                navController.navigate(Routes.CALLS) {
                                    popUpTo(Routes.CHATS)
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(Icons.Filled.Call, contentDescription = stringResource(R.string.tab_calls))
                            },
                            label = { Text(stringResource(R.string.tab_calls)) }
                        )
                        NavigationRailItem(
                            selected = currentRoute == Routes.SETTINGS,
                            onClick = {
                                navController.navigate(Routes.SETTINGS) {
                                    popUpTo(Routes.CHATS)
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.tab_settings))
                            },
                            label = { Text(stringResource(R.string.tab_settings)) }
                        )
                    }
                }

                NavHost(
                    navController = navController,
                    startDestination = Routes.CHATS,
                    modifier = Modifier.weight(1f)
                ) {
                    composable(Routes.CHATS) {
                        ChatsListScreen(
                            currentUserId = currentUserId,
                            userProfileState = userProfileState,
                            chatsState = chatsState,
                            onOpenChat = { chatId ->
                                navController.navigate(Routes.chatDetail(chatId))
                            },
                            onOpenSelfChat = {
                                val p = profile ?: return@ChatsListScreen
                                mainViewModel.openSelfChat(p) { chatId ->
                                    navController.navigate(Routes.chatDetail(chatId))
                                }
                            },
                            onOpenNewChatSheet = {
                                newChatInitialGroupMode = false
                                showNewChatSheet = true
                            },
                            onOpenNewGroupSheet = {
                                newChatInitialGroupMode = true
                                showNewChatSheet = true
                            },
                            onOpenSettings = {
                                navController.navigate(Routes.SETTINGS) {
                                    popUpTo(Routes.CHATS)
                                    launchSingleTop = true
                                }
                            },
                            onTogglePin = mainViewModel::toggleChatPin,
                            onToggleMute = mainViewModel::toggleChatMute,
                            onToggleArchive = mainViewModel::toggleChatArchive
                        )
                    }

                    composable(Routes.CONTACTS) {
                        ContactsScreen(
                            currentUserId = currentUserId,
                            userProfile = profile,
                            contactsState = contactsState,
                            statusesState = statusesState,
                            isBusy = isActionBusy,
                            showAddDialogExternal = showAddContactDialog,
                            onDismissAddDialogExternal = { showAddContactDialog = false },
                            onOpenAddDialog = { showAddContactDialog = true },
                            onAddContactByHandle = { handle, onAdded ->
                                mainViewModel.addContactByHandle(handle) {
                                    onAdded()
                                }
                            },
                            onStartChat = { p, contact ->
                                mainViewModel.openDirectChat(p, contact) { chatId ->
                                    navController.navigate(Routes.chatDetail(chatId))
                                }
                            },
                            onOpenSelfChat = { p ->
                                mainViewModel.openSelfChat(p) { chatId ->
                                    navController.navigate(Routes.chatDetail(chatId))
                                }
                            },
                            onStartCall = { receiverUid, receiverName, callType ->
                                val p = profile ?: return@ContactsScreen
                                mainViewModel.startCall(p, receiverUid, receiverName, callType)
                            },
                            onToggleBlock = mainViewModel::toggleBlockContact,
                            onDeleteContact = mainViewModel::deleteContact,
                            onRetryInit = mainViewModel::retryInitialization
                        )
                    }

                    composable(Routes.UPDATES) {
                        UpdatesScreen(
                            currentUserId = currentUserId,
                            userProfile = profile,
                            contacts = contactsList,
                            statusesState = statusesState,
                            isBusy = isActionBusy,
                            showComposerExternal = showStatusComposer,
                            onDismissComposerExternal = { showStatusComposer = false },
                            onOpenComposer = { showStatusComposer = true },
                            onPostStatus = mainViewModel::postStatus,
                            onMarkSeen = mainViewModel::markStatusSeen,
                            onDeleteStatus = mainViewModel::deleteStatus
                        )
                    }

                    composable(Routes.CALLS) {
                        CallsScreen(
                            currentUserId = currentUserId,
                            callsState = callsState,
                            onRedial = { receiverUid, receiverName, callType ->
                                val p = profile ?: return@CallsScreen
                                mainViewModel.startCall(p, receiverUid, receiverName, callType)
                            },
                            onDeleteCall = mainViewModel::deleteCall
                        )
                    }

                    composable(Routes.SETTINGS) {
                        SettingsAndProfileScreen(
                            userProfile = profile,
                            themeMode = themeMode,
                            readReceiptsEnabled = readReceiptsEnabled,
                            enterToSend = enterToSend,
                            webSocketUrl = webSocketUrl,
                            webSocketEnabled = webSocketEnabled,
                            webSocketStatus = webSocketStatus,
                            isCloudBacked = mainViewModel.isCloudBacked,
                            isBusy = isActionBusy,
                            onChangeThemeMode = mainViewModel::setThemeMode,
                            onToggleReadReceipts = mainViewModel::setReadReceipts,
                            onToggleEnterToSend = mainViewModel::setEnterToSend,
                            onSaveWebSocketConfig = mainViewModel::setWebSocketConfig,
                            onUpdateProfile = mainViewModel::updateProfile,
                            onCopyHandle = { handle ->
                                scope.launch {
                                    snackbarHostState.showSnackbar("تم نسخ المعرّف @$handle")
                                }
                            },
                            onLinkGoogleCloudClick = {
                                scope.launch {
                                    profile?.let {
                                        themePreferences.savePendingRegistration(
                                            name = it.displayName,
                                            phone = it.phoneNumber,
                                            photoBase64 = it.photoBase64
                                        )
                                    }
                                    onGoogleSignInClicked(
                                        context = context,
                                        credentialManager = credentialManager,
                                        onAuthSuccess = {
                                            scope.launch {
                                                themePreferences.clearLocalSession()
                                                snackbarHostState.showSnackbar("تم ربط حسابك السحابي بنجاح")
                                            }
                                        },
                                        onAuthError = { msg ->
                                            scope.launch { snackbarHostState.showSnackbar(msg) }
                                        },
                                        scope = scope,
                                        onAuthCancelled = { _ ->
                                            scope.launch {
                                                snackbarHostState.showSnackbar("تعذر فتح حساب Google على هذا الجهاز حالياً")
                                            }
                                        }
                                    )
                                }
                            },
                            onSignOutClick = {
                                scope.launch {
                                    webSocketClient.disconnect()
                                    themePreferences.clearLocalSession()
                                }
                                signOut(
                                    credentialManager = credentialManager,
                                    scope = scope,
                                    onBeforeAuthSignOut = {
                                        mainViewModel.prepareSignOutCleanup()
                                    }
                                )
                            }
                        )
                    }

                    composable(
                        route = Routes.CHAT_DETAIL,
                        arguments = listOf(navArgument("chatId") { type = NavType.StringType })
                    ) { entry ->
                        val chatId = entry.arguments?.getString("chatId").orEmpty()
                        val chatDetailVm: ChatDetailViewModel = viewModel(
                            key = "${currentUserId}_$chatId",
                            factory = viewModelFactory {
                                initializer {
                                    ChatDetailViewModel(
                                        repository = dataSource,
                                        currentUserId = currentUserId,
                                        chatId = chatId,
                                        webSocketClient = webSocketClient
                                    )
                                }
                            }
                        )

                        ChatDetailScreen(
                            viewModel = chatDetailVm,
                            userProfile = profile,
                            readReceiptsEnabled = readReceiptsEnabled,
                            enterToSend = enterToSend,
                            webSocketUrl = webSocketUrl,
                            webSocketEnabled = webSocketEnabled,
                            onSaveWebSocketConfig = mainViewModel::setWebSocketConfig,
                            onBack = { navController.popBackStack() },
                            onStartCall = { receiverUid, receiverName, callType ->
                                val p = profile ?: return@ChatDetailScreen
                                mainViewModel.startCall(p, receiverUid, receiverName, callType)
                            }
                        )
                    }
                }
            }
        }
    }

    if (showNewChatSheet) {
        NewChatSheet(
            userProfile = profile,
            contactsState = contactsState,
            isBusy = isActionBusy,
            initialGroupMode = newChatInitialGroupMode,
            onDismiss = { showNewChatSheet = false },
            onOpenSelfChat = { p ->
                showNewChatSheet = false
                mainViewModel.openSelfChat(p) { chatId ->
                    navController.navigate(Routes.chatDetail(chatId))
                }
            },
            onOpenDirectChat = { p, contact ->
                showNewChatSheet = false
                mainViewModel.openDirectChat(p, contact) { chatId ->
                    navController.navigate(Routes.chatDetail(chatId))
                }
            },
            onAddContactByHandle = { handle ->
                mainViewModel.addContactByHandle(handle)
            },
            onCreateGroup = { p, title, members ->
                showNewChatSheet = false
                mainViewModel.createGroupChat(p, title, members) { chatId ->
                    navController.navigate(Routes.chatDetail(chatId))
                }
            }
        )
    }

    activeCall?.let { call ->
        ActiveCallDialog(
            call = call,
            currentUserId = currentUserId,
            onEndCall = { duration ->
                mainViewModel.endActiveCall(duration)
            }
        )
    }
}
