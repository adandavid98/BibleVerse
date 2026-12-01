package com.example.ui.components

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.MenuBook
import androidx.compose.material.icons.filled.Share
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalClipboardManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import android.Manifest
import android.content.pm.PackageManager
import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.core.content.ContextCompat
import com.example.R
import androidx.compose.ui.window.Dialog
import androidx.compose.ui.window.DialogProperties
import com.example.data.bible.ChatMessage
import com.example.data.bible.ResponseDepthPreference
import com.example.data.bible.TheologicalKnowledgeEngine
import com.example.data.bible.TheologicalStudyMode
import com.example.export.ExportManager
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun BibleChatDialog(
    chatMessages: List<ChatMessage>,
    isLoading: Boolean,
    onSendMessage: (String) -> Unit,
    onClearChat: () -> Unit,
    onDismiss: () -> Unit,
    onNavigateToVerse: ((String) -> Unit)? = null,
    onAddSuggestedVerse: ((String) -> Unit)? = null,
    selectedMode: TheologicalStudyMode = TheologicalStudyMode.DOCTRINAL,
    onSelectMode: (TheologicalStudyMode) -> Unit = {},
    selectedDepth: ResponseDepthPreference = ResponseDepthPreference.AUTO,
    onSelectDepth: (ResponseDepthPreference) -> Unit = {},
    onQuickFollowUp: ((String, ResponseDepthPreference) -> Unit)? = null
) {
    var inputText by remember { mutableStateOf("") }
    var isExportingPdf by remember { mutableStateOf(false) }
    val listState = rememberLazyListState()
    val scope = rememberCoroutineScope()

    val context = LocalContext.current
    val voiceInputState = rememberVoiceInputState()
    var hasRecordPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.RECORD_AUDIO) == PackageManager.PERMISSION_GRANTED
        )
    }
    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { isGranted ->
        hasRecordPermission = isGranted
        if (isGranted) {
            voiceInputState.startListening()
        } else {
            Toast.makeText(context, "Se requiere permiso de micrófono para consultar por voz", Toast.LENGTH_SHORT).show()
        }
    }

    val onStartVoiceClick = {
        if (hasRecordPermission) {
            voiceInputState.startListening()
        } else {
            permissionLauncher.launch(Manifest.permission.RECORD_AUDIO)
        }
    }
    val clipboardManager = LocalClipboardManager.current

    val quickTopics = remember {
        listOf(
            "¿Qué enseña la Biblia sobre la escatología?",
            "¿Qué significa 1 Pedro 3:18-20 en su contexto?",
            "¿Lucas 16 enseña dos compartimentos literales del Hades?",
            "¿Qué enseñaron Arminio y Wesley sobre la perseverancia?",
            "Explícame la doctrina de la Gracia y la Justificación",
            "¿Qué aspectos escatológicos no podemos saber con certeza?"
        )
    }

    LaunchedEffect(chatMessages.size, chatMessages.lastOrNull()?.text?.length, isLoading) {
        if (chatMessages.isNotEmpty()) {
            listState.scrollToItem(chatMessages.size - 1)
        }
    }

    Dialog(
        onDismissRequest = onDismiss,
        properties = DialogProperties(
            usePlatformDefaultWidth = false,
            dismissOnBackPress = true,
            dismissOnClickOutside = false,
            decorFitsSystemWindows = false
        )
    ) {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .imePadding()
                .padding(top = 28.dp, bottom = 32.dp),
            contentAlignment = Alignment.Center
        ) {
            Surface(
                modifier = Modifier
                    .fillMaxSize()
                    .clip(RoundedCornerShape(20.dp))
                    .testTag("bible_chat_dialog"),
                shape = RoundedCornerShape(20.dp),
                color = MaterialTheme.colorScheme.surface,
                tonalElevation = 6.dp,
                shadowElevation = 10.dp
            ) {
            Column(
                modifier = Modifier.fillMaxSize()
            ) {
                // Top Header
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.primaryContainer.copy(alpha = 0.45f))
                        .padding(start = 14.dp, end = 10.dp, top = 11.dp, bottom = 11.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(36.dp)
                            .clip(CircleShape)
                            .background(MaterialTheme.colorScheme.primary),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Filled.AutoAwesome,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onPrimary,
                            modifier = Modifier.size(18.dp)
                        )
                    }

                    Spacer(modifier = Modifier.width(10.dp))

                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = "Asistente Teológico Bíblico",
                            style = MaterialTheme.typography.titleMedium.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 16.sp
                            ),
                            color = MaterialTheme.colorScheme.onSurface
                        )
                    }

                    Spacer(modifier = Modifier.width(4.dp))

                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(2.dp)
                    ) {
                        if (chatMessages.isNotEmpty()) {
                            IconButton(
                                onClick = {
                                    if (!isExportingPdf && !isLoading) {
                                        isExportingPdf = true
                                        scope.launch {
                                            try {
                                                val snapshot = chatMessages.toList()
                                                val pdfFile = withContext(Dispatchers.IO) {
                                                    ExportManager.exportChatToPdf(context, snapshot)
                                                }
                                                ExportManager.shareExportedFile(
                                                    context = context,
                                                    file = pdfFile,
                                                    mimeType = "application/pdf",
                                                    subject = pdfFile.nameWithoutExtension
                                                )
                                            } catch (e: Exception) {
                                                Toast.makeText(
                                                    context,
                                                    "No se pudo generar el PDF de la conversación",
                                                    Toast.LENGTH_SHORT
                                                ).show()
                                            } finally {
                                                isExportingPdf = false
                                            }
                                        }
                                    }
                                },
                                enabled = !isLoading && !isExportingPdf,
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("btn_share_chat_pdf")
                            ) {
                                if (isExportingPdf) {
                                    CircularProgressIndicator(
                                        modifier = Modifier.size(16.dp),
                                        strokeWidth = 2.dp,
                                        color = MaterialTheme.colorScheme.primary
                                    )
                                } else {
                                    Icon(
                                        imageVector = Icons.Filled.Share,
                                        contentDescription = "Compartir o descargar conversación en PDF",
                                        tint = if (!isLoading) {
                                            MaterialTheme.colorScheme.primary
                                        } else {
                                            MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.4f)
                                        },
                                        modifier = Modifier.size(19.dp)
                                    )
                                }
                            }

                            IconButton(
                                onClick = onClearChat,
                                modifier = Modifier
                                    .size(34.dp)
                                    .testTag("btn_clear_chat")
                            ) {
                                Icon(
                                    imageVector = Icons.Filled.Delete,
                                    contentDescription = "Limpiar chat",
                                    tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                    modifier = Modifier.size(19.dp)
                                )
                            }
                        }

                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .size(34.dp)
                                .testTag("btn_close_chat")
                        ) {
                            Icon(
                                imageVector = Icons.Filled.Close,
                                contentDescription = "Cerrar",
                                tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                modifier = Modifier.size(19.dp)
                            )
                        }
                    }
                }

                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // 3-Mode Theological Research Selector (Doctrinal | Exegesis | Arminian-Wesleyan)
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(horizontal = 12.dp, vertical = 6.dp)
                ) {
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(TheologicalStudyMode.entries) { mode ->
                            val isSelected = selectedMode == mode
                            FilterChip(
                                selected = isSelected,
                                onClick = { onSelectMode(mode) },
                                label = {
                                    Text(
                                        text = mode.title,
                                        style = MaterialTheme.typography.labelMedium.copy(
                                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 12.5.sp
                                        )
                                    )
                                },
                                modifier = Modifier.height(32.dp)
                            )
                        }
                    }
                    Text(
                        text = selectedMode.subtitle,
                        style = MaterialTheme.typography.bodySmall.copy(fontSize = 11.5.sp),
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.padding(top = 2.dp, start = 2.dp)
                    )
                    Spacer(modifier = Modifier.height(4.dp))
                    LazyRow(
                        horizontalArrangement = Arrangement.spacedBy(6.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        items(ResponseDepthPreference.entries) { depth ->
                            val isDepthSelected = selectedDepth == depth
                            FilterChip(
                                selected = isDepthSelected,
                                onClick = { onSelectDepth(depth) },
                                label = {
                                    Text(
                                        text = depth.chipLabel,
                                        style = MaterialTheme.typography.labelSmall.copy(
                                            fontWeight = if (isDepthSelected) FontWeight.Bold else FontWeight.Medium,
                                            fontSize = 11.5.sp
                                        )
                                    )
                                },
                                modifier = Modifier.height(28.dp)
                            )
                        }
                    }
                }

                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.35f))

                // Messages list
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.background.copy(alpha = 0.5f))
                ) {
                    if (chatMessages.isEmpty()) {
                        Column(
                            modifier = Modifier
                                .fillMaxSize()
                                .verticalScroll(rememberScrollState())
                                .padding(24.dp),
                            horizontalAlignment = Alignment.CenterHorizontally,
                            verticalArrangement = Arrangement.Center
                        ) {
                            Icon(
                                imageVector = Icons.Filled.MenuBook,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary.copy(alpha = 0.8f),
                                modifier = Modifier.size(56.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Text(
                                text = "¿Qué deseas consultar en las Escrituras?",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 18.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurface
                            )
                            Spacer(modifier = Modifier.height(8.dp))
                            Text(
                                text = "Investigación bíblica rigurosa con exégesis contextual, niveles explícitos de certeza (Nivel 1–4) y perspectivas históricas.",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontSize = 15.sp,
                                    lineHeight = 22.sp
                                ),
                                color = MaterialTheme.colorScheme.onSurfaceVariant,
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center
                            )

                            Spacer(modifier = Modifier.height(20.dp))
                            Text(
                                text = "Preguntas frecuentes sugeridas:",
                                style = MaterialTheme.typography.labelMedium.copy(
                                    fontWeight = FontWeight.SemiBold,
                                    fontSize = 14.sp
                                ),
                                color = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.height(10.dp))

                            quickTopics.take(3).forEach { topic ->
                                OutlinedButton(
                                    onClick = { onSendMessage(topic) },
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(vertical = 4.dp),
                                    shape = RoundedCornerShape(12.dp)
                                ) {
                                    Text(
                                        text = topic,
                                        style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                            }
                        }
                    } else {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(horizontal = 12.dp),
                            contentPadding = PaddingValues(vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            items(chatMessages, key = { it.id }) { message ->
                                ChatMessageBubble(
                                    message = message,
                                    isLoading = isLoading,
                                    onCopy = { clipboardManager.setText(AnnotatedString(message.text.replace("*", "").replace("#", ""))) },
                                    onNavigateToVerse = onNavigateToVerse ?: onAddSuggestedVerse,
                                    onQuickFollowUp = { followPrompt, depth ->
                                        if (!isLoading) {
                                            if (onQuickFollowUp != null) {
                                                onQuickFollowUp(followPrompt, depth)
                                            } else {
                                                onSendMessage(followPrompt)
                                            }
                                        }
                                    }
                                )
                            }

                            if (isLoading) {
                                item {
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        horizontalArrangement = Arrangement.Start,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Box(
                                            modifier = Modifier
                                                .clip(RoundedCornerShape(16.dp))
                                                .background(MaterialTheme.colorScheme.surfaceVariant)
                                                .padding(horizontal = 14.dp, vertical = 10.dp)
                                        ) {
                                            Row(verticalAlignment = Alignment.CenterVertically) {
                                                CircularProgressIndicator(
                                                    modifier = Modifier.size(16.dp),
                                                    strokeWidth = 2.dp,
                                                    color = MaterialTheme.colorScheme.primary
                                                )
                                                Spacer(modifier = Modifier.width(10.dp))
                                                Text(
                                                    text = "Escudriñando las Escrituras con IA...",
                                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 14.sp),
                                                    color = if (MaterialTheme.colorScheme.surface.luminance() < 0.5f) Color(0xFFE2E8F0) else MaterialTheme.colorScheme.onSurfaceVariant
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                // Quick topics bar (horizontal scrollable)
                if (chatMessages.isNotEmpty()) {
                    LazyRow(
                        modifier = Modifier
                            .fillMaxWidth()
                            .background(MaterialTheme.colorScheme.surface)
                            .padding(horizontal = 10.dp, vertical = 6.dp),
                        horizontalArrangement = Arrangement.spacedBy(6.dp)
                    ) {
                        items(quickTopics) { topic ->
                            SuggestionChip(
                                onClick = {
                                    if (!isLoading) {
                                        onSendMessage(topic)
                                    }
                                },
                                label = {
                                    Text(
                                        topic,
                                        style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp)
                                    )
                                }
                            )
                        }
                    }
                }

                Divider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.5f))

                // Input bar
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .background(MaterialTheme.colorScheme.surface)
                        .padding(start = 14.dp, end = 14.dp, top = 8.dp, bottom = 14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (voiceInputState.isRecording) {
                        GeminiVoiceVisualizerPill(
                            rmsLevel = voiceInputState.rmsLevel,
                            onStopClick = {
                                val recordedText = voiceInputState.stopListening()
                                if (recordedText.isNotBlank()) {
                                    inputText = if (inputText.isBlank()) recordedText else "$inputText $recordedText"
                                }
                            },
                            modifier = Modifier
                                .weight(1f)
                                .testTag("voice_visualizer_pill")
                        )
                    } else {
                        OutlinedTextField(
                            value = inputText,
                            onValueChange = { inputText = it },
                            keyboardOptions = KeyboardOptions(
                                capitalization = KeyboardCapitalization.Sentences,
                                autoCorrectEnabled = true,
                                keyboardType = KeyboardType.Text
                            ),
                            modifier = Modifier
                                .weight(1f)
                                .testTag("chat_input_field"),
                            textStyle = MaterialTheme.typography.bodyLarge.copy(fontSize = 16.sp),
                            placeholder = {
                                Text(
                                    "Haz una pregunta bíblica o doctrinal...",
                                    style = MaterialTheme.typography.bodyMedium.copy(fontSize = 15.sp)
                                )
                            },
                            trailingIcon = {
                                if (inputText.isBlank()) {
                                    IconButton(
                                        onClick = onStartVoiceClick,
                                        modifier = Modifier.testTag("btn_voice_input")
                                    ) {
                                        Icon(
                                            painter = painterResource(id = R.drawable.ic_mic),
                                            contentDescription = "Consultar por voz",
                                            tint = MaterialTheme.colorScheme.primary,
                                            modifier = Modifier.size(22.dp)
                                        )
                                    }
                                } else {
                                    IconButton(
                                        onClick = { inputText = "" },
                                        modifier = Modifier.testTag("btn_clear_input")
                                    ) {
                                        Icon(
                                            imageVector = Icons.Default.Close,
                                            contentDescription = "Limpiar texto",
                                            tint = MaterialTheme.colorScheme.onSurfaceVariant,
                                            modifier = Modifier.size(20.dp)
                                        )
                                    }
                                }
                            },
                            maxLines = 4,
                            shape = RoundedCornerShape(20.dp),
                            colors = OutlinedTextFieldDefaults.colors(
                                focusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.3f),
                                unfocusedContainerColor = MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.2f)
                            )
                        )
                    }

                    Spacer(modifier = Modifier.width(8.dp))

                    val canSend = (voiceInputState.isRecording || inputText.isNotBlank()) && !isLoading
                    IconButton(
                        onClick = {
                            if (voiceInputState.isRecording) {
                                val recorded = voiceInputState.stopListening()
                                val combined = if (inputText.isBlank()) recorded else "$inputText $recorded"
                                val trimmed = combined.trim()
                                if (trimmed.isNotBlank() && !isLoading) {
                                    onSendMessage(trimmed)
                                    inputText = ""
                                }
                            } else {
                                val text = inputText.trim()
                                if (text.isNotBlank() && !isLoading) {
                                    onSendMessage(text)
                                    inputText = ""
                                }
                            }
                        },
                        enabled = canSend,
                        modifier = Modifier
                            .size(48.dp)
                            .clip(CircleShape)
                            .background(
                                if (canSend)
                                    MaterialTheme.colorScheme.primary
                                else
                                    MaterialTheme.colorScheme.surfaceVariant
                            )
                            .testTag("btn_send_chat")
                    ) {
                        Icon(
                            imageVector = Icons.AutoMirrored.Filled.Send,
                            contentDescription = "Enviar pregunta",
                            tint = if (canSend)
                                MaterialTheme.colorScheme.onPrimary
                            else
                                MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }
        }
    }
}

@Composable
fun ChatMessageBubble(
    message: ChatMessage,
    isLoading: Boolean = false,
    onCopy: () -> Unit,
    onNavigateToVerse: ((String) -> Unit)? = null,
    onAddVerse: ((String) -> Unit)? = null,
    onQuickFollowUp: ((String, ResponseDepthPreference) -> Unit)? = null
) {
    val isUser = message.isUser
    val isDark = MaterialTheme.colorScheme.surface.luminance() < 0.5f
    val cleanText = message.text.replace("*", "").replace("#", "")

    Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = if (isUser) Arrangement.End else Arrangement.Start
    ) {
        Column(
            modifier = Modifier.fillMaxWidth(if (isUser) 0.85f else 1f),
            horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
        ) {
            Box(
                modifier = Modifier
                    .clip(
                        RoundedCornerShape(
                            topStart = 16.dp,
                            topEnd = 16.dp,
                            bottomStart = if (isUser) 16.dp else 4.dp,
                            bottomEnd = if (isUser) 4.dp else 16.dp
                        )
                    )
                    .background(
                        if (isUser)
                            MaterialTheme.colorScheme.primary
                        else
                            MaterialTheme.colorScheme.surfaceVariant
                    )
                    .padding(horizontal = 14.dp, vertical = 10.dp)
            ) {
                val assistantTextColor = if (isDark) Color(0xFFF8FAFC) else MaterialTheme.colorScheme.onSurface
                Text(
                    text = cleanText,
                    style = MaterialTheme.typography.bodyMedium.copy(
                        fontSize = 16.sp,
                        lineHeight = 24.sp
                    ),
                    color = if (isUser)
                        MaterialTheme.colorScheme.onPrimary
                    else
                        assistantTextColor
                )
            }

            if (!isUser) {
                val onVerseClick = onNavigateToVerse ?: onAddVerse
                val validCitations = remember(cleanText, message.suggestedVerseReference) {
                    val audited = TheologicalKnowledgeEngine.auditCitationsInText(cleanText).validReferences
                    if (audited.isNotEmpty()) audited
                    else listOfNotNull(message.suggestedVerseReference?.let { TheologicalKnowledgeEngine.validateReference(it) })
                }

                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(top = 4.dp, start = 4.dp)
                ) {
                    IconButton(
                        onClick = onCopy,
                        modifier = Modifier.size(24.dp)
                    ) {
                        Icon(
                            imageVector = Icons.Filled.ContentCopy,
                            contentDescription = "Copiar respuesta",
                            tint = if (isDark) Color(0xFFCBD5E1) else MaterialTheme.colorScheme.onSurfaceVariant,
                            modifier = Modifier.size(14.dp)
                        )
                    }

                    if (onQuickFollowUp != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            item {
                                SuggestionChip(
                                    onClick = {
                                        onQuickFollowUp(
                                            "Resume tu respuesta anterior de forma breve y directa (2 a 3 párrafos claros con la cita bíblica principal, manteniendo el rigor sin especulación).",
                                            ResponseDepthPreference.BRIEF
                                        )
                                    },
                                    enabled = !isLoading,
                                    label = {
                                        Text(
                                            text = "⚡ Breve",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.5.sp)
                                        )
                                    },
                                    modifier = Modifier.height(30.dp)
                                )
                            }
                            item {
                                SuggestionChip(
                                    onClick = {
                                        onQuickFollowUp(
                                            "Profundiza en tu respuesta anterior con exégesis completa, contexto histórico-literario, niveles de certeza (Nivel 1 a Nivel 4) y fuentes académicas.",
                                            ResponseDepthPreference.DEEP
                                        )
                                    },
                                    enabled = !isLoading,
                                    label = {
                                        Text(
                                            text = "🔎 Profundizar",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 12.5.sp)
                                        )
                                    },
                                    modifier = Modifier.height(30.dp)
                                )
                            }
                            if (validCitations.isNotEmpty() && onVerseClick != null) {
                                items(validCitations) { cite ->
                                    SuggestionChip(
                                        onClick = { onVerseClick(cite) },
                                        label = {
                                            Text(
                                                text = "📖 $cite",
                                                style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp)
                                            )
                                        },
                                        modifier = Modifier.height(30.dp)
                                    )
                                }
                            }
                        }
                    } else if (validCitations.isNotEmpty() && onVerseClick != null) {
                        Spacer(modifier = Modifier.width(6.dp))
                        LazyRow(
                            horizontalArrangement = Arrangement.spacedBy(6.dp),
                            modifier = Modifier.weight(1f)
                        ) {
                            items(validCitations) { cite ->
                                SuggestionChip(
                                    onClick = { onVerseClick(cite) },
                                    label = {
                                        Text(
                                            text = "📖 $cite",
                                            style = MaterialTheme.typography.labelSmall.copy(fontSize = 13.sp)
                                        )
                                    },
                                    modifier = Modifier.height(30.dp)
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
