package com.simats.stocksense.feature.ai.ui

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.os.Bundle
import android.speech.RecognitionListener
import android.speech.RecognizerIntent
import android.speech.SpeechRecognizer
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.widget.Toast
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.*
import androidx.compose.foundation.*
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import androidx.core.content.ContextCompat
import com.simats.stocksense.core.theme.*
import com.simats.stocksense.core.util.ResponsiveContainer
import com.simats.stocksense.feature.inventory.icon.ProductAvatar
import androidx.lifecycle.viewmodel.compose.viewModel
import com.simats.stocksense.R
import com.simats.stocksense.core.components.BoldCard
import com.simats.stocksense.data.model.AiAction
import com.simats.stocksense.data.model.AiExpiredItemDto
import com.simats.stocksense.data.model.AiExpiringListItemDto
import com.simats.stocksense.data.model.AiPlanCardDto
import com.simats.stocksense.data.model.AiPlanSummaryItemDto
import com.simats.stocksense.data.model.AiProductCard
import com.simats.stocksense.data.model.ChatMessage
import com.simats.stocksense.feature.ai.viewmodel.AiChatViewModel
import java.util.*

private val UserBubbleColor: Color
    @Composable
    get() = SoftPeach

@Composable
fun AiChatScreen(
    onBackClick: () -> Unit = {},
    onNavigate: (String, Int?) -> Unit = { _, _ -> },
    onSessionExpired: () -> Unit = {},
    viewModel: AiChatViewModel = viewModel()
) {
    val uiState by viewModel.uiState.collectAsState()
    val context = LocalContext.current

    // Session expiration handling
    LaunchedEffect(uiState.isSessionExpired) {
        if (uiState.isSessionExpired) {
            onSessionExpired()
        }
    }

    // --- Text To Speech Engine ---
    var ttsEngine by remember { mutableStateOf<TextToSpeech?>(null) }
    var ttsInitialized by remember { mutableStateOf(false) }

    DisposableEffect(context) {
        val tts = TextToSpeech(context) { status ->
            if (status == TextToSpeech.SUCCESS) {
                ttsInitialized = true
            }
        }
        tts.setOnUtteranceProgressListener(object : UtteranceProgressListener() {
            override fun onStart(utteranceId: String?) {
                utteranceId?.let { viewModel.setSpeakingMessageId(it) }
            }
            override fun onDone(utteranceId: String?) {
                viewModel.setSpeakingMessageId(null)
            }
            override fun onError(utteranceId: String?) {
                viewModel.setSpeakingMessageId(null)
            }
        })
        ttsEngine = tts

        onDispose {
            tts.stop()
            tts.shutdown()
        }
    }

    fun stopSpeaking() {
        ttsEngine?.stop()
        viewModel.setSpeakingMessageId(null)
    }

    fun speakText(messageId: String, text: String) {
        val tts = ttsEngine ?: return
        if (!ttsInitialized) {
            Toast.makeText(context, "Voice engine initializing...", Toast.LENGTH_SHORT).show()
            return
        }

        if (uiState.speakingMessageId == messageId) {
            stopSpeaking()
            return
        }

        stopSpeaking()

        val locale = detectLanguage(text)
        val available = tts.isLanguageAvailable(locale)
        if (available == TextToSpeech.LANG_MISSING_DATA || available == TextToSpeech.LANG_NOT_SUPPORTED) {
            Toast.makeText(context, "Voice not available for this language", Toast.LENGTH_SHORT).show()
            return
        }

        val setResult = tts.setLanguage(locale)
        if (setResult == TextToSpeech.LANG_MISSING_DATA || setResult == TextToSpeech.LANG_NOT_SUPPORTED) {
            Toast.makeText(context, "Voice not available for this language", Toast.LENGTH_SHORT).show()
            return
        }

        val params = Bundle().apply {
            putString(TextToSpeech.Engine.KEY_PARAM_UTTERANCE_ID, messageId)
        }
        tts.speak(text, TextToSpeech.QUEUE_FLUSH, params, messageId)
    }

    // Auto-speak answer if enabled
    val lastMessage = uiState.messages.lastOrNull()
    LaunchedEffect(lastMessage?.id) {
        if (lastMessage != null && !lastMessage.isUser && !lastMessage.isError && uiState.autoSpeak) {
            speakText(lastMessage.id, lastMessage.text)
        }
    }

    // --- Speech Recognizer Setup ---
    var showPermissionRationale by remember { mutableStateOf(false) }
    var permissionDeniedPermanently by remember { mutableStateOf(false) }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        if (isGranted) {
            stopSpeaking()
            viewModel.showListeningSheet()
        } else {
            permissionDeniedPermanently = true
            Toast.makeText(context, "Microphone permission is required for voice input.", Toast.LENGTH_SHORT).show()
        }
    }

    fun onMicTapped() {
        val hasPermission = ContextCompat.checkSelfPermission(
            context,
            Manifest.permission.RECORD_AUDIO
        ) == PackageManager.PERMISSION_GRANTED

        if (hasPermission) {
            stopSpeaking()
            viewModel.showListeningSheet()
        } else {
            if (permissionDeniedPermanently) {
                Toast.makeText(context, "Microphone access denied. Enable it in App Settings to use voice.", Toast.LENGTH_SHORT).show()
            } else {
                showPermissionRationale = true
            }
        }
    }

    if (showPermissionRationale) {
        AlertDialog(
            onDismissRequest = { showPermissionRationale = false },
            title = {
                Text(
                    text = "Microphone Access",
                    fontWeight = FontWeight.Bold,
                    color = InkDark
                )
            },
            text = {
                Text(
                    text = "Dukaan Mitra uses your microphone to transcribe your voice questions in English, Tamil, or Hindi.",
                    color = MutedInk
                )
            },
            confirmButton = {
                TextButton(
                    onClick = {
                        showPermissionRationale = false
                        permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
                    }
                ) {
                    Text("Allow", color = MainBlue, fontWeight = FontWeight.Bold)
                }
            },
            dismissButton = {
                TextButton(onClick = { showPermissionRationale = false }) {
                    Text("Cancel", color = MutedInk)
                }
            },
            containerColor = CardWhite,
            modifier = Modifier.border(2.5.dp, InkDark, RoundedCornerShape(20.dp))
        )
    }

    Surface(
        modifier = Modifier.fillMaxSize(),
        color = CreamBackground
    ) {
        ResponsiveContainer(
            modifier = Modifier.fillMaxSize(),
            maxWidth = 720.dp
        ) {
            Column(
                modifier = Modifier
                    .fillMaxSize()
                    .statusBarsPadding()
            ) {
                // 1. Header
                AiChatHeader(
                    autoSpeak = uiState.autoSpeak,
                    onBackClick = onBackClick,
                    onAutoSpeakToggle = { viewModel.setAutoSpeak(it) }
                )

                // 2. Chat Body (Welcome State or Message List)
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    if (uiState.messages.isEmpty()) {
                        WelcomeContent(
                            onQuestionClick = { q -> viewModel.sendMessage(q) }
                        )
                    } else {
                        ConversationContent(
                            messages = uiState.messages,
                            isTyping = uiState.isTyping,
                            showStillThinking = uiState.showStillThinking,
                            speakingMessageId = uiState.speakingMessageId,
                            onSpeakClick = { id, text -> speakText(id, text) },
                            onActionClick = { act -> onNavigate(act.target, act.productId) },
                            onSuggestionClick = { msg -> viewModel.sendMessage(msg) },
                            onRetryClick = { q -> viewModel.retryQuestion(q) }
                        )
                    }
                }

                // 3. Bottom Input Bar with Soft Keyboard Padding
                InputBar(
                    text = uiState.inputText,
                    isTyping = uiState.isTyping,
                    onTextChange = { viewModel.onInputTextChanged(it) },
                    onSend = { viewModel.sendMessage(uiState.inputText) },
                    onMicClick = { onMicTapped() }
                )
            }
        }
    }

    // 4. Listening Bottom Sheet
    if (uiState.isListeningSheetVisible) {
        ListeningSheet(
            selectedLanguage = uiState.selectedLanguage,
            partialTranscript = uiState.partialTranscript,
            onLanguageSelected = { viewModel.setSelectedLanguage(it) },
            onPartialTranscript = { viewModel.updatePartialTranscript(it) },
            onCancel = { viewModel.hideListeningSheet() },
            onSend = { text -> viewModel.onSpeechSend(text) }
        )
    }
}

// -----------------------------------------------------------------------------
// HEADER
// -----------------------------------------------------------------------------
@Composable
private fun AiChatHeader(
    autoSpeak: Boolean,
    onBackClick: () -> Unit,
    onAutoSpeakToggle: (Boolean) -> Unit
) {
    var showMenu by remember { mutableStateOf(false) }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 12.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        // Boxed Back Button (2dp border, 40dp, hard shadow)
        Box(
            modifier = Modifier
                .size(48.dp)
                .clickable(
                    interactionSource = remember { MutableInteractionSource() },
                    indication = null,
                    onClick = onBackClick
                ),
            contentAlignment = Alignment.Center
        ) {
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .offset(x = 2.dp, y = 2.dp)
                    .background(ShadowColor, RoundedCornerShape(12.dp))
            )
            Box(
                modifier = Modifier
                    .size(40.dp)
                    .background(CardWhite, RoundedCornerShape(12.dp))
                    .border(2.dp, InkDark, RoundedCornerShape(12.dp)),
                contentAlignment = Alignment.Center
            ) {
                Text(
                    text = "←",
                    fontSize = 20.sp,
                    fontWeight = FontWeight.Black,
                    color = InkDark
                )
            }
        }

        Spacer(modifier = Modifier.width(8.dp))

        // Avatar (52dp)
        Image(
            painter = painterResource(id = R.drawable.dukaan_mitra),
            contentDescription = "Dukaan Mitra",
            modifier = Modifier
                .size(52.dp)
                .clip(CircleShape)
                .border(2.dp, InkDark, CircleShape),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.width(12.dp))

        // Name & Subtitle
        Column(modifier = Modifier.weight(1f)) {
            Text(
                text = "Dukaan Mitra",
                color = InkDark,
                fontWeight = FontWeight.Bold,
                fontSize = 18.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
            Text(
                text = "Your shop assistant",
                color = MutedInk,
                fontSize = 12.sp,
                maxLines = 1,
                overflow = TextOverflow.Ellipsis
            )
        }

        // Overflow Menu with Auto-speak toggle
        Box {
            IconButton(onClick = { showMenu = true }) {
                Icon(
                    imageVector = Icons.Default.MoreVert,
                    contentDescription = "Options",
                    tint = InkDark
                )
            }
            DropdownMenu(
                expanded = showMenu,
                onDismissRequest = { showMenu = false },
                modifier = Modifier
                    .background(CardWhite)
                    .border(2.dp, InkDark, RoundedCornerShape(12.dp))
            ) {
                DropdownMenuItem(
                    text = {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text("Auto-speak answers", color = InkDark, fontSize = 14.sp)
                            Spacer(modifier = Modifier.width(12.dp))
                            Switch(
                                checked = autoSpeak,
                                onCheckedChange = {
                                    onAutoSpeakToggle(it)
                                    showMenu = false
                                },
                                colors = SwitchDefaults.colors(
                                    checkedThumbColor = InkDark,
                                    checkedTrackColor = MainYellow
                                )
                            )
                        }
                    },
                    onClick = {
                        onAutoSpeakToggle(!autoSpeak)
                        showMenu = false
                    }
                )
            }
        }
    }
}

// -----------------------------------------------------------------------------
// WELCOME STATE (Design Screen 1)
// -----------------------------------------------------------------------------
@Composable
private fun WelcomeContent(
    onQuestionClick: (String) -> Unit
) {
    val infiniteTransition = rememberInfiniteTransition(label = "floating")
    val floatOffset by infiniteTransition.animateFloat(
        initialValue = -6f,
        targetValue = 6f,
        animationSpec = infiniteRepeatable(
            animation = tween(durationMillis = 2400, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "floatY"
    )

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Spacer(modifier = Modifier.height(16.dp))

        // Large Animated Avatar (120dp) with soft glow & floating
        Box(
            modifier = Modifier
                .offset(y = floatOffset.dp)
                .size(136.dp)
                .background(SoftLightBlue, CircleShape),
            contentAlignment = Alignment.Center
        ) {
            Image(
                painter = painterResource(id = R.drawable.dukaan_mitra),
                contentDescription = "Dukaan Mitra Avatar",
                modifier = Modifier
                    .size(120.dp)
                    .clip(CircleShape)
                    .border(2.5.dp, InkDark, CircleShape),
                contentScale = ContentScale.Crop
            )
        }

        Spacer(modifier = Modifier.height(18.dp))

        Text(
            text = "Namaste! I'm Dukaan Mitra",
            color = InkDark,
            fontWeight = FontWeight.Bold,
            fontSize = 22.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(4.dp))

        Text(
            text = "Your shop friend who never sleeps",
            color = MutedInk,
            fontSize = 14.sp,
            textAlign = TextAlign.Center
        )

        Spacer(modifier = Modifier.height(24.dp))

        // Welcome Speech Bubble
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.Top
        ) {
            Image(
                painter = painterResource(id = R.drawable.dukaan_mitra),
                contentDescription = null,
                modifier = Modifier
                    .size(40.dp)
                    .clip(CircleShape)
                    .border(1.5.dp, InkDark, CircleShape),
                contentScale = ContentScale.Crop
            )
            Spacer(modifier = Modifier.width(10.dp))
            Box(
                modifier = Modifier
                    .weight(1f)
                    .clip(RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp))
                    .background(CardWhite)
                    .border(2.dp, InkDark, RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp))
                    .padding(16.dp)
            ) {
                Text(
                    text = "Ask me about your stock and sales, in any language. I'll do the maths.",
                    color = InkDark,
                    fontSize = 14.sp,
                    lineHeight = 20.sp
                )
            }
        }

        Spacer(modifier = Modifier.height(28.dp))

        // Try Asking Section
        Text(
            text = "TRY ASKING",
            color = MutedInk,
            fontSize = 12.sp,
            fontWeight = FontWeight.Bold,
            letterSpacing = 1.sp,
            modifier = Modifier.fillMaxWidth()
        )

        Spacer(modifier = Modifier.height(12.dp))

        val quickQuestions = listOf(
            "What should I reorder this week?",
            "Which items are low on stock?",
            "How much did I sell today?",
            "Which products are not selling?"
        )

        quickQuestions.forEach { question ->
            QuickQuestionCard(
                text = question,
                onClick = { onQuestionClick(question) }
            )
            Spacer(modifier = Modifier.height(10.dp))
        }

        Spacer(modifier = Modifier.height(24.dp))
    }
}

@Composable
private fun QuickQuestionCard(
    text: String,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(14.dp))
            .background(CardWhite)
            .border(2.dp, InkDark, RoundedCornerShape(14.dp))
            .clickable { onClick() }
            .padding(horizontal = 18.dp, vertical = 16.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Text(
            text = text,
            color = InkDark,
            fontWeight = FontWeight.Medium,
            fontSize = 14.sp,
            modifier = Modifier.weight(1f)
        )
        Canvas(modifier = Modifier.size(14.dp)) {
            val path = Path().apply {
                moveTo(size.width * 0.35f, size.height * 0.15f)
                lineTo(size.width * 0.75f, size.height * 0.5f)
                lineTo(size.width * 0.35f, size.height * 0.85f)
            }
            drawPath(
                path = path,
                color = InkDark,
                style = Stroke(width = 2.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
            )
        }
    }
}

// -----------------------------------------------------------------------------
// CONVERSATION CONTENT (Design Screen 2)
// -----------------------------------------------------------------------------
@Composable
private fun ConversationContent(
    messages: List<ChatMessage>,
    isTyping: Boolean,
    showStillThinking: Boolean,
    speakingMessageId: String?,
    onSpeakClick: (String, String) -> Unit,
    onActionClick: (AiAction) -> Unit,
    onSuggestionClick: (String) -> Unit,
    onRetryClick: (String) -> Unit
) {
    val listState = rememberLazyListState()

    LaunchedEffect(messages.size, isTyping) {
        val count = messages.size + (if (isTyping) 1 else 0)
        if (count > 0) {
            listState.animateScrollToItem(count - 1)
        }
    }

    LazyColumn(
        state = listState,
        modifier = Modifier
            .fillMaxSize()
            .padding(horizontal = 16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
        contentPadding = PaddingValues(vertical = 16.dp)
    ) {
        items(messages, key = { it.id }) { msg ->
            if (msg.isUser) {
                UserMessageRow(message = msg)
            } else {
                AssistantMessageRow(
                    message = msg,
                    isSpeaking = speakingMessageId == msg.id,
                    onSpeakClick = { onSpeakClick(msg.id, msg.text) },
                    onActionClick = onActionClick,
                    onSuggestionClick = onSuggestionClick,
                    onRetryClick = onRetryClick
                )
            }
        }

        if (isTyping) {
            item(key = "typing_indicator") {
                TypingIndicatorRow(showStillThinking = showStillThinking)
            }
        }
    }
}

@Composable
private fun UserMessageRow(message: ChatMessage) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.End
    ) {
        Spacer(modifier = Modifier.width(48.dp))
        Box(
            modifier = Modifier
                .widthIn(max = 520.dp)
                .clip(RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp))
                .background(UserBubbleColor)
                .border(2.dp, InkDark, RoundedCornerShape(18.dp, 18.dp, 4.dp, 18.dp))
                .padding(horizontal = 16.dp, vertical = 12.dp)
        ) {
            Text(
                text = message.text,
                color = OnPastelInk,
                fontWeight = FontWeight.Medium,
                fontSize = 15.sp,
                lineHeight = 21.sp
            )
        }
    }
}

@Composable
private fun AssistantMessageRow(
    message: ChatMessage,
    isSpeaking: Boolean,
    onSpeakClick: () -> Unit,
    onActionClick: (AiAction) -> Unit,
    onSuggestionClick: (String) -> Unit,
    onRetryClick: (String) -> Unit
) {
    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        Image(
            painter = painterResource(id = R.drawable.dukaan_mitra),
            contentDescription = null,
            modifier = Modifier
                .size(40.dp)
                .clip(CircleShape)
                .border(1.5.dp, InkDark, CircleShape),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column(
            modifier = Modifier
                .weight(1f)
                .widthIn(max = 560.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            // Text Bubble with Speaker icon
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp))
                    .background(CardWhite)
                    .border(2.dp, InkDark, RoundedCornerShape(18.dp, 18.dp, 18.dp, 4.dp))
                    .padding(14.dp)
            ) {
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.Top
                    ) {
                        Text(
                            text = message.text,
                            color = if (message.isError) StatusDangerRed else InkDark,
                            fontSize = 14.sp,
                            lineHeight = 20.sp,
                            modifier = Modifier.weight(1f)
                        )

                        if (!message.isError) {
                            Spacer(modifier = Modifier.width(8.dp))
                            Box(
                                modifier = Modifier
                                    .size(28.dp)
                                    .clip(CircleShape)
                                    .clickable { onSpeakClick() },
                                contentAlignment = Alignment.Center
                            ) {
                                Canvas(modifier = Modifier.size(16.dp)) {
                                    val iconColor = if (isSpeaking) MainBlue else MutedInk
                                    // Speaker cone
                                    val path = Path().apply {
                                        moveTo(size.width * 0.15f, size.height * 0.35f)
                                        lineTo(size.width * 0.35f, size.height * 0.35f)
                                        lineTo(size.width * 0.65f, size.height * 0.15f)
                                        lineTo(size.width * 0.65f, size.height * 0.85f)
                                        lineTo(size.width * 0.35f, size.height * 0.65f)
                                        lineTo(size.width * 0.15f, size.height * 0.65f)
                                        close()
                                    }
                                    drawPath(path, color = iconColor)

                                    // Sound waves
                                    if (isSpeaking) {
                                        drawArc(
                                            color = iconColor,
                                            startAngle = -45f,
                                            sweepAngle = 90f,
                                            useCenter = false,
                                            style = Stroke(width = 1.5.dp.toPx(), cap = StrokeCap.Round)
                                        )
                                    }
                                }
                            }
                        }
                    }

                    if (message.isError && message.retryQuestion != null) {
                        Spacer(modifier = Modifier.height(8.dp))
                        OutlinedButton(
                            onClick = { onRetryClick(message.retryQuestion) },
                            shape = RoundedCornerShape(10.dp),
                            border = BorderStroke(2.dp, InkDark),
                            colors = ButtonDefaults.outlinedButtonColors(contentColor = InkDark),
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 4.dp),
                            modifier = Modifier.height(32.dp)
                        ) {
                            Text("Retry", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                        }
                    }
                }
            }

            // Grounded Product Cards (from database records)
            if (message.cards.isNotEmpty()) {
                ProductCardsContainer(cards = message.cards)
            }

            // Structured Expiry Plan Card (single named product)
            message.planCard?.let { pc ->
                BoldCard(
                    modifier = Modifier.fillMaxWidth(),
                    backgroundColor = CardWhite,
                    borderColor = InkDark,
                    borderWidth = 2.dp,
                    shadowOffset = 3.dp,
                    contentPadding = PaddingValues(12.dp)
                ) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(pc.productName, fontWeight = FontWeight.ExtraBold, fontSize = 14.sp, color = InkDark)
                                Text(
                                    "${pc.daysLeft}d left · ${pc.atRiskUnits} at risk · ₹${Math.round(pc.valueAtRisk)} at cost",
                                    fontSize = 11.sp,
                                    color = MutedInk
                                )
                            }
                            OutlinedButton(
                                onClick = { onActionClick(AiAction("View plan", "expiry_plan", pc.productId)) },
                                shape = RoundedCornerShape(10.dp),
                                border = BorderStroke(1.5.dp, InkDark),
                                contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                            ) {
                                Text("View plan", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = InkDark)
                            }
                        }
                        if (!pc.marginNote.isNullOrBlank()) {
                            Text(pc.marginNote, fontSize = 11.sp, fontWeight = FontWeight.Bold, color = Color(0xFFB45309))
                        }
                        val rows = pc.plans?.get(pc.chosenPlan)?.rows.orEmpty()
                        if (rows.isNotEmpty()) {
                            Column(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .border(1.dp, InkDark, RoundedCornerShape(8.dp))
                                    .padding(6.dp),
                                verticalArrangement = Arrangement.spacedBy(2.dp)
                            ) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    Text("Date", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(1.2f))
                                    Text("Disc", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(0.7f))
                                    Text("Price", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(0.8f))
                                }
                                HorizontalDivider()
                                rows.forEach { r ->
                                    Row(modifier = Modifier.fillMaxWidth()) {
                                        Text(r.date.orEmpty(), fontSize = 10.sp, modifier = Modifier.weight(1.2f))
                                        Text("${r.discountPct ?: 0}%", fontSize = 10.sp, fontWeight = FontWeight.Bold, modifier = Modifier.weight(0.7f))
                                        Text("₹${Math.round(r.price ?: 0.0)}", fontSize = 10.sp, fontWeight = FontWeight.ExtraBold, modifier = Modifier.weight(0.8f))
                                    }
                                }
                            }
                        }
                        if (!pc.reason.isNullOrBlank()) Text(pc.reason, fontSize = 12.sp, color = InkDark)
                        if (!pc.tip.isNullOrBlank()) Text("Tip: ${pc.tip}", fontSize = 11.sp, color = MutedInk)
                    }
                }
            }

            // Structured Plan Summary List (all-products offer plan)
            if (message.planSummaryList.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    message.planSummaryList.forEach { ps ->
                        BoldCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = CardWhite,
                            borderColor = InkDark,
                            borderWidth = 1.5.dp,
                            shadowOffset = 2.dp,
                            contentPadding = PaddingValues(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(ps.name ?: "Product #${ps.productId}", fontWeight = FontWeight.Bold, fontSize = 13.sp, color = InkDark)
                                    Text(
                                        "${ps.daysLeft}d left · ${ps.chosenPlan} · ${ps.todayDiscountPct}% off · ₹${Math.round(ps.todayPrice)}",
                                        fontSize = 11.sp,
                                        color = MutedInk
                                    )
                                }
                                OutlinedButton(
                                    onClick = { onActionClick(AiAction("View plan", "expiry_plan", ps.productId)) },
                                    shape = RoundedCornerShape(8.dp),
                                    border = BorderStroke(1.5.dp, InkDark),
                                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 4.dp)
                                ) {
                                    Text("View plan", fontSize = 11.sp, fontWeight = FontWeight.Bold, color = InkDark)
                                }
                            }
                        }
                    }
                }
            }

            // Red cards for Expired Items
            if (message.expiredItems.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    message.expiredItems.forEach { ex ->
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFFE5484D).copy(alpha = 0.14f))
                                .border(1.5.dp, Color(0xFFE5484D), RoundedCornerShape(10.dp))
                                .padding(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Text(ex.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = InkDark, modifier = Modifier.weight(1f))
                                Text("Remove · Loss ₹${Math.round(ex.lossAtCost)}", fontWeight = FontWeight.Bold, fontSize = 11.sp, color = Color(0xFFE5484D))
                            }
                        }
                    }
                }
            }

            // Small cards for Expiring List
            if (message.expiringList.isNotEmpty()) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    message.expiringList.forEach { el ->
                        BoldCard(
                            modifier = Modifier.fillMaxWidth(),
                            backgroundColor = CardWhite,
                            borderColor = InkDark,
                            borderWidth = 1.5.dp,
                            shadowOffset = 2.dp,
                            contentPadding = PaddingValues(10.dp),
                            onClick = { onActionClick(AiAction("View plan", "expiry_plan", el.productId)) }
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.SpaceBetween,
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(el.name, fontWeight = FontWeight.Bold, fontSize = 12.sp, color = InkDark)
                                    Text("${el.units} units · ₹${Math.round(el.valueAtRisk)} at risk", fontSize = 11.sp, color = MutedInk)
                                }
                                com.simats.stocksense.core.components.ExpiryBadge(
                                    expiryStatus = el.expiryStatus,
                                    daysToExpiry = el.daysToExpiry
                                )
                            }
                        }
                    }
                }
            }

            // Action Buttons (Open screen navigation only)
            if (message.actions.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    message.actions.forEach { action ->
                        OutlinedButton(
                            onClick = { onActionClick(action) },
                            shape = RoundedCornerShape(20.dp),
                            border = BorderStroke(2.dp, InkDark),
                            colors = ButtonDefaults.outlinedButtonColors(containerColor = CardWhite, contentColor = InkDark),
                            contentPadding = PaddingValues(horizontal = 16.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = action.label,
                                fontSize = 13.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkDark
                            )
                        }
                    }
                }
            }

            // Suggestion Chips (Send chat message, NEVER navigate)
            if (message.suggestions.isNotEmpty()) {
                Row(
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                ) {
                    message.suggestions.forEach { suggestion ->
                        Surface(
                            onClick = { onSuggestionClick(suggestion.message) },
                            shape = RoundedCornerShape(16.dp),
                            color = SoftLavender,
                            border = BorderStroke(1.5.dp, InkDark),
                            modifier = Modifier.defaultMinSize(minHeight = 36.dp)
                        ) {
                            Text(
                                text = suggestion.label,
                                fontSize = 12.sp,
                                fontWeight = FontWeight.Bold,
                                color = OnPastelInk,
                                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun ProductCardsContainer(cards: List<AiProductCard>) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CardWhite),
        border = BorderStroke(2.dp, InkDark)
    ) {
        Column {
            cards.forEachIndexed { index, card ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(14.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Row(
                        modifier = Modifier.weight(1f),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        ProductAvatar(
                            name = card.name,
                            category = null,
                            size = 36.dp
                        )

                        Spacer(modifier = Modifier.width(10.dp))

                        Column(modifier = Modifier.weight(1f)) {
                            Text(
                                text = card.name,
                                color = InkDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 14.sp,
                                maxLines = 1
                            )
                            Spacer(modifier = Modifier.height(2.dp))
                            val salesText = if (card.avgDailySales > 0) {
                                "${card.unitsLeft} units left · sells ${card.avgDailySales.toInt()} a day"
                            } else {
                                "${card.unitsLeft} units left"
                            }
                            Text(
                                text = salesText,
                                color = MutedInk,
                                fontSize = 12.sp,
                                maxLines = 1
                            )
                        }
                    }

                    val statusText = card.status ?: "In stock"
                    val isLow = statusText.contains("Low", ignoreCase = true) || statusText.contains("Out", ignoreCase = true)
                    Box(
                        modifier = Modifier
                            .clip(RoundedCornerShape(8.dp))
                            .background(if (isLow) StatusLowStock else SoftLavender)
                            .border(1.5.dp, InkDark, RoundedCornerShape(8.dp))
                            .padding(horizontal = 10.dp, vertical = 4.dp)
                    ) {
                        Text(
                            text = if (isLow) "Low" else "Stock",
                            color = OnPastelInk,
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }

                if (index < cards.size - 1) {
                    HorizontalDivider(color = InkDark.copy(alpha = 0.15f), thickness = 1.dp)
                }
            }
        }
    }
}

// -----------------------------------------------------------------------------
// TYPING INDICATOR (3-dot pulsation & "Still thinking...")
// -----------------------------------------------------------------------------
@Composable
private fun TypingIndicatorRow(showStillThinking: Boolean = false) {
    val infiniteTransition = rememberInfiniteTransition(label = "pulse")
    val avatarScale by infiniteTransition.animateFloat(
        initialValue = 0.96f,
        targetValue = 1.04f,
        animationSpec = infiniteRepeatable(
            animation = tween(800, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "avatarScale"
    )

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.Start,
        verticalAlignment = Alignment.Top
    ) {
        Image(
            painter = painterResource(id = R.drawable.dukaan_mitra),
            contentDescription = null,
            modifier = Modifier
                .scale(avatarScale)
                .size(40.dp)
                .clip(CircleShape)
                .border(1.5.dp, InkDark, CircleShape),
            contentScale = ContentScale.Crop
        )

        Spacer(modifier = Modifier.width(10.dp))

        Column {
            Box(
                modifier = Modifier
                    .clip(RoundedCornerShape(16.dp))
                    .background(CardWhite)
                    .border(2.dp, InkDark, RoundedCornerShape(16.dp))
                    .padding(horizontal = 16.dp, vertical = 10.dp)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = if (showStillThinking) "Still thinking..." else "Thinking...",
                        color = InkDark,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.Medium
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    ThreeDotsTypingIndicator()
                }
            }

            if (showStillThinking) {
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = "Taking a little longer than usual...",
                    color = MutedInk,
                    fontSize = 11.sp,
                    modifier = Modifier.padding(start = 4.dp)
                )
            }
        }
    }
}

@Composable
private fun ThreeDotsTypingIndicator() {
    val transition = rememberInfiniteTransition(label = "dots")

    val dot1Alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, delayMillis = 0, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot1"
    )
    val dot2Alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, delayMillis = 200, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot2"
    )
    val dot3Alpha by transition.animateFloat(
        initialValue = 0.3f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(
            animation = tween(600, delayMillis = 400, easing = LinearEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "dot3"
    )

    Row(
        horizontalArrangement = Arrangement.spacedBy(6.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        Box(modifier = Modifier.size(7.dp).background(MainBlue.copy(alpha = dot1Alpha), CircleShape))
        Box(modifier = Modifier.size(7.dp).background(MainBlue.copy(alpha = dot2Alpha), CircleShape))
        Box(modifier = Modifier.size(7.dp).background(MainBlue.copy(alpha = dot3Alpha), CircleShape))
    }
}

// -----------------------------------------------------------------------------
// INPUT BAR (Floating above IME keyboard)
// -----------------------------------------------------------------------------
@Composable
private fun InputBar(
    text: String,
    isTyping: Boolean,
    onTextChange: (String) -> Unit,
    onSend: () -> Unit,
    onMicClick: () -> Unit
) {
    Column(
        modifier = Modifier
            .fillMaxWidth()
            .imePadding()
            .navigationBarsPadding()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            // Text Input Pill
            Row(
                modifier = Modifier
                    .weight(1f)
                    .height(52.dp)
                    .clip(RoundedCornerShape(26.dp))
                    .background(RaisedSurface)
                    .border(2.dp, InkDark, RoundedCornerShape(26.dp))
                    .padding(horizontal = 16.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(modifier = Modifier.weight(1f)) {
                    if (text.isEmpty()) {
                        Text(
                            text = "Ask in English, Tamil, Hindi...",
                            color = MutedInk,
                            fontSize = 14.sp
                        )
                    }
                    BasicTextField(
                        value = text,
                        onValueChange = onTextChange,
                        textStyle = TextStyle(
                            color = InkDark,
                            fontSize = 14.sp,
                            fontWeight = FontWeight.Normal
                        ),
                        cursorBrush = SolidColor(InkDark),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }

                Spacer(modifier = Modifier.width(8.dp))

                // Mic Button inside the field
                Box(
                    modifier = Modifier
                        .size(34.dp)
                        .clip(CircleShape)
                        .background(MainBlue)
                        .border(1.5.dp, InkDark, CircleShape)
                        .clickable { onMicClick() },
                    contentAlignment = Alignment.Center
                ) {
                    Canvas(modifier = Modifier.size(16.dp)) {
                        val w = size.width
                        val h = size.height
                        drawRoundRect(
                            color = CardWhite,
                            topLeft = androidx.compose.ui.geometry.Offset(w * 0.32f, h * 0.15f),
                            size = androidx.compose.ui.geometry.Size(w * 0.36f, h * 0.45f),
                            cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.18f, w * 0.18f)
                        )
                        drawArc(
                            color = CardWhite,
                            startAngle = 0f,
                            sweepAngle = 180f,
                            useCenter = false,
                            topLeft = androidx.compose.ui.geometry.Offset(w * 0.2f, h * 0.28f),
                            size = androidx.compose.ui.geometry.Size(w * 0.6f, h * 0.42f),
                            style = Stroke(width = 1.6.dp.toPx(), cap = StrokeCap.Round)
                        )
                        drawLine(
                            color = CardWhite,
                            start = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.70f),
                            end = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.88f),
                            strokeWidth = 1.6.dp.toPx()
                        )
                    }
                }
            }

            Spacer(modifier = Modifier.width(10.dp))

            // Yellow Up-Arrow Send Button
            val canSend = text.isNotBlank() && !isTyping
            Box(
                modifier = Modifier
                    .size(52.dp)
                    .clip(CircleShape)
                    .background(if (canSend) MainYellow else MainYellow.copy(alpha = 0.4f))
                    .border(2.dp, InkDark, CircleShape)
                    .clickable(enabled = canSend) { onSend() },
                contentAlignment = Alignment.Center
            ) {
                Canvas(modifier = Modifier.size(20.dp)) {
                    val path = Path().apply {
                        moveTo(size.width * 0.5f, size.height * 0.2f)
                        lineTo(size.width * 0.2f, size.height * 0.5f)
                        moveTo(size.width * 0.5f, size.height * 0.2f)
                        lineTo(size.width * 0.8f, size.height * 0.5f)
                        moveTo(size.width * 0.5f, size.height * 0.2f)
                        lineTo(size.width * 0.5f, size.height * 0.85f)
                    }
                    drawPath(
                        path = path,
                        color = if (canSend) InkDark else InkDark.copy(alpha = 0.5f),
                        style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round, join = StrokeJoin.Round)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        Text(
            text = "AI can make mistakes. Check important numbers.",
            color = MutedInk,
            fontSize = 11.sp,
            textAlign = TextAlign.Center
        )
    }
}

// -----------------------------------------------------------------------------
// LISTENING SHEET (Design Screen 3 - Speech Recognition)
// -----------------------------------------------------------------------------
@Composable
private fun ListeningSheet(
    selectedLanguage: String,
    partialTranscript: String,
    onLanguageSelected: (String) -> Unit,
    onPartialTranscript: (String) -> Unit,
    onCancel: () -> Unit,
    onSend: (String) -> Unit
) {
    val context = LocalContext.current
    var speechRecognizer by remember { mutableStateOf<SpeechRecognizer?>(null) }
    var currentTranscript by remember { mutableStateOf(partialTranscript) }

    fun startListening(langTag: String) {
        if (!SpeechRecognizer.isRecognitionAvailable(context)) {
            Toast.makeText(context, "Speech recognition is not available on this device.", Toast.LENGTH_SHORT).show()
            return
        }

        speechRecognizer?.destroy()

        val recognizer = SpeechRecognizer.createSpeechRecognizer(context)
        val intent = Intent(RecognizerIntent.ACTION_RECOGNIZE_SPEECH).apply {
            putExtra(RecognizerIntent.EXTRA_LANGUAGE_MODEL, RecognizerIntent.LANGUAGE_MODEL_FREE_FORM)
            putExtra(RecognizerIntent.EXTRA_LANGUAGE, langTag)
            putExtra(RecognizerIntent.EXTRA_PARTIAL_RESULTS, true)
            putExtra(RecognizerIntent.EXTRA_MAX_RESULTS, 1)
        }

        recognizer.setRecognitionListener(object : RecognitionListener {
            override fun onReadyForSpeech(params: Bundle?) {}
            override fun onBeginningOfSpeech() {}
            override fun onRmsChanged(rmsdB: Float) {}
            override fun onBufferReceived(buffer: ByteArray?) {}
            override fun onEndOfSpeech() {}
            override fun onError(error: Int) {
                // If no match found or timed out, leave current transcript
            }
            override fun onResults(results: Bundle?) {
                val matches = results?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull() ?: ""
                if (text.isNotBlank()) {
                    currentTranscript = text
                    onPartialTranscript(text)
                }
            }
            override fun onPartialResults(partialResults: Bundle?) {
                val matches = partialResults?.getStringArrayList(SpeechRecognizer.RESULTS_RECOGNITION)
                val text = matches?.firstOrNull() ?: ""
                if (text.isNotBlank()) {
                    currentTranscript = text
                    onPartialTranscript(text)
                }
            }
            override fun onEvent(eventType: Int, params: Bundle?) {}
        })

        recognizer.startListening(intent)
        speechRecognizer = recognizer
    }

    LaunchedEffect(selectedLanguage) {
        startListening(selectedLanguage)
    }

    DisposableEffect(Unit) {
        onDispose {
            speechRecognizer?.stopListening()
            speechRecognizer?.destroy()
        }
    }

    val infiniteTransition = rememberInfiniteTransition(label = "micPulse")
    val pulseScale1 by infiniteTransition.animateFloat(
        initialValue = 1f,
        targetValue = 1.35f,
        animationSpec = infiniteRepeatable(animation = tween(1200, easing = LinearOutSlowInEasing), repeatMode = RepeatMode.Restart),
        label = "p1"
    )
    val pulseAlpha1 by infiniteTransition.animateFloat(
        initialValue = 0.5f,
        targetValue = 0f,
        animationSpec = infiniteRepeatable(animation = tween(1200, easing = LinearOutSlowInEasing), repeatMode = RepeatMode.Restart),
        label = "a1"
    )

    Dialog(
        onDismissRequest = onCancel,
        properties = DialogProperties(usePlatformDefaultWidth = false)
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .background(Color.Black.copy(alpha = 0.5f))
                .clickable { onCancel() },
            contentAlignment = Alignment.BottomCenter
        ) {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(enabled = false) {}
                    .clip(RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .background(CreamBackground)
                    .border(2.5.dp, InkDark, RoundedCornerShape(topStart = 24.dp, topEnd = 24.dp))
                    .padding(24.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                // Drag handle
                Box(
                    modifier = Modifier
                        .size(width = 40.dp, height = 4.dp)
                        .background(InkDark.copy(alpha = 0.3f), RoundedCornerShape(2.dp))
                )

                Spacer(modifier = Modifier.height(20.dp))

                // Language Filter Chips
                Row(
                    horizontalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    val languages = listOf(
                        "English" to "en-IN",
                        "தமிழ்" to "ta-IN",
                        "हिन्दी" to "hi-IN"
                    )
                    languages.forEach { (label, code) ->
                        val isSelected = selectedLanguage == code
                        Box(
                            modifier = Modifier
                                .clip(RoundedCornerShape(20.dp))
                                .background(if (isSelected) MainYellow else RaisedSurface)
                                .border(if (isSelected) 2.dp else 1.5.dp, InkDark, RoundedCornerShape(20.dp))
                                .clickable {
                                    onLanguageSelected(code)
                                }
                                .padding(horizontal = 18.dp, vertical = 8.dp)
                        ) {
                            Text(
                                text = label,
                                color = if (isSelected) Color(0xFF0B1230) else InkDark,
                                fontWeight = FontWeight.Bold,
                                fontSize = 13.sp
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(36.dp))

                // Pulsing Mic
                Box(
                    modifier = Modifier.size(120.dp),
                    contentAlignment = Alignment.Center
                ) {
                    // Pulsing Outer Wave
                    Box(
                        modifier = Modifier
                            .size(100.dp)
                            .scale(pulseScale1)
                            .background(SoftLightBlue.copy(alpha = pulseAlpha1), CircleShape)
                    )

                    // Secondary Ring
                    Box(
                        modifier = Modifier
                            .size(90.dp)
                            .background(SoftLightBlue.copy(alpha = 0.35f), CircleShape)
                    )

                    // Center Blue Circle (72dp)
                    Box(
                        modifier = Modifier
                            .size(72.dp)
                            .background(MainBlue, CircleShape)
                            .border(2.5.dp, InkDark, CircleShape),
                        contentAlignment = Alignment.Center
                    ) {
                        Canvas(modifier = Modifier.size(32.dp)) {
                            val w = size.width
                            val h = size.height
                            drawRoundRect(
                                color = CardWhite,
                                topLeft = androidx.compose.ui.geometry.Offset(w * 0.32f, h * 0.12f),
                                size = androidx.compose.ui.geometry.Size(w * 0.36f, h * 0.48f),
                                cornerRadius = androidx.compose.ui.geometry.CornerRadius(w * 0.18f, w * 0.18f)
                            )
                            drawArc(
                                color = CardWhite,
                                startAngle = 0f,
                                sweepAngle = 180f,
                                useCenter = false,
                                topLeft = androidx.compose.ui.geometry.Offset(w * 0.2f, h * 0.26f),
                                size = androidx.compose.ui.geometry.Size(w * 0.6f, h * 0.45f),
                                style = Stroke(width = 2.4.dp.toPx(), cap = StrokeCap.Round)
                            )
                            drawLine(
                                color = CardWhite,
                                start = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.72f),
                                end = androidx.compose.ui.geometry.Offset(w * 0.5f, h * 0.90f),
                                strokeWidth = 2.4.dp.toPx()
                            )
                        }
                    }
                }

                Spacer(modifier = Modifier.height(20.dp))

                Text(
                    text = "LISTENING",
                    color = MainBlue,
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp,
                    letterSpacing = 1.5.sp
                )

                Spacer(modifier = Modifier.height(12.dp))

                // Live Partial Transcript
                val displayText = if (currentTranscript.isNotBlank()) currentTranscript else "Speak now..."
                Text(
                    text = displayText,
                    color = if (currentTranscript.isNotBlank()) InkDark else MutedInk,
                    fontWeight = FontWeight.Bold,
                    fontSize = 20.sp,
                    textAlign = TextAlign.Center,
                    minLines = 2,
                    modifier = Modifier.padding(horizontal = 16.dp)
                )

                Spacer(modifier = Modifier.height(36.dp))

                // Bottom Buttons: Cancel and Send
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(16.dp)
                ) {
                    Button(
                        onClick = onCancel,
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CardWhite),
                        border = BorderStroke(2.dp, InkDark)
                    ) {
                        Text("Cancel", color = InkDark, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }

                    Button(
                        onClick = { onSend(currentTranscript) },
                        enabled = currentTranscript.isNotBlank(),
                        modifier = Modifier
                            .weight(1f)
                            .height(50.dp),
                        shape = RoundedCornerShape(25.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = MainYellow,
                            disabledContainerColor = MainYellow.copy(alpha = 0.4f)
                        ),
                        border = BorderStroke(2.dp, InkDark)
                    ) {
                        Text("Send", color = OnPastelInk, fontWeight = FontWeight.Bold, fontSize = 15.sp)
                    }
                }

                Spacer(modifier = Modifier.height(16.dp))
            }
        }
    }
}

/**
 * Detect language script from text for proper TTS voice selection.
 */
private fun detectLanguage(text: String): Locale {
    var hasTamil = false
    var hasDevanagari = false
    for (char in text) {
        val code = char.code
        if (code in 0x0B80..0x0BFF) {
            hasTamil = true
            break
        } else if (code in 0x0900..0x097F) {
            hasDevanagari = true
            break
        }
    }
    return when {
        hasTamil -> Locale.forLanguageTag("ta-IN")
        hasDevanagari -> Locale.forLanguageTag("hi-IN")
        else -> Locale.forLanguageTag("en-IN")
    }
}

