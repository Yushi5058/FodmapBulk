package com.fodmapbulk.app.ui.scanner

import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.fodmapbulk.app.FodmapBulkApp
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
                text = "Scan packaged foods or browse Moroccan & imported products (Croquants anis, Ebly, Café VIP, etc.)",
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
                            .setPrompt("Align barcode inside frame (rotates with device)")
                            .setBeepEnabled(false)
                            .setBarcodeImageEnabled(false)
                    )
                },
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Default.QrCodeScanner, contentDescription = null)
                Spacer(modifier = Modifier.padding(4.dp))
                Text("Scan with Camera")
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
                    label = { Text("Enter barcode or code") },
                    modifier = Modifier.weight(1f),
                    singleLine = true
                )
                Button(
                    onClick = {
                        if (manualBarcode.isNotBlank()) {
                            viewModel.onBarcodeScanned(manualBarcode)
                        }
                    }
                ) {
                    Icon(Icons.Default.Search, contentDescription = "Search")
                }
            }
        }

        if (state.isLoading) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.Center
                ) {
                    CircularProgressIndicator()
                }
            }
        }

        state.result?.let { result ->
            item {
                ScanResultCard(result = result, onDismiss = viewModel::clearResult)
            }
        }

        state.error?.let { message ->
            item {
                Card(modifier = Modifier.fillMaxWidth()) {
                    Column(modifier = Modifier.padding(14.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(
                            text = message,
                            color = FodmapAmber,
                            fontWeight = FontWeight.SemiBold
                        )
                        OutlinedButton(
                            onClick = { viewModel.openAddProductDialog(state.unknownBarcode) },
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null)
                            Spacer(modifier = Modifier.padding(4.dp))
                            Text("Add this Product to Local Catalog")
                        }
                    }
                }
            }
        }

        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = "Local / Moroccan Catalog (${localProducts.size})",
                    style = MaterialTheme.typography.titleMedium,
                    fontWeight = FontWeight.Bold
                )
                TextButton(onClick = { viewModel.openAddProductDialog() }) {
                    Icon(Icons.Default.Add, contentDescription = null)
                    Text("Add Custom")
                }
            }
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
                            text = "Barcode: ${product.barcode}",
                            style = MaterialTheme.typography.labelSmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                    Text(
                        text = product.risk.name,
                        color = badgeColor,
                        fontWeight = FontWeight.Bold,
                        style = MaterialTheme.typography.labelLarge
                    )
                }
            }
        }
    }

    if (state.showAddDialog) {
        AddCustomProductDialog(
            initialBarcode = state.unknownBarcode.orEmpty(),
            onDismiss = viewModel::closeAddProductDialog,
            onSave = { barcode, name, brand, ingredients, risk, notes ->
                viewModel.saveCustomProduct(barcode, name, brand, ingredients, risk, notes)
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
fun AddCustomProductDialog(
    initialBarcode: String,
    onDismiss: () -> Unit,
    onSave: (barcode: String, name: String, brand: String?, ingredients: String?, risk: FodmapRisk, notes: String?) -> Unit
) {
    var barcode by remember { mutableStateOf(initialBarcode) }
    var name by remember { mutableStateOf("") }
    var brand by remember { mutableStateOf("") }
    var ingredients by remember { mutableStateOf("") }
    var risk by remember { mutableStateOf(FodmapRisk.GREEN) }
    var notes by remember { mutableStateOf("") }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Add / Save Moroccan Food") },
        text = {
            LazyColumn(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                item {
                    OutlinedTextField(
                        value = barcode,
                        onValueChange = { barcode = it },
                        label = { Text("Barcode (or unique code)") },
                        modifier = Modifier.fillMaxWidth(),
                        singleLine = true
                    )
                }
                item {
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        label = { Text("Product Name (e.g. Croquants anis)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = brand,
                        onValueChange = { brand = it },
                        label = { Text("Brand / Origin (e.g. Moroccan local)") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                item {
                    OutlinedTextField(
                        value = ingredients,
                        onValueChange = { ingredients = it },
                        label = { Text("Ingredients text") },
                        modifier = Modifier.fillMaxWidth(),
                        minLines = 2
                    )
                }
                item {
                    Text("Select Initial Risk:", style = MaterialTheme.typography.labelMedium)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        FodmapRisk.entries.forEach { r ->
                            val isSelected = risk == r
                            OutlinedButton(
                                onClick = { risk = r },
                                modifier = Modifier.weight(1f)
                            ) {
                                Text(
                                    text = r.name,
                                    fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                                    color = if (isSelected) MaterialTheme.colorScheme.primary else Color.Gray
                                )
                            }
                        }
                    }
                }
                item {
                    OutlinedTextField(
                        value = notes,
                        onValueChange = { notes = it },
                        label = { Text("Bulking & FODMAP Notes") },
                        modifier = Modifier.fillMaxWidth()
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    if (name.isNotBlank()) {
                        val finalBarcode = barcode.ifBlank { System.currentTimeMillis().toString() }
                        onSave(finalBarcode, name, brand, ingredients, risk, notes)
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
