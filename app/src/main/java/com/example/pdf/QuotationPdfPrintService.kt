// AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
package com.example.pdf

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
import android.graphics.pdf.PdfRenderer
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import com.example.data.local.AppDatabase
import com.example.data.local.QuotationWithDetails
import com.example.data.local.UserSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * Service bridging local Room database quotation records to branded PDF generation
 * and Android's native PrintManager spooler ("Save as PDF" or physical printing).
 */
object QuotationPdfPrintService {

    suspend fun generatePdfFromRoom(
        context: Context,
        quotationId: Long,
        activeSession: UserSession?,
        pdfStyle: PdfStylePreset = PdfStylePreset.CLASSIC_SLATE
    ): File? = withContext(Dispatchers.IO) {
        val dao = AppDatabase.getInstance(context).quotationDao()
        val details = dao.getQuotationByIdOnce(quotationId) ?: return@withContext null
        QuotePdfGenerator.generatePdf(context, details, activeSession, pdfStyle)
    }

    fun printEstimateFromRoom(
        context: Context,
        quotationId: Long,
        activeSession: UserSession?,
        fallbackTitle: String = "Quote Ridge Estimate",
        pdfStyle: PdfStylePreset = PdfStylePreset.CLASSIC_SLATE
    ): Boolean {
        val activity = context.findActivity() ?: return false
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val jobName = "$fallbackTitle Estimate".replace(Regex("[^A-Za-z0-9 _-]"), "_")
        val adapter = RoomQuotationPrintAdapter(
            appContext = activity.applicationContext,
            quotationId = quotationId,
            activeSession = activeSession,
            pdfStyle = pdfStyle
        )
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attributes)
        return true
    }

    fun printPdfFile(
        context: Context,
        pdfFile: File,
        jobTitle: String
    ): Boolean {
        if (!pdfFile.exists()) return false
        val activity = context.findActivity() ?: return false
        val printManager = activity.getSystemService(Context.PRINT_SERVICE) as? PrintManager ?: return false
        val jobName = jobTitle.replace(Regex("[^A-Za-z0-9 _-]"), "_").ifBlank { "Quote_Ridge_Document" }
        val adapter = FilePrintDocumentAdapter(pdfFile = pdfFile, safeJobTitle = "$jobName.pdf")
        val attributes = PrintAttributes.Builder()
            .setMediaSize(PrintAttributes.MediaSize.ISO_A4)
            .setMinMargins(PrintAttributes.Margins.NO_MARGINS)
            .build()
        printManager.print(jobName, adapter, attributes)
        return true
    }

    private tailrec fun Context.findActivity(): Activity? = when (this) {
        is Activity -> this
        is ContextWrapper -> baseContext.findActivity()
        else -> null
    }

    private class FilePrintDocumentAdapter(
        private val pdfFile: File,
        private val safeJobTitle: String
    ) : PrintDocumentAdapter() {
        private var pageCount: Int = 1

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal.isCanceled) {
                callback.onLayoutCancelled()
                return
            }
            pageCount = try {
                ParcelFileDescriptor.open(pdfFile, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer -> renderer.pageCount.coerceAtLeast(1) }
                }
            } catch (_: Exception) {
                1
            }
            val docInfo = PrintDocumentInfo.Builder(safeJobTitle)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(pageCount)
                .build()
            callback.onLayoutFinished(docInfo, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal,
            callback: WriteResultCallback
        ) {
            if (cancellationSignal.isCanceled) {
                callback.onWriteCancelled()
                return
            }
            try {
                FileInputStream(pdfFile).use { input ->
                    FileOutputStream(destination.fileDescriptor).use { output ->
                        val buffer = ByteArray(8192)
                        var bytesRead: Int
                        while (input.read(buffer).also { bytesRead = it } >= 0) {
                            if (cancellationSignal.isCanceled) {
                                callback.onWriteCancelled()
                                return
                            }
                            output.write(buffer, 0, bytesRead)
                        }
                        output.flush()
                    }
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message ?: "Failed writing PDF stream.")
            }
        }
    }

    private class RoomQuotationPrintAdapter(
        private val appContext: Context,
        private val quotationId: Long,
        private val activeSession: UserSession?,
        private val pdfStyle: PdfStylePreset = PdfStylePreset.CLASSIC_SLATE
    ) : PrintDocumentAdapter() {

        private var layoutJob: Job? = null
        private var writeJob: Job? = null
        private var cachedPdfFile: File? = null
        private var pageCount: Int = 1

        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            cancellationSignal: CancellationSignal,
            callback: LayoutResultCallback,
            extras: Bundle?
        ) {
            if (cancellationSignal.isCanceled) {
                callback.onLayoutCancelled()
                return
            }

            layoutJob?.cancel()
            layoutJob = CoroutineScope(Dispatchers.IO).launch {
                try {
                    val dao = AppDatabase.getInstance(appContext).quotationDao()
                    val details: QuotationWithDetails? = dao.getQuotationByIdOnce(quotationId)
                    if (details == null) {
                        withContext(Dispatchers.Main) {
                            callback.onLayoutFailed("Quotation #$quotationId not found in local database.")
                        }
                        return@launch
                    }

                    val pdfFile = QuotePdfGenerator.generatePdf(appContext, details, activeSession, pdfStyle)
                    cachedPdfFile = pdfFile
                    pageCount = countPdfPages(pdfFile).coerceAtLeast(1)

                    if (cancellationSignal.isCanceled) {
                        withContext(Dispatchers.Main) { callback.onLayoutCancelled() }
                        return@launch
                    }

                    val safeFileName = "${details.quotation.quoteNumber}_Estimate.pdf"
                    val docInfo = PrintDocumentInfo.Builder(safeFileName)
                        .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                        .setPageCount(pageCount)
                        .build()

                    withContext(Dispatchers.Main) {
                        callback.onLayoutFinished(docInfo, true)
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        callback.onLayoutFailed(e.message ?: "Failed to prepare branded quotation PDF.")
                    }
                }
            }
        }

        override fun onWrite(
            pages: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal,
            callback: WriteResultCallback
        ) {
            if (cancellationSignal.isCanceled) {
                callback.onWriteCancelled()
                return
            }

            writeJob?.cancel()
            writeJob = CoroutineScope(Dispatchers.IO).launch {
                try {
                    val file = cachedPdfFile ?: generatePdfFromRoom(appContext, quotationId, activeSession, pdfStyle)
                    if (file == null || !file.exists()) {
                        withContext(Dispatchers.Main) {
                            callback.onWriteFailed("PDF file missing.")
                        }
                        return@launch
                    }

                    FileInputStream(file).use { input ->
                        FileOutputStream(destination.fileDescriptor).use { output ->
                            val buffer = ByteArray(8192)
                            var bytesRead: Int
                            while (input.read(buffer).also { bytesRead = it } >= 0) {
                                if (cancellationSignal.isCanceled) {
                                    withContext(Dispatchers.Main) { callback.onWriteCancelled() }
                                    return@launch
                                }
                                output.write(buffer, 0, bytesRead)
                            }
                            output.flush()
                        }
                    }

                    withContext(Dispatchers.Main) {
                        callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
                    }
                } catch (e: Exception) {
                    withContext(Dispatchers.Main) {
                        callback.onWriteFailed(e.message ?: "Failed writing PDF stream.")
                    }
                }
            }
        }

        override fun onFinish() {
            layoutJob?.cancel()
            writeJob?.cancel()
        }

        private fun countPdfPages(file: File): Int {
            return try {
                ParcelFileDescriptor.open(file, ParcelFileDescriptor.MODE_READ_ONLY).use { pfd ->
                    PdfRenderer(pfd).use { renderer -> renderer.pageCount }
                }
            } catch (_: Exception) {
                1
            }
        }
    }
}
