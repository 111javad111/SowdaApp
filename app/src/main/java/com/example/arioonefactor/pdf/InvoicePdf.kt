package com.example.arioonefactor.pdf

import android.content.Context
import android.content.Intent
import android.graphics.BitmapFactory
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import android.os.Bundle
import android.os.CancellationSignal
import android.os.ParcelFileDescriptor
import android.print.PageRange
import android.print.PrintAttributes
import android.print.PrintDocumentAdapter
import android.print.PrintDocumentInfo
import android.print.PrintManager
import android.print.pdf.PrintedPdfDocument
import androidx.core.content.FileProvider
import androidx.core.content.res.ResourcesCompat
import com.example.arioonefactor.R
import com.example.arioonefactor.data.local.db.dao.ProductSalesRow
import com.example.arioonefactor.data.local.db.entities.Receipt
import com.example.arioonefactor.data.local.db.entities.ReceiptItem
import com.example.arioonefactor.utils.toPriceFormat
import java.io.File
import java.io.FileInputStream
import java.io.FileOutputStream

/**
 * A5 invoice document (Stitch `sowda_invoice_document`) + product report,
 * rendered with Android's PdfDocument. Persian shaping is handled by the
 * platform text stack; all text is right-aligned for RTL documents.
 *
 * Thermal printing remains the existing ESC/POS path — this adds the paper
 * document that the Stitch preview offers («برگه A5 اداری»).
 */
object InvoicePdfWriter {

    private const val A5_W = 420
    private const val A5_H = 595
    private const val A4_W = 595
    private const val A4_H = 842

    private fun font(context: Context, bold: Boolean): Typeface =
        ResourcesCompat.getFont(
            context,
            if (bold) R.font.vazirmatn_fd_bold else R.font.vazirmatn_fd_regular
        ) ?: Typeface.DEFAULT

    private fun paint(
        context: Context,
        size: Float,
        bold: Boolean = false,
        color: Int = Color.BLACK,
        align: Paint.Align = Paint.Align.RIGHT
    ): Paint = Paint(Paint.ANTI_ALIAS_FLAG).apply {
        typeface = font(context, bold)
        textSize = size
        this.color = color
        textAlign = align
    }

    fun createInvoicePdf(
        context: Context,
        receipt: Receipt,
        items: List<ReceiptItem>
    ): File {
        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(A5_W, A5_H, 1).create()
        val page = doc.startPage(pageInfo)
        val canvas: Canvas = page.canvas
        val margin = 36f
        val right = A5_W - margin
        var y = 52f

        val ink = Color.rgb(20, 30, 45)
        val muted = Color.rgb(95, 110, 130)
        val accent = Color.rgb(21, 101, 192)

        fun line(text: String, size: Float, bold: Boolean = false, color: Int = ink, dy: Float = 0f) {
            y += dy
            canvas.drawText(text, right, y, paint(context, size, bold, color))
            y += size + 7f
        }

        // Header — business identity from the receipt snapshot.
        line(receipt.sellerBusiness.ifBlank { "فروشگاه" }, 20f, bold = true)
        if (receipt.sellerName.isNotBlank()) line("مدیریت: ${receipt.sellerName}", 11f, color = muted)
        if (receipt.sellerPhon.isNotBlank()) line("تماس: ${receipt.sellerPhon}", 11f, color = muted)
        if (receipt.sellerAddress.isNotBlank()) line(receipt.sellerAddress, 11f, color = muted)

        y += 6f
        val rule = Paint(Paint.ANTI_ALIAS_FLAG).apply { color = accent; strokeWidth = 2f }
        canvas.drawLine(margin, y, right.toFloat(), y, rule)
        y += 22f

        line("فاکتور فروش کالا", 16f, bold = true, color = accent)
        line("شماره: ${receipt.recNum}", 12f)
        line("تاریخ: ${receipt.date}", 12f)
        y += 4f
        line("مشخصات خریدار", 13f, bold = true)
        line("نام مشتری: ${receipt.buyerName}", 12f)
        if (receipt.buyerPhon.isNotBlank()) line("شماره تماس: ${receipt.buyerPhon}", 12f)

        y += 10f
        line("اقلام خریداری‌شده", 13f, bold = true)
        y += 2f
        // Items table (RTL columns: شرح | تعداد | قیمت واحد | مبلغ)
        val descX = right
        val qtyX = right - 150f
        val unitX = right - 230f
        val sumX = margin
        val headerPaint = paint(context, 10f, bold = true, color = Color.WHITE)
        val headerBg = Paint().apply { color = accent }
        canvas.drawRect(margin, y - 13f, right.toFloat(), y + 5f, headerBg)
        listOf(
            "شرح کالا" to descX,
            "تعداد" to qtyX,
            "قیمت واحد" to unitX,
            "مبلغ" to sumX
        ).forEach { (t, x) ->
            val p = Paint(headerPaint).apply {
                textAlign = if (x == sumX.toFloat()) Paint.Align.LEFT else Paint.Align.RIGHT
            }
            canvas.drawText(t, x, y, p)
        }
        y += 20f
        val cell = paint(context, 10.5f)
        val cellLeft = paint(context, 10.5f, align = Paint.Align.LEFT)
        for (item in items) {
            val label = if (item.returned) "${item.productName} (مرجوعی)" else item.productName
            canvas.drawText(label, descX, y, cell)
            canvas.drawText(item.quantity.toString(), qtyX, y, cell)
            canvas.drawText(item.unitPrice.toPriceFormat(), unitX, y, cell)
            canvas.drawText(item.totalPrice.toPriceFormat(), sumX, y, cellLeft)
            y += 18f
        }

        y += 8f
        canvas.drawLine(margin, y, right.toFloat(), y, Paint().apply { color = muted; strokeWidth = 0.7f })
        y += 22f
        fun totalRow(label: String, value: Long, bold: Boolean = false, color: Int = ink) {
            canvas.drawText(label, right, y, paint(context, 12f, bold, muted))
            canvas.drawText(value.toPriceFormat(), margin, y, paint(context, 12f, bold, color, Paint.Align.LEFT))
            y += 20f
        }
        val sales = items.filter { !it.returned }.sumOf { it.totalPrice }
        val returns = items.filter { it.returned }.sumOf { it.totalPrice }
        totalRow("جمع فروش", sales)
        if (returns > 0) totalRow("کسر مرجوعی", -returns)
        if (receipt.disCount > 0) totalRow("تخفیف", -receipt.disCount)
        if (receipt.tax > 0) totalRow("مالیات", receipt.tax)
        if (receipt.wage > 0) totalRow("کارمزد", receipt.wage)
        y += 2f
        totalRow("قابل پرداخت", receipt.finalAmount, bold = true, color = accent)
        totalRow("پرداختی (${receipt.paymentMethod})", receipt.paymentAmount)
        val remaining = receipt.finalAmount - receipt.paymentAmount
        totalRow("مانده", remaining, bold = true)

        if (receipt.sellerIBAN.isNotBlank()) {
            y += 14f
            line("شبای ${receipt.sellerIBAN}", 11f, color = muted)
        }
        if (receipt.sellerCN.isNotBlank()) {
            line("کارت ${receipt.sellerCN}", 11f, color = muted)
        }

        // Signature image (bottom-left, like the paper document).
        receipt.signatureBytes?.let { bytes ->
            runCatching {
                val bmp = BitmapFactory.decodeByteArray(bytes, 0, bytes.size)
                if (bmp != null) {
                    val targetW = 110f
                    val targetH = targetW * bmp.height / bmp.width.coerceAtLeast(1)
                    val top = (y + 10f).coerceAtMost(A5_H - targetH - 30f)
                    if (top + targetH < A5_H - 16f) {
                        canvas.drawBitmap(
                            bmp, null,
                            android.graphics.RectF(margin, top, margin + targetW, top + targetH),
                            Paint(Paint.ANTI_ALIAS_FLAG)
                        )
                    }
                }
            }
        }

        // Footer
        val footerPaint = paint(context, 10f, color = muted, align = Paint.Align.CENTER)
        canvas.drawText("با تشکر از خرید شما — سودا", A5_W / 2f, A5_H - 24f, footerPaint)

        doc.finishPage(page)
        val dir = File(context.cacheDir, "pdf").apply { mkdirs() }
        val out = File(dir, "invoice_${receipt.recNum}.pdf")
        FileOutputStream(out).use { doc.writeTo(it) }
        doc.close()
        return out
    }

    fun createProductReportPdf(
        context: Context,
        rows: List<ProductSalesRow>,
        rangeLabel: String,
        title: String = "گزارش فروش کالا"
    ): File {
        val printer = PrintedPdfDocument(context)
        printer.layoutPageInfo(
            PdfDocument.PageInfo.Builder(A4_W, A4_H, 1).create()
        )
        val doc: PdfDocument = printer
        var pageNumber = 1
        var page = doc.startPage(0)
        var canvas: Canvas = page.canvas
        val margin = 36f
        val right = A4_W - margin
        var y = 48f

        val ink = Color.rgb(20, 30, 45)
        val muted = Color.rgb(95, 110, 130)
        val accent = Color.rgb(21, 101, 192)

        fun drawHeader() {
            canvas.drawText(title, right, y, paint(context, 17f, bold = true, color = accent))
            y += 20f
            canvas.drawText(rangeLabel, right, y, paint(context, 11f, color = muted))
            y += 24f
        }
        fun drawTableHeader() {
            val bg = Paint().apply { color = accent }
            canvas.drawRect(margin, y - 14f, right.toFloat(), y + 6f, bg)
            val hp = paint(context, 10.5f, bold = true, color = Color.WHITE)
            val cols = listOf(
                "کالا" to right,
                "فروش (تعداد·مبلغ)" to (right - 190f),
                "مرجوعی (تعداد·مبلغ)" to (right - 340f),
                "سود" to margin
            )
            cols.forEach { (t, x) ->
                val p = Paint(hp).apply { textAlign = if (x == margin) Paint.Align.LEFT else Paint.Align.RIGHT }
                canvas.drawText(t, x, y, p)
            }
            y += 22f
        }

        drawHeader()
        drawTableHeader()
        val cell = paint(context, 11f)
        val cellLeft = paint(context, 11f, align = Paint.Align.LEFT)
        var totSold = 0L; var totRet = 0L; var totProfit = 0L
        for (row in rows) {
            if (y > A4_H - 60f) {
                doc.finishPage(page)
                pageNumber++
                page = doc.startPage(pageNumber - 1)
                canvas = page.canvas
                y = 48f
                drawTableHeader()
            }
            canvas.drawText(row.productName, right, y, cell)
            canvas.drawText(
                "${row.soldQty} · ${row.soldAmount.toPriceFormat()}",
                right - 190f, y, cell
            )
            canvas.drawText(
                "${row.returnedQty} · ${row.returnedAmount.toPriceFormat()}",
                right - 340f, y, cell
            )
            canvas.drawText(row.profit.toPriceFormat(), margin, y, cellLeft)
            totSold += row.soldAmount; totRet += row.returnedAmount; totProfit += row.profit
            y += 20f
        }
        y += 12f
        canvas.drawText("جمع فروش: ${totSold.toPriceFormat()} تومان", right, y, paint(context, 12f, bold = true))
        y += 20f
        canvas.drawText("جمع مرجوعی: ${totRet.toPriceFormat()} تومان", right, y, paint(context, 12f, bold = true))
        y += 20f
        canvas.drawText("سود کل: ${totProfit.toPriceFormat()} تومان", right, y, paint(context, 12f, bold = true, color = accent))

        doc.finishPage(page)
        val dir = File(context.cacheDir, "pdf").apply { mkdirs() }
        val out = File(dir, "product_report.pdf")
        FileOutputStream(out).use { doc.writeTo(it) }
        doc.close()
        return out
    }

    fun sharePdf(context: Context, file: File, title: String = "اشتراک فایل") {
        val uri = FileProvider.getUriForFile(context, "${context.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        context.startActivity(Intent.createChooser(intent, title))
    }

    fun printPdf(context: Context, file: File, jobName: String) {
        val manager = context.getSystemService(Context.PRINT_SERVICE) as PrintManager
        manager.print(jobName, FilePrintAdapter(file), null)
    }

    /** Minimal file-backed print adapter (stream copy to the print spooler). */
    private class FilePrintAdapter(private val file: File) : PrintDocumentAdapter() {
        override fun onLayout(
            oldAttributes: PrintAttributes?,
            newAttributes: PrintAttributes,
            signal: CancellationSignal?,
            callback: PrintDocumentAdapter.LayoutResultCallback,
            extras: Bundle?
        ) {
            val info = PrintDocumentInfo.Builder(file.name)
                .setContentType(PrintDocumentInfo.CONTENT_TYPE_DOCUMENT)
                .setPageCount(PrintDocumentInfo.PAGE_COUNT_UNKNOWN)
                .build()
            callback.onLayoutFinished(info, true)
        }

        override fun onWrite(
            pages: Array<out PageRange>,
            destination: ParcelFileDescriptor,
            cancellationSignal: CancellationSignal,
            callback: PrintDocumentAdapter.WriteResultCallback
        ) {
            try {
                FileInputStream(file).use { input ->
                    FileOutputStream(destination.fileDescriptor).use { output ->
                        input.copyTo(output)
                    }
                }
                callback.onWriteFinished(arrayOf(PageRange.ALL_PAGES))
            } catch (e: Exception) {
                callback.onWriteFailed(e.message)
            }
        }
    }
}
