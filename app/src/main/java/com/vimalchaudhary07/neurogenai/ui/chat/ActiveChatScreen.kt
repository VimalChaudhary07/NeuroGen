package com.vimalchaudhary07.neurogenai.ui.chat

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.widget.Toast
import androidx.compose.animation.*
import androidx.compose.animation.core.*
import androidx.compose.foundation.ExperimentalFoundationApi
import androidx.compose.foundation.background
import androidx.compose.foundation.combinedClickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.*
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.foundation.clickable
import androidx.compose.foundation.BorderStroke
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.vimalchaudhary07.neurogenai.interfaces.IChatViewModel
import com.vimalchaudhary07.neurogenai.model.ChatMessageRoleUi
import com.vimalchaudhary07.neurogenai.model.ChatMessageUi
import com.vimalchaudhary07.neurogenai.model.ChatUiState
import com.vimalchaudhary07.neurogenai.ui.theme.*

@Composable
fun ActiveChatScreen(
    viewModel: IChatViewModel,
    onBack: () -> Unit
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    val context = LocalContext.current
    val listState = rememberLazyListState()

    // Auto scroll to bottom when new messages arrive
    LaunchedEffect(uiState.messages.size, uiState.isGenerating) {
        if (uiState.messages.isNotEmpty()) {
            listState.animateScrollToItem(uiState.messages.size - 1)
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(
                Brush.verticalGradient(
                    colors = listOf(
                        MaterialTheme.colorScheme.background,
                        MaterialTheme.colorScheme.surface
                    )
                )
            )
    ) {
        Column(
            modifier = Modifier
                .fillMaxSize()
                .safeDrawingPadding()
        ) {
            // Header Bar
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(
                        imageVector = Icons.Rounded.ArrowBack,
                        contentDescription = "Go back",
                        tint = MaterialTheme.colorScheme.primary
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "NeuroGen",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onBackground
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Box(
                            modifier = Modifier
                                .size(8.dp)
                                .clip(CircleShape)
                                .background(MoodCalm)
                        )
                        Spacer(modifier = Modifier.width(6.dp))
                        Text(
                            text = "Offline AI Secure Space",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.5f)
                        )
                    }
                }

                // Call helplines explicitly from chat if needed
                IconButton(onClick = {
                    Toast.makeText(context, "Helpline menu requested", Toast.LENGTH_SHORT).show()
                }) {
                    Icon(
                        imageVector = Icons.Rounded.Info,
                        contentDescription = "Crisis Helplines",
                        tint = MaterialTheme.colorScheme.secondary
                    )
                }
            }

            // Crisis Banner Overlay
            AnimatedVisibility(
                visible = uiState.crisisDetected,
                enter = slideInVertically() + fadeIn(),
                exit = slideOutVertically() + fadeOut()
            ) {
                CrisisWarningBanner()
            }

            // Chat Messages List
            LazyColumn(
                state = listState,
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                items(uiState.messages, key = { it.id }) { message ->
                    MessageBubble(message = message)
                }

                // Animated Streaming/Typing indicator
                if (uiState.isGenerating) {
                    item {
                        TypingIndicator()
                    }
                }
            }

            // Quick Expression Chips
            val quickChips = listOf("I feel overwhelmed", "Need a breathing break", "Help me reframe this", "Just want to vent")
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                quickChips.forEach { chipText ->
                    Card(
                        modifier = Modifier.clickable {
                            viewModel.updateInput(chipText)
                            viewModel.sendMessage()
                        },
                        shape = RoundedCornerShape(12.dp),
                        colors = CardDefaults.cardColors(
                            containerColor = MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.25f)
                        )
                    ) {
                        Text(
                            text = chipText,
                            style = MaterialTheme.typography.labelMedium,
                            color = MaterialTheme.colorScheme.primary,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }

            // Chat Input Area
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = uiState.inputText,
                    onValueChange = { viewModel.updateInput(it) },
                    placeholder = { Text("Say something...") },
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(24.dp),
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedBorderColor = MaterialTheme.colorScheme.primary,
                        unfocusedBorderColor = MaterialTheme.colorScheme.onBackground.copy(alpha = 0.15f),
                        focusedContainerColor = MaterialTheme.colorScheme.surface,
                        unfocusedContainerColor = MaterialTheme.colorScheme.surface
                    ),
                    maxLines = 4
                )

                Spacer(modifier = Modifier.width(10.dp))

                // Microphone voice record FAB or Send Button
                if (uiState.inputText.isBlank() && !uiState.isGenerating) {
                    FloatingActionButton(
                        onClick = {
                            Toast.makeText(context, "Voice input started", Toast.LENGTH_SHORT).show()
                        },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.secondary,
                        contentColor = Color.White,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Mic,
                            contentDescription = "Voice Input",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else if (uiState.isGenerating) {
                    FloatingActionButton(
                        onClick = { viewModel.stopGeneration() },
                        shape = CircleShape,
                        containerColor = CrisisRed,
                        contentColor = Color.White,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Stop,
                            contentDescription = "Stop Generation",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                } else {
                    FloatingActionButton(
                        onClick = { viewModel.sendMessage() },
                        shape = CircleShape,
                        containerColor = MaterialTheme.colorScheme.primary,
                        contentColor = Color.White,
                        modifier = Modifier.size(48.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Rounded.Send,
                            contentDescription = "Send Message",
                            modifier = Modifier.size(20.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun CrisisWarningBanner() {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
        colors = CardDefaults.cardColors(containerColor = CrisisRed),
        shape = RoundedCornerShape(16.dp)
    ) {
        Row(
            modifier = Modifier.padding(16.dp),
            verticalAlignment = Alignment.Top
        ) {
            Icon(
                imageVector = Icons.Rounded.Warning,
                contentDescription = null,
                tint = Color.White,
                modifier = Modifier.size(24.dp)
            )
            
            Spacer(modifier = Modifier.width(12.dp))
            
            Column {
                Text(
                    text = "You are not alone",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color.White,
                    fontWeight = FontWeight.Bold
                )
                Text(
                    text = "If you're feeling overwhelmed, please know help is always here. We've prepared offline helpline numbers for you. Tap the info button above to access them.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.9f),
                    lineHeight = 18.sp
                )
            }
        }
    }
}

@OptIn(ExperimentalFoundationApi::class)
@Composable
fun MessageBubble(message: ChatMessageUi) {
    val context = LocalContext.current
    val isUser = message.role == ChatMessageRoleUi.USER
    
    val bubbleColor = if (isUser) {
        Color.White
    } else {
        if (androidx.compose.foundation.isSystemInDarkTheme()) {
            MaterialTheme.colorScheme.surface
        } else {
            NeuroGenPurpleContainer
        }
    }

    val bubbleShape = if (isUser) {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 16.dp, bottomEnd = 2.dp)
    } else {
        RoundedCornerShape(topStart = 16.dp, topEnd = 16.dp, bottomStart = 2.dp, bottomEnd = 16.dp)
    }

    val alignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    val horizontalPadding = if (isUser) PaddingValues(start = 48.dp) else PaddingValues(end = 48.dp)

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontalPadding),
        contentAlignment = alignment
    ) {
        Card(
            modifier = Modifier
                .combinedClickable(
                    onLongClick = {
                        val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
                        val clip = ClipData.newPlainText("Copied Quote", message.content)
                        clipboard.setPrimaryClip(clip)
                        Toast.makeText(context, "Copied to clipboard", Toast.LENGTH_SHORT).show()
                    },
                    onClick = {}
                ),
            shape = bubbleShape,
            colors = CardDefaults.cardColors(containerColor = bubbleColor),
            border = if (isUser) BorderStroke(1.dp, MaterialTheme.colorScheme.onBackground.copy(alpha = 0.08f)) else null,
            elevation = CardDefaults.cardElevation(if (isUser) 1.dp else 0.dp)
        ) {
            Column(modifier = Modifier.padding(14.dp)) {
                Text(
                    text = message.content,
                    style = MaterialTheme.typography.bodyLarge,
                    color = MaterialTheme.colorScheme.onBackground,
                    lineHeight = 22.sp
                )
            }
        }
    }
}

@Composable
fun TypingIndicator() {
    val transition = rememberInfiniteTransition(label = "typing")
    val dotCount = 3
    val animValues = List(dotCount) { index ->
        transition.animateFloat(
            initialValue = 0.2f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(
                animation = tween(600, easing = EaseInOutSine, delayMillis = index * 150),
                repeatMode = RepeatMode.Reverse
            ),
            label = "dot_$index"
        )
    }

    Row(
        modifier = Modifier
            .padding(12.dp)
            .background(
                if (androidx.compose.foundation.isSystemInDarkTheme()) MaterialTheme.colorScheme.surface 
                else NeuroGenPurpleContainer, 
                RoundedCornerShape(12.dp)
            )
            .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(dotCount) { index ->
            Box(
                modifier = Modifier
                    .size(8.dp)
                    .clip(CircleShape)
                    .background(
                        MaterialTheme.colorScheme.primary.copy(alpha = animValues[index].value)
                    )
            )
        }
    }
}

// Mock interface viewmodel for Preview compiler stability
private class MockActiveChatViewModel : IChatViewModel {
    private val _uiState = MutableStateFlow(ChatUiState(
        messages = listOf(
            ChatMessageUi("1", "session", ChatMessageRoleUi.ASSISTANT, "Hello! I am NeuroGen, your offline AI companion. How can I help you today?", System.currentTimeMillis() - 1000 * 60),
            ChatMessageUi("2", "session", ChatMessageRoleUi.USER, "I've been feeling extremely stressed about work lately.", System.currentTimeMillis())
        ),
        isGenerating = true,
        crisisDetected = true
    ))
    override val uiState: StateFlow<ChatUiState> = _uiState
    override fun startNewSession() {}
    override fun selectSession(sessionId: String) {}
    override fun updateInput(text: String) {}
    override fun sendMessage() {}
    override fun stopGeneration() {}
}


@Preview(showBackground = true)
@Composable
fun ActiveChatScreenPreviewLight() {
    NeuroGenTheme(darkTheme = false) {
        ActiveChatScreen(
            viewModel = MockActiveChatViewModel(),
            onBack = {}
        )
    }
}

@Preview(showBackground = true)
@Composable
fun ActiveChatScreenPreviewDark() {
    NeuroGenTheme(darkTheme = true) {
        ActiveChatScreen(
            viewModel = MockActiveChatViewModel(),
            onBack = {}
        )
    }
}
