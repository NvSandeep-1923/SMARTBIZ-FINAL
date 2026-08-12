package com.smartbiz.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.smartbiz.app.data.model.CustomerFinanceSummary
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object CustomerStatementPdfGenerator {

    fun generateAndOpenStatement(context: Context, summary: CustomerFinanceSummary): File? {
        try {
            val pdfDocument = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 page size in points
            val page = pdfDocument.startPage(pageInfo)
            val canvas = page.canvas

            val titlePaint = Paint().apply {
                color = Color.parseColor("#0F4C81")
                textSize = 20f
                isFakeBoldText = true
            }

            val textPaint = Paint().apply {
                color = Color.DKGRAY
                textSize = 12f
            }

            val boldPaint = Paint().apply {
                color = Color.BLACK
                textSize = 12f
                isFakeBoldText = true
            }

            val linePaint = Paint().apply {
                color = Color.LTGRAY
                strokeWidth = 1f
            }

            var y = 40f

            // Header Title
            canvas.drawText("SMARTBIZ RETAIL - CUSTOMER STATEMENT", 40f, y, titlePaint)
            y += 25f

            val dateStr = SimpleDateFormat("dd MMM yyyy", Locale.getDefault()).format(Date())
            canvas.drawText("Generated Date: $dateStr", 40f, y, textPaint)
            y += 20f

            canvas.drawLine(40f, y, 555f, y, linePaint)
            y += 25f

            // Customer Info Box
            val cust = summary.customer
            canvas.drawText("Customer Name: ${cust.name}", 40f, y, boldPaint)
            y += 18f
            canvas.drawText("Customer ID: ${cust.id.take(8).uppercase()}", 40f, y, textPaint)
            y += 18f
            canvas.drawText("Phone: ${cust.phone ?: "N/A"} | Email: ${cust.email ?: "N/A"}", 40f, y, textPaint)
            y += 25f

            // Financial Summary Card
            val risk = summary.riskMetrics
            val riskColor = when (risk.riskLevel.name) {
                "LOW" -> Color.parseColor("#2E7D32")
                "MODERATE" -> Color.parseColor("#E65100")
                else -> Color.parseColor("#C62828")
            }

            val riskPaint = Paint().apply {
                color = riskColor
                textSize = 12f
                isFakeBoldText = true
            }

            canvas.drawText("Credit Score: ${risk.creditScore}/100", 40f, y, boldPaint)
            canvas.drawText("Risk Level: ${risk.riskLevel.name} RISK", 250f, y, riskPaint)
            y += 20f
            canvas.drawText("Total Purchases: ₹${String.format("%.2f", summary.totalPurchasesAmount)}", 40f, y, textPaint)
            canvas.drawText("Total Paid: ₹${String.format("%.2f", summary.totalPaidAmount)}", 250f, y, textPaint)
            y += 20f
            canvas.drawText("Outstanding Balance: ₹${String.format("%.2f", summary.outstandingBalance)}", 40f, y, boldPaint)
            canvas.drawText("Days Overdue: ${summary.daysOverdue} days", 250f, y, textPaint)
            y += 30f

            canvas.drawLine(40f, y, 555f, y, linePaint)
            y += 25f

            // Payment History Table Header
            canvas.drawText("PAYMENT TRANSACTION HISTORY", 40f, y, titlePaint.apply { textSize = 14f })
            y += 20f

            canvas.drawText("Date", 40f, y, boldPaint)
            canvas.drawText("Method", 150f, y, boldPaint)
            canvas.drawText("Status", 280f, y, boldPaint)
            canvas.drawText("Amount (₹)", 420f, y, boldPaint)
            y += 15f
            canvas.drawLine(40f, y, 555f, y, linePaint)
            y += 20f

            // Payment Rows
            val payments = summary.payments
            if (payments.isEmpty()) {
                canvas.drawText("No payment records found.", 40f, y, textPaint)
            } else {
                for (p in payments.take(15)) {
                    val pDate = p.paymentDate?.take(10) ?: "N/A"
                    canvas.drawText(pDate, 40f, y, textPaint)
                    canvas.drawText(p.paymentMethod.take(15), 150f, y, textPaint)
                    canvas.drawText(p.status, 280f, y, textPaint)
                    canvas.drawText("₹${String.format("%.2f", p.amount)}", 420f, y, boldPaint)
                    y += 20f
                }
            }

            pdfDocument.finishPage(page)

            // Save PDF
            val fileDir = File(context.cacheDir, "statements")
            if (!fileDir.exists()) fileDir.mkdirs()
            val file = File(fileDir, "Statement_${cust.name.replace(" ", "_")}_${System.currentTimeMillis()}.pdf")
            val outputStream = FileOutputStream(file)
            pdfDocument.writeTo(outputStream)
            pdfDocument.close()
            outputStream.close()

            // Open via Intent
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            context.startActivity(Intent.createChooser(intent, "Open Customer Statement PDF"))

            return file
        } catch (e: Exception) {
            e.printStackTrace()
            return null
        }
    }
}
