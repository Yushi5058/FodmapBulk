package com.fodmapbulk.app.ui.chat

import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Key
import androidx.compose.material.icons.filled.Psychology
import androidx.compose.material.icons.filled.Restaurant
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.AssistChip
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.remote.AiProvider
import com.fodmapbulk.app.data.repository.AiConfigStore
import com.fodmapbulk.app.data.repository.GrokRepository
import com.fodmapbulk.app.domain.assistant.AiSafetyGuard
import com.fodmapbulk.app.domain.assistant.AssistantBrain
import com.fodmapbulk.app.domain.assistant.AssistantMessage
import com.fodmapbulk.app.domain.assistant.FoodSafetyVerdict
import com.fodmapbulk.app.domain.assistant.MacroTrackingPayload
import com.fodmapbulk.app.domain.assistant.MealLoggingPayload
import com.fodmapbulk.app.domain.assistant.MessageSender
import com.fodmapbulk.app.domain.assistant.ToolRegistry
import com.fodmapbulk.app.domain.model.FodmapRisk
import com.fodmapbulk.app.ui.components.SimpleMarkdownView
import com.fodmapbulk.app.ui.theme.FodmapAmber
import com.fodmapbulk.app.ui.theme.FodmapGreen
import com.fodmapbulk.app.ui.theme.FodmapRed

@Composable
fun AssistantScreen(
    viewModel: AssistantViewModel = viewModel(
        factory = run {
            val aiConfigStore = AiConfigStore(FodmapBulkApp.instance.applicationContext)
            val toolRegistry = ToolRegistry(
                foodDao = FodmapBulkApp.container.database.foodDao(),
                openFoodFactsApi = FodmapBulkApp.container.openFoodFactsApi,
                mealLogDao = FodmapBulkApp.container.mealLogDao,
                groceryRepository = FodmapBulkApp.container.groceryRepository,
                dayPlanDao = FodmapBulkApp.container.dayPlanDao,
                mealPlanRepository = FodmapBulkApp.container.mealPlanRepository,
                userSettingsDao = FodmapBulkApp.container.userSettingsDao
            )
            AssistantViewModel.Factory(
                AssistantBrain(toolRegistry, GrokRepository(aiConfigStore), aiConfigStore, AiSafetyGuard),
                FodmapBulkApp.container.mealPlanRepository,
                aiConfigStore
            )
        }
    )
) {
    val state by viewModel.uiState.collectAsState()
    val listState = rememberLazyListState()

    val suggestions = listOf(
        "Can I eat 200g potatoes with 2 cans of tuna and olive oil?",
        "What are my daily macros today?",
        "Generate my kitchen shopping list for tomorrow's plan",
        "Scan barcode 3033490004543",
        "Why is sourdough low-FODMAP?"
    )

    LaunchedEffect(state.messages.size) {
        if (state.messages.isNotEmpty()) {
            listState.animateScrollToItem(state.messages.size - 1)
        }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp)
    ) {
        // Top Header
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Icon(
                    Icons.Default.Psychology,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(28.dp)
                )
                Spacer(modifier = Modifier.width(8.dp))
                Column {
                    Text(
                        text = "FodmapBulk Coach",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Low-FODMAP meal planning • profile targets",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(verticalAlignment = Alignment.CenterVertically) {
                val chipLabel = if (state.aiStatus.startsWith("Offline", ignoreCase = true)) {
                    "Offline coach"
                } else {
                    state.aiStatus.substringBefore(" · ")
                }
                AssistChip(
                    onClick = viewModel::openProviderDialog,
                    label = { Text(text = chipLabel, fontSize = 11.sp) },
                    leadingIcon = {
                        Icon(
                            Icons.Default.Psychology,
                            contentDescription = null,
                            modifier = Modifier.size(12.dp)
                        )
                    }
                )
                Spacer(modifier = Modifier.width(4.dp))
                IconButton(onClick = viewModel::openProviderDialog) {
                    Icon(
                        Icons.Default.Key,
                        contentDescription = "AI provider settings",
                        tint = if (chipLabel == "Offline coach") {
                            MaterialTheme.colorScheme.onSurfaceVariant
                        } else {
                            FodmapGreen
                        }
                    )
                }
            }
        }

        state.actionToast?.let { toast ->
            Surface(
                color = FodmapGreen.copy(alpha = 0.15f),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 4.dp)
            ) {
                Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = toast, color = FodmapGreen, fontWeight = FontWeight.Bold, fontSize = 12.sp)
                    TextButton(onClick = viewModel::dismissToast) { Text("Dismiss", fontSize = 11.sp) }
                }
            }
        }

        Spacer(modifier = Modifier.height(4.dp))

        // Quick Suggestion Chips Row
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
            horizontalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            suggestions.forEach { prompt ->
                AssistChip(
                    onClick = { viewModel.sendMessage(prompt) },
                    label = { Text(prompt, fontSize = 11.sp) },
                    leadingIcon = {
                        Icon(Icons.Default.AutoAwesome, contentDescription = null, modifier = Modifier.size(12.dp))
                    }
                )
            }
        }

        Spacer(modifier = Modifier.height(6.dp))

        // Message Feed
        LazyColumn(
            state = listState,
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            items(state.messages, key = { it.id }) { message ->
                MessageItem(
                    message = message,
                    onLogMeal = { payload, mealNum ->
                        viewModel.logMealFromCard(payload, mealNum)
                    }
                )
            }

            if (state.isThinking) {
                item {
                    Row(
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        modifier = Modifier.padding(8.dp)
                    ) {
                        CircularProgressIndicator(modifier = Modifier.size(16.dp), strokeWidth = 2.dp)
                        Text(
                            text = "DietCoachEngine evaluating Monash thresholds & arithmetic...",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            }
        }

        // Input Bar
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(top = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            OutlinedTextField(
                value = state.inputText,
                onValueChange = viewModel::setInputText,
                placeholder = { Text("Ask about portions, foods, or log meals...") },
                modifier = Modifier.weight(1f),
                maxLines = 3,
                shape = RoundedCornerShape(20.dp)
            )

            IconButton(
                onClick = { viewModel.sendMessage() },
                enabled = state.inputText.isNotBlank() && !state.isThinking
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Send,
                    contentDescription = "Send",
                    tint = if (state.inputText.isNotBlank()) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
                )
            }
        }
    }

    if (state.showProviderDialog) {
        var tempProvider by remember { mutableStateOf(state.aiProvider) }
        var tempBaseUrl by remember { mutableStateOf(state.baseUrl) }
        var tempModel by remember { mutableStateOf(state.model) }
        var tempKey by remember { mutableStateOf(state.apiKey) }
        var tempEnabled by remember { mutableStateOf(state.aiEnabled) }

        AlertDialog(
            onDismissRequest = viewModel::closeProviderDialog,
            title = { Text("AI provider") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = when (tempProvider) {
                            AiProvider.OLLAMA ->
                                "Ollama is free and local/LAN. Use http://10.0.2.2:11434/v1/ in the emulator " +
                                    "or your computer's LAN IP on a phone. No API key needed."
                            AiProvider.XAI ->
                                "xAI Grok is paid and needs an API key plus account credits."
                            AiProvider.CUSTOM ->
                                "Any OpenAI-compatible /v1 endpoint you control. Key optional."
                        },
                        style = MaterialTheme.typography.bodySmall
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        AiProvider.entries.forEach { provider ->
                            FilterChip(
                                selected = tempProvider == provider,
                                onClick = {
                                    tempProvider = provider
                                    tempModel = AiConfigStore.providerDefaultModel(provider)
                                    tempBaseUrl = AiConfigStore.providerDefaultBaseUrl(provider)
                                    if (provider != AiProvider.XAI) tempKey = ""
                                },
                                label = { Text(provider.label, fontSize = 11.sp) }
                            )
                        }
                    }
                    OutlinedTextField(
                        value = tempBaseUrl,
                        onValueChange = { tempBaseUrl = it },
                        label = { Text("Base URL") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    OutlinedTextField(
                        value = tempModel,
                        onValueChange = { tempModel = it },
                        label = { Text("Model") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                    if (tempProvider != AiProvider.OLLAMA) {
                        OutlinedTextField(
                            value = tempKey,
                            onValueChange = { tempKey = it },
                            label = {
                                Text(
                                    if (tempProvider == AiProvider.XAI) "Grok API key" else "API key (optional)"
                                )
                            },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Switch(checked = tempEnabled, onCheckedChange = { tempEnabled = it })
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Use cloud coach when reachable", style = MaterialTheme.typography.bodySmall)
                    }
                    Text(
                        text = "Offline coach always works if the provider is unreachable. Settings stay on this device.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        viewModel.saveAiSettings(
                            provider = tempProvider,
                            baseUrl = tempBaseUrl,
                            model = tempModel,
                            apiKey = tempKey,
                            enabled = tempEnabled
                        )
                    }
                ) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = viewModel::closeProviderDialog) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun MessageItem(
    message: AssistantMessage,
    onLogMeal: (MealLoggingPayload, Int) -> Unit
) {
    val isUser = message.sender == MessageSender.USER
    val bubbleColor = if (isUser) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.surfaceVariant
    val textColor = if (isUser) Color.White else MaterialTheme.colorScheme.onSurfaceVariant

    Column(
        modifier = Modifier.fillMaxWidth(),
        horizontalAlignment = if (isUser) Alignment.End else Alignment.Start
    ) {
        Box(
            modifier = Modifier
                .widthIn(max = 340.dp)
                .clip(
                    RoundedCornerShape(
                        topStart = 16.dp,
                        topEnd = 16.dp,
                        bottomStart = if (isUser) 16.dp else 2.dp,
                        bottomEnd = if (isUser) 2.dp else 16.dp
                    )
                )
                .background(bubbleColor)
                .padding(12.dp)
        ) {
            if (isUser) {
                Text(text = message.text, color = textColor, style = MaterialTheme.typography.bodyMedium)
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    SimpleMarkdownView(markdown = message.text)

                    // 1. Interactive Food Safety Verdict Card
                    message.verdictCard?.let { verdict ->
                        FoodSafetyVerdictCardView(verdict = verdict)
                    }

                    // 2. Interactive Meal Logging Card
                    message.mealLoggingCard?.let { payload ->
                        MealLoggingCardView(
                            payload = payload,
                            onLogClick = { mealNum -> onLogMeal(payload, mealNum) }
                        )
                    }

                    // 3. Interactive Macro Tracking Card
                    message.macroTrackingCard?.let { macro ->
                        MacroTrackingCardView(payload = macro)
                    }
                }
            }
        }
    }
}

@Composable
private fun FoodSafetyVerdictCardView(verdict: FoodSafetyVerdict) {
    val riskColor = when (verdict.risk) {
        FodmapRisk.GREEN -> FodmapGreen
        FodmapRisk.AMBER -> FodmapAmber
        FodmapRisk.RED -> FodmapRed
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = riskColor.copy(alpha = 0.12f)),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(4.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = verdict.foodName,
                    fontWeight = FontWeight.Bold,
                    style = MaterialTheme.typography.titleSmall
                )
                Surface(
                    color = riskColor,
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text(
                        text = verdict.risk.name,
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 10.sp,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
            }

            Text(
                text = "Subgroup: ${verdict.primaryFodmapSubgroup}",
                fontSize = 11.sp,
                fontWeight = FontWeight.SemiBold
            )
            Text(
                text = "Safe Green: ≤ ${verdict.safePortionGrams}g | Amber Cutoff: ≤ ${verdict.amberCutoffGrams}g",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            verdict.stackingWarning?.let { warning ->
                Text(
                    text = "⚠️ $warning",
                    fontSize = 11.sp,
                    color = FodmapAmber,
                    fontWeight = FontWeight.Bold
                )
            }
        }
    }
}

@Composable
private fun MealLoggingCardView(
    payload: MealLoggingPayload,
    onLogClick: (Int) -> Unit
) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text(
                    text = "Quick Log to Meal Plan",
                    fontWeight = FontWeight.Bold,
                    fontSize = 12.sp
                )
                Text(
                    text = "${payload.calories.toInt()} kcal",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp
                )
            }

            Text(
                text = "${payload.foodName} (${payload.grams}g) • P: ${payload.protein.toInt()}g C: ${payload.carbs.toInt()}g F: ${payload.fat.toInt()}g",
                fontSize = 11.sp,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )

            // Quick Log Buttons: Meal 1, Meal 2, Meal 3, Meal 4
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                listOf(1, 2, 3, 4).forEach { mealNum ->
                    OutlinedButton(
                        onClick = { onLogClick(mealNum) },
                        modifier = Modifier.weight(1f),
                        contentPadding = androidx.compose.foundation.layout.PaddingValues(2.dp)
                    ) {
                        Text("M$mealNum", fontSize = 11.sp)
                    }
                }
            }
        }
    }
}

@Composable
private fun MacroTrackingCardView(payload: MacroTrackingPayload) {
    Card(
        modifier = Modifier.fillMaxWidth(),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        shape = RoundedCornerShape(10.dp)
    ) {
        Column(modifier = Modifier.padding(10.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("Target ~2,900 kcal Progress", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                Text(
                    "${payload.consumedCalories.toInt()} / ${payload.targetCalories} kcal",
                    fontWeight = FontWeight.Bold,
                    color = MaterialTheme.colorScheme.primary,
                    fontSize = 12.sp
                )
            }

            LinearProgressIndicator(
                progress = { (payload.consumedCalories / payload.targetCalories).coerceIn(0f, 1f) },
                modifier = Modifier
                    .fillMaxWidth()
                    .height(6.dp)
                    .clip(RoundedCornerShape(3.dp))
            )

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Text("P: ${payload.consumedProtein.toInt()}/${payload.targetProtein}g", fontSize = 10.sp)
                Text("C: ${payload.consumedCarbs.toInt()}/${payload.targetCarbs}g", fontSize = 10.sp)
                Text("F: ${payload.consumedFat.toInt()}/${payload.targetFat}g", fontSize = 10.sp)
                Text("Stacking: ${"%.2f".format(payload.stackingScore)}x", fontSize = 10.sp, fontWeight = FontWeight.Bold)
            }
        }
    }
}

