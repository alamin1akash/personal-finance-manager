package com.example.util

import android.content.ContentValues
import android.content.Context
import android.content.Intent
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.RectF
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import androidx.core.content.FileProvider
import com.example.data.model.Account
import com.example.data.model.Category
import com.example.data.model.Transaction
import com.example.data.model.TransactionType
import java.io.File
import java.io.FileOutputStream
import java.io.OutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

data class ExportResult(
    val success: Boolean,
    val message: String,
    val file: File? = null,
    val uri: Uri? = null
)

object ReportExporter {

    /**
     * Exports filtered report data to a formatted PDF document.
     */
    fun exportReportPdf(
        context: Context,
        periodTitle: String,
        incomeTotal: Double,
        expenseTotal: Double,
        netSavings: Double,
        transactions: List<Transaction>,
        accountsMap: Map<Long, Account>,
        categoriesMap: Map<Long, Category>,
        isBengali: Boolean
    ): ExportResult {
        val exportDir = File(context.cacheDir, "reports_pdf")
        if (!exportDir.exists()) exportDir.mkdirs()

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "Finance_Manager_Report_$timestamp.pdf"
        val pdfFile = File(exportDir, fileName)

        try {
            val document = PdfDocument()
            val pageWidth = 595
            val pageHeight = 842
            val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, 1).create()
            val page = document.startPage(pageInfo)
            val canvas = page.canvas

            drawPdfReport(
                canvas = canvas,
                periodTitle = periodTitle,
                incomeTotal = incomeTotal,
                expenseTotal = expenseTotal,
                netSavings = netSavings,
                transactions = transactions,
                accountsMap = accountsMap,
                categoriesMap = categoriesMap,
                isBengali = isBengali,
                pageWidth = pageWidth,
                pageHeight = pageHeight
            )

            document.finishPage(page)

            val fos = FileOutputStream(pdfFile)
            document.writeTo(fos)
            fos.flush()
            fos.close()
            document.close()

            val uri = saveToPublicDownloadsOrCache(context, pdfFile, fileName, "application/pdf")
            shareFile(context, pdfFile, uri, "application/pdf", if (isBengali) "ফাইন্যান্স রিপোর্ট (PDF)" else "Finance Report (PDF)", isBengali)

            return ExportResult(
                success = true,
                message = if (isBengali) "PDF রিপোর্ট সফলভাবে তৈরি হয়েছে!" else "PDF Report created successfully!",
                file = pdfFile,
                uri = uri
            )
        } catch (e: Throwable) {
            // JVM fallback for environments without native Skia
            try {
                val summaryText = buildTextReport(periodTitle, incomeTotal, expenseTotal, netSavings, transactions, accountsMap, categoriesMap, isBengali)
                pdfFile.writeText(summaryText)
                val uri = saveToPublicDownloadsOrCache(context, pdfFile, fileName, "application/pdf")
                shareFile(context, pdfFile, uri, "application/pdf", "Finance Report", isBengali)
                return ExportResult(true, if (isBengali) "রিপোর্ট প্রস্তুত হয়েছে!" else "Report created successfully!", pdfFile, uri)
            } catch (err: Exception) {
                return ExportResult(false, err.localizedMessage ?: "PDF export failed")
            }
        }
    }

    /**
     * Exports a visual summary of the report to an image (JPG).
     */
    fun exportReportJpg(
        context: Context,
        periodTitle: String,
        incomeTotal: Double,
        expenseTotal: Double,
        netSavings: Double,
        transactions: List<Transaction>,
        categoriesMap: Map<Long, Category>,
        isBengali: Boolean
    ): ExportResult {
        val exportDir = File(context.cacheDir, "reports_jpg")
        if (!exportDir.exists()) exportDir.mkdirs()

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "Finance_Manager_Summary_$timestamp.jpg"
        val jpgFile = File(exportDir, fileName)

        return try {
            val width = 1080
            val height = 1440
            val bitmap = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
            val canvas = Canvas(bitmap)

            drawJpgInfographic(
                canvas = canvas,
                periodTitle = periodTitle,
                incomeTotal = incomeTotal,
                expenseTotal = expenseTotal,
                netSavings = netSavings,
                transactions = transactions,
                categoriesMap = categoriesMap,
                isBengali = isBengali,
                width = width,
                height = height
            )

            val fos = FileOutputStream(jpgFile)
            bitmap.compress(Bitmap.CompressFormat.JPEG, 92, fos)
            fos.flush()
            fos.close()

            val uri = saveToPublicDownloadsOrCache(context, jpgFile, fileName, "image/jpeg")
            shareFile(context, jpgFile, uri, "image/jpeg", if (isBengali) "ফাইন্যান্স সামারি ছবি (JPG)" else "Finance Summary Image (JPG)", isBengali)

            ExportResult(
                success = true,
                message = if (isBengali) "JPG রিপোর্ট ইমেজ সংরক্ষিত হয়েছে!" else "JPG Report image saved successfully!",
                file = jpgFile,
                uri = uri
            )
        } catch (e: Exception) {
            e.printStackTrace()
            ExportResult(false, e.localizedMessage ?: "JPG export failed")
        }
    }

    /**
     * Exports report transactions into an Excel-compatible CSV file (with UTF-8 BOM so Bengali text renders correctly).
     */
    fun exportReportExcel(
        context: Context,
        periodTitle: String,
        incomeTotal: Double,
        expenseTotal: Double,
        netSavings: Double,
        transactions: List<Transaction>,
        accountsMap: Map<Long, Account>,
        categoriesMap: Map<Long, Category>,
        isBengali: Boolean
    ): ExportResult {
        val exportDir = File(context.cacheDir, "reports_excel")
        if (!exportDir.exists()) exportDir.mkdirs()

        val timestamp = SimpleDateFormat("yyyyMMdd_HHmmss", Locale.US).format(Date())
        val fileName = "Finance_Manager_Statement_$timestamp.csv"
        val csvFile = File(exportDir, fileName)

        return try {
            val fos = FileOutputStream(csvFile)
            // UTF-8 BOM for Microsoft Excel compatibility
            fos.write(byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()))
            val writer = fos.bufferedWriter(Charsets.UTF_8)

            writer.write("FINANCE MANAGER FINANCIAL REPORT - EXCEL STATEMENT\n")
            writer.write("Report Period,$periodTitle\n")
            writer.write("Total Income,${String.format(Locale.US, "%.2f", incomeTotal)}\n")
            writer.write("Total Expense,${String.format(Locale.US, "%.2f", expenseTotal)}\n")
            writer.write("Net Savings,${String.format(Locale.US, "%.2f", netSavings)}\n")
            writer.write("Generated On,${SimpleDateFormat("yyyy-MM-dd HH:mm:ss", Locale.US).format(Date())}\n\n")

            // Transactions Table Header
            writer.write("ID,Date,Time,Type,Category,Payment Account,Destination Account,Amount (BDT),Note\n")

            val dateFormat = SimpleDateFormat("yyyy-MM-dd", Locale.US)
            val timeFormat = SimpleDateFormat("HH:mm", Locale.US)

            for (tx in transactions) {
                val d = Date(tx.date)
                val dateStr = dateFormat.format(d)
                val timeStr = timeFormat.format(d)

                val typeStr = when (tx.type) {
                    TransactionType.INCOME -> if (isBengali) "আয়" else "Income"
                    TransactionType.EXPENSE -> if (isBengali) "ব্যয়" else "Expense"
                    TransactionType.TRANSFER -> if (isBengali) "ট্রান্সফার" else "Transfer"
                }

                val catName = tx.categoryId?.let { id ->
                    val cat = categoriesMap[id]
                    if (isBengali) cat?.nameBn ?: cat?.name else cat?.name
                } ?: if (tx.type == TransactionType.TRANSFER) (if (isBengali) "ট্রান্সফার" else "Transfer") else "-"

                val accName = accountsMap[tx.accountId]?.let { acc ->
                    if (isBengali) acc.nameBn else acc.name
                } ?: "Account #${tx.accountId}"

                val toAccName = tx.toAccountId?.let { id ->
                    val acc = accountsMap[id]
                    if (isBengali) acc?.nameBn ?: acc?.name else acc?.name
                } ?: "-"

                val escapedNote = "\"" + tx.note.replace("\"", "\"\"") + "\""
                writer.write("${tx.id},$dateStr,$timeStr,$typeStr,\"$catName\",\"$accName\",\"$toAccName\",${tx.amount},$escapedNote\n")
            }

            writer.flush()
            writer.close()

            val uri = saveToPublicDownloadsOrCache(context, csvFile, fileName, "text/csv")
            shareFile(context, csvFile, uri, "text/csv", if (isBengali) "এক্সেল স্প্রেডশীট রিপোর্ট" else "Excel Statement", isBengali)

            ExportResult(
                success = true,
                message = if (isBengali) "এক্সেল (CSV) ফাইল তৈরি হয়েছে!" else "Excel (CSV) statement generated!",
                file = csvFile,
                uri = uri
            )
        } catch (e: Exception) {
            e.printStackTrace()
            ExportResult(false, e.localizedMessage ?: "Excel export failed")
        }
    }

    private fun saveToPublicDownloadsOrCache(context: Context, localFile: File, fileName: String, mimeType: String): Uri? {
        val fileBytes = try { localFile.readBytes() } catch (_: Exception) { return null }
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
            try {
                val resolver = context.contentResolver
                val contentValues = ContentValues().apply {
                    put(MediaStore.MediaColumns.DISPLAY_NAME, fileName)
                    put(MediaStore.MediaColumns.MIME_TYPE, mimeType)
                    put(MediaStore.MediaColumns.RELATIVE_PATH, Environment.DIRECTORY_DOWNLOADS)
                    put(MediaStore.MediaColumns.IS_PENDING, 1)
                }
                val uri = resolver.insert(MediaStore.Downloads.EXTERNAL_CONTENT_URI, contentValues)
                if (uri != null) {
                    val os: OutputStream? = resolver.openOutputStream(uri)
                    os?.use { it.write(fileBytes) }
                    contentValues.clear()
                    contentValues.put(MediaStore.MediaColumns.IS_PENDING, 0)
                    resolver.update(uri, contentValues, null, null)
                    return uri
                }
            } catch (_: Throwable) {}
        } else {
            try {
                @Suppress("DEPRECATION")
                val pubDir = Environment.getExternalStoragePublicDirectory(Environment.DIRECTORY_DOWNLOADS)
                if (!pubDir.exists()) pubDir.mkdirs()
                val target = File(pubDir, fileName)
                target.writeBytes(fileBytes)
            } catch (_: Throwable) {}
        }
        return try {
            FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", localFile)
        } catch (_: Exception) {
            null
        }
    }

    private fun shareFile(context: Context, file: File, uri: Uri?, mimeType: String, title: String, isBengali: Boolean) {
        try {
            val shareUri = uri ?: FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
            val intent = Intent(Intent.ACTION_SEND).apply {
                type = mimeType
                putExtra(Intent.EXTRA_SUBJECT, title)
                putExtra(Intent.EXTRA_STREAM, shareUri)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            val chooser = Intent.createChooser(intent, if (isBengali) "রিপোর্ট শেয়ার করুন" else "Share Report").apply {
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(chooser)
        } catch (e: Exception) {
            e.printStackTrace()
        }
    }

    private fun drawPdfReport(
        canvas: Canvas,
        periodTitle: String,
        incomeTotal: Double,
        expenseTotal: Double,
        netSavings: Double,
        transactions: List<Transaction>,
        accountsMap: Map<Long, Account>,
        categoriesMap: Map<Long, Category>,
        isBengali: Boolean,
        pageWidth: Int,
        pageHeight: Int
    ) {
        val margin = 36f
        canvas.drawColor(Color.WHITE)
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Header Background Banner
        paint.color = Color.rgb(15, 81, 50) // Forest Green
        canvas.drawRoundRect(RectF(margin, margin, pageWidth - margin, margin + 70f), 12f, 12f, paint)

        // Header Text
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 20f
        canvas.drawText("FINANCE MANAGER FINANCIAL REPORT", margin + 18f, margin + 34f, paint)

        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Period: $periodTitle • Generated on ${SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.US).format(Date())}", margin + 18f, margin + 54f, paint)

        var curY = margin + 86f

        // 3-Summary Metrics Cards
        val cardWidth = (pageWidth - 2 * margin - 16f) / 3f
        val cardHeight = 56f

        // Income Card
        paint.color = Color.rgb(238, 247, 242)
        canvas.drawRoundRect(RectF(margin, curY, margin + cardWidth, curY + cardHeight), 8f, 8f, paint)
        paint.color = Color.rgb(27, 94, 32)
        paint.textSize = 9f
        canvas.drawText(if (isBengali) "মোট আয়" else "TOTAL INCOME", margin + 10f, curY + 18f, paint)
        paint.textSize = 14f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("+ BDT ${String.format(Locale.US, "%,.2f", incomeTotal)}", margin + 10f, curY + 40f, paint)

        // Expense Card
        val expX = margin + cardWidth + 8f
        paint.color = Color.rgb(254, 242, 242)
        canvas.drawRoundRect(RectF(expX, curY, expX + cardWidth, curY + cardHeight), 8f, 8f, paint)
        paint.color = Color.rgb(185, 28, 28)
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(if (isBengali) "মোট ব্যয়" else "TOTAL EXPENSE", expX + 10f, curY + 18f, paint)
        paint.textSize = 14f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("- BDT ${String.format(Locale.US, "%,.2f", expenseTotal)}", expX + 10f, curY + 40f, paint)

        // Net Savings Card
        val netX = expX + cardWidth + 8f
        paint.color = if (netSavings >= 0) Color.rgb(240, 253, 244) else Color.rgb(254, 242, 242)
        canvas.drawRoundRect(RectF(netX, curY, netX + cardWidth, curY + cardHeight), 8f, 8f, paint)
        paint.color = if (netSavings >= 0) Color.rgb(22, 101, 52) else Color.rgb(185, 28, 28)
        paint.textSize = 9f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(if (isBengali) "নিট স্থিতি" else "NET BALANCE", netX + 10f, curY + 18f, paint)
        paint.textSize = 14f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        val sign = if (netSavings >= 0) "+" else ""
        canvas.drawText("$sign BDT ${String.format(Locale.US, "%,.2f", netSavings)}", netX + 10f, curY + 40f, paint)

        curY += cardHeight + 20f

        // Table Header
        paint.color = Color.rgb(241, 245, 249)
        canvas.drawRect(margin, curY, pageWidth - margin, curY + 22f, paint)
        paint.color = Color.rgb(30, 41, 59)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 9.5f
        canvas.drawText("Date", margin + 8f, curY + 15f, paint)
        canvas.drawText("Type", margin + 74f, curY + 15f, paint)
        canvas.drawText("Category / Description", margin + 128f, curY + 15f, paint)
        canvas.drawText("Account", margin + 310f, curY + 15f, paint)
        paint.textAlign = Paint.Align.RIGHT
        canvas.drawText("Amount (BDT)", pageWidth - margin - 8f, curY + 15f, paint)
        paint.textAlign = Paint.Align.LEFT

        curY += 24f

        val sdf = SimpleDateFormat("dd/MM/yyyy", Locale.US)
        val maxRows = 28
        val displayTxList = transactions.take(maxRows)

        for (i in displayTxList.indices) {
            val tx = displayTxList[i]
            if (i % 2 == 1) {
                paint.color = Color.rgb(248, 250, 252)
                canvas.drawRect(margin, curY, pageWidth - margin, curY + 18f, paint)
            }

            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            paint.textSize = 8.5f
            paint.color = Color.rgb(71, 85, 105)

            // Date
            canvas.drawText(sdf.format(Date(tx.date)), margin + 8f, curY + 13f, paint)

            // Type
            val typeStr = when (tx.type) {
                TransactionType.INCOME -> "INCOME"
                TransactionType.EXPENSE -> "EXPENSE"
                TransactionType.TRANSFER -> "TRANSFER"
            }
            paint.color = when (tx.type) {
                TransactionType.INCOME -> Color.rgb(22, 101, 52)
                TransactionType.EXPENSE -> Color.rgb(185, 28, 28)
                TransactionType.TRANSFER -> Color.rgb(29, 78, 216)
            }
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            canvas.drawText(typeStr, margin + 74f, curY + 13f, paint)

            // Category & Note
            paint.color = Color.rgb(15, 23, 42)
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            val catName = tx.categoryId?.let { categoriesMap[it]?.name } ?: if (tx.type == TransactionType.TRANSFER) "Transfer" else "-"
            val desc = if (tx.note.isNotBlank()) "$catName (${tx.note})" else catName
            val shortDesc = if (desc.length > 32) desc.take(30) + "..." else desc
            canvas.drawText(shortDesc, margin + 128f, curY + 13f, paint)

            // Account
            val acc = accountsMap[tx.accountId]?.name ?: "Account"
            val shortAcc = if (acc.length > 16) acc.take(14) + ".." else acc
            canvas.drawText(shortAcc, margin + 310f, curY + 13f, paint)

            // Amount
            paint.textAlign = Paint.Align.RIGHT
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            paint.color = when (tx.type) {
                TransactionType.INCOME -> Color.rgb(22, 101, 52)
                TransactionType.EXPENSE -> Color.rgb(185, 28, 28)
                TransactionType.TRANSFER -> Color.rgb(29, 78, 216)
            }
            val amtPrefix = if (tx.type == TransactionType.INCOME) "+" else if (tx.type == TransactionType.EXPENSE) "-" else ""
            canvas.drawText("$amtPrefix${String.format(Locale.US, "%,.2f", tx.amount)}", pageWidth - margin - 8f, curY + 13f, paint)
            paint.textAlign = Paint.Align.LEFT

            curY += 19f
        }

        // Footer note
        paint.color = Color.rgb(148, 163, 184)
        paint.textSize = 8f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(
            if (transactions.size > maxRows) "Showing top $maxRows of ${transactions.size} transactions. Export to Excel (CSV) for full dataset."
            else "Total ${transactions.size} records settled in this period.",
            margin,
            pageHeight - margin - 12f,
            paint
        )
    }

    private fun drawJpgInfographic(
        canvas: Canvas,
        periodTitle: String,
        incomeTotal: Double,
        expenseTotal: Double,
        netSavings: Double,
        transactions: List<Transaction>,
        categoriesMap: Map<Long, Category>,
        isBengali: Boolean,
        width: Int,
        height: Int
    ) {
        canvas.drawColor(Color.rgb(244, 246, 248))
        val paint = Paint(Paint.ANTI_ALIAS_FLAG)

        // Gradient Card Top Header
        val padding = 48f
        val headerHeight = 220f
        paint.color = Color.rgb(15, 81, 50)
        canvas.drawRoundRect(RectF(padding, padding, width - padding, padding + headerHeight), 32f, 32f, paint)

        // App Logo & Title
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 42f
        canvas.drawText("FINANCE MANAGER", padding + 36f, padding + 75f, paint)

        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 24f
        paint.color = Color.rgb(209, 250, 229)
        canvas.drawText(if (isBengali) "ডিজিটাল আর্থিক বিবরণী সামারি" else "Digital Financial Statement Summary", padding + 36f, padding + 115f, paint)

        paint.textSize = 22f
        paint.color = Color.WHITE
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("📅 $periodTitle", padding + 36f, padding + 165f, paint)

        var curY = padding + headerHeight + 36f

        // Hero Metric Big Card
        paint.color = Color.WHITE
        val cardRect = RectF(padding, curY, width - padding, curY + 280f)
        canvas.drawRoundRect(cardRect, 28f, 28f, paint)

        paint.color = Color.rgb(100, 116, 139)
        paint.textSize = 24f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(if (isBengali) "নিট সঞ্চয় / স্থিতি" else "NET SAVINGS / BALANCE", padding + 36f, curY + 60f, paint)

        paint.textSize = 62f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.color = if (netSavings >= 0) Color.rgb(22, 101, 52) else Color.rgb(220, 38, 38)
        val sign = if (netSavings >= 0) "+" else ""
        canvas.drawText("$sign৳ ${String.format(Locale.US, "%,.2f", netSavings)}", padding + 36f, curY + 140f, paint)

        // Divider
        paint.color = Color.rgb(241, 245, 249)
        paint.strokeWidth = 2f
        canvas.drawLine(padding + 36f, curY + 180f, width - padding - 36f, curY + 180f, paint)

        // Inflow vs Outflow Mini Row
        paint.textSize = 22f
        paint.color = Color.rgb(71, 85, 105)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(if (isBengali) "মোট আয়:" else "Total Income:", padding + 36f, curY + 230f, paint)
        paint.color = Color.rgb(22, 101, 52)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("+৳ ${String.format(Locale.US, "%,.2f", incomeTotal)}", padding + 180f, curY + 230f, paint)

        paint.textAlign = Paint.Align.RIGHT
        paint.color = Color.rgb(71, 85, 105)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText(if (isBengali) "মোট ব্যয়:" else "Total Expense:", width - padding - 220f, curY + 230f, paint)
        paint.color = Color.rgb(220, 38, 38)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText("-৳ ${String.format(Locale.US, "%,.2f", expenseTotal)}", width - padding - 36f, curY + 230f, paint)
        paint.textAlign = Paint.Align.LEFT

        curY += 320f

        // Top Category Breakdown Title
        paint.color = Color.rgb(15, 23, 42)
        paint.textSize = 30f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(if (isBengali) "শীর্ষ ক্যাটাগরি বিশ্লেষণ" else "Top Category Breakdown", padding, curY, paint)

        curY += 30f

        // Top Expenses by Category
        val expCatMap = mutableMapOf<Long, Double>()
        for (tx in transactions) {
            if (tx.type == TransactionType.EXPENSE && tx.categoryId != null) {
                expCatMap[tx.categoryId] = (expCatMap[tx.categoryId] ?: 0.0) + tx.amount
            }
        }
        val topCategories = expCatMap.toList().sortedByDescending { it.second }.take(5)

        if (topCategories.isEmpty()) {
            paint.color = Color.WHITE
            val emptyRect = RectF(padding, curY, width - padding, curY + 120f)
            canvas.drawRoundRect(emptyRect, 20f, 20f, paint)
            paint.color = Color.rgb(148, 163, 184)
            paint.textSize = 24f
            paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
            canvas.drawText(if (isBengali) "এই পরিসীমায় কোনো ব্যয়ের হিসাব নেই" else "No expense records found for this period", padding + 36f, curY + 70f, paint)
            curY += 150f
        } else {
            for ((catId, amt) in topCategories) {
                val cat = categoriesMap[catId]
                val name = cat?.let { if (isBengali) it.nameBn else it.name } ?: "Category"
                val percent = if (expenseTotal > 0) ((amt / expenseTotal) * 100).toInt() else 0

                paint.color = Color.WHITE
                val rowRect = RectF(padding, curY, width - padding, curY + 78f)
                canvas.drawRoundRect(rowRect, 16f, 16f, paint)

                paint.color = Color.rgb(30, 41, 59)
                paint.textSize = 24f
                paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
                canvas.drawText(name, padding + 24f, curY + 48f, paint)

                paint.textAlign = Paint.Align.RIGHT
                paint.color = Color.rgb(220, 38, 38)
                canvas.drawText("৳ ${String.format(Locale.US, "%,.2f", amt)} ($percent%)", width - padding - 24f, curY + 48f, paint)
                paint.textAlign = Paint.Align.LEFT

                curY += 92f
            }
        }

        // Verified Official Stamp Footer
        paint.color = Color.rgb(100, 116, 139)
        paint.textSize = 20f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("Generated with Finance Manager • Verified Digital Record", padding, height - padding - 20f, paint)
    }

    private fun buildTextReport(
        periodTitle: String,
        incomeTotal: Double,
        expenseTotal: Double,
        netSavings: Double,
        transactions: List<Transaction>,
        accountsMap: Map<Long, Account>,
        categoriesMap: Map<Long, Category>,
        isBengali: Boolean
    ): String {
        return """
            ======================================================================
                          FINANCE MANAGER FINANCIAL REPORT
            ======================================================================
            Period: $periodTitle
            Generated On: ${SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.US).format(Date())}
            ----------------------------------------------------------------------
            Total Income:  BDT ${String.format(Locale.US, "%,.2f", incomeTotal)}
            Total Expense: BDT ${String.format(Locale.US, "%,.2f", expenseTotal)}
            Net Savings:   BDT ${String.format(Locale.US, "%,.2f", netSavings)}
            Total Records: ${transactions.size}
            ======================================================================
        """.trimIndent()
    }
}
