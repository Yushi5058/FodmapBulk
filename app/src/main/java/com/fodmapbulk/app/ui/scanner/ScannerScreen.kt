package com.fodmapbulk.app.ui.scanner

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.FodmapBulkApp
import com.fodmapbulk.app.domain.engine.IngredientOcrParser
import com.fodmapbulk.app.domain.engine.NutritionTableOcrParser
import com.fodmapbulk.app.domain.model.AnalysisResult
import com.fodmapbulk.app.domain.model.FodmapRisk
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
    var manualBarcode by remember { mutableStateOf("") }

    val scanLauncher = rememberLauncherForActivityResult(
        contract = ScanContract()
    ) { result ->
        result.contents?.let { viewModel.onBarcodeScanned(it) }
    }

    LazyColumn(
        modifier = Modifier
            .fillMaxSize()
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            Text(
                text = "Barcode Scanner & Moroccan Catalog",
                style = MaterialTheme.typography.headlineSmall,
                fontWeight = FontWeight.Bold
            )
            Text(
                text = "Scan packaged foods, browse Moroccan items (Croquants anis, Ebly, VIP coffee), or use OCR to add unknown products.",
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }

        item {
            Button(
                onClick = {
                    scanLauncher.launch(
                        ScanOptions()
                            .setCaptureActivity(CustomCaptureActivity::class.java)
                            .setOrientationLocked(false)
                            .setDesiredBarcodeFormats(ScanOptions.ALL_CODE_TYPES)
                            .setPrompt("Align barcode inside frame (portrait / auto-rotate)")
                            .setBeepEnabled(false)
                            .setBarcodeImageEnabled(false)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Open Camera Barcode Scanner")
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
                            viewModel.onBarcodeScanned(manualBarcode.trim())
                        }
                    }
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Lookup")
                }
            }
        }

        item {
            OutlinedButton(
                onClick = { viewModel.openAddProductDialog() },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.DocumentScanner, contentDescription = null)
                Spacer(modifier = Modifier.width(8.dp))
                Text("Add Unknown Product with OCR (Ingredients & Macros)")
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
                        Text("Querying database & Open Food Facts v2...")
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
                            Button(
                                onClick = { viewModel.openAddProductDialog(code) }
                            ) {
                                Icon(Icons.Default.Add, contentDescription = null)
                                Spacer(modifier = Modifier.width(6.dp))
                                Text("Add Product using OCR ($code)")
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
                    onDismiss = { viewModel.onBarcodeScanned("") }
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
                    .clickable { viewModel.selectLocalProduct(product) }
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

    // Ingredients OCR state
    var rawIngredientsOcr by remember { mutableStateOf("") }
    var cleanedIngredients by remember { mutableStateOf("") }
    var detectedRisk by remember { mutableStateOf(FodmapRisk.GREEN) }
    var detectedTriggers by remember { mutableStateOf("No high-FODMAP triggers detected.") }

    // Nutrition OCR state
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
