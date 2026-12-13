package com.fodmapbulk.app.ui.scanner

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.net.Uri
import android.util.Log
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.camera.core.CameraSelector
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.CameraAlt
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Edit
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
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Tab
import androidx.compose.material3.TabRow
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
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
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.withStyle
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.content.ContextCompat
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.FodmapBulkApp
import java.io.ByteArrayOutputStream
import com.fodmapbulk.app.data.local.LocalProductEntity
import com.fodmapbulk.app.data.remote.VisionLabelResult
import com.fodmapbulk.app.data.repository.OFFSearchItem
import com.fodmapbulk.app.domain.engine.IngredientOcrParser
import com.fodmapbulk.app.domain.engine.NutritionTableOcrParser
import com.fodmapbulk.app.domain.model.AnalysisResult
import com.fodmapbulk.app.domain.model.FodmapRisk
import com.fodmapbulk.app.domain.model.FodmapStatusTag
import com.fodmapbulk.app.domain.ocr.OcrLabelAnalysis
import com.fodmapbulk.app.ui.lookup.LookupScreen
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
        // Consolidated 3-Tab Navigator: Foods Database | Barcode Scanner | Smart Camera OCR
        TabRow(selectedTabIndex = state.scannerMode) {
            Tab(
                selected = state.scannerMode == 0,
                onClick = { viewModel.setScannerMode(0) },
                icon = { Icon(Icons.Default.Search, contentDescription = null, modifier = Modifier.size(18.dp)) },
                text = { Text("Foods & Scale", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
            )
            Tab(
                selected = state.scannerMode == 1,
                onClick = { viewModel.setScannerMode(1) },
                icon = { Icon(Icons.Default.QrCodeScanner, contentDescription = null, modifier = Modifier.size(18.dp)) },
                text = { Text("Barcode", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
            )
            Tab(
                selected = state.scannerMode == 2,
                onClick = { viewModel.setScannerMode(2) },
                icon = { Icon(Icons.Default.DocumentScanner, contentDescription = null, modifier = Modifier.size(18.dp)) },
                text = { Text("Camera OCR", fontWeight = FontWeight.SemiBold, fontSize = 12.sp) }
            )
        }

        // Notification Banner
        state.notificationMessage?.let { msg ->
            Card(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 16.dp, vertical = 6.dp),
                colors = CardDefaults.cardColors(containerColor = FodmapGreen.copy(alpha = 0.15f))
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(10.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(text = msg, style = MaterialTheme.typography.bodySmall, fontWeight = FontWeight.SemiBold, modifier = Modifier.weight(1f))
                    IconButton(onClick = viewModel::dismissNotification, modifier = Modifier.size(20.dp)) {
                        Icon(Icons.Default.Close, contentDescription = "Dismiss", modifier = Modifier.size(14.dp))
                    }
                }
            }
        }

        when (state.scannerMode) {
            0 -> LookupScreen()
            1 -> BarcodeScannerModeView(
                state = state,
                localProducts = localProducts,
                onBarcodeScanned = viewModel::onBarcodeScanned,
                onSelectLocalProduct = viewModel::selectLocalProduct,
                onOpenAddDialog = viewModel::openAddProductDialog,
                onClearResult = viewModel::clearScanResult,
                onUpdateOffQuery = viewModel::updateOffSearchQuery,
                onSearchOff = viewModel::searchOpenFoodFacts,
                onSaveOffItem = viewModel::saveOffItemToLocal
            )
            2 -> OcrLabelScannerModeView(
                state = state,
                onAnalyzeText = viewModel::analyzeOcrLabelText,
                onAutoAddProduct = { name, text, risk, cals, prot, carbs, fat ->
                    viewModel.autoSaveOcrProduct(name, text, risk, cals, prot, carbs, fat)
                },
                onOpenManualAdd = { text ->
                    viewModel.openAddProductDialog()
                    viewModel.onIngredientsOcrTextExtracted(text)
                },
                onAnalyzeVisionLabel = viewModel::analyzeVisionLabel,
                onAnalyzeVisionIngredients = viewModel::analyzeVisionIngredients,
                onClearVisionError = viewModel::clearVisionError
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

    state.visionLabelResult?.let { result ->
        VisionLabelConfirmDialog(
            result = result,
            onDismiss = viewModel::dismissVisionLabelResult,
            onSave = viewModel::saveVisionLabel
        )
    }

    state.visionIngredientResult?.let { result ->
        VisionIngredientConfirmDialog(
            result = result,
            onDismiss = viewModel::dismissVisionIngredientResult,
            onSave = viewModel::saveVisionIngredients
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
    onClearResult: () -> Unit,
    onUpdateOffQuery: (String) -> Unit,
    onSearchOff: () -> Unit,
    onSaveOffItem: (OFFSearchItem) -> Unit
) {
    var manualBarcode by remember { mutableStateOf("") }
    val context = LocalContext.current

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
                        text = "Queries local Moroccan catalog first, then Open Food Facts v2 with 'User-Agent: FodmapBulk/1.0'. Compatible with portrait / auto-rotate.",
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
                Text("Add Unknown Product Manually / via OCR")
            }
        }

        // Live Open Food Facts Search
        item {
            Card(modifier = Modifier.fillMaxWidth()) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "Live Open Food Facts Search",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(8.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        OutlinedTextField(
                            value = state.offSearchQuery,
                            onValueChange = onUpdateOffQuery,
                            label = { Text("Search product name (e.g. Nutberry, Oats)") },
                            modifier = Modifier.weight(1f),
                            singleLine = true
                        )
                        Button(onClick = onSearchOff, enabled = !state.isSearchingOff && state.offSearchQuery.isNotBlank()) {
                            Icon(Icons.Default.Search, contentDescription = "Search OFF")
                        }
                    }
                    if (state.isSearchingOff) {
                        CircularProgressIndicator(modifier = Modifier.size(24.dp))
                    }
                }
            }
        }

        if (state.offSearchResults.isNotEmpty()) {
            item {
                Text(
                    text = "Open Food Facts Results (${state.offSearchResults.size}):",
                    style = MaterialTheme.typography.titleSmall,
                    fontWeight = FontWeight.Bold
                )
            }
            items(state.offSearchResults, key = { "off_${it.barcode}" }) { offItem ->
                val badgeColor = when (offItem.risk) {
                    FodmapRisk.GREEN -> FodmapGreen
                    FodmapRisk.AMBER -> FodmapAmber
                    FodmapRisk.RED -> FodmapRed
                }
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(offItem.productName, fontWeight = FontWeight.Bold)
                                offItem.brands?.let {
                                    Text("Brand: $it", style = MaterialTheme.typography.bodySmall)
                                }
                                Text(
                                    text = "${offItem.caloriesPer100g.toInt()} kcal | P:${offItem.proteinPer100g.toInt()}g C:${offItem.carbsPer100g.toInt()}g F:${offItem.fatPer100g.toInt()}g per 100g",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Text(
                                    text = "Status: ${offItem.statusTagLabel}",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = badgeColor,
                                    fontWeight = FontWeight.Bold
                                )
                                if (!offItem.nutritionComplete) {
                                    Text(
                                        text = "⚠ Missing per-100 g macros. Scan the label to add this food.",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = FodmapAmber,
                                        fontWeight = FontWeight.Bold
                                    )
                                }
                            }
                            Surface(
                                color = badgeColor.copy(alpha = 0.15f),
                                shape = RoundedCornerShape(12.dp)
                            ) {
                                Text(
                                    text = offItem.risk.name,
                                    color = badgeColor,
                                    fontWeight = FontWeight.Bold,
                                    fontSize = 11.sp,
                                    modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp)
                                )
                            }
                        }
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            Button(
                                onClick = { onSaveOffItem(offItem) },
                                enabled = offItem.nutritionComplete,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Save to Local Custom Foods", fontSize = 11.sp)
                            }
                            OutlinedButton(
                                onClick = {
                                    val intent = Intent(
                                        Intent.ACTION_VIEW,
                                        Uri.parse("https://world.openfoodfacts.org/product/${offItem.barcode}")
                                    )
                                    context.startActivity(intent)
                                }
                            ) {
                                Text("Edit on OFF", fontSize = 11.sp)
                            }
                        }
                    }
                }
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
                        Text("Querying Database & Open Food Facts v2...")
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
                text = "Moroccan & Saved Packaged Foods (${localProducts.size} items):",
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
    onAutoAddProduct: (name: String, text: String, risk: FodmapRisk, cals: Float, prot: Float, carbs: Float, fat: Float) -> Unit,
    onOpenManualAdd: (String) -> Unit,
    onAnalyzeVisionLabel: (ByteArray) -> Unit,
    onAnalyzeVisionIngredients: (ByteArray) -> Unit,
    onClearVisionError: () -> Unit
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

    val labelImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { decodeImageForVision(context, it)?.let(onAnalyzeVisionLabel) }
    }
    val ingredientImagePicker = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.GetContent()
    ) { uri ->
        uri?.let { decodeImageForVision(context, it)?.let(onAnalyzeVisionIngredients) }
    }

    var manualInputText by remember { mutableStateOf(state.liveOcrInputText) }
    var productNameInput by remember { mutableStateOf("") }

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
                        text = "Smart Multi-Language OCR Scanner",
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Point camera at food packaging ingredients or macro tables. Understands English, French, German, and Spanish with on-device trigger highlighting.",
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

                            Box(
                                modifier = Modifier
                                    .align(Alignment.Center)
                                    .size(width = 240.dp, height = 140.dp)
                                    .border(2.dp, Color.White.copy(alpha = 0.8f), RoundedCornerShape(8.dp))
                            )

                            Surface(
                                color = Color.Black.copy(alpha = 0.65f),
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

        // AI Vision fallback: photograph a label or ingredient list.
        item {
            Card(
                modifier = Modifier.fillMaxWidth(),
                colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface)
            ) {
                Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(
                        text = "AI Vision Fallback",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    if (!state.visionConfigured) {
                        Text(
                            text = "AI vision is off. Set VISION_BASE_URL and VISION_MODEL (Ollama, LM Studio, or any OpenAI-compatible endpoint) in your environment or local.properties, then rebuild.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else {
                        Text(
                            text = "Photograph a nutrition label for exact macros, or an ingredient list to flag high-FODMAP triggers. AI results are always marked Estimated and need your confirmation.",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.spacedBy(8.dp)
                        ) {
                            OutlinedButton(
                                onClick = { labelImagePicker.launch("image/*") },
                                enabled = !state.isVisionLoading,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Label Photo", fontSize = 12.sp)
                            }
                            OutlinedButton(
                                onClick = { ingredientImagePicker.launch("image/*") },
                                enabled = !state.isVisionLoading,
                                modifier = Modifier.weight(1f)
                            ) {
                                Text("Ingredients Photo", fontSize = 12.sp)
                            }
                        }
                        if (state.isVisionLoading) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CircularProgressIndicator(modifier = Modifier.size(18.dp))
                                Text("Reading photo…", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        state.visionError?.let { error ->
                            Text(
                                text = error,
                                style = MaterialTheme.typography.bodySmall,
                                color = FodmapRed
                            )
                            TextButton(onClick = onClearVisionError) { Text("Dismiss") }
                        }
                    }
                }
            }
        }

        // Multi-Language Test Chips (EN, FR, DE, ES)
        item {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Text(
                    text = "Quick Multi-Language Presets (EN, FR, DE, ES):",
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
                            val sample = "Zutaten: Weizenmehl, Knoblauchpulver, Zwiebeln, Inulin, Glukose-Fruktose-Sirup, Salz. Brennwert: 380 kcal, Eiweiss: 11g, Kohlenhydrate: 70g, Fett: 4g"
                            productNameInput = "Kräuterbrot (German)"
                            manualInputText = sample
                            onAnalyzeText(sample)
                        },
                        label = { Text("🇩🇪 German (Knoblauch/Weizen)") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            val sample = "Ingredientes: Harina de trigo, ajo en polvo, cebolla deshidratada, inulina, jarabe de glucosa-fructosa. Valor energetico: 350 kcal, Proteinas: 9g, Carbohidratos: 68g, Grasas: 3g"
                            productNameInput = "Salsa Española (Spanish)"
                            manualInputText = sample
                            onAnalyzeText(sample)
                        },
                        label = { Text("🇪🇸 Spanish (Ajo/Cebolla)") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            val sample = "Ingrédients: Farine de blé, ail, oignon, inuline de chicorée, sirop de glucose-fructose. Énergie: 360 kcal, Protéines: 10g, Glucides: 65g, Matières grasses: 4g"
                            productNameInput = "Sauce Provençale (French)"
                            manualInputText = sample
                            onAnalyzeText(sample)
                        },
                        label = { Text("🇫🇷 French (Ail/Inuline)") }
                    )
                    FilterChip(
                        selected = false,
                        onClick = {
                            val sample = "Ingredients: 100% Pure Rolled Oats. Energy: 389 kcal, Protein: 16.9g, Carbohydrates: 66g, Fat: 6.9g"
                            productNameInput = "Pure Rolled Oats (English)"
                            manualInputText = sample
                            onAnalyzeText(sample)
                        },
                        label = { Text("🇬🇧 English (Pure Oats - Green)") }
                    )
                }
            }
        }

        // Product Name and OCR Text Input / Inspection Box
        item {
            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                OutlinedTextField(
                    value = productNameInput,
                    onValueChange = { productNameInput = it },
                    label = { Text("Product Name (e.g. Protein Bar, Pasta Sauce)") },
                    modifier = Modifier.fillMaxWidth(),
                    singleLine = true
                )

                OutlinedTextField(
                    value = manualInputText,
                    onValueChange = {
                        manualInputText = it
                        onAnalyzeText(it)
                    },
                    label = { Text("Ingredients & Nutrition Text from Camera") },
                    placeholder = { Text("Paste or scan text in English, French, German, or Spanish...") },
                    modifier = Modifier.fillMaxWidth(),
                    minLines = 3,
                    maxLines = 6
                )
            }
        }

        // Live Highlighted Trigger Overlay, Parsed Macros & One-Tap Auto-Add
        state.ocrLabelAnalysis?.let { analysis ->
            item {
                OcrAnalysisResultCard(
                    productName = productNameInput.ifBlank { "Scanned Food Product" },
                    analysis = analysis,
                    parsedCalories = state.ocrParsedCalories,
                    parsedProtein = state.ocrParsedProtein,
                    parsedCarbs = state.ocrParsedCarbs,
                    parsedFat = state.ocrParsedFat,
                    onAutoAdd = {
                        onAutoAddProduct(
                            productNameInput,
                            analysis.rawText,
                            analysis.risk,
                            state.ocrParsedCalories,
                            state.ocrParsedProtein,
                            state.ocrParsedCarbs,
                            state.ocrParsedFat
                        )
                    },
                    onOpenManualEdit = { onOpenManualAdd(analysis.rawText) }
                )
            }
        }
    }
}

@Composable
private fun OcrAnalysisResultCard(
    productName: String,
    analysis: OcrLabelAnalysis,
    parsedCalories: Float,
    parsedProtein: Float,
    parsedCarbs: Float,
    parsedFat: Float,
    onAutoAdd: () -> Unit,
    onOpenManualEdit: () -> Unit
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
                        text = if (analysis.risk == FodmapRisk.RED) "AVOID IN PHASE 1" else "VERIFIED",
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
                    text = "Ingredients Highlight (Multi-Language Triggers Spanned):",
                    style = MaterialTheme.typography.labelMedium,
                    fontWeight = FontWeight.Bold
                )

                val annotatedText = buildAnnotatedString {
                    val raw = analysis.rawText
                    val lower = raw.lowercase()
                    var lastIndex = 0

                    val matches = mutableListOf<Triple<Int, Int, Boolean>>()
                    for (trigger in analysis.highlightedTriggerWords) {
                        val termLower = trigger.term.lowercase()
                        var idx = lower.indexOf(termLower)
                        while (idx != -1) {
                            matches.add(Triple(idx, idx + termLower.length, trigger.isRedAlert))
                            idx = lower.indexOf(termLower, idx + termLower.length)
                        }
                    }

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

                // Extracted Nutrition Macros Pill
                if (parsedCalories > 0 || parsedProtein > 0 || parsedCarbs > 0 || parsedFat > 0) {
                    Surface(
                        color = MaterialTheme.colorScheme.primaryContainer,
                        shape = RoundedCornerShape(8.dp),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(10.dp),
                            horizontalArrangement = Arrangement.SpaceAround
                        ) {
                            Text("${parsedCalories.toInt()} kcal", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("${"%.1f".format(parsedProtein)}g P", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("${"%.1f".format(parsedCarbs)}g C", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                            Text("${"%.1f".format(parsedFat)}g F", fontWeight = FontWeight.Bold, fontSize = 12.sp)
                        }
                    }
                }

                // Clinical Explanation
                Text(
                    text = analysis.clinicalNotes,
                    style = MaterialTheme.typography.bodySmall,
                    color = MaterialTheme.colorScheme.onSurface
                )

                // Action Buttons: 1-Tap Auto Add + Manual Tweak
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    Button(
                        onClick = onAutoAdd,
                        modifier = Modifier.weight(1f),
                        colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                    ) {
                        Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Auto-Add to DB", fontWeight = FontWeight.Bold)
                    }

                    OutlinedButton(
                        onClick = onOpenManualEdit,
                        modifier = Modifier.weight(1f)
                    ) {
                        Icon(Icons.Default.Edit, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Edit & Save")
                    }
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
                result.barcode?.let { code ->
                    val ctx = LocalContext.current
                    OutlinedButton(
                        onClick = {
                            val intent = Intent(
                                Intent.ACTION_VIEW,
                                Uri.parse("https://world.openfoodfacts.org/product/$code")
                            )
                            ctx.startActivity(intent)
                        },
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text("Edit / Contribute on Open Food Facts")
                    }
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
    var selectedOcrStep by remember { mutableIntStateOf(0) }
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
        title = { Text(text = "Add Product to Local Database", fontWeight = FontWeight.Bold) },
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
                            text = "Ingredients List (EN, FR, DE, ES):",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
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
                            label = { Text("Ingredients text") },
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
                                    text = "Auto Detected Risk: ${detectedRisk.name}",
                                    fontWeight = FontWeight.Bold,
                                    color = when (detectedRisk) {
                                        FodmapRisk.GREEN -> FodmapGreen
                                        FodmapRisk.AMBER -> FodmapAmber
                                        FodmapRisk.RED -> FodmapRed
                                    }
                                )
                                Text(text = "Triggers: $detectedTriggers", style = MaterialTheme.typography.bodySmall)
                            }
                        }
                    }
                    2 -> {
                        Text(
                            text = "Nutrition / Macro Table:",
                            style = MaterialTheme.typography.titleSmall,
                            fontWeight = FontWeight.Bold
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
                            label = { Text("Nutrition table text") },
                            modifier = Modifier.fillMaxWidth(),
                            minLines = 2,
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
                    if (name.isNotBlank()) {
                        val cals = calories.toFloatOrNull() ?: 0f
                        val prot = protein.toFloatOrNull() ?: 0f
                        val carb = carbs.toFloatOrNull() ?: 0f
                        val f = fat.toFloatOrNull() ?: 0f
                        val ing = cleanedIngredients.ifBlank { rawIngredientsOcr }

                        onSave(
                            barcode.trim().ifBlank { "custom_${System.currentTimeMillis() % 100000}" },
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
                enabled = name.isNotBlank()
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

private fun decodeImageForVision(context: Context, uri: Uri): ByteArray? = runCatching {
    val resolver = context.contentResolver
    val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
    resolver.openInputStream(uri)?.use { BitmapFactory.decodeStream(it, null, bounds) }
    if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null

    val maxDimension = 1280
    var sampleSize = 1
    while (bounds.outWidth / (sampleSize * 2) >= maxDimension || bounds.outHeight / (sampleSize * 2) >= maxDimension) {
        sampleSize *= 2
    }
    val decodeOptions = BitmapFactory.Options().apply { inSampleSize = sampleSize }
    val bitmap = resolver.openInputStream(uri)?.use {
        BitmapFactory.decodeStream(it, null, decodeOptions)
    } ?: return null

    ByteArrayOutputStream().use { out ->
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out)
        bitmap.recycle()
        out.toByteArray()
    }
}.getOrNull()

@Composable
private fun VisionLabelConfirmDialog(
    result: VisionLabelResult,
    onDismiss: () -> Unit,
    onSave: (String, String?, Float, Float, Float, Float) -> Unit
) {
    var name by remember { mutableStateOf(result.productName.orEmpty()) }
    var brand by remember { mutableStateOf(result.brand.orEmpty()) }
    var calories by remember { mutableStateOf(result.macros.calories.toInt().toString()) }
    var protein by remember { mutableStateOf(result.macros.protein.toString()) }
    var carbs by remember { mutableStateOf(result.macros.carbs.toString()) }
    var fat by remember { mutableStateOf(result.macros.fat.toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm AI Label Scan") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "AI-generated from a photo (confidence: ${result.confidence}). Verify against the package before saving. Saved as Estimated.",
                    style = MaterialTheme.typography.labelSmall,
                    color = FodmapAmber
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = brand,
                    onValueChange = { brand = it },
                    label = { Text("Brand (optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                Text("Macros per 100 g", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = calories,
                        onValueChange = { calories = it },
                        label = { Text("kcal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it },
                        label = { Text("Protein g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = carbs,
                        onValueChange = { carbs = it },
                        label = { Text("Carbs g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fat,
                        onValueChange = { fat = it },
                        label = { Text("Fat g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    onSave(
                        name.trim(),
                        brand.trim().ifBlank { null },
                        calories.toFloatOrNull() ?: 0f,
                        protein.toFloatOrNull() ?: 0f,
                        carbs.toFloatOrNull() ?: 0f,
                        fat.toFloatOrNull() ?: 0f
                    )
                }
            ) { Text("Save as Estimated") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}

@Composable
private fun VisionIngredientConfirmDialog(
    result: IngredientVisionUi,
    onDismiss: () -> Unit,
    onSave: (String, String, FodmapRisk, Float, Float, Float, Float) -> Unit
) {
    var name by remember { mutableStateOf(result.productName.orEmpty()) }
    var ingredients by remember { mutableStateOf(result.ingredientsText) }
    var risk by remember { mutableStateOf(result.risk) }
    var calories by remember { mutableStateOf((result.caloriesPer100g ?: 0f).toInt().toString()) }
    var protein by remember { mutableStateOf((result.proteinPer100g ?: 0f).toString()) }
    var carbs by remember { mutableStateOf((result.carbsPer100g ?: 0f).toString()) }
    var fat by remember { mutableStateOf((result.fatPer100g ?: 0f).toString()) }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Confirm AI Ingredient Scan") },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Text(
                    text = "AI-generated (confidence: ${result.confidence}). Triggers are suggestions, not a diagnosis. Adjust before saving.",
                    style = MaterialTheme.typography.labelSmall,
                    color = FodmapAmber
                )
                OutlinedTextField(
                    value = name,
                    onValueChange = { name = it },
                    label = { Text("Product name") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = ingredients,
                    onValueChange = { ingredients = it },
                    label = { Text("Ingredients") },
                    minLines = 3,
                    maxLines = 6,
                    modifier = Modifier.fillMaxWidth()
                )
                if (result.triggers.isNotEmpty()) {
                    Text(
                        text = "Flagged triggers: ${result.triggers.joinToString(", ")}",
                        style = MaterialTheme.typography.labelSmall,
                        fontWeight = FontWeight.Bold,
                        color = FodmapRed
                    )
                }
                Text("FODMAP verdict", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    FilterChip(
                        selected = risk == FodmapRisk.GREEN,
                        onClick = { risk = FodmapRisk.GREEN },
                        label = { Text("Green", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = risk == FodmapRisk.AMBER,
                        onClick = { risk = FodmapRisk.AMBER },
                        label = { Text("Amber", fontSize = 11.sp) }
                    )
                    FilterChip(
                        selected = risk == FodmapRisk.RED,
                        onClick = { risk = FodmapRisk.RED },
                        label = { Text("Red", fontSize = 11.sp) }
                    )
                }
                Text("Estimated macros per 100 g (optional)", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = calories,
                        onValueChange = { calories = it },
                        label = { Text("kcal") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = protein,
                        onValueChange = { protein = it },
                        label = { Text("Protein g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    OutlinedTextField(
                        value = carbs,
                        onValueChange = { carbs = it },
                        label = { Text("Carbs g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                    OutlinedTextField(
                        value = fat,
                        onValueChange = { fat = it },
                        label = { Text("Fat g") },
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                        singleLine = true,
                        modifier = Modifier.weight(1f)
                    )
                }
            }
        },
        confirmButton = {
            Button(
                enabled = name.isNotBlank() && ingredients.isNotBlank(),
                onClick = {
                    onSave(
                        name.trim(),
                        ingredients.trim(),
                        risk,
                        calories.toFloatOrNull() ?: 0f,
                        protein.toFloatOrNull() ?: 0f,
                        carbs.toFloatOrNull() ?: 0f,
                        fat.toFloatOrNull() ?: 0f
                    )
                }
            ) { Text("Save as Estimated") }
        },
        dismissButton = { TextButton(onClick = onDismiss) { Text("Cancel") } }
    )
}
