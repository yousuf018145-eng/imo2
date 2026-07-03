package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
import androidx.compose.material.icons.outlined.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.*
import com.example.ui.ActiveCallState
import com.example.ui.ImoViewModel
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(
    viewModel: ImoViewModel,
    onNavigateToChat: (String) -> Unit,
    onNavigateToAddContact: () -> Unit,
    onNavigateToSettings: () -> Unit
) {
    var selectedTab by remember { mutableIntStateOf(0) }
    val chats by viewModel.chats.collectAsStateWithLifecycle()
    val contacts by viewModel.contacts.collectAsStateWithLifecycle()
    val favoriteContacts by viewModel.favoriteContacts.collectAsStateWithLifecycle()
    val callHistory by viewModel.callHistory.collectAsStateWithLifecycle()
    val activeStatuses by viewModel.activeStatuses.collectAsStateWithLifecycle()
    val appSettings by viewModel.appSettings.collectAsStateWithLifecycle()
    val syncStatus by viewModel.syncStatus.collectAsStateWithLifecycle()
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()
    
    var searchQuery by remember { mutableStateOf("") }
    var isSearchActive by remember { mutableStateOf(false) }

    val coroutineScope = rememberCoroutineScope()

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    if (isSearchActive) {
                        TextField(
                            value = searchQuery,
                            onValueChange = { searchQuery = it },
                            placeholder = { Text("Search chats, contacts...", color = Color.Gray) },
                            singleLine = true,
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color.Transparent,
                                unfocusedContainerColor = Color.Transparent,
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                cursorColor = Color(0xFF1E88E5)
                            ),
                            modifier = Modifier.fillMaxWidth().testTag("main_search_input")
                        )
                    } else {
                        Text(
                            text = when (selectedTab) {
                                0 -> "imo2 Chats"
                                1 -> "Contacts"
                                2 -> "Call Logs"
                                3 -> "Statuses"
                                else -> "Settings"
                            },
                            fontWeight = FontWeight.Bold,
                            color = Color.White
                        )
                    }
                },
                actions = {
                    if (isSearchActive) {
                        IconButton(onClick = {
                            isSearchActive = false
                            searchQuery = ""
                        }) {
                            Icon(Icons.Default.Close, contentDescription = "Close search", tint = Color.White)
                        }
                    } else {
                        IconButton(onClick = { isSearchActive = true }) {
                            Icon(Icons.Default.Search, contentDescription = "Search", tint = Color.White)
                        }
                    }

                    // Cloudflare Sync Trigger
                    Box(modifier = Modifier.padding(end = 8.dp)) {
                        IconButton(
                            onClick = { viewModel.syncCloudflare() },
                            modifier = Modifier.testTag("cloudflare_sync_btn")
                        ) {
                            Icon(
                                imageVector = if (syncStatus == "Syncing...") Icons.Default.Sync else Icons.Default.CloudQueue,
                                contentDescription = "Cloudflare Sync",
                                tint = if (syncStatus == "Syncing...") Color(0xFFFFB300) else Color(0xFF4CAF50)
                            )
                        }
                    }

                    // Logout Quick Action
                    IconButton(onClick = { viewModel.logout() }) {
                        Icon(Icons.Default.Logout, contentDescription = "Log out", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = Color(0xFF0F172A),
                    titleContentColor = Color.White
                )
            )
        },
        bottomBar = {
            NavigationBar(
                containerColor = Color(0xFF0F172A),
                contentColor = Color.White,
                windowInsets = WindowInsets.navigationBars
            ) {
                NavigationBarItem(
                    selected = selectedTab == 0,
                    onClick = { selectedTab = 0 },
                    icon = {
                        val unreadCount = chats.sumOf { it.unreadCount }
                        BadgedBox(badge = {
                            if (unreadCount > 0) {
                                Badge(containerColor = Color.Red, contentColor = Color.White) {
                                    Text(unreadCount.toString())
                                }
                            }
                        }) {
                            Icon(
                                imageVector = if (selectedTab == 0) Icons.Default.ChatBubble else Icons.Default.ChatBubbleOutline,
                                contentDescription = "Chats"
                            )
                        }
                    },
                    label = { Text("Chats", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF1E88E5),
                        selectedTextColor = Color(0xFF1E88E5),
                        indicatorColor = Color(0xFF1E293B),
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray
                    ),
                    modifier = Modifier.testTag("nav_chats_tab")
                )

                NavigationBarItem(
                    selected = selectedTab == 1,
                    onClick = { selectedTab = 1 },
                    icon = { Icon(Icons.Default.People, contentDescription = "Contacts") },
                    label = { Text("Contacts", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF1E88E5),
                        selectedTextColor = Color(0xFF1E88E5),
                        indicatorColor = Color(0xFF1E293B),
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray
                    ),
                    modifier = Modifier.testTag("nav_contacts_tab")
                )

                NavigationBarItem(
                    selected = selectedTab == 2,
                    onClick = { selectedTab = 2 },
                    icon = { Icon(Icons.Default.Call, contentDescription = "Calls") },
                    label = { Text("Calls", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF1E88E5),
                        selectedTextColor = Color(0xFF1E88E5),
                        indicatorColor = Color(0xFF1E293B),
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray
                    ),
                    modifier = Modifier.testTag("nav_calls_tab")
                )

                NavigationBarItem(
                    selected = selectedTab == 3,
                    onClick = { selectedTab = 3 },
                    icon = {
                        val activeStatusCount = activeStatuses.size
                        BadgedBox(badge = {
                            if (activeStatusCount > 0) {
                                Badge(containerColor = Color(0xFF4CAF50)) {
                                    Text(activeStatusCount.toString())
                                }
                            }
                        }) {
                            Icon(Icons.Default.Timelapse, contentDescription = "Statuses")
                        }
                    },
                    label = { Text("Status", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF1E88E5),
                        selectedTextColor = Color(0xFF1E88E5),
                        indicatorColor = Color(0xFF1E293B),
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray
                    ),
                    modifier = Modifier.testTag("nav_status_tab")
                )

                NavigationBarItem(
                    selected = selectedTab == 4,
                    onClick = { selectedTab = 4 },
                    icon = { Icon(Icons.Default.Settings, contentDescription = "Settings") },
                    label = { Text("Settings", fontSize = 11.sp) },
                    colors = NavigationBarItemDefaults.colors(
                        selectedIconColor = Color(0xFF1E88E5),
                        selectedTextColor = Color(0xFF1E88E5),
                        indicatorColor = Color(0xFF1E293B),
                        unselectedIconColor = Color.Gray,
                        unselectedTextColor = Color.Gray
                    ),
                    modifier = Modifier.testTag("nav_settings_tab")
                )
            }
        },
        floatingActionButton = {
            if (selectedTab == 1) {
                FloatingActionButton(
                    onClick = onNavigateToAddContact,
                    containerColor = Color(0xFF1E88E5),
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_contact_fab")
                ) {
                    Icon(Icons.Default.PersonAdd, contentDescription = "Add Contact")
                }
            } else if (selectedTab == 3) {
                FloatingActionButton(
                    onClick = {
                        // Quick status creation trigger
                        viewModel.addStatus(
                            statusType = "TEXT",
                            content = "imo2 is blazing fast! 🔥",
                            bgColorHex = "#E17055"
                        )
                    },
                    containerColor = Color(0xFF4CAF50),
                    contentColor = Color.White,
                    modifier = Modifier.testTag("add_status_fab")
                ) {
                    Icon(Icons.Default.Edit, contentDescription = "Add Status")
                }
            }
        },
        containerColor = Color(0xFF0B0F19)
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            when (selectedTab) {
                0 -> ChatsTab(chats, searchQuery, onNavigateToChat)
                1 -> ContactsTab(contacts, favoriteContacts, searchQuery, onNavigateToChat, viewModel)
                2 -> CallsTab(callHistory, viewModel)
                3 -> StatusTab(activeStatuses, viewModel)
                4 -> SettingsTab(appSettings, viewModel, currentUser)
            }
        }
    }
}

// 1. CHATS TAB
@Composable
fun ChatsTab(
    chats: List<ChatEntity>,
    query: String,
    onNavigateToChat: (String) -> Unit
) {
    val filteredChats = chats.filter {
        it.chatName.contains(query, ignoreCase = true) || it.lastMessageText.contains(query, ignoreCase = true)
    }

    if (filteredChats.isEmpty()) {
        EmptyStateView(
            icon = Icons.Outlined.ChatBubble,
            title = "No active conversations",
            desc = "Search for a contact to initiate messaging or calling."
        )
    } else {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(top = 8.dp, bottom = 8.dp)
        ) {
            items(filteredChats) { chat ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable { onNavigateToChat(chat.chatId) }
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    // Profile picture simulation
                    Box(
                        modifier = Modifier
                            .size(54.dp)
                            .clip(CircleShape)
                            .background(Color(0xFF1E293B)),
                        contentAlignment = Alignment.Center
                    ) {
                        Text(
                            text = chat.chatName.take(2).uppercase(),
                            color = Color.White,
                            fontWeight = FontWeight.Bold,
                            fontSize = 18.sp
                        )
                    }

                    Spacer(modifier = Modifier.width(16.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text(
                                text = chat.chatName,
                                fontWeight = FontWeight.SemiBold,
                                color = Color.White,
                                fontSize = 16.sp
                            )
                            Text(
                                text = formatTime(chat.lastMessageTimestamp),
                                color = Color.Gray,
                                fontSize = 12.sp
                            )
                        }

                        Spacer(modifier = Modifier.height(4.dp))

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text(
                                text = if (chat.typingStatus.isNotEmpty()) "typing..." else chat.lastMessageText,
                                color = if (chat.typingStatus.isNotEmpty()) Color(0xFF4CAF50) else Color.LightGray,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                fontSize = 14.sp,
                                modifier = Modifier.weight(1f)
                            )

                            if (chat.unreadCount > 0) {
                                Box(
                                    modifier = Modifier
                                        .padding(start = 8.dp)
                                        .background(Color.Red, CircleShape)
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = chat.unreadCount.toString(),
                                        color = Color.White,
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider(color = Color.White.copy(alpha = 0.08f), modifier = Modifier.padding(horizontal = 16.dp))
            }
        }
    }
}

// 2. CONTACTS TAB
@Composable
fun ContactsTab(
    contacts: List<ContactEntity>,
    favorites: List<ContactEntity>,
    query: String,
    onNavigateToChat: (String) -> Unit,
    viewModel: ImoViewModel
) {
    val filteredContacts = contacts.filter {
        it.name.contains(query, ignoreCase = true) || it.username.contains(query, ignoreCase = true)
    }

    if (filteredContacts.isEmpty()) {
        EmptyStateView(
            icon = Icons.Outlined.People,
            title = "No contacts found",
            desc = "Tap on the bottom right '+' button to insert a new contact."
        )
    } else {
        LazyColumn(modifier = Modifier.fillMaxSize()) {
            if (favorites.isNotEmpty()) {
                item {
                    Text(
                        text = "Favorites",
                        fontWeight = FontWeight.Bold,
                        color = Color(0xFF1E88E5),
                        fontSize = 13.sp,
                        modifier = Modifier.padding(start = 16.dp, top = 16.dp, bottom = 8.dp)
                    )
                }
                items(favorites) { contact ->
                    ContactRow(contact, onNavigateToChat, viewModel)
                }
                item { Spacer(modifier = Modifier.height(12.dp)) }
            }

            item {
                Text(
                    text = "All Contacts",
                    fontWeight = FontWeight.Bold,
                    color = Color.White.copy(alpha = 0.6f),
                    fontSize = 13.sp,
                    modifier = Modifier.padding(start = 16.dp, top = 8.dp, bottom = 8.dp)
                )
            }

            items(filteredContacts) { contact ->
                ContactRow(contact, onNavigateToChat, viewModel)
            }
        }
    }
}

@Composable
fun ContactRow(
    contact: ContactEntity,
    onNavigateToChat: (String) -> Unit,
    viewModel: ImoViewModel
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onNavigateToChat(contact.contactId) }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Avatar representation with Online Ring indicator
        Box(
            modifier = Modifier.size(50.dp),
            contentAlignment = Alignment.BottomEnd
        ) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .border(
                        width = 2.dp,
                        color = if (contact.onlineStatus == "Online") Color(0xFF4CAF50) else Color.Transparent,
                        shape = CircleShape
                    )
                    .padding(3.dp)
                    .clip(CircleShape)
                    .background(Color(0xFF1E293B)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = contact.name.take(2).uppercase(),
                    color = Color.White,
                    fontWeight = FontWeight.Bold,
                    fontSize = 16.sp
                )
            }
            if (contact.onlineStatus == "Online") {
                Box(
                    modifier = Modifier
                        .size(12.dp)
                        .background(Color(0xFF4CAF50), CircleShape)
                        .border(1.5.dp, Color(0xFF0B0F19), CircleShape)
                )
            }
        }

        Spacer(modifier = Modifier.width(16.dp))

        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = contact.name,
                color = Color.White,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp
            )
            Text(
                text = contact.about,
                color = Color.Gray,
                fontSize = 13.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Call Action Quick buttons
        IconButton(onClick = { viewModel.startCall(contact.contactId, "VOICE") }) {
            Icon(Icons.Default.Call, contentDescription = "Voice Call", tint = Color(0xFF4CAF50))
        }

        IconButton(onClick = { viewModel.startCall(contact.contactId, "VIDEO") }) {
            Icon(Icons.Default.Videocam, contentDescription = "Video Call", tint = Color(0xFF1E88E5))
        }
    }
    HorizontalDivider(color = Color.White.copy(alpha = 0.05f), modifier = Modifier.padding(horizontal = 16.dp))
}

// 3. CALLS TAB
@Composable
fun CallsTab(
    calls: List<CallHistoryEntity>,
    viewModel: ImoViewModel
) {
    if (calls.isEmpty()) {
        EmptyStateView(
            icon = Icons.Outlined.Call,
            title = "Call Log is empty",
            desc = "Your connected audio and video call histories will log here."
        )
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text("Recent Sessions", color = Color.White, fontWeight = FontWeight.Bold, fontSize = 16.sp)
                Text(
                    "Clear Logs",
                    color = Color.Red,
                    fontWeight = FontWeight.Medium,
                    fontSize = 14.sp,
                    modifier = Modifier
                        .clickable { viewModel.clearCallHistory() }
                        .testTag("clear_calls_btn")
                )
            }

            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(calls) { call ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 16.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(48.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1E293B)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = call.contactName.take(2).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = call.contactName,
                                color = if (call.direction == "MISSED") Color.Red else Color.White,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp
                            )
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Icon(
                                    imageVector = when (call.direction) {
                                        "INCOMING" -> Icons.Default.CallReceived
                                        "OUTGOING" -> Icons.Default.CallMade
                                        else -> Icons.Default.CallMissed
                                    },
                                    contentDescription = null,
                                    tint = if (call.direction == "MISSED") Color.Red else Color.Gray,
                                    modifier = Modifier.size(14.dp)
                                )
                                Spacer(modifier = Modifier.width(4.dp))
                                Text(
                                    text = "${formatTime(call.timestamp)} • ${call.callType}",
                                    color = Color.Gray,
                                    fontSize = 13.sp
                                )
                            }
                        }

                        if (call.durationSeconds > 0) {
                            Text(
                                text = formatDuration(call.durationSeconds),
                                color = Color.Gray,
                                fontSize = 13.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        IconButton(
                            onClick = { viewModel.startCall(call.contactId, call.callType) }
                        ) {
                            Icon(
                                imageVector = if (call.callType == "VIDEO") Icons.Default.Videocam else Icons.Default.Call,
                                contentDescription = "Redial",
                                tint = Color(0xFF1E88E5)
                            )
                        }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.05f), modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }
    }
}

// 4. STATUS TAB
@Composable
fun StatusTab(
    statuses: List<StatusEntity>,
    viewModel: ImoViewModel
) {
    var viewedStatus by remember { mutableStateOf<StatusEntity?>(null) }

    if (statuses.isEmpty()) {
        EmptyStateView(
            icon = Icons.Outlined.Timelapse,
            title = "No status updates",
            desc = "Share what's on your mind! Touch the edit button below to write."
        )
    } else {
        Column(modifier = Modifier.fillMaxSize()) {
            Text(
                text = "Recent Status Updates",
                fontWeight = FontWeight.Bold,
                color = Color.White,
                fontSize = 16.sp,
                modifier = Modifier.padding(16.dp)
            )

            LazyColumn(modifier = Modifier.fillMaxWidth()) {
                items(statuses) { status ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { viewedStatus = status }
                            .padding(horizontal = 16.dp, vertical = 12.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        // Ring around avatar represent a status story bubble
                        Box(
                            modifier = Modifier
                                .size(56.dp)
                                .border(2.5.dp, Color(0xFF4CAF50), CircleShape)
                                .padding(4.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1E293B)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = status.username.take(2).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold
                            )
                        }

                        Spacer(modifier = Modifier.width(16.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = status.username,
                                color = Color.White,
                                fontWeight = FontWeight.Medium,
                                fontSize = 15.sp
                            )
                            Text(
                                text = "Posted ${formatTime(status.timestamp)}",
                                color = Color.Gray,
                                fontSize = 13.sp
                            )
                        }
                    }
                    HorizontalDivider(color = Color.White.copy(alpha = 0.05f), modifier = Modifier.padding(horizontal = 16.dp))
                }
            }
        }

        // Expanded Status story viewing dialog
        if (viewedStatus != null) {
            DialogViewStatus(status = viewedStatus!!) {
                viewedStatus = null
            }
        }
    }
}

@Composable
fun DialogViewStatus(status: StatusEntity, onDismiss: () -> Unit) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) {
                Text("Close", color = Color.White)
            }
        },
        title = {
            Text("Story from ${status.username}", color = Color.White, fontWeight = FontWeight.Bold)
        },
        text = {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .height(260.dp)
                    .clip(RoundedCornerShape(16.dp))
                    .background(Color(android.graphics.Color.parseColor(status.backgroundColorHex))),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier.padding(24.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    Text(
                        text = status.content,
                        color = Color.White,
                        fontSize = 20.sp,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    if (status.caption.isNotEmpty()) {
                        Spacer(modifier = Modifier.height(16.dp))
                        Text(
                            text = status.caption,
                            color = Color.LightGray,
                            fontSize = 14.sp,
                            textAlign = TextAlign.Center
                        )
                    }
                }
            }
        },
        containerColor = Color(0xFF1E293B)
    )
}

// 5. SETTINGS TAB
@Composable
fun SettingsTab(
    settings: AppSettingsEntity,
    viewModel: ImoViewModel,
    currentUser: UserEntity?
) {
    val context = LocalContext.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp)
    ) {
        // User Profile Card
        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B)),
            shape = RoundedCornerShape(16.dp)
        ) {
            Row(
                modifier = Modifier.padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(Color(0xFF0F172A)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = (currentUser?.name ?: "Me").take(2).uppercase(),
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 20.sp
                    )
                }

                Spacer(modifier = Modifier.width(16.dp))

                Column {
                    Text(
                        text = currentUser?.name ?: "imo2 Member",
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 18.sp
                    )
                    Text(
                        text = "@${currentUser?.username ?: "username"}",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                    Text(
                        text = currentUser?.phoneNumber ?: "No Phone",
                        color = Color.Gray,
                        fontSize = 14.sp
                    )
                }
            }
        }

        Text("Preferences", color = Color(0xFF1E88E5), fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(bottom = 12.dp))

        // Toggle Dark mode
        SettingsToggleRow(
            icon = Icons.Default.DarkMode,
            title = "Dark Theme",
            desc = "Configure high contrast, eye-safe midnight palette",
            checked = settings.isDarkMode
        ) {
            viewModel.updateSettings(settings.copy(isDarkMode = it))
        }

        // Data saver toggle
        SettingsToggleRow(
            icon = Icons.Default.DataUsage,
            title = "Data Saver",
            desc = "Reduces media upload resolutions over cellular networks",
            checked = settings.isDataSaverEnabled
        ) {
            viewModel.updateSettings(settings.copy(isDataSaverEnabled = it))
        }

        // Low bandwidth calling toggle
        SettingsToggleRow(
            icon = Icons.Default.NetworkWifi,
            title = "Low Bandwidth calling",
            desc = "Reduces WebRTC packet resolution under slow connections",
            checked = settings.isLowBandwidthMode
        ) {
            viewModel.updateSettings(settings.copy(isLowBandwidthMode = it))
        }

        Text("Privacy", color = Color(0xFF1E88E5), fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp, bottom = 12.dp))

        // Privacy Row Selection
        SettingsSelectionRow(
            icon = Icons.Default.Lock,
            title = "Last Seen",
            currentVal = settings.privacyLastSeen
        ) {
            val choices = listOf("Everyone", "Contacts", "Nobody")
            val nextIdx = (choices.indexOf(settings.privacyLastSeen) + 1) % choices.size
            viewModel.updateSettings(settings.copy(privacyLastSeen = choices[nextIdx]))
        }

        SettingsSelectionRow(
            icon = Icons.Default.Security,
            title = "End-to-End Encryption Keys",
            currentVal = "Active"
        ) {}

        Text("Storage Manager", color = Color(0xFF1E88E5), fontWeight = FontWeight.Bold, fontSize = 13.sp, modifier = Modifier.padding(top = 16.dp, bottom = 12.dp))

        Card(
            modifier = Modifier.fillMaxWidth().padding(bottom = 16.dp),
            colors = CardDefaults.cardColors(containerColor = Color(0xFF0F172A)),
            shape = RoundedCornerShape(12.dp)
        ) {
            Column(modifier = Modifier.padding(16.dp)) {
                Text("D1 Cache Storage: 1.2 MB", color = Color.White, fontWeight = FontWeight.Medium, fontSize = 14.sp)
                Spacer(modifier = Modifier.height(4.dp))
                Text("R2 Media Assets: 0 B", color = Color.Gray, fontSize = 12.sp)
                Spacer(modifier = Modifier.height(12.dp))
                Button(
                    onClick = { viewModel.syncCloudflare() },
                    colors = ButtonDefaults.buttonColors(containerColor = Color(0xFF1E88E5)),
                    shape = RoundedCornerShape(8.dp)
                ) {
                    Text("Optimize local cache")
                }
            }
        }
    }
}

@Composable
fun SettingsToggleRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 15.sp)
            Text(desc, color = Color.Gray, fontSize = 12.sp)
        }
        Switch(
            checked = checked,
            onCheckedChange = onCheckedChange,
            colors = SwitchDefaults.colors(
                checkedThumbColor = Color.White,
                checkedTrackColor = Color(0xFF1E88E5)
            )
        )
    }
    HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
}

@Composable
fun SettingsSelectionRow(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    currentVal: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clickable { onClick() }
            .padding(vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(icon, contentDescription = null, tint = Color.White, modifier = Modifier.size(24.dp))
        Spacer(modifier = Modifier.width(16.dp))
        Column(modifier = Modifier.weight(1f)) {
            Text(title, color = Color.White, fontWeight = FontWeight.Medium, fontSize = 15.sp)
        }
        Text(currentVal, color = Color(0xFF1E88E5), fontWeight = FontWeight.SemiBold, fontSize = 14.sp)
        Spacer(modifier = Modifier.width(8.dp))
        Icon(Icons.Default.ChevronRight, contentDescription = null, tint = Color.Gray, modifier = Modifier.size(16.dp))
    }
    HorizontalDivider(color = Color.White.copy(alpha = 0.05f))
}

// Empty State View
@Composable
fun EmptyStateView(
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    title: String,
    desc: String
) {
    Box(
        modifier = Modifier.fillMaxSize(),
        contentAlignment = Alignment.Center
    ) {
        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            modifier = Modifier.padding(32.dp)
        ) {
            Icon(
                imageVector = icon,
                contentDescription = null,
                tint = Color.Gray,
                modifier = Modifier.size(64.dp)
            )
            Spacer(modifier = Modifier.height(16.dp))
            Text(title, color = Color.White, fontWeight = FontWeight.Bold, fontSize = 18.sp, textAlign = TextAlign.Center)
            Spacer(modifier = Modifier.height(6.dp))
            Text(desc, color = Color.Gray, fontSize = 14.sp, textAlign = TextAlign.Center)
        }
    }
}

// Helpers
fun formatTime(timestamp: Long): String {
    if (timestamp == 0L) return ""
    val sdf = SimpleDateFormat("hh:mm a", Locale.getDefault())
    return sdf.format(Date(timestamp))
}

fun formatDuration(seconds: Int): String {
    val mins = seconds / 60
    val secs = seconds % 60
    return String.format(Locale.getDefault(), "%02d:%02d", mins, secs)
}
