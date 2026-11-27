package com.ledocs.app.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.text.Layout
import android.text.StaticLayout
import android.text.TextPaint
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

object ExportUtil {
    fun exportTextAsPdf(context: Context, title: String, text: String, out: File) {
        val doc = PdfDocument()
        val paint = TextPaint(Paint.ANTI_ALIAS_FLAG).apply { color = Color.BLACK; textSize = 12f }
        val pageWidth = 595; val pageHeight = 842; val margin = 40; val contentWidth = pageWidth - margin * 2
        val lines = text.replace("\r","").split('\n')
        var y = margin
        var pageNum = 1
        var page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create())
        var canvas = page.canvas
        canvas.drawText(title, margin.toFloat(), y.toFloat(), TextPaint(paint).apply { textSize = 16f; isFakeBoldText = true })
        y += 28
        for (line in lines) {
            val layout = StaticLayout.Builder.obtain(line.ifEmpty { " " }, 0, line.ifEmpty { " " }.length, paint, contentWidth).setAlignment(Layout.Alignment.ALIGN_NORMAL).build()
            val h = layout.height
            if (y + h > pageHeight - margin) { doc.finishPage(page); pageNum++; page = doc.startPage(PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()); canvas = page.canvas; y = margin }
            canvas.save(); canvas.translate(margin.toFloat(), y.toFloat()); layout.draw(canvas); canvas.restore()
            y += h + 2
        }
        doc.finishPage(page)
        FileOutputStream(out).use { doc.writeTo(it) }; doc.close()
    }

    fun exportTextAsDocx(title: String, text: String, out: File) {
        fun esc(s:String)=s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;")
        val paras = text.replace("\r","").split('\n').joinToString("") { "<w:p><w:r><w:t xml:space=\"preserve\">${esc(it)}</w:t></w:r></w:p>" }
        val document = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><w:document xmlns:wpc="http://schemas.microsoft.com/office/word/2010/wordprocessingCanvas" xmlns:mc="http://schemas.openxmlformats.org/markup-compatibility/2006" xmlns:o="urn:schemas-microsoft-com:office:office" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships" xmlns:m="http://schemas.openxmlformats.org/officeDocument/2006/math" xmlns:v="urn:schemas-microsoft-com:vml" xmlns:wp14="http://schemas.microsoft.com/office/word/2010/wordprocessingDrawing" xmlns:wp="http://schemas.openxmlformats.org/drawingml/2006/wordprocessingDrawing" xmlns:w10="urn:schemas-microsoft-com:office:word" xmlns:w="http://schemas.openxmlformats.org/wordprocessingml/2006/main" xmlns:w14="http://schemas.microsoft.com/office/word/2010/wordml" xmlns:wpg="http://schemas.microsoft.com/office/word/2010/wordprocessingGroup" xmlns:wps="http://schemas.microsoft.com/office/word/2010/wordprocessingShape" xmlns:wne="http://schemas.microsoft.com/office/word/2006/wordml"><w:body><w:p><w:r><w:rPr><w:b/><w:sz w:val="32"/></w:rPr><w:t>${esc(title)}</w:t></w:r></w:p>$paras<w:sectPr><w:pgSz w:w="11906" w:h="16838"/><w:pgMar w:top="1440" w:right="1440" w:bottom="1440" w:left="1440"/></w:sectPr></w:body></w:document>"""
        val contentTypes = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/word/document.xml" ContentType="application/vnd.openxmlformats-officedocument.wordprocessingml.document.main+xml"/></Types>"""
        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="word/document.xml"/></Relationships>"""
        ZipOutputStream(FileOutputStream(out)).use { z ->
            fun put(name:String, content:String){ z.putNextEntry(ZipEntry(name)); z.write(content.toByteArray()); z.closeEntry() }
            put("[Content_Types].xml", contentTypes); put("_rels/.rels", rels); put("word/document.xml", document)
        }
    }

    fun exportTextAsXlsx(title: String, text: String, out: File) {
        fun esc(s:String)=s.replace("&","&amp;").replace("<","&lt;").replace(">","&gt;").replace("\"","&quot;")
        val rows = text.replace("\r","").split('\n')
        val sheetRows = buildString {
            append("<row r=\"1\"><c r=\"A1\" t=\"inlineStr\"><is><t>${esc(title)}</t></is></c></row>")
            rows.forEachIndexed { i, line -> append("<row r=\"${i+2}\"><c r=\"A${i+2}\" t=\"inlineStr\"><is><t xml:space=\"preserve\">${esc(line)}</t></is></c></row>") }
        }
        val sheet = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>$sheetRows</sheetData></worksheet>"""
        val wb = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships"><sheets><sheet name="Sheet1" sheetId="1" r:id="rId1"/></sheets></workbook>"""
        val ct = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types"><Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/><Default Extension="xml" ContentType="application/xml"/><Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/><Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/></Types>"""
        val rels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/></Relationships>"""
        val wbRels = """<?xml version="1.0" encoding="UTF-8" standalone="yes"?><Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships"><Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/></Relationships>"""
        ZipOutputStream(FileOutputStream(out)).use { z ->
            fun put(name:String, content:String){ z.putNextEntry(ZipEntry(name)); z.write(content.toByteArray()); z.closeEntry() }
            put("[Content_Types].xml", ct); put("_rels/.rels", rels); put("xl/workbook.xml", wb); put("xl/_rels/workbook.xml.rels", wbRels); put("xl/worksheets/sheet1.xml", sheet)
        }
    }
}
