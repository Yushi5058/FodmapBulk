package com.fodmapbulk.app.ui.scanner

import android.Manifest
import android.content.pm.PackageManager
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
import androidx.camera.core.ImageCapture
import androidx.camera.core.Preview
import androidx.camera.lifecycle.ProcessCameraProvider
import androidx.camera.view.PreviewView
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Warning
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalLifecycleOwner
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.data.local.LocalProductEntity
import com.fodmapbulk.app.domain.engine.IngredientOcrParser
import com.fodmapbulk.app.domain.engine.NutritionTableOcrParser
import com.fodmapbulk.app.domain.model.AnalysisResult
import com.fodmapbulk.app.domain.model.FodmapRisk
import com.fodmapbulk.app.domain.ocr.OcrLabelAnalysis
import com.fodmapbulk.app.ui.theme.FodmapAmber
import com.fodmapbulk.app.ui.theme.FodmapGreen
import com.fodmapbulk.app.ui.theme.FodmapRed
import com.journeyapps.barcodescanner.ScanContract
import com.journeyapps.barcodescanner.ScanOptions

@Composable
fun ScannerScreen(
    viewModel: ScannerViewModel = viewModel(
        factory = ScannerViewModel.Factory(FodmapBulkApp.container.scannerRepository)
    )
) {
    val state by viewModel.uiState.collectAsState()
    val localProducts by viewModel.localProducts.collectAsState()

    Column(modifier = Modifier.fillMaxSize()) {
        // Mode Selector: Barcode Mode vs OCR Label Mode
        TabRow(selectedTabIndex = state.scannerMode) {
            Tab(
                selected = state.scannerMode == 0,
                onClick = { viewModel.setScannerMode(0) },
                icon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null) },
                text = { Text("Barcode Scanner", fontWeight = FontWeight.SemiBold) }
            )
            Tab(
                selected = state.scannerMode == 1,
                onClick = { viewModel.setScannerMode(1) },
                icon = { Icon(Icons.Default.DocumentScanner, contentDescription = null) },
                text = { Text("Camera OCR Label", fontWeight = FontWeight.SemiBold) }
            )
        }

        if (state.scannerMode == 0) {
            BarcodeScannerModeView(
                state = state,
                localProducts = localProducts,
                onBarcodeScanned = viewModel::onBarcodeScanned,
                onSelectLocalProduct = viewModel::selectLocalProduct,
                onOpenAddDialog = viewModel::openAddProductDialog,
                onClearResult = viewModel::clearScanResult
            )
        } else {
            OcrLabelScannerModeView(
                state = state,
                onAnalyzeText = viewModel::analyzeOcrLabelText,
                onOpenAddProduct = { text ->
                    viewModel.openAddProductDialog()
                    viewModel.onIngredientsOcrTextExtracted(text)
                },
                onClearAnalysis = viewModel::clearOcrAnalysis
            )
        }
    }

    if (state.showAddDialog) {
        OcrProductScanDialog(
            initialBarcode = state.unknownBarcode.orEmpty(),
            onDismiss = viewModel::closeAddProductDialog,
            onSave = { barcode, name, brand, ingredients, risk, cals, prot, carbs, fat, notes ->
                viewModel.saveOcrProduct(barcode, name, brand, ingredients, risk, cals, prot, carbs, fat, notes)
            }
        )
    }
}

@Composable
private fun BarcodeScannerModeView(
    state: ScannerUiState,
    localProducts: List<LocalProductEntity>,
    onBarcodeScanned: (String) -> Unit,
    onSelectLocalProduct: (LocalProductEntity) -> Unit,
    onOpenAddDialog: (String?) -> Unit,
    onClearResult: () -> Unit
) {
    var manualBarcode by remember { mutableStateOf("") }

    val scanLauncher = rememberLauncherForActivityResult(
        contract = ScanContract()
    ) { result ->
        result.contents?.let { onBarcodeScanned(it) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.primaryContainer)
            ) {
                Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "In-Process Barcode Scanner",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )
                    Text(
                        text = "Queries Open Food Facts v2 with header 'User-Agent: FodmapBulkApp - Android - Version 1.0'. Compatible with Huawei Nova 11i and portrait/auto-rotate.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onPrimaryContainer
                    )

                    Button(
                        onClick = {
                            scanLauncher.launch(
                                ScanOptions()
                                    .setCaptureActivity(CustomCaptureActivity::class.java)
                                    .setOrientationLocked(false)
                                    .setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES)
                                    .setPrompt("Align barcode inside frame (portrait / landscape)")
                                    .setBeepEnabled(false)
                                    .setBarcodeImageEnabled(false)
                            )
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                        Spacer(modifier = Modifier.width(8.dp))
                        Text("Open Camera Barcode Scanner", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                OutlinedTextField(
                    value = manualBarcode,
                    onValueChange = { manualBarcode = it },
                    label = { Text("Manual barcode (e.g. 6111000000010)") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Button(
                    onClick = {
                        if (manualBarcode.isNotBlank()) {
                            onBarcodeScanned(manualBarcode.trim())
                        }
                    }
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Lookup")
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { onOpenAddDialog(null) },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.DocumentScanner, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Unknown Product with Smart OCR")
            }
        }

        if (state.isLoading) {
            item {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(24.dp),
                    contentAlignment = Alignment.Center
                ) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(modifier = Modifier.height(8.dp))
                        Text("Querying Open Food Facts v2 & Local Catalog...")
                    }
                }
            }
        }

        state.error?.let { err ->
            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.errorContainer)
                ) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = err,
                            color = MaterialTheme.colorScheme.onErrorContainer,
                            fontWeight = FontWeight.Bold
                        )
                        state.unknownBarcode?.let { code ->
                            Button(onClick = { onOpenAddDialog(code) }) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Product via OCR ($code)")
                            }
                        }
                    }
                }
            }
        }

        state.result?.let { result ->
            item {
                ScanResultCard(
                    result = result,
                    onDismiss = onClearResult
                )
            }
        }

        item {
            Spacer(modifier = Modifier.height(4.dp))
            Text(
                text = "Moroccan & Local Catalog (${localProducts.size} items):",
                style = MaterialTheme.typography.titleMedium,
                fontWeight = FontWeight.Bold
            )
        }

        items(localProducts, key = { it.barcode }) { product ->
            val badgeColor = when (product.risk) {
                FodmapRisk.GREEN -> FodmapGreen
                FodmapRisk.AMBER -> FodmapAmber
                FodmapRisk.RED -> FodmapRed
            }
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable { onSelectLocalProduct(product) }
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        Text(
                            text = product.productName,
                            style = MaterialTheme.typography.bodyLarge,
                            fontWeight = FontWeight.SemiBold
                        )
                        product.brand?.let {
                            Text(text = "Brand: $it", style = MaterialTheme.typography.bodySmall)
                        }
                        Text(
                            text = "Barcode: ${product.barcode} | ${product.caloriesPer100g?.toInt() ?: 0} kcal",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Surface(
                        color = badgeColor.copy(alpha = 0.15f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            text = product.risk.name,
                            color = badgeColor,
                            fontWeight = FontWeight.Bold,
                            fontSize = 11.sp,
                            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun OcrLabelScannerModeView(
    state: ScannerUiState,
    onAnalyzeText: (String) -> Unit,
    onOpenAddProduct: (String) -> Unit,
    onClearAnalysis: () -> Unit
) {
    val context = LocalContext.current
    var hasCameraPermission by remember {
        mutableStateOf(
            ContextCompat.checkSelfPermission(context, Manifest.permission.CAMERA) == PackageManager.PERMISSION_GRANTED
        )
    }

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission()
    ) { granted ->
        hasCameraPermission = granted
    }

    var manualInputText by remember { mutableStateOf(state.liveOcrInputText) }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        // CameraX Live Preview Section
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surfaceVariant)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "CameraX Label OCR (100% Offline / HMS)",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Point camera at food packaging ingredients or paste OCR text below. High-FODMAP triggers (garlic, onion, inulin, wheat, sorbitol) are highlighted in red on-screen.",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )

                    if (!hasCameraPermission) {
                        Button(
                            onClick = { permissionLauncher.launch(Manifest.permission.CAMERA) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.CameraAlt, contentDescription = null)
                            Spacer(modifier = Modifier.width(8.dp))
                            Text("Grant Camera Permission")
                        }
                    } else {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .background(Color.Black)
                        ) {
                            CameraXPreview(modifier = Modifier.fillMaxSize())

                            // Viewfinder frame overlay
                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(width = 240.dp, height = 140.dp)
                                    .border(2.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                            )

                            // Quick sample presets bar
                            Surface(
                                color = Color.Black.copy(alpha = 0.6f),
                                modifier = Modifier
                                    .align(Alignment.BottomCenter)
                                    .fillMaxWidth()
                                    .padding(6.dp)
                            ) {
                                Text(
                                    text = "⚡ Align label inside box. Or click sample chips below.",
                                    color = Color.White,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                                )
                            }
                        }
                    }
                }
            }
        }

        // Quick Sample Chips for fast testing / verification
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Quick Moroccan & Label Samples:",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )
                FlowRow(
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                    verticalArrangement = Arrangement.spacedBy(6.dp)
                ) {
                    FilterChip(
                        selected = false,
                        onClick = {
                            val sample = "Ingrédients: Farine de blé, sucre, graines d'anis, huile végétale, sel."
                            manualInputText = sample
                            onAnalyzeText(sample)
                        },
                        label = { Text("Croquants anis (Wheat/Amber)") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            val sample = "Composition: Café 100% pur arabica et robusta en grains."
                            manualInputText = sample
                            onAnalyzeText(sample)
                        },
                        label = { Text("Café VIP (Green)") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            val sample = "Sauce tomate, oignon, ail en poudre, inuline de chicorée, sirop de glucose-fructose, arômes."
                            manualInputText = sample
                            onAnalyzeText(sample)
                        },
                        label = { Text("Pasta Sauce (Red: Garlic/Inulin)") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            val sample = "Barre protéinée: Isolat de whey, édulcorant sorbitol (E420), maltitol, huile de palme."
                            manualInputText = sample
                            onAnalyzeText(sample)
                        },
                        label = { Text("Protein Bar (Red: Polyols)") }
                    )
                }
            }
        }

        // Text input / OCR inspection box
        item {
            OutlinedTextField(
                value = manualInputText,
                onValueChange = {
                    manualInputText = it
                    onAnalyzeText(it)
                },
                label = { Text("Scanned Ingredients Text") },
                placeholder = { Text("e.g. Farine de blé, ail, oignon, inuline, sorbitol...") },
                modifier = Modifier.fillMaxWidth(),
                minLines = 3,
                maxLines = 5
            )
        }

        // Real-Time Highlighted Trigger Overlay & Clinical Verdict
        state.ocrLabelAnalysis?.let { analysis ->
            item {
                OcrAnalysisResultCard(
                    analysis = analysis,
                    onAddToCatalog = { onOpenAddProduct(analysis.rawText) }
                )
            }
        }
    }
}

@Composable
private fun OcrAnalysisResultCard(
    analysis: OcrLabelAnalysis,
    onAddToCatalog: () -> Unit
) {
    val cardBannerColor = when (analysis.risk) {
        FodmapRisk.GREEN -> FodmapGreen
        FodmapRisk.AMBER -> FodmapAmber
        FodmapRisk.RED -> FodmapRed
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(cardBannerColor)
                    .padding(12.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(
                        imageVector = when (analysis.risk) {
                            FodmapRisk.GREEN -> Icons.Default.CheckCircle
                            FodmapRisk.AMBER -> Icons.Default.Warning
                            FodmapRisk.RED -> Icons.Default.Warning
                        },
                        contentDescription = null,
                        tint = Color.White
                    )
                    Spacer(modifier = Modifier.width(8.dp))
                    Text(
                        text = "FODMAP VERDICT: ${analysis.risk.name}",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.titleMedium
                    )
                }

                Surface(
                    color = Color.White.copy(alpha = 0.25f),
                    shape = RoundedCornerShape(12.dp)
                ) {
                    Text(
                        text = if (analysis.risk == FodmapRisk.RED) "AVOID IN PHASE 1" else "ASSESSED",
                        color = Color.White,
                        fontWeight = FontWeight.Bold,
                        fontSize = 11.sp,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                    )
                }
            }

            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
                // Highlighted Trigger Spans Rendered Live
                Text(
                    text = "Ingredients Highlight (Trigger Words Spanned):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                val annotatedText = buildAnnotatedString {
                    val raw = analysis.rawText
                    val lower = raw.lowercase()
                    var lastIndex = 0

                    // Find trigger matches in raw text
                    val matches = mutableListOf<Triple<Int, Int, Boolean>>()
                    for (trigger in analysis.highlightedTriggerWords) {
                        val termLower = trigger.term.lowercase()
                        var idx = lower.indexOf(termLower)
                        while (idx != -1) {
                            matches.add(Triple(idx, idx + termLower.length, trigger.isRedAlert))
                            idx = lower.indexOf(termLower, idx + termLower.length)
                        }
                    }

                    // Sort matches by start index
                    val sortedMatches = matches.distinctBy { it.first }.sortedBy { it.first }

                    for (match in sortedMatches) {
                        val start = match.first
                        val end = match.second
                        val isRed = match.third

                        if (start > lastIndex && start <= raw.length) {
                            append(raw.substring(lastIndex, start))
                        }

                        if (start < raw.length) {
                            val actualEnd = end.coerceAtMost(raw.length)
                            withStyle(
                                style = SpanStyle(
                                    color = if (isRed) Color.White else Color.Black,
                                    background = if (isRed) FodmapRed else FodmapAmber,
                                    fontWeight = FontWeight.ExtraBold
                                )
                            ) {
                                append(raw.substring(start, actualEnd))
                            }
                            lastIndex = actualEnd
                        }
                    }

                    if (lastIndex < raw.length) {
                        append(raw.substring(lastIndex))
                    }
                }

                Surface(
                    color = MaterialTheme.colorScheme.surfaceVariant,
                    shape = RoundedCornerShape(8.dp),
                    modifier = Modifier.fillMaxWidth()
                ) {
                    Text(
                        text = annotatedText,
                        modifier = Modifier.padding(12.dp),
                        style = MaterialTheme.typography.bodyMedium
                    )
                }

                // Clinical Explanation
                Text(
                    text = analysis.clinicalNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                Button(
                    onClick = onAddToCatalog,
                    modifier = Modifier.fillMaxWidth(),
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.secondary)
                ) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Spacer(modifier = Modifier.width(8.dp))
                    Text("Add this Product to Database with Macros")
                }
            }
        }
    }
}

@Composable
private fun CameraXPreview(modifier: Modifier = Modifier) {
    val context = LocalContext.current
    val lifecycleOwner = LocalLifecycleOwner.current

    AndroidView(
        factory = { ctx ->
            val previewView = PreviewView(ctx)
            val cameraProviderFuture = ProcessCameraProvider.getInstance(ctx)
            cameraProviderFuture.addListener({
                val cameraProvider = cameraProviderFuture.get()
                val preview = Preview.Builder().build().also {
                    it.setSurfaceProvider(previewView.surfaceProvider)
                }
                val cameraSelector = CameraSelector.DEFAULT_BACK_CAMERA
                try {
                    cameraProvider.unbindAll()
                    cameraProvider.bindToLifecycle(lifecycleOwner, cameraSelector, preview)
                } catch (e: Exception) {
                    Log.e("CameraXPreview", "Failed to bind camera lifecycle", e)
                }
            }, ContextCompat.getMainExecutor(ctx))
            previewView
        },
        modifier = modifier
    )
}

@Composable
fun ScanResultCard(
    result: AnalysisResult,
    onDismiss: () -> Unit
) {
    val bannerColor = when (result.risk) {
        FodmapRisk.GREEN -> FodmapGreen
        FodmapRisk.AMBER -> FodmapAmber
        FodmapRisk.RED -> FodmapRed
    }

    Card(modifier = Modifier.fillMaxWidth()) {
        Column {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(bannerColor)
                    .padding(14.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = result.productName ?: "Scanned Product",
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    result.barcode?.let {
                        Text(text = "Barcode: $it", color = Color.White.copy(alpha = 0.85f), style = MaterialTheme.typography.labelSmall)
                    }
                }
                TextButton(onClick = onDismiss) {
                    Text("Close", color = Color.White, fontWeight = FontWeight.Bold)
                }
            }

            Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    text = "Risk Level: ${result.risk}",
                    fontWeight = FontWeight.Bold,
                    color = bannerColor
                )
                if (result.flaggedTriggers.isNotEmpty()) {
                    Text(
                        text = "Flagged Triggers: ${result.flaggedTriggers.joinToString(", ")}",
                        fontWeight = FontWeight.SemiBold
                    )
                }
                Text(text = result.clinicalNotes)
                result.rawIngredients?.let { ingredients ->
                    Text(
                        text = "Ingredients: $ingredients",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
        }
    }
}

@Composable
fun OcrProductScanDialog(
    initialBarcode: String,
    onDismiss: () -> Unit,
    onSave: (
        barcode: String,
        name: String,
        brand: String?,
        ingredients: String?,
        risk: FodmapRisk,
        calories: Float,
        protein: Float,
        carbs: Float,
        fat: Float,
        notes: String?
    ) -> Unit
) {
    var selectedOcrStep by remember { mutableIntStateOf(0) } // 0 = Basics, 1 = Ingredients OCR, 2 = Macros OCR
    var barcode by remember { mutableStateOf(initialBarcode) }
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }

    var rawIngredientsOcr by remember { mutableStateOf("") }
    var cleanedIngredients by remember { mutableStateOf("") }
    var detectedRisk by remember { mutableStateOf(FodmapRisk.GREEN) }
    var detectedTriggers by remember { mutableStateOf("No high-FODMAP triggers detected.") }

    var rawNutritionOcr by remember { mutableStateOf("") }
    var calories by remember { mutableStateOf("0") }
    var protein by remember { mutableStateOf("0") }
    var carbs by remember { mutableStateOf("0") }
    var fat by remember { mutableStateOf("0") }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = {
            Text(text = "Add Product with Smart OCR", fontWeight = FontWeight.Bold)
        },
        text = {
            Column(
                modifier = Modifier.fillMaxWidth(),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                TabRow(selectedTabIndex = selectedOcrStep) {
                    Tab(
                        selected = selectedOcrStep == 0,
                        onClick = { selectedOcrStep = 0 },
                        text = { Text("Product", fontSize = 12.sp) }
                    )
                    Tab(
                        selected = selectedOcrStep == 1,
                        onClick = { selectedOcrStep = 1 },
                        text = { Text("Ingredients", fontSize = 12.sp) }
                    )
                    Tab(
                        selected = selectedOcrStep == 2,
                        onClick = { selectedOcrStep = 2 },
                        text = { Text("Nutrition", fontSize = 12.sp) }
                    )
                }

                when (selectedOcrStep) {
                    0 -> {
                        OutlinedTextField(
                            value = barcode,
                            onValueChange = { barcode = it },
                            label = { Text("Barcode") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = name,
                            onValueChange = { name = it },
                            label = { Text("Product Name (required)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = brand,
                            onValueChange = { brand = it },
                            label = { Text("Brand (optional)") },
                            modifier = Modifier.fillMaxWidth(),
                            singleLine = true
                        )
                        OutlinedTextField(
                            value = notes,
                            onValueChange = { notes = it },
                            label = { Text("Bulking / IBS notes") },
                            modifier = Modifier.fillMaxWidth(),
                            maxLines = 2
                        )
                    }
                    1 -> {
                        Text(
                            text = "Ingredients List OCR:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Paste or scan the text from the ingredients photo. The engine automatically flags garlic, inulin, wheat, sorbitol, and assigns traffic light risk.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = rawIngredientsOcr,
                            onValueChange = { text ->
                                rawIngredientsOcr = text
                                val parsed = IngredientOcrParser.parse(text)
                                cleanedIngredients = parsed.cleanedIngredientsText
                                detectedRisk = parsed.analysisResult.risk
                                detectedTriggers = parsed.extractedTriggersSummary
                            },
                            label = { Text("Ingredients text from photo") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            maxLines = 5
                        )
                        Surface(
                            color = when (detectedRisk) {
                                FodmapRisk.GREEN -> FodmapGreen
                                FodmapRisk.AMBER -> FodmapAmber
                                FodmapRisk.RED -> FodmapRed
                            }.copy(alpha = 0.15f),
                            shape = RoundedCornerShape(8.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Column(modifier = Modifier.padding(10.dp)) {
                                Text(
                                    text = "Detected Risk: ${detectedRisk.name}",
                                    fontWeight = FontWeight.Bold,
                                    color = when (detectedRisk) {
                                        FodmapRisk.GREEN -> FodmapGreen
                                        FodmapRisk.AMBER -> FodmapAmber
                                        FodmapRisk.RED -> FodmapRed
                                    }
                                )
                                Text(
                                    text = "Triggers: $detectedTriggers",
                                    style = MaterialTheme.typography.bodySmall
                                )
                            }
                        }
                    }
                    2 -> {
                        Text(
                            text = "Nutrition / Macro Table OCR:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
                        )
                        Text(
                            text = "Paste or scan the nutrition table text. Calories (kcal/kJ), protein, carbs, and fat are extracted automatically.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        OutlinedTextField(
                            value = rawNutritionOcr,
                            onValueChange = { text ->
                                rawNutritionOcr = text
                                val parsed = NutritionTableOcrParser.parse(text)
                                if (parsed.caloriesPer100g > 0) calories = parsed.caloriesPer100g.toInt().toString()
                                if (parsed.proteinPer100g > 0) protein = "%.1f".format(parsed.proteinPer100g)
                                if (parsed.carbsPer100g > 0) carbs = "%.1f".format(parsed.carbsPer100g)
                                if (parsed.fatPer100g > 0) fat = "%.1f".format(parsed.fatPer100g)
                            },
                            label = { Text("Nutrition table text from photo") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 3,
                            maxLines = 4
                        )

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = calories,
                                onValueChange = { calories = it },
                                label = { Text("Kcal") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = protein,
                                onValueChange = { protein = it },
                                label = { Text("Protein (g)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }

                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedTextField(
                                value = carbs,
                                onValueChange = { carbs = it },
                                label = { Text("Carbs (g)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                            OutlinedTextField(
                                value = fat,
                                onValueChange = { fat = it },
                                label = { Text("Fat (g)") },
                                modifier = Modifier.weight(1f),
                                singleLine = true
                            )
                        }
                    }
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (barcode.isNotBlank() && name.isNotBlank()) {
                        val cals = calories.toFloatOrNull() ?: 0f
                        val prot = protein.toFloatOrNull() ?: 0f
                        val carb = carbs.toFloatOrNull() ?: 0f
                        val f = fat.toFloatOrNull() ?: 0f
                        val ing = cleanedIngredients.ifBlank { rawIngredientsOcr }

                        onSave(
                            barcode.trim(),
                            name.trim(),
                            brand.trim().ifBlank { null },
                            ing.ifBlank { null },
                            detectedRisk,
                            cals,
                            prot,
                            carb,
                            f,
                            notes.trim().ifBlank { null }
                        )
                    }
                },
                enabled = barcode.isNotBlank() && name.isNotBlank()
            ) {
                Text("Save to Catalog")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}
