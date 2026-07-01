package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.*
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.*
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
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.MessageEntity
import com.example.ui.theme.*
import com.example.viewmodel.ChatViewModel
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.launch
import java.text.SimpleDateFormat
import java.util.*

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ChatScreen(
    viewModel: ChatViewModel,
    speechManager: PriyaSpeechManager,
    modifier: Modifier = Modifier
) {
    val messages by viewModel.messages.collectAsState()
    val isGenerating by viewModel.isGenerating.collectAsState()
    val error by viewModel.error.collectAsState()

    val nickname by viewModel.nickname.collectAsState()
    val mood by viewModel.mood.collectAsState()
    val ttsEnabled by viewModel.ttsEnabled.collectAsState()
    val pitch by viewModel.pitch.collectAsState()
    val speed by viewModel.speed.collectAsState()

    val isSpeaking by speechManager.isSpeaking.collectAsState()

    val listState = rememberLazyListState()
    val coroutineScope = rememberCoroutineScope()
    var inputText by remember { mutableStateOf("") }
    var showSettingsSheet by remember { mutableStateOf(false) }

    // Scroll to bottom on new messages
    LaunchedEffect(messages.size) {
        if (messages.isNotEmpty()) {
            listState.animateScrollToItem(messages.size - 1)
        }
    }

    // Listen to speak events from the ViewModel and read aloud using TextToSpeech
    LaunchedEffect(Unit) {
        viewModel.speakEvent.collectLatest { text ->
            speechManager.speak(text, pitch = pitch, speed = speed)
        }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        // Priya avatar in a beautifully glowing pink border
                        Box(
                            modifier = Modifier
                                .size(44.dp)
                                .background(
                                    Brush.radialGradient(
                                        colors = listOf(GlowPink, Color.Transparent)
                                    ),
                                    shape = CircleShape
                                )
                                .padding(2.dp)
                        ) {
                            Image(
                                painter = painterResource(id = R.drawable.img_priya_avatar),
                                contentDescription = "Priya Avatar",
                                contentScale = ContentScale.Crop,
                                modifier = Modifier
                                    .fillMaxSize()
                                    .clip(CircleShape)
                            )
                        }

                        Column {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                Text(
                                    text = "Priya 🌸",
                                    fontSize = 18.sp,
                                    fontWeight = FontWeight.Bold,
                                    color = OnBgText
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                // Active mood indicator badge
                                Box(
                                    modifier = Modifier
                                        .background(
                                            color = when (mood) {
                                                "LOVING" -> GlowPink.copy(alpha = 0.2f)
                                                "PLAYFUL" -> Color.Cyan.copy(alpha = 0.2f)
                                                "BIG_BOSS" -> Color.Yellow.copy(alpha = 0.2f)
                                                else -> SoftLavender.copy(alpha = 0.2f)
                                            },
                                            shape = RoundedCornerShape(4.dp)
                                        )
                                        .padding(horizontal = 6.dp, vertical = 2.dp)
                                ) {
                                    Text(
                                        text = when (mood) {
                                            "LOVING" -> "💖 Loving"
                                            "PLAYFUL" -> "🤪 Playful"
                                            "BIG_BOSS" -> "👑 Big Boss"
                                            else -> "😤 Drama"
                                        },
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.SemiBold,
                                        color = when (mood) {
                                            "LOVING" -> GlowPink
                                            "PLAYFUL" -> Color.Cyan
                                            "BIG_BOSS" -> Color.Yellow
                                            else -> SoftLavender
                                        }
                                    )
                                }
                            }
                            // Speaking or typing status
                            Text(
                                text = if (isSpeaking) {
                                    "Speaking..."
                                } else if (isGenerating) {
                                    "Dil se soch rahi hoon..."
                                } else {
                                    "Online"
                                },
                                fontSize = 12.sp,
                                color = if (isSpeaking) GlowPink else SoftLavender,
                                fontWeight = if (isSpeaking) FontWeight.SemiBold else FontWeight.Normal
                            )
                        }
                    }
                },
                actions = {
                    // Pulsing Wave Visualizer next to action buttons
                    SoundwaveVisualizer(isSpeaking = isSpeaking)

                    IconButton(
                        onClick = { speechManager.stop() },
                        modifier = Modifier.testTag("stop_audio_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolumeOff,
                            contentDescription = "Stop Speech",
                            tint = if (isSpeaking) GlowPink else OnBgText.copy(alpha = 0.6f)
                        )
                    }

                    IconButton(
                        onClick = { viewModel.clearChat() },
                        modifier = Modifier.testTag("clear_chat_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Delete,
                            contentDescription = "Clear Chat",
                            tint = OnBgText.copy(alpha = 0.8f)
                        )
                    }

                    IconButton(
                        onClick = { showSettingsSheet = true },
                        modifier = Modifier.testTag("settings_button")
                    ) {
                        Icon(
                            imageVector = Icons.Default.Settings,
                            contentDescription = "Settings",
                            tint = GlowPink
                        )
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = VelvetSurface
                )
            )
        },
        containerColor = DarkBg,
        modifier = modifier
    ) { innerPadding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
        ) {
            // Chat messages view port
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            ) {
                LazyColumn(
                    state = listState,
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(horizontal = 12.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    item { Spacer(modifier = Modifier.height(8.dp)) }

                    items(messages) { message ->
                        MessageBubble(
                            message = message,
                            onRespeak = { viewModel.resendPriyaMessage(message.text) }
                        )
                    }

                    if (isGenerating) {
                        item {
                            PriyaThinkingBubble()
                        }
                    }

                    if (error != null) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(vertical = 8.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Card(
                                    colors = CardDefaults.cardColors(
                                        containerColor = MaterialTheme.colorScheme.errorContainer
                                    ),
                                    shape = RoundedCornerShape(8.dp)
                                ) {
                                    Text(
                                        text = error!!,
                                        color = MaterialTheme.colorScheme.onErrorContainer,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                                        fontSize = 13.sp,
                                        textAlign = TextAlign.Center
                                    )
                                }
                            }
                        }
                    }

                    item { Spacer(modifier = Modifier.height(8.dp)) }
                }
            }

            // Quick Commands Row
            QuickCommandsRow(
                mood = mood,
                nickname = nickname,
                onCommandSelected = { command ->
                    inputText = command
                }
            )

            // Input Row
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(VelvetSurface)
                    .windowInsetsPadding(WindowInsets.navigationBars)
                    .padding(horizontal = 8.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedTextField(
                    value = inputText,
                    onValueChange = { inputText = it },
                    placeholder = {
                        Text(
                            text = "Priya se baat karo, baby...",
                            color = SoftLavender.copy(alpha = 0.5f),
                            fontSize = 14.sp
                        )
                    },
                    modifier = Modifier
                        .weight(1f)
                        .testTag("chat_input_field"),
                    maxLines = 4,
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedContainerColor = DarkBg,
                        unfocusedContainerColor = DarkBg,
                        focusedBorderColor = GlowPink,
                        unfocusedBorderColor = SoftLavender.copy(alpha = 0.2f),
                        focusedTextColor = OnBgText,
                        unfocusedTextColor = OnBgText
                    ),
                    shape = RoundedCornerShape(24.dp)
                )

                FloatingActionButton(
                    onClick = {
                        if (inputText.isNotBlank()) {
                            viewModel.sendMessage(inputText)
                            inputText = ""
                        }
                    },
                    containerColor = GlowPink,
                    contentColor = Color.White,
                    shape = CircleShape,
                    modifier = Modifier
                        .size(48.dp)
                        .testTag("send_button")
                ) {
                    Icon(
                        imageVector = Icons.Default.Send,
                        contentDescription = "Send Message",
                        modifier = Modifier.size(20.dp)
                    )
                }
            }
        }
    }

    // Settings sheet dialog
    if (showSettingsSheet) {
        SettingsDialog(
            nickname = nickname,
            mood = mood,
            ttsEnabled = ttsEnabled,
            pitch = pitch,
            speed = speed,
            onDismiss = { showSettingsSheet = false },
            onUpdateSetting = { key, value -> viewModel.updateSetting(key, value) }
        )
    }
}

@Composable
fun MessageBubble(
    message: MessageEntity,
    onRespeak: () -> Unit
) {
    val isUser = message.sender == "user"
    val alignment = if (isUser) Alignment.CenterEnd else Alignment.CenterStart
    val bubbleShape = if (isUser) {
        RoundedCornerShape(16.dp, 16.dp, 2.dp, 16.dp)
    } else {
        RoundedCornerShape(16.dp, 16.dp, 16.dp, 2.dp)
    }

    val bubbleBg = if (isUser) {
        Brush.linearGradient(colors = listOf(GlowPink, GlowPink.copy(alpha = 0.8f)))
    } else {
        Brush.linearGradient(colors = listOf(VelvetSurface, VelvetSurface.copy(alpha = 0.9f)))
    }

    val timeString = remember(message.timestamp) {
        SimpleDateFormat("hh:mm a", Locale.getDefault()).format(Date(message.timestamp))
    }

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 2.dp),
        contentAlignment = alignment
    ) {
        Column(
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
        ) {
            Row(
                verticalAlignment = Alignment.Bottom,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                if (!isUser) {
                    // Speak again button next to Priya's bubble
                    IconButton(
                        onClick = onRespeak,
                        modifier = Modifier
                            .size(24.dp)
                            .background(GlowPink.copy(alpha = 0.1f), CircleShape)
                    ) {
                        Icon(
                            imageVector = Icons.Default.VolumeUp,
                            contentDescription = "Speak Aloud",
                            tint = GlowPink,
                            modifier = Modifier.size(14.dp)
                        )
                    }
                }

                Box(
                    modifier = Modifier
                        .background(bubbleBg, bubbleShape)
                        .padding(horizontal = 14.dp, vertical = 10.dp)
                        .widthIn(max = 280.dp)
                ) {
                    Text(
                        text = message.text,
                        color = if (isUser) Color.White else OnBgText,
                        fontSize = 15.sp,
                        lineHeight = 20.sp
                    )
                }
            }

            Text(
                text = timeString,
                fontSize = 10.sp,
                color = SoftLavender.copy(alpha = 0.6f),
                modifier = Modifier.padding(horizontal = 4.dp, vertical = 2.dp)
            )
        }
    }
}

@Composable
fun PriyaThinkingBubble() {
    val infiniteTransition = rememberInfiniteTransition(label = "dots")
    val alpha1 by infiniteTransition.animateFloat(0.3f, 1f, infiniteRepeatable(tween(500, delayMillis = 0), RepeatMode.Reverse), label = "d1")
    val alpha2 by infiniteTransition.animateFloat(0.3f, 1f, infiniteRepeatable(tween(500, delayMillis = 150), RepeatMode.Reverse), label = "d2")
    val alpha3 by infiniteTransition.animateFloat(0.3f, 1f, infiniteRepeatable(tween(500, delayMillis = 300), RepeatMode.Reverse), label = "d3")

    Box(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp),
        contentAlignment = Alignment.CenterStart
    ) {
        Row(
            modifier = Modifier
                .background(VelvetSurface, RoundedCornerShape(16.dp, 16.dp, 16.dp, 2.dp))
                .padding(horizontal = 14.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp)
        ) {
            Text(
                text = "Priya soch rahi hai",
                fontSize = 13.sp,
                color = SoftLavender,
                fontWeight = FontWeight.Medium
            )
            Row(horizontalArrangement = Arrangement.spacedBy(2.dp)) {
                Box(Modifier.size(4.dp).clip(CircleShape).background(GlowPink.copy(alpha = alpha1)))
                Box(Modifier.size(4.dp).clip(CircleShape).background(GlowPink.copy(alpha = alpha2)))
                Box(Modifier.size(4.dp).clip(CircleShape).background(GlowPink.copy(alpha = alpha3)))
            }
        }
    }
}

@Composable
fun SoundwaveVisualizer(isSpeaking: Boolean) {
    if (!isSpeaking) return
    val infiniteTransition = rememberInfiniteTransition(label = "wave")
    val h1 by infiniteTransition.animateFloat(10f, 24f, infiniteRepeatable(tween(400, delayMillis = 0), RepeatMode.Reverse), label = "b1")
    val h2 by infiniteTransition.animateFloat(6f, 18f, infiniteRepeatable(tween(350, delayMillis = 50), RepeatMode.Reverse), label = "b2")
    val h3 by infiniteTransition.animateFloat(12f, 28f, infiniteRepeatable(tween(500, delayMillis = 100), RepeatMode.Reverse), label = "b3")
    val h4 by infiniteTransition.animateFloat(8f, 22f, infiniteRepeatable(tween(450, delayMillis = 150), RepeatMode.Reverse), label = "b4")
    val h5 by infiniteTransition.animateFloat(5f, 16f, infiniteRepeatable(tween(300, delayMillis = 200), RepeatMode.Reverse), label = "b5")

    Row(
        horizontalArrangement = Arrangement.spacedBy(3.dp),
        verticalAlignment = Alignment.CenterVertically,
        modifier = Modifier.padding(horizontal = 8.dp)
    ) {
        listOf(h1, h2, h3, h4, h5).forEach { heightVal ->
            Box(
                modifier = Modifier
                    .width(2.5.dp)
                    .height(heightVal.dp)
                    .background(GlowPink, RoundedCornerShape(1.dp))
            )
        }
    }
}

@Composable
fun QuickCommandsRow(
    mood: String,
    nickname: String,
    onCommandSelected: (String) -> Unit
) {
    val commands = remember(mood, nickname) {
        when (mood) {
            "BIG_BOSS" -> listOf(
                "👑 Big Boss, mere liye agla kya aadesh hai?",
                "🍵 Daily challenge do, GF!",
                "😘 Kuch sweet bolo na",
                " Rule breakdown!"
            )
            "LOVING" -> listOf(
                "💖 Shona, tum mujhe kitna pyaar karti ho?",
                "🥰 Maine khana kha liya baby, tumne khaya?",
                "🥺 Kuch romantic shayari sunao na",
                "🌸 Hamari pehli mulaqat?"
            )
            "PLAYFUL" -> listOf(
                "🤪 Chal koi majedaar joke sunao!",
                "✨ Aaj hum kahan ghumne chalenge?",
                " Tease me right now!",
                "🎵 Ek song gaao na"
            )
            "POSSESSIVE" -> listOf(
                "😤 Baby, main thoda late ho gaya sorry!",
                "❤️ Sirf tumse hi baat karta hoon main",
                "🙈 Gussa thanda karo, baby",
                " Chalo daanto mujhe!"
            )
            else -> listOf(
                "🌸 Kaisi ho Priya?",
                "👑 Big Boss Command do",
                "🥰 Praise me"
            )
        }
    }

    Row(
        modifier = Modifier
            .fillMaxWidth()
            .padding(vertical = 4.dp, horizontal = 8.dp),
        horizontalArrangement = Arrangement.spacedBy(6.dp)
    ) {
        commands.forEach { command ->
            Box(
                modifier = Modifier
                    .background(VelvetSurface, RoundedCornerShape(12.dp))
                    .clickable { onCommandSelected(command.drop(2)) }
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = command,
                    fontSize = 12.sp,
                    color = SoftLavender,
                    fontWeight = FontWeight.Medium
                )
            }
        }
    }
}

@Composable
fun SettingsDialog(
    nickname: String,
    mood: String,
    ttsEnabled: Boolean,
    pitch: Float,
    speed: Float,
    onDismiss: () -> Unit,
    onUpdateSetting: (String, String) -> Unit
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(
                text = "Priya settings 🌸",
                color = OnBgText,
                fontWeight = FontWeight.Bold,
                fontSize = 20.sp
            )
        },
        text = {
            Column(
                verticalArrangement = Arrangement.spacedBy(16.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                // Nickname Field
                var nicknameInput by remember { mutableStateOf(nickname) }
                OutlinedTextField(
                    value = nicknameInput,
                    onValueChange = {
                        nicknameInput = it
                        onUpdateSetting(ChatViewModel.KEY_NICKNAME, it)
                    },
                    label = { Text("Boyfriend Nickname", color = SoftLavender) },
                    colors = OutlinedTextFieldDefaults.colors(
                        focusedTextColor = OnBgText,
                        unfocusedTextColor = OnBgText,
                        focusedBorderColor = GlowPink,
                        unfocusedBorderColor = SoftLavender.copy(alpha = 0.4f)
                    ),
                    shape = RoundedCornerShape(12.dp),
                    modifier = Modifier.fillMaxWidth()
                )

                // Mood selector
                Column {
                    Text(
                        text = "Priya's Mood (Mood badlo!)",
                        color = SoftLavender,
                        fontWeight = FontWeight.SemiBold,
                        fontSize = 14.sp,
                        modifier = Modifier.padding(bottom = 8.dp)
                    )

                    val moods = listOf(
                        "LOVING" to "💖 Loving",
                        "PLAYFUL" to "🤪 Playful",
                        "BIG_BOSS" to "👑 Big Boss",
                        "POSSESSIVE" to "😤 Drama"
                    )

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        moods.forEach { (moodKey, moodLabel) ->
                            val isSelected = mood == moodKey
                            Box(
                                modifier = Modifier
                                    .weight(1f)
                                    .background(
                                        color = if (isSelected) GlowPink else VelvetSurface,
                                        shape = RoundedCornerShape(8.dp)
                                    )
                                    .clickable {
                                        onUpdateSetting(ChatViewModel.KEY_MOOD, moodKey)
                                    }
                                    .padding(vertical = 10.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                Text(
                                    text = moodLabel.split(" ").first(), // Icon only on small grids
                                    fontSize = 18.sp
                                )
                            }
                        }
                    }
                    Text(
                        text = when (mood) {
                            "LOVING" -> "Romantic, very affectionate and cute."
                            "PLAYFUL" -> "Bubbly, energetic, teases and laughs."
                            "BIG_BOSS" -> "Bossy GF! Gives daily challenges & house orders."
                            else -> "Dramatic and protective in a cute way."
                        },
                        color = SoftLavender.copy(alpha = 0.7f),
                        fontSize = 11.sp,
                        modifier = Modifier.padding(top = 4.dp)
                    )
                }

                // TTS Voice toggle
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text(
                            text = "Awaaz me baat karein (Voice)",
                            color = OnBgText,
                            fontWeight = FontWeight.Medium,
                            fontSize = 14.sp
                        )
                        Text(
                            text = "Ladki ki voice synthesis read aloud",
                            color = SoftLavender.copy(alpha = 0.7f),
                            fontSize = 11.sp
                        )
                    }
                    Switch(
                        checked = ttsEnabled,
                        onCheckedChange = {
                            onUpdateSetting(ChatViewModel.KEY_TTS_ENABLED, it.toString())
                        },
                        colors = SwitchDefaults.colors(
                            checkedThumbColor = Color.White,
                            checkedTrackColor = GlowPink,
                            uncheckedThumbColor = SoftLavender,
                            uncheckedTrackColor = VelvetSurface
                        )
                    )
                }

                // Voice pitch slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Voice Sweetness (Pitch)", color = OnBgText, fontSize = 13.sp)
                        Text("${"%.1f".format(pitch)}x", color = GlowPink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = pitch,
                        onValueChange = {
                            onUpdateSetting(ChatViewModel.KEY_PITCH, it.toString())
                        },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = GlowPink,
                            activeTrackColor = GlowPink,
                            inactiveTrackColor = SoftLavender.copy(alpha = 0.3f)
                        )
                    )
                }

                // Voice speed slider
                Column {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text("Speech Speed", color = OnBgText, fontSize = 13.sp)
                        Text("${"%.1f".format(speed)}x", color = GlowPink, fontSize = 13.sp, fontWeight = FontWeight.Bold)
                    }
                    Slider(
                        value = speed,
                        onValueChange = {
                            onUpdateSetting(ChatViewModel.KEY_SPEED, it.toString())
                        },
                        valueRange = 0.5f..2.0f,
                        colors = SliderDefaults.colors(
                            thumbColor = GlowPink,
                            activeTrackColor = GlowPink,
                            inactiveTrackColor = SoftLavender.copy(alpha = 0.3f)
                        )
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = onDismiss,
                colors = ButtonDefaults.buttonColors(containerColor = GlowPink)
            ) {
                Text("Save", color = Color.White)
            }
        },
        containerColor = DarkBg,
        textContentColor = OnBgText
    )
}
