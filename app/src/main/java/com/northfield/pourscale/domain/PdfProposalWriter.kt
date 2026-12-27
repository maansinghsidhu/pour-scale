package com.northfield.pourscale.domain

import android.content.Context
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import java.io.File
import java.io.FileOutputStream
import java.util.Locale

object PdfProposalWriter {
    private const val PAGE_WIDTH = 595
    private const val PAGE_HEIGHT = 842
    private const val MARGIN = 44f

    fun writeProposalPdf(
        context: Context,
        companyBrand: String,
        result: EventScalerResult,
    ): File {
        val proposalsDir = File(context.cacheDir, "proposals").apply { mkdirs() }
        val safeName = result.input.eventName
            .lowercase(Locale.US)
            .replace(Regex("[^a-z0-9]+"), "-")
            .trim('-')
            .ifBlank { "event" }
        val outFile = File(proposalsDir, "pourscale-$safeName.pdf")

        val doc = PdfDocument()
        val pageInfo = PdfDocument.PageInfo.Builder(PAGE_WIDTH, PAGE_HEIGHT, 1).create()
        val page = doc.startPage(pageInfo)
        drawProposalPage(page.canvas, companyBrand, result)
        doc.finishPage(page)

        FileOutputStream(outFile).use { stream ->
            doc.writeTo(stream)
        }
        doc.close()
        return outFile
    }

    private fun drawProposalPage(
        canvas: Canvas,
        companyBrand: String,
        result: EventScalerResult,
    ) {
        val bgPaint = Paint().apply { color = Color.parseColor("#FAF7F2") }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), PAGE_HEIGHT.toFloat(), bgPaint)

        val headerBand = Paint().apply { color = Color.parseColor("#A84E2B") }
        canvas.drawRect(0f, 0f, PAGE_WIDTH.toFloat(), 108f, headerBand)

        val titlePaint = Paint().apply {
            color = Color.WHITE
            textSize = 22f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val subtitlePaint = Paint().apply {
            color = Color.parseColor("#F6E2D8")
            textSize = 12f
            isAntiAlias = true
        }
        canvas.drawText(companyBrand.ifBlank { "PourScale Catering" }, MARGIN, 46f, titlePaint)
        canvas.drawText(
            "BAR, ICE & CATERING PREP PROPOSAL · ${result.input.eventName}",
            MARGIN,
            72f,
            subtitlePaint,
        )

        val headingPaint = Paint().apply {
            color = Color.parseColor("#1B1917")
            textSize = 15f
            isFakeBoldText = true
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.parseColor("#3D3730")
            textSize = 11.5f
            isAntiAlias = true
        }
        val rulePaint = Paint().apply {
            color = Color.parseColor("#D8CFC2")
            strokeWidth = 1f
        }

        var y = 142f
        canvas.drawText("1. Event Profile", MARGIN, y, headingPaint)
        y += 22f
        canvas.drawText(
            "Guests: ${result.input.guestCount}   |   Duration: ${result.input.durationHours} hrs   |   " +
                "${result.input.weatherCondition.label}   |   ${result.input.barServiceStyle.label}",
            MARGIN,
            y,
            bodyPaint,
        )
        y += 18f
        canvas.drawText(
            "Estimated Pours: ${result.bufferedTotalPours} (${String.format(Locale.US, "%.2f", result.drinksPerGuest)} / guest, " +
                "incl. ${result.input.spillageBufferPercent.toInt()}% spillage buffer)",
            MARGIN,
            y,
            bodyPaint,
        )
        if (result.input.dietaryNotes.isNotBlank()) {
            y += 18f
            canvas.drawText("Dietary / Menu Notes: ${result.input.dietaryNotes}", MARGIN, y, bodyPaint)
        }
        y += 18f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, rulePaint)

        y += 28f
        val eq = result.equipment
        canvas.drawText("2. Beverage & Equipment Allocation", MARGIN, y, headingPaint)
        val lines = listOf(
            "Wine (750ml): ${eq.wineBottles750ml} bottles (${eq.wineCases12} x 12-bottle cases)",
            "Spirits (750ml): ${eq.spiritBottles750ml} bottles (${eq.spiritCases12} x 12-bottle cases)",
            "Beer (12oz): ${eq.beerCans12Oz} cans (${eq.beerCases24} cases or ${eq.halfBarrelKegs} half-kegs)",
            "Mixers & Zero-Proof: ${eq.mixerTwoLiterBottles} x 2L bottles",
            "Total Ice: ${eq.totalIceLbs} lbs (${eq.chillingIceLbs} lb chill + ${eq.servingIceLbs} lb serve · ${eq.iceBags10Lb} x 10lb bags)",
            "Coolers & Glassware: ${eq.coolers60Qt} x 60-qt coolers · ${eq.glasswareRacks25} racks (${eq.totalGlasses} glasses)",
            "Chafing & Fuel: ${eq.fullChafingPans} full pans · ${eq.halfChafingPans} half pans · ${eq.sternoCans} Sterno cans",
        )
        lines.forEach { line ->
            y += 20f
            canvas.drawText(line, MARGIN, y, bodyPaint)
        }

        y += 20f
        canvas.drawLine(MARGIN, y, PAGE_WIDTH - MARGIN, y, rulePaint)

        y += 28f
        val q = result.quote
        canvas.drawText("3. Itemized Service Quote", MARGIN, y, headingPaint)
        val quoteRows = listOf(
            "Beverage Service (${result.input.guestCount} guests)" to q.beverageServiceFeeUsd,
            "Ice Supply (${eq.iceBags10Lb} x 10-lb bags)" to q.iceSupplyUsd,
            "Glassware Rack Rental (${eq.glasswareRacks25} racks)" to q.glasswareRentalUsd,
            "Chafing Pans & Sterno Fuel" to q.chafingFuelUsd,
        )
        quoteRows.forEach { (label, amount) ->
            y += 20f
            canvas.drawText(label, MARGIN, y, bodyPaint)
            canvas.drawText(String.format(Locale.US, "$%.2f", amount), PAGE_WIDTH - 120f, y, bodyPaint)
        }

        y += 26f
        val totalPaint = Paint(headingPaint).apply {
            color = Color.parseColor("#2D6A4F")
            textSize = 16f
        }
        canvas.drawText("TOTAL PROPOSAL ESTIMATE", MARGIN, y, totalPaint)
        canvas.drawText(String.format(Locale.US, "$%.2f", q.totalQuoteUsd), PAGE_WIDTH - 130f, y, totalPaint)

        val footerPaint = Paint().apply {
            color = Color.parseColor("#6E655B")
            textSize = 9.5f
            isAntiAlias = true
        }
        canvas.drawText(
            "Generated offline by PourScale · Northfield Software LTD",
            MARGIN,
            PAGE_HEIGHT - 32f,
            footerPaint,
        )
    }
}
