package com.rishavg.documentstudio

import android.content.Context
import android.graphics.Bitmap
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import com.tom_roush.pdfbox.android.PDFBoxResourceLoader
import com.tom_roush.pdfbox.io.MemoryUsageSetting
import com.tom_roush.pdfbox.multipdf.PDFMergerUtility
import java.io.File
import java.io.FileInputStream
import java.io.IOException

/**
 * Local-only PDF operations. Inputs are copied into the app cache before processing so
 * document-provider streams are never held open while PDFBox works.
 */
object PdfTools {
    fun getPageCount(context: Context, uri: Uri): Int {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IOException("Could not open this PDF.")
        descriptor.use { pfd -> PdfRenderer(pfd).use { renderer -> return renderer.pageCount } }
    }

    fun renderPage(context: Context, uri: Uri, pageIndex: Int, maxWidth: Int = 1400): Bitmap {
        val descriptor = context.contentResolver.openFileDescriptor(uri, "r")
            ?: throw IOException("Could not open this PDF.")
        descriptor.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                if (pageIndex !in 0 until renderer.pageCount) throw IOException("Page does not exist.")
                renderer.openPage(pageIndex).use { page ->
                    val scale = minOf(2f, maxWidth.toFloat() / page.width.toFloat())
                    val width = (page.width * scale).toInt().coerceAtLeast(1)
                    val height = (page.height * scale).toInt().coerceAtLeast(1)
                    val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                    bitmap.eraseColor(android.graphics.Color.WHITE)
                    page.render(bitmap, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                    return bitmap
                }
            }
        }
    }

    fun mergePdfs(context: Context, sources: List<Uri>, destination: Uri): Long {
        if (sources.size < 2) throw IOException("Choose at least two PDF files to merge.")
        PDFBoxResourceLoader.init(context.applicationContext)

        val workDir = File(context.cacheDir, "pdf-merge-${System.nanoTime()}")
        if (!workDir.mkdirs()) throw IOException("Could not prepare temporary storage.")
        try {
            val inputFiles = sources.mapIndexed { index, uri ->
                val file = File(workDir, "source-${index + 1}.pdf")
                context.contentResolver.openInputStream(uri)?.use { input ->
                    file.outputStream().use { output -> input.copyTo(output) }
                } ?: throw IOException("Could not read PDF ${index + 1}.")
                if (file.length() < 8L || !hasPdfHeader(file)) {
                    throw IOException("File ${index + 1} is not a valid PDF.")
                }
                file
            }

            val merged = File(workDir, "merged.pdf")
            val merger = PDFMergerUtility()
            inputFiles.forEach(merger::addSource)
            merger.destinationFileName = merged.absolutePath
            merger.mergeDocuments(MemoryUsageSetting.setupMixed(16L * 1024 * 1024).setTempDir(workDir))

            if (!merged.isFile || merged.length() < 8L || !hasPdfHeader(merged)) {
                throw IOException("The PDF engine did not produce a valid output.")
            }

            val outputStream = context.contentResolver.openOutputStream(destination, "wt")
                ?: throw IOException("Could not open the selected save location.")
            outputStream.use { output ->
                FileInputStream(merged).use { input ->
                    if (input.copyTo(output) <= 0L) throw IOException("No PDF data was saved.")
                }
                output.flush()
            }
            val savedLength = context.contentResolver.openAssetFileDescriptor(destination, "r")
                ?.use { it.length } ?: -1L
            if (savedLength == 0L || (savedLength > 0L && savedLength != merged.length())) {
                throw IOException("The saved file size does not match the merged PDF. Try another save location.")
            }
            return merged.length()
        } finally {
            workDir.deleteRecursively()
        }
    }

    private fun hasPdfHeader(file: File): Boolean =
        FileInputStream(file).use { input ->
            val header = ByteArray(5)
            input.read(header) == 5 && String(header, Charsets.US_ASCII) == "%PDF-"
        }
}
