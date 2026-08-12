package com.smartbiz.app.util

import android.content.Context
import android.content.Intent
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import androidx.core.content.FileProvider
import com.smartbiz.app.data.model.Customer
import com.smartbiz.app.data.model.Order
import com.smartbiz.app.data.model.OrderItem
import com.smartbiz.app.data.model.Product
import java.io.File
import java.io.FileOutputStream
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

object PdfInvoiceGenerator {

    fun generateAndOpenInvoice(
        context: Context,
        order: Order,
        items: List<OrderItem>,
        productsMap: Map<String, Product>,
        customer: Customer?
    ): File? {
        val pdfDocument = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(595, 842, 1).create() // A4 size in points
        val page = pdfDocument.startPage(pageInfo)
        val canvas: Canvas = page.canvas

        val paint = Paint()
        val titlePaint = Paint()

        // Header / Brand
        titlePaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        titlePaint.textSize = 24f
        titlePaint.color = Color.parseColor("#0F4C81") // SmartBiz Primary Blue
        canvas.drawText("SmartBiz AI Retail", 40f, 60f, titlePaint)

        titlePaint.textSize = 14f
        titlePaint.color = Color.DKGRAY
        titlePaint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        canvas.drawText("TAX INVOICE / RECEIPT", 40f, 85f, titlePaint)

        // Divider
        paint.color = Color.LTGRAY
        paint.strokeWidth = 1.5f
        canvas.drawLine(40f, 100f, 555f, 100f, paint)

        // Metadata
        val dateStr = SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date())
        paint.textSize = 10f
        paint.color = Color.BLACK
        canvas.drawText("Invoice #: ${order.id.take(8).uppercase()}", 40f, 125f, paint)
        canvas.drawText("Date: $dateStr", 40f, 140f, paint)
        canvas.drawText("Status: ${order.status.name}", 40f, 155f, paint)

        canvas.drawText("Customer Details:", 350f, 125f, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        canvas.drawText(customer?.name ?: "Valued Customer", 350f, 140f, paint)
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        if (!customer?.phone.isNullOrEmpty()) {
            canvas.drawText("Phone: ${customer?.phone}", 350f, 155f, paint)
        }

        // Table Headers
        var yPosition = 195f
        paint.color = Color.parseColor("#F1F5F9")
        canvas.drawRect(40f, yPosition - 15f, 555f, yPosition + 10f, paint)

        paint.color = Color.BLACK
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 11f
        canvas.drawText("Item Description", 50f, yPosition, paint)
        canvas.drawText("Qty", 320f, yPosition, paint)
        canvas.drawText("Price (₹)", 400f, yPosition, paint)
        canvas.drawText("Amount (₹)", 480f, yPosition, paint)

        yPosition += 30f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.NORMAL)
        paint.textSize = 10f

        var calculatedSubtotal = 0.0

        for (item in items) {
            val product = productsMap[item.productId]
            val productName = product?.name ?: "Product #${item.productId.take(6)}"
            val lineTotal = item.quantity * item.priceAtTime
            calculatedSubtotal += lineTotal

            canvas.drawText(if (productName.length > 35) productName.take(32) + "..." else productName, 50f, yPosition, paint)
            canvas.drawText("${item.quantity}", 325f, yPosition, paint)
            canvas.drawText(String.format(Locale.US, "%.2f", item.priceAtTime), 400f, yPosition, paint)
            canvas.drawText(String.format(Locale.US, "%.2f", lineTotal), 480f, yPosition, paint)

            yPosition += 20f
            if (yPosition > 720f) break
        }

        // Divider
        yPosition += 10f
        paint.color = Color.LTGRAY
        canvas.drawLine(40f, yPosition, 555f, yPosition, paint)
        yPosition += 25f

        val gstAmount = calculatedSubtotal * 0.18 // 18% GST estimate
        val grandTotal = if (order.totalAmount > 0) order.totalAmount else (calculatedSubtotal + gstAmount)

        paint.color = Color.BLACK
        paint.textSize = 11f
        canvas.drawText("Subtotal:", 350f, yPosition, paint)
        canvas.drawText(String.format(Locale.US, "₹%.2f", calculatedSubtotal), 480f, yPosition, paint)

        yPosition += 20f
        canvas.drawText("GST (Estimated 18%):", 350f, yPosition, paint)
        canvas.drawText(String.format(Locale.US, "₹%.2f", gstAmount), 480f, yPosition, paint)

        yPosition += 25f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
        paint.textSize = 13f
        paint.color = Color.parseColor("#0F4C81")
        canvas.drawText("Grand Total:", 350f, yPosition, paint)
        canvas.drawText(String.format(Locale.US, "₹%.2f", grandTotal), 480f, yPosition, paint)

        // Footer
        paint.color = Color.GRAY
        paint.textSize = 10f
        paint.typeface = Typeface.create(Typeface.DEFAULT, Typeface.ITALIC)
        canvas.drawText("Thank you for shopping with SmartBiz! Powered by Intelligent Retail.", 120f, 800f, paint)

        pdfDocument.finishPage(page)

        return try {
            val fileName = "Invoice_${order.id.take(8)}_${System.currentTimeMillis()}.pdf"
            val file = File(context.cacheDir, fileName)
            val outputStream = FileOutputStream(file)
            pdfDocument.writeTo(outputStream)
            pdfDocument.close()
            outputStream.close()

            // Share/Open PDF
            val uri = FileProvider.getUriForFile(context, "${context.packageName}.provider", file)
            val intent = Intent(Intent.ACTION_VIEW).apply {
                setDataAndType(uri, "application/pdf")
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
                addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
            }
            if (intent.resolveActivity(context.packageManager) != null) {
                context.startActivity(intent)
            }
            file
        } catch (e: Exception) {
            pdfDocument.close()
            null
        }
    }
}
