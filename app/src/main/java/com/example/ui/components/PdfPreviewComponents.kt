// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.ui.components

import android.content.Intent
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.os.ParcelFileDescriptor
import android.widget.Toast
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.OpenInNew
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Preview
import androidx.compose.material.icons.filled.Print
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.window.Dialog
import com.example.data.local.SubscriptionPaymentConfig
import com.example.pdf.FlyerPdfGenerator
import com.example.pdf.QuotePdfGenerator
import com.example.pdf.QuotationPdfPrintService
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File

@Composable
fun PdfPreviewDialog(
    pdfFile: File,
    title: String = "Branded PDF Preview",
    onDismiss: () -> Unit,
    onSavePdf: () -> Unit,
    onSharePdf: () -> Unit,
    onOpenExternal: () -> Unit,
    onPrintPdf: (() -> Unit)? = null
) {
    var pages by remember(pdfFile) { mutableStateOf<List<Bitmap>>(emptyList()) }

    LaunchedEffect(pdfFile) {
        pages = withContext(Dispatchers.IO) {
            val bitmaps = mutableListOf<Bitmap>()
            try {
                ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        for (i in 0 until renderer.pageCount) {
                            renderer.openPage(i).use { page ->
                                val bmp = Bitmap.createBitmap(
                                    page.width * 2,
                                    page.height * 2,
                                    Bitmap.Config.ARGB_8888
                                )
                                bmp.eraseColor(android.graphics.Color.WHITE)
                                page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                                bitmaps.add(bmp)
                            }
                        }
                    }
                }
            } catch (_: Exception) {
            }
            bitmaps
        }
    }

    Dialog(onDismissRequest = onDismiss) {
        Surface(
            shape = RoundedCornerShape(20.dp),
            color = MaterialTheme.colorScheme.surface,
            modifier = Modifier
                .fillMaxWidth()
                .fillMaxHeight(0.88f)
                .testTag("pdf_preview_dialog")
        ) {
            Column(modifier = Modifier.fillMaxSize()) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.titleMedium,
                        fontWeight = FontWeight.Bold,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        if (onPrintPdf != null) {
                            IconButton(
                                onClick = onPrintPdf,
                                modifier = Modifier
                                    .minimumInteractiveComponentSize()
                                    .testTag("pdf_preview_print_btn")
                            ) {
                                Icon(Icons.Default.Print, contentDescription = "Print PDF")
                            }
                        }
                        IconButton(
                            onClick = onDismiss,
                            modifier = Modifier
                                .minimumInteractiveComponentSize()
                                .testTag("pdf_preview_close_btn")
                        ) {
                            Icon(Icons.Default.Close, contentDescription = "Close preview")
                        }
                    }
                }
                HorizontalDivider()
                LazyColumn(
                    modifier = Modifier
                        .weight(1f)
                        .background(MaterialTheme.colorScheme.surfaceVariant),
                    contentPadding = PaddingValues(12.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    if (pages.isEmpty()) {
                        item {
                            Box(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(260.dp),
                                contentAlignment = Alignment.Center
                            ) {
                                CircularProgressIndicator()
                            }
                        }
                    } else {
                        itemsIndexed(pages) { index, bmp ->
                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                Text(
                                    text = "Page ${index + 1} of ${pages.size}",
                                    style = MaterialTheme.typography.labelMedium,
                                    fontWeight = FontWeight.SemiBold,
                                    color = MaterialTheme.colorScheme.onSurfaceVariant
                                )
                                Card(elevation = CardDefaults.cardElevation(defaultElevation = 3.dp)) {
                                    Image(
                                        bitmap = bmp.asImageBitmap(),
                                        contentDescription = "PDF page ${index + 1} of ${pages.size}",
                                        contentScale = ContentScale.FillWidth,
                                        modifier = Modifier.fillMaxWidth()
                                    )
                                }
                            }
                        }
                    }
                }
                HorizontalDivider()
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .padding(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    OutlinedButton(
                        onClick = onSavePdf,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("pdf_preview_save_btn")
                    ) {
                        Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Save", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    OutlinedButton(
                        onClick = onOpenExternal,
                        modifier = Modifier
                            .weight(0.95f)
                            .minimumInteractiveComponentSize()
                            .testTag("pdf_preview_open_btn")
                    ) {
                        Icon(Icons.AutoMirrored.Filled.OpenInNew, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Open", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Button(
                        onClick = onSharePdf,
                        modifier = Modifier
                            .weight(1f)
                            .minimumInteractiveComponentSize()
                            .testTag("pdf_preview_share_btn")
                    ) {
                        Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(4.dp))
                        Text("Share", maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                }
            }
        }
    }
}

@Composable
fun AppFlyerActionCard(
    paymentConfig: SubscriptionPaymentConfig = SubscriptionPaymentConfig(),
    testTagPrefix: String = "flyer",
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var isGenerating by remember { mutableStateOf(false) }
    var flyerPdfFile by remember { mutableStateOf<File?>(null) }
    var showPreview by remember { mutableStateOf(false) }

    fun generateAsync(onReady: (File) -> Unit) {
        if (isGenerating) return
        scope.launch {
            isGenerating = true
            val file = withContext(Dispatchers.IO) {
                runCatching { FlyerPdfGenerator.generateFlyerPdf(context, paymentConfig) }.getOrNull()
            }
            isGenerating = false
            if (file != null) {
                flyerPdfFile = file
                onReady(file)
            } else {
                Toast.makeText(context, "Could not generate flyer PDF.", Toast.LENGTH_SHORT).show()
            }
        }
    }

    Card(
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = MaterialTheme.colorScheme.surface),
        border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.35f)),
        modifier = modifier
            .fillMaxWidth()
            .testTag("${testTagPrefix}_card")
    ) {
        Column(
            modifier = Modifier.padding(16.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                Surface(
                    shape = RoundedCornerShape(12.dp),
                    color = MaterialTheme.colorScheme.secondaryContainer,
                    modifier = Modifier.size(44.dp)
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(
                            imageVector = Icons.Default.Description,
                            contentDescription = null,
                            tint = MaterialTheme.colorScheme.onSecondaryContainer
                        )
                    }
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = "Two-Face App Flyer & Quick Guide (PDF)",
                        style = MaterialTheme.typography.titleSmall,
                        fontWeight = FontWeight.Bold
                    )
                    Text(
                        text = "Front & Back A4 • All 25 Verticals • Quick App Guide • WhatsApp ${FlyerPdfGenerator.FLYER_WHATSAPP_NUMBER} • Call ${FlyerPdfGenerator.FLYER_CALL_NUMBER}",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }

            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                Button(
                    onClick = {
                        generateAsync { showPreview = true }
                    },
                    enabled = !isGenerating,
                    modifier = Modifier
                        .weight(1.25f)
                        .minimumInteractiveComponentSize()
                        .testTag("${testTagPrefix}_preview_btn")
                ) {
                    Icon(Icons.Default.Preview, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Preview", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        generateAsync { file ->
                            val started = QuotationPdfPrintService.printPdfFile(
                                context = context,
                                pdfFile = file,
                                jobTitle = "Quote Ridge Two-Face Flyer"
                            )
                            if (!started) {
                                Toast.makeText(context, "Print service unavailable.", Toast.LENGTH_SHORT).show()
                            }
                        }
                    },
                    enabled = !isGenerating,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("${testTagPrefix}_print_btn")
                ) {
                    Icon(Icons.Default.Print, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Print", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        generateAsync { file ->
                            scope.launch {
                                val res = withContext(Dispatchers.IO) {
                                    QuotePdfGenerator.saveExportToDevicePublicFolder(
                                        context = context,
                                        sourceFile = file,
                                        displayFileName = "Quote_Ridge_Two_Face_Flyer.pdf",
                                        mimeType = "application/pdf"
                                    )
                                }
                                val msg = res.getOrElse { it.message ?: "Save failed." }
                                Toast.makeText(context, msg, Toast.LENGTH_LONG).show()
                            }
                        }
                    },
                    enabled = !isGenerating,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("${testTagPrefix}_save_btn")
                ) {
                    Icon(Icons.Default.Download, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Save", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
                OutlinedButton(
                    onClick = {
                        generateAsync { file ->
                            val shareIntent = QuotePdfGenerator.createShareIntent(
                                context = context,
                                pdfFile = file,
                                quoteTitle = "Quote Ridge Two-Face Flyer (25 Verticals)"
                            )
                            context.startActivity(Intent.createChooser(shareIntent, "Share Quote Ridge Flyer PDF"))
                        }
                    },
                    enabled = !isGenerating,
                    modifier = Modifier
                        .weight(1f)
                        .minimumInteractiveComponentSize()
                        .testTag("${testTagPrefix}_share_btn")
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(4.dp))
                    Text("Share", maxLines = 1, overflow = TextOverflow.Ellipsis)
                }
            }
        }
    }

    val activeFlyer = flyerPdfFile
    if (showPreview && activeFlyer != null) {
        PdfPreviewDialog(
            pdfFile = activeFlyer,
            title = "Quote Ridge Flyer (Front & Back)",
            onDismiss = { showPreview = false },
            onSavePdf = {
                scope.launch {
                    val res = withContext(Dispatchers.IO) {
                        QuotePdfGenerator.saveExportToDevicePublicFolder(
                            context = context,
                            sourceFile = activeFlyer,
                            displayFileName = "Quote_Ridge_Two_Face_Flyer.pdf",
                            mimeType = "application/pdf"
                        )
                    }
                    Toast.makeText(context, res.getOrElse { it.message ?: "Save failed." }, Toast.LENGTH_LONG).show()
                }
            },
            onSharePdf = {
                val shareIntent = QuotePdfGenerator.createShareIntent(
                    context = context,
                    pdfFile = activeFlyer,
                    quoteTitle = "Quote Ridge Two-Face Flyer (25 Verticals)"
                )
                context.startActivity(Intent.createChooser(shareIntent, "Share Quote Ridge Flyer PDF"))
            },
            onOpenExternal = {
                runCatching {
                    context.startActivity(QuotePdfGenerator.createViewIntent(context, activeFlyer))
                }.onFailure {
                    Toast.makeText(context, "No external PDF viewer installed.", Toast.LENGTH_SHORT).show()
                }
            },
            onPrintPdf = {
                val started = QuotationPdfPrintService.printPdfFile(
                    context = context,
                    pdfFile = activeFlyer,
                    jobTitle = "Quote Ridge Two-Face Flyer"
                )
                if (!started) {
                    Toast.makeText(context, "Print service unavailable.", Toast.LENGTH_SHORT).show()
                }
            }
        )
    }
}

