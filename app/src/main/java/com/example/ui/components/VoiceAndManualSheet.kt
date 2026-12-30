package com.example.ui.components

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.Edit
import androidx.compose.material.icons.rounded.Mic
import androidx.compose.material.icons.rounded.Stop
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.scale
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ExpenseCategory
import com.example.data.ExpenseEntity
import com.example.domain.ArabicExpenseParser
import com.example.voice.VoiceState

enum class EntrySheetMode { VOICE, MANUAL }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun ExpenseEntryBottomSheet(
    mode: EntrySheetMode,
    editingExpense: ExpenseEntity?,
    initialPhrase: String,
    currencySymbol: String,
    hasMicPermission: Boolean,
    voiceState: VoiceState,
    onRequestMicPermission: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit,
    onSwitchMode: (EntrySheetMode) -> Unit,
    onSave: (amount: Double, category: ExpenseCategory, note: String, fromVoice: Boolean) -> Unit,
    onDismiss: () -> Unit
) {
    val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)

    var phraseInput by remember(initialPhrase) { mutableStateOf(initialPhrase) }
    var amountText by remember(editingExpense) {
        mutableStateOf(
            if (editingExpense != null) {
                val v = editingExpense.amount
                if (v == v.toLong().toDouble()) v.toLong().toString() else v.toString()
            } else {
                ""
            }
        )
    }
    var noteText by remember(editingExpense) { mutableStateOf(editingExpense?.note.orEmpty()) }
    var selectedCategory by remember(editingExpense) {
        mutableStateOf(editingExpense?.category ?: ExpenseCategory.FOOD)
    }
    var wasAutoDetected by remember { mutableStateOf(false) }
    var amountError by remember { mutableStateOf(false) }
    var enteredViaVoice by remember(mode) { mutableStateOf(mode == EntrySheetMode.VOICE) }

    // Apply live parsed result whenever voice produces text or initialPhrase is given
    LaunchedEffect(initialPhrase) {
        if (initialPhrase.isNotBlank() && editingExpense == null) {
            val parsed = ArabicExpenseParser.parse(initialPhrase)
            parsed.amount?.let { amount ->
                amountText = if (amount == amount.toLong().toDouble()) amount.toLong().toString() else amount.toString()
                amountError = false
            }
            selectedCategory = parsed.category
            noteText = parsed.note
            wasAutoDetected = parsed.wasAutoCategorized
            enteredViaVoice = true
        }
    }

    LaunchedEffect(voiceState.finalText) {
        if (voiceState.finalText.isNotBlank() && editingExpense == null) {
            phraseInput = voiceState.finalText
            val parsed = ArabicExpenseParser.parse(voiceState.finalText)
            parsed.amount?.let { amount ->
                amountText = if (amount == amount.toLong().toDouble()) amount.toLong().toString() else amount.toString()
                amountError = false
            }
            selectedCategory = parsed.category
            noteText = parsed.note
            wasAutoDetected = parsed.wasAutoCategorized
            enteredViaVoice = true
        }
    }

    ModalBottomSheet(
        onDismissRequest = {
            onStopListening()
            onDismiss()
        },
        sheetState = sheetState,
        containerColor = MaterialTheme.colorScheme.surface,
        shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .verticalScroll(rememberScrollState())
                .padding(horizontal = 20.dp)
                .navigationBarsPadding()
                .imePadding()
                .padding(bottom = 20.dp)
        ) {
            // Sheet header
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = when {
                        editingExpense != null -> stringResource(R.string.edit_sheet_title)
                        mode == EntrySheetMode.VOICE -> stringResource(R.string.voice_sheet_title)
                        else -> stringResource(R.string.manual_sheet_title)
                    },
                    style = MaterialTheme.typography.titleLarge,
                    color = MaterialTheme.colorScheme.onSurface
                )

                IconButton(
                    onClick = {
                        onStopListening()
                        onDismiss()
                    },
                    modifier = Modifier.testTag("close_entry_sheet_button")
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Close,
                        contentDescription = stringResource(R.string.action_cancel),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            if (editingExpense == null) {
                Spacer(modifier = Modifier.height(6.dp))
                AnimatedContent(targetState = mode, label = "entry_mode_content") { currentMode ->
                    if (currentMode == EntrySheetMode.VOICE) {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Spacer(modifier = Modifier.height(8.dp))
                            VoiceCapturePanel(
                                hasMicPermission = hasMicPermission,
                                voiceState = voiceState,
                                onRequestMicPermission = onRequestMicPermission,
                                onStartListening = onStartListening,
                                onStopListening = onStopListening
                            )

                            Spacer(modifier = Modifier.height(14.dp))

                            // Smart phrase input box (useful as fallback or quick typing)
                            OutlinedTextField(
                                value = phraseInput,
                                onValueChange = { text ->
                                    phraseInput = text
                                    val parsed = ArabicExpenseParser.parse(text)
                                    parsed.amount?.let { amount ->
                                        amountText = if (amount == amount.toLong().toDouble()) {
                                            amount.toLong().toString()
                                        } else {
                                            amount.toString()
                                        }
                                        amountError = false
                                    }
                                    if (text.isNotBlank()) {
                                        selectedCategory = parsed.category
                                        noteText = parsed.note
                                        wasAutoDetected = parsed.wasAutoCategorized
                                    }
                                },
                                label = { Text(stringResource(R.string.phrase_input_label)) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("voice_phrase_input"),
                                singleLine = true,
                                shape = RoundedCornerShape(16.dp)
                            )

                            Spacer(modifier = Modifier.height(8.dp))

                            // Quick test chips
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    stringResource(R.string.example_phrase_lunch),
                                    stringResource(R.string.example_phrase_fuel),
                                    stringResource(R.string.example_phrase_coffee)
                                ).forEach { sample ->
                                    FilterChip(
                                        selected = phraseInput == sample,
                                        onClick = {
                                            phraseInput = sample
                                            val parsed = ArabicExpenseParser.parse(sample)
                                            parsed.amount?.let { amount ->
                                                amountText = if (amount == amount.toLong().toDouble()) {
                                                    amount.toLong().toString()
                                                } else {
                                                    amount.toString()
                                                }
                                                amountError = false
                                            }
                                            selectedCategory = parsed.category
                                            noteText = parsed.note
                                            wasAutoDetected = parsed.wasAutoCategorized
                                        },
                                        label = { Text(sample) },
                                        shape = RoundedCornerShape(12.dp)
                                    )
                                }
                            }
                        }
                    } else {
                        Box(modifier = Modifier.fillMaxWidth()) {
                            TextButton(
                                onClick = { onSwitchMode(EntrySheetMode.VOICE) },
                                modifier = Modifier.align(Alignment.CenterStart)
                            ) {
                                Icon(
                                    imageVector = Icons.Rounded.Mic,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp)
                                )
                                Spacer(modifier = Modifier.width(6.dp))
                                Text(stringResource(R.string.voice_sheet_title))
                            }
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(16.dp))

            // Extracted / Manual Amount Field
            OutlinedTextField(
                value = amountText,
                onValueChange = { raw ->
                    val normalized = ArabicExpenseParser.normalizeDigits(raw)
                    if (normalized.matches(Regex("""^\d*\.?\d{0,2}$"""))) {
                        amountText = normalized
                        amountError = false
                    }
                },
                label = { Text("${stringResource(R.string.amount_label)} ($currencySymbol)") },
                isError = amountError,
                supportingText = if (amountError) {
                    { Text(stringResource(R.string.amount_validation_error)) }
                } else null,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Decimal),
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_amount_input")
            )

            Spacer(modifier = Modifier.height(12.dp))

            // Category header with auto-detected badge
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = stringResource(R.string.category_label),
                    style = MaterialTheme.typography.titleSmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                AnimatedVisibility(visible = wasAutoDetected) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(50)
                    ) {
                        Row(
                            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Icon(
                                imageVector = Icons.Rounded.AutoAwesome,
                                contentDescription = null,
                                modifier = Modifier.size(14.dp),
                                tint = MaterialTheme.colorScheme.primary
                            )
                            Spacer(modifier = Modifier.width(4.dp))
                            Text(
                                text = stringResource(R.string.auto_detected_badge),
                                style = MaterialTheme.typography.labelSmall,
                                color = MaterialTheme.colorScheme.onPrimaryContainer,
                                fontWeight = FontWeight.SemiBold
                            )
                        }
                    }
                }
            }

            Spacer(modifier = Modifier.height(8.dp))

            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                ExpenseCategory.entries.forEach { category ->
                    val isSelected = selectedCategory == category
                    FilterChip(
                        selected = isSelected,
                        onClick = {
                            selectedCategory = category
                            wasAutoDetected = false
                        },
                        label = { Text(stringResource(category.labelRes)) },
                        leadingIcon = {
                            Icon(
                                imageVector = category.icon,
                                contentDescription = null,
                                modifier = Modifier.size(18.dp),
                                tint = if (isSelected) Color.White else category.color
                            )
                        },
                        colors = FilterChipDefaults.filterChipColors(
                            selectedContainerColor = category.color,
                            selectedLabelColor = Color.White,
                            selectedLeadingIconColor = Color.White
                        ),
                        shape = RoundedCornerShape(14.dp),
                        modifier = Modifier.testTag("entry_category_${category.key.lowercase()}")
                    )
                }
            }

            Spacer(modifier = Modifier.height(12.dp))

            // Description / Note field
            OutlinedTextField(
                value = noteText,
                onValueChange = { noteText = it },
                label = { Text(stringResource(R.string.description_label)) },
                singleLine = true,
                shape = RoundedCornerShape(16.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .testTag("expense_note_input")
            )

            Spacer(modifier = Modifier.height(20.dp))

            // Save action + switch to manual
            Button(
                onClick = {
                    val parsedAmount = ArabicExpenseParser.normalizeDigits(amountText).toDoubleOrNull()
                    if (parsedAmount == null || parsedAmount <= 0.0) {
                        amountError = true
                    } else {
                        onStopListening()
                        onSave(parsedAmount, selectedCategory, noteText, enteredViaVoice)
                    }
                },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(54.dp)
                    .testTag("save_expense_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(
                    containerColor = MaterialTheme.colorScheme.primary
                )
            ) {
                Text(
                    text = if (editingExpense != null) {
                        stringResource(R.string.action_update)
                    } else {
                        stringResource(R.string.action_save)
                    },
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
            }

            if (editingExpense == null && mode == EntrySheetMode.VOICE) {
                Spacer(modifier = Modifier.height(4.dp))
                TextButton(
                    onClick = {
                        onStopListening()
                        onSwitchMode(EntrySheetMode.MANUAL)
                    },
                    modifier = Modifier.align(Alignment.CenterHorizontally)
                ) {
                    Icon(
                        imageVector = Icons.Rounded.Edit,
                        contentDescription = null,
                        modifier = Modifier.size(16.dp)
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(stringResource(R.string.switch_to_manual))
                }
            }
        }
    }
}

@Composable
private fun VoiceCapturePanel(
    hasMicPermission: Boolean,
    voiceState: VoiceState,
    onRequestMicPermission: () -> Unit,
    onStartListening: () -> Unit,
    onStopListening: () -> Unit
) {
    val infinite = rememberInfiniteTransition(label = "voice_pulse")
    val pulseScale by infinite.animateFloat(
        initialValue = 1f,
        targetValue = 1.24f,
        animationSpec = infiniteRepeatable(
            animation = tween(850, easing = FastOutSlowInEasing),
            repeatMode = RepeatMode.Reverse
        ),
        label = "pulse_scale"
    )

    Column(
        modifier = Modifier
            .fillMaxWidth()
            .clip(RoundedCornerShape(22.dp))
            .background(MaterialTheme.colorScheme.surfaceVariant.copy(alpha = 0.65f))
            .padding(horizontal = 16.dp, vertical = 20.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        if (!hasMicPermission) {
            Icon(
                imageVector = Icons.Rounded.Mic,
                contentDescription = null,
                modifier = Modifier.size(36.dp),
                tint = MaterialTheme.colorScheme.primary
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = stringResource(R.string.voice_permission_denied),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(modifier = Modifier.height(12.dp))
            Button(
                onClick = onRequestMicPermission,
                shape = RoundedCornerShape(14.dp),
                modifier = Modifier.testTag("grant_mic_permission_button")
            ) {
                Text(stringResource(R.string.voice_permission_grant))
            }
            return@Column
        }

        if (!voiceState.isAvailable) {
            Text(
                text = stringResource(R.string.voice_unavailable_hint),
                style = MaterialTheme.typography.bodyMedium,
                textAlign = TextAlign.Center,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            return@Column
        }

        Box(
            contentAlignment = Alignment.Center,
            modifier = Modifier.size(104.dp)
        ) {
            if (voiceState.isListening) {
                val dynamicScale = pulseScale + (voiceState.rmsDb * 0.22f)
                Box(
                    modifier = Modifier
                        .size(80.dp)
                        .scale(dynamicScale)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.18f))
                )
            }
            Surface(
                onClick = {
                    if (voiceState.isListening) onStopListening() else onStartListening()
                },
                shape = CircleShape,
                color = if (voiceState.isListening) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.primary
                },
                shadowElevation = 6.dp,
                modifier = Modifier
                    .size(72.dp)
                    .border(3.dp, Color.White.copy(alpha = 0.3f), CircleShape)
                    .testTag("voice_capture_toggle_button")
            ) {
                Box(contentAlignment = Alignment.Center) {
                    Icon(
                        imageVector = if (voiceState.isListening) Icons.Rounded.Stop else Icons.Rounded.Mic,
                        contentDescription = if (voiceState.isListening) {
                            stringResource(R.string.voice_stop_listening)
                        } else {
                            stringResource(R.string.voice_tap_to_speak)
                        },
                        tint = Color.White,
                        modifier = Modifier.size(34.dp)
                    )
                }
            }
        }

        Spacer(modifier = Modifier.height(10.dp))

        Text(
            text = when {
                voiceState.partialText.isNotBlank() -> "«${voiceState.partialText}»"
                voiceState.isListening -> stringResource(R.string.voice_listening_hint)
                voiceState.errorMessage != null -> voiceState.errorMessage
                else -> stringResource(R.string.voice_tap_to_speak)
            },
            style = if (voiceState.partialText.isNotBlank()) {
                MaterialTheme.typography.titleMedium
            } else {
                MaterialTheme.typography.bodyMedium
            },
            fontWeight = if (voiceState.partialText.isNotBlank()) FontWeight.SemiBold else FontWeight.Normal,
            color = when {
                voiceState.partialText.isNotBlank() -> MaterialTheme.colorScheme.onSurface
                voiceState.errorMessage != null -> MaterialTheme.colorScheme.error
                else -> MaterialTheme.colorScheme.onSurfaceVariant
            },
            textAlign = TextAlign.Center
        )
    }
}
