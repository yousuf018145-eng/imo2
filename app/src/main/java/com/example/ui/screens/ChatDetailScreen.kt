package com.example.ui.screens

import androidx.compose.animation.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.data.local.ChatEntity
import com.example.data.local.MessageEntity
import com.example.ui.ImoViewModel
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatDetailScreen(
    chatId: String,
    viewModel: ImoViewModel,
    onNavigateBack: () -> Unit
) {
    val chats by viewModel.chats.collectAsStateWithLifecycle()
    val chat = chats.find { it.chatId == chatId } ?: ChatEntity(chatId, false, "Chat", lastMessageText = "")
    val messages by viewModel.getMessages(chatId).collectAsStateWithLifecycle(initialValue = emptyList())
    val currentUser by viewModel.currentUser.collectAsStateWithLifecycle()

    val replyingTo by viewModel.replyingToMessage.collectAsStateWithLifecycle()
    val editingMsg by viewModel.editingMessage.collectAsStateWithLifecycle()

    var textInput by remember { mutableStateOf("") }
    var isEmojiDrawerOpen by remember { mutableStateOf(false) }
    var isAttachmentMenuOpen by remember { mutableStateOf(false) }
    var selectedMessageForMenu by remember { mutableStateOf<MessageEntity?>(null) }

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()

    // Mark chat as read when opening
    LaunchedEffect(chatId) {
        viewModel.markChatAsRead(chatId)
    }

    // Scroll to bottom on new message
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(40.dp)
                                .clip(CircleShape)
                                .background(Color(0xFF1E293B)),
                            contentAlignment = Alignment.Center
                        ) {
                            Text(
                                text = chat.chatName.take(2).uppercase(),
                                color = Color.White,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp
                            )
                        }

                        Spacer(modifier = Modifier.width(12.dp))

                        Column {
                            Text(
                                text = chat.chatName,
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = Color.White
                            )
                            Text(
                                text = if (chat.typingStatus.isNotEmpty()) "typing..." else "online",
                                fontSize = 12.sp,
                                color = if (chat.typingStatus.isNotEmpty()) Color(0xFF4CAF50) else Color.LightGray
                            )
                        }
                    }
                },
                navigationIcon = {
                    IconButton(onClick = onNavigateBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = "Back", tint = Color.White)
                    }
                },
                actions = {
                    IconButton(onClick = { viewModel.startCall(chatId, "VOICE") }) {
                        Icon(Icons.Default.Call, contentDescription = "Audio Call", tint = Color.White)
                    }
                    IconButton(onClick = { viewModel.startCall(chatId, "VIDEO") }) {
                        Icon(Icons.Default.Videocam, contentDescription = "Video Call", tint = Color.White)
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(containerColor = Color(0xFF0F172A))
            )
        },
        containerColor = Color(0xFF0B0F19)
    ) { paddingValues ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            // Message feed
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 16.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = 12.dp)
                ) {
                    items(messages) { message ->
                        val isMe = message.senderId == (currentUser?.id ?: "")
                        MessageBubble(
                            message = message,
                            isMe = isMe,
                            onLongPress = { selectedMessageForMenu = message }
                        )
                        Spacer(modifier = Modifier.height(10.dp))
                    }
                }

                // Selected message context menu pop-up
                if (selectedMessageForMenu != null) {
                    MessageActionMenu(
                        message = selectedMessageForMenu!!,
                        isMe = selectedMessageForMenu!!.senderId == (currentUser?.id ?: ""),
                        onReply = {
                            viewModel.replyingToMessage.value = selectedMessageForMenu
                            selectedMessageForMenu = null
                        },
                        onEdit = {
                            viewModel.startEditMessage(selectedMessageForMenu!!)
                            textInput = selectedMessageForMenu!!.content
                            selectedMessageForMenu = null
                        },
                        onDelete = {
                            viewModel.deleteMessage(selectedMessageForMenu!!.messageId)
                            selectedMessageForMenu = null
                        },
                        onDismiss = { selectedMessageForMenu = null }
                    )
                }
            }

            // Replying Banner
            if (replyingTo != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF1E293B))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Reply, contentDescription = null, tint = Color(0xFF1E88E5))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Replying to ${replyingTo!!.senderName}",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF1E88E5),
                            fontSize = 12.sp
                        )
                        Text(
                            text = replyingTo!!.content,
                            color = Color.LightGray,
                            fontSize = 12.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = { viewModel.replyingToMessage.value = null }) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel reply", tint = Color.White)
                    }
                }
            }

            // Editing Banner
            if (editingMsg != null) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(Color(0xFF334155))
                        .padding(horizontal = 16.dp, vertical = 8.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Icon(Icons.Default.Edit, contentDescription = null, tint = Color(0xFF4CAF50))
                    Spacer(modifier = Modifier.width(8.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Editing message",
                            fontWeight = FontWeight.Bold,
                            color = Color(0xFF4CAF50),
                            fontSize = 12.sp
                        )
                    }
                    IconButton(onClick = {
                        viewModel.cancelEdit()
                        textInput = ""
                    }) {
                        Icon(Icons.Default.Close, contentDescription = "Cancel edit", tint = Color.White)
                    }
                }
            }

            // Input Bar
            Surface(
                color = Color(0xFF0F172A),
                modifier = Modifier.fillMaxWidth()
            ) {
                Column {
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 8.dp, vertical = 8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { isAttachmentMenuOpen = !isAttachmentMenuOpen }) {
                            Icon(Icons.Default.AddCircleOutline, contentDescription = "Attach", tint = Color.White)
                        }

                        IconButton(onClick = { isEmojiDrawerOpen = !isEmojiDrawerOpen }) {
                            Icon(Icons.Default.SentimentSatisfiedAlt, contentDescription = "Emoji", tint = Color.White)
                        }

                        // Press and Hold to Record Voice simulation button
                        var isRecordingVoice by remember { mutableStateOf(false) }
                        IconButton(
                            onClick = {
                                if (!isRecordingVoice) {
                                    isRecordingVoice = true
                                    coroutineScope.launch {
                                        delay(3000) // Simulated 3 seconds audio recording
                                        if (isRecordingVoice) {
                                            viewModel.sendMessage(
                                                chatId = chatId,
                                                content = "Simulated voice message",
                                                type = "VOICE",
                                                duration = 3
                                            )
                                            isRecordingVoice = false
                                        }
                                    }
                                } else {
                                    isRecordingVoice = false
                                }
                            }
                        ) {
                            Icon(
                                imageVector = if (isRecordingVoice) Icons.Default.MicOff else Icons.Default.Mic,
                                contentDescription = "Voice note",
                                tint = if (isRecordingVoice) Color.Red else Color.White
                            )
                        }

                        TextField(
                            value = textInput,
                            onValueChange = { textInput = it },
                            placeholder = { Text("Write message...", color = Color.Gray) },
                            colors = TextFieldDefaults.colors(
                                focusedContainerColor = Color(0xFF1E293B),
                                unfocusedContainerColor = Color(0xFF1E293B),
                                focusedTextColor = Color.White,
                                unfocusedTextColor = Color.White,
                                focusedIndicatorColor = Color.Transparent,
                                unfocusedIndicatorColor = Color.Transparent
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .clip(RoundedCornerShape(24.dp))
                                .testTag("message_input_field"),
                            singleLine = true
                        )

                        Spacer(modifier = Modifier.width(6.dp))

                        IconButton(
                            onClick = {
                                if (textInput.trim().isNotEmpty()) {
                                    if (editingMsg != null) {
                                        viewModel.saveEditedMessage(editingMsg!!.messageId, textInput)
                                    } else {
                                        viewModel.sendMessage(
                                            chatId = chatId,
                                            content = textInput,
                                            replyToId = replyingTo?.messageId,
                                            replyToText = replyingTo?.content
                                        )
                                    }
                                    textInput = ""
                                }
                            },
                            modifier = Modifier.testTag("send_msg_btn")
                        ) {
                            Icon(
                                Icons.AutoMirrored.Filled.Send,
                                contentDescription = "Send",
                                tint = Color(0xFF1E88E5)
                            )
                        }
                    }

                    // Simulated Emoji / Sticker drawer
                    if (isEmojiDrawerOpen) {
                        EmojiStickerDrawer(onEmojiSelected = { textInput += it })
                    }

                    // Simulated Cloudflare R2 Media Upload and Attachment Chooser
                    if (isAttachmentMenuOpen) {
                        AttachmentChooserDrawer(
                            onMediaAttached = { type, content, filename, size ->
                                viewModel.sendMessage(
                                    chatId = chatId,
                                    content = content,
                                    type = type,
                                    fileName = filename,
                                    fileSize = size
                                )
                                isAttachmentMenuOpen = false
                            },
                            onLocationAttached = { lat, lng, addr ->
                                viewModel.sendMessage(
                                    chatId = chatId,
                                    content = addr,
                                    type = "LOCATION",
                                    lat = lat,
                                    lng = lng
                                )
                                isAttachmentMenuOpen = false
                            }
                        )
                    }
                }
            }
        }
    }
}

// Message Bubble
@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubble(
    message: MessageEntity,
    isMe: Boolean,
    onLongPress: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .combinedClickable(
                onLongClick = onLongPress,
                onClick = {}
            ),
        horizontalAlignment = if (isMe) Alignment.End else Alignment.Start
    ) {
        val bubbleColor = if (isMe) Color(0xFF1E88E5) else Color(0xFF1E293B)
        val textCol = Color.White

        Surface(
            color = bubbleColor,
            shape = RoundedCornerShape(
                topStart = 16.dp,
                topEnd = 16.dp,
                bottomStart = if (isMe) 16.dp else 4.dp,
                bottomEnd = if (isMe) 4.dp else 16.dp
            ),
            modifier = Modifier.widthIn(max = 280.dp)
        ) {
            Column(modifier = Modifier.padding(12.dp)) {
                // Reply reference
                if (message.replyToMessageId != null) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(Color.Black.copy(alpha = 0.15f), RoundedCornerShape(6.dp))
                            .padding(8.dp)
                    ) {
                        Text(
                            text = "Replying to message",
                            fontWeight = FontWeight.Bold,
                            color = if (isMe) Color.White else Color(0xFF1E88E5),
                            fontSize = 11.sp
                        )
                        Text(
                            text = message.replyToMessageText ?: "",
                            color = Color.LightGray,
                            fontSize = 11.sp,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    Spacer(modifier = Modifier.height(6.dp))
                }

                // Render Content by Type
                when (message.messageType) {
                    "FILE" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.InsertDriveFile, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text(message.fileName, color = textCol, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(message.fileSize, color = Color.LightGray, fontSize = 12.sp)
                            }
                        }
                    }
                    "LOCATION" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Column {
                                Text("Shared Location", color = textCol, fontWeight = FontWeight.Bold, fontSize = 14.sp)
                                Text(message.content, color = Color.LightGray, fontSize = 12.sp)
                            }
                        }
                    }
                    "VOICE" -> {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Icon(Icons.Default.PlayArrow, contentDescription = null, tint = Color.White)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Voice Note (${message.duration}s)", color = textCol, fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Icon(Icons.Default.VolumeUp, contentDescription = null, tint = Color.LightGray, modifier = Modifier.size(16.dp))
                        }
                    }
                    else -> {
                        // Standard TEXT
                        Text(text = message.content, color = textCol, fontSize = 15.sp)
                    }
                }

                Spacer(modifier = Modifier.height(4.dp))

                Row(
                    modifier = Modifier.align(Alignment.End),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (message.isEdited) {
                        Text(
                            text = "edited • ",
                            color = Color.LightGray.copy(alpha = 0.6f),
                            fontSize = 10.sp
                        )
                    }
                    Text(
                        text = formatTime(message.timestamp),
                        color = Color.LightGray.copy(alpha = 0.7f),
                        fontSize = 10.sp
                    )
                    if (isMe) {
                        Spacer(modifier = Modifier.width(4.dp))
                        Icon(
                            imageVector = if (message.isRead) Icons.Default.DoneAll else Icons.Default.Done,
                            contentDescription = if (message.isRead) "Read" else "Sent",
                            tint = if (message.isRead) Color(0xFF81C784) else Color.LightGray,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                }
            }
        }
    }
}

// Message actions menu dialog
@Composable
fun MessageActionMenu(
    message: MessageEntity,
    isMe: Boolean,
    onReply: () -> Unit,
    onEdit: () -> Unit,
    onDelete: () -> Unit,
    onDismiss: () -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Dismiss", color = Color.White) }
        },
        title = { Text("Message Actions", color = Color.White) },
        text = {
            Column {
                ListItem(
                    headlineContent = { Text("Reply", color = Color.White) },
                    leadingContent = { Icon(Icons.Default.Reply, contentDescription = null, tint = Color.White) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onReply() }
                )
                if (isMe && message.messageType == "TEXT") {
                    ListItem(
                        headlineContent = { Text("Edit Message", color = Color.White) },
                        leadingContent = { Icon(Icons.Default.Edit, contentDescription = null, tint = Color.White) },
                        colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                        modifier = Modifier.clickable { onEdit() }
                    )
                }
                ListItem(
                    headlineContent = { Text("Delete Message", color = Color.Red) },
                    leadingContent = { Icon(Icons.Default.Delete, contentDescription = null, tint = Color.Red) },
                    colors = ListItemDefaults.colors(containerColor = Color.Transparent),
                    modifier = Modifier.clickable { onDelete() }
                )
            }
        },
        containerColor = Color(0xFF1E293B)
    )
}

// Emoji / Sticker drawer
@Composable
fun EmojiStickerDrawer(onEmojiSelected: (String) -> Unit) {
    val emojis = listOf("😀", "😂", "🥰", "👍", "🔥", "🚀", "❤️", "🙌", "🎉", "💡", "😢", "😡", "👀")
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .height(100.dp)
            .padding(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
    ) {
        Column(modifier = Modifier.padding(8.dp)) {
            Text("Quick Reactions & Stickers", color = Color.LightGray, fontSize = 12.sp, modifier = Modifier.padding(bottom = 6.dp))
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(14.dp)
            ) {
                for (emoji in emojis) {
                    Text(
                        text = emoji,
                        fontSize = 24.sp,
                        modifier = Modifier.clickable { onEmojiSelected(emoji) }
                    )
                }
            }
        }
    }
}

// Attachment Drawer Simulation
@Composable
fun AttachmentChooserDrawer(
    onMediaAttached: (String, String, String, String) -> Unit,
    onLocationAttached: (Double, Double, String) -> Unit
) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(8.dp),
        colors = CardDefaults.cardColors(containerColor = Color(0xFF1E293B))
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(16.dp),
            horizontalArrangement = Arrangement.SpaceEvenly
        ) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onMediaAttached("IMAGE", "img_attached_r2.png", "r2_upload_image.png", "430 KB") }
            ) {
                Icon(Icons.Default.Image, contentDescription = null, tint = Color(0xFF1E88E5), modifier = Modifier.size(32.dp))
                Text("Image", color = Color.White, fontSize = 12.sp)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onMediaAttached("VIDEO", "video_attached_r2.mp4", "project_wireframe.mp4", "3.1 MB") }
            ) {
                Icon(Icons.Default.Videocam, contentDescription = null, tint = Color(0xFF4CAF50), modifier = Modifier.size(32.dp))
                Text("Video", color = Color.White, fontSize = 12.sp)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onMediaAttached("FILE", "api_endpoints.json", "cloudflare_d1_schemas.sql", "24 KB") }
            ) {
                Icon(Icons.Default.InsertDriveFile, contentDescription = null, tint = Color(0xFFFFB300), modifier = Modifier.size(32.dp))
                Text("Document", color = Color.White, fontSize = 12.sp)
            }

            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.clickable { onLocationAttached(37.7749, -122.4194, "San Francisco Edge Server Node") }
            ) {
                Icon(Icons.Default.LocationOn, contentDescription = null, tint = Color.Red, modifier = Modifier.size(32.dp))
                Text("Location", color = Color.White, fontSize = 12.sp)
            }
        }
    }
}
