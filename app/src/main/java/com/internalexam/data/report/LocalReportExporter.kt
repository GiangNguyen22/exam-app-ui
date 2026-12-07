package com.internalexam.data.report

import android.graphics.Color
import android.graphics.Paint
import android.graphics.Typeface
import android.graphics.pdf.PdfDocument
import com.internalexam.data.network.AuditLogResponse
import com.internalexam.data.network.ExamReportResponse
import java.io.ByteArrayOutputStream
import java.nio.charset.StandardCharsets
import java.util.zip.ZipEntry
import java.util.zip.ZipOutputStream

/**
 * Tạo file Excel (.xlsx) và PDF cục bộ khi thiết bị ngoại tuyến (IOException fallback).
 * Trình tạo .xlsx thuần JVM/Kotlin nên có thể kiểm thử trực tiếp qua JVM unit test.
 */
object LocalReportExporter {

    fun buildExamReportExcelBytes(report: ExamReportResponse): ByteArray {
        val rows = mutableListOf<List<String>>()
        rows += listOf("BÁO CÁO KẾT QUẢ BÀI THI")
        rows += listOf("Mã đề", report.examCode ?: "--")
        rows += listOf("Tên đề thi", report.examTitle ?: "--")
        rows += listOf(
            "Tổng lượt / Đã nộp / Đang làm",
            "${report.totalResults} / ${report.submittedCount} / ${report.doingCount}"
        )
        rows += listOf(
            "Điểm TB / Cao nhất / Thấp nhất",
            "${report.averageScore ?: "--"} / ${report.highestScore ?: "--"} / ${report.lowestScore ?: "--"}"
        )
        rows.add(emptyList())
        rows += listOf("STT", "Mã SV", "Họ và tên", "Tài khoản", "Điểm", "Trạng thái", "Bắt đầu", "Nộp bài")

        report.results.orEmpty().forEachIndexed { index, item ->
            rows += listOf(
                (index + 1).toString(),
                item.studentCode ?: "--",
                item.studentName ?: "--",
                item.username ?: "--",
                item.score ?: "--",
                item.status,
                item.startedAt ?: "--",
                item.submittedAt ?: "--"
            )
        }
        return buildSingleSheetXlsx("KetQuaThi", rows)
    }

    fun buildAuditLogsExcelBytes(
        logs: List<AuditLogResponse>,
        action: String? = null,
        resourceType: String? = null
    ): ByteArray {
        val rows = mutableListOf<List<String>>()
        rows += listOf("BÁO CÁO NHẬT KÝ AUDIT HỆ THỐNG")
        rows += listOf("Bộ lọc Action", action ?: "ALL")
        rows += listOf("Bộ lọc Resource", resourceType ?: "ALL")
        rows += listOf("Tổng bản ghi", logs.size.toString())
        rows.add(emptyList())
        rows += listOf("ID", "Người dùng", "Hành động", "Tài nguyên", "ID TN", "Kết quả", "Mô tả", "Lý do", "Thời gian")

            logs.forEach { log ->
            rows += listOf(
                log.id.toString(),
                log.username ?: "--",
                log.action,
                log.resourceType ?: "--",
                log.resourceId?.toString() ?: "--",
                log.result ?: "--",
                log.description ?: "--",
                log.reason ?: "--",
                log.createdAt ?: "--"
            )
        }
        return buildSingleSheetXlsx("NhatKyAudit", rows)
    }

    fun buildExamReportPdfBytes(report: ExamReportResponse): ByteArray {
        val lines = mutableListOf<String>()
        lines += "Mã đề: ${report.examCode ?: "--"} | Tên đề: ${report.examTitle ?: "--"}"
        lines += "Đã nộp: ${report.submittedCount} | Đang làm: ${report.doingCount} | Điểm TB: ${report.averageScore ?: "--"} | Cao nhất: ${report.highestScore ?: "--"}"
        lines += "--------------------------------------------------------------------------------"
        lines += "STT | Mã SV | Họ và tên | Điểm | Trạng thái"

        val results = report.results.orEmpty()
        if (results.isEmpty()) {
            lines += "Chưa có lượt làm bài nào."
        } else {
            results.forEachIndexed { index, item ->
                lines += "${index + 1}. ${item.studentCode ?: "--"} - ${item.studentName ?: "--"} (${item.username ?: "--"}) | Điểm: ${item.score ?: "--"} | ${item.status ?: "--"}"
            }
        }
        return renderSimpleLinesPdf("BÁO CÁO KẾT QUẢ BÀI THI", lines)
    }

    fun buildAuditLogsPdfBytes(
        logs: List<AuditLogResponse>,
        action: String? = null,
        resourceType: String? = null
    ): ByteArray {
        val lines = mutableListOf<String>()
        lines += "Bộ lọc: Action=${action ?: "ALL"} | Resource=${resourceType ?: "ALL"} | Tổng: ${logs.size}"
        lines += "--------------------------------------------------------------------------------"

        if (logs.isEmpty()) {
            lines += "Không có nhật ký audit phù hợp."
        } else {
            logs.forEach { log ->
                val detail = log.description?.takeIf { it.isNotBlank() } ?: log.reason ?: "--"
                lines += "#${log.id} [${log.result ?: "--"}] ${log.action ?: "--"} (${log.resourceType ?: "--"}) - ${log.username ?: "--"}"
                lines += "   ${log.createdAt ?: "--"} | $detail"
            }
        }
        return renderSimpleLinesPdf("BÁO CÁO NHẬT KÝ AUDIT HỆ THỐNG", lines)
    }

    private fun renderSimpleLinesPdf(title: String, lines: List<String>): ByteArray {
        val pageWidth = 842
        val pageHeight = 595
        val margin = 36f
        val lineHeight = 16f

        val titlePaint = Paint().apply {
            color = Color.rgb(30, 41, 59)
            textSize = 15f
            typeface = Typeface.create(Typeface.DEFAULT, Typeface.BOLD)
            isAntiAlias = true
        }
        val bodyPaint = Paint().apply {
            color = Color.rgb(15, 23, 42)
            textSize = 10.5f
            isAntiAlias = true
        }

        val wrappedLines = lines.flatMap { wrapText(it, 108) }
        val document = PdfDocument()
        try {
            var pageNumber = 1
            var lineIdx = 0
            while (lineIdx < wrappedLines.size || pageNumber == 1) {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNumber).create()
                val page = document.startPage(pageInfo)
                val canvas = page.canvas
                var y = margin + 12f
                if (pageNumber == 1) {
                    canvas.drawText(title, margin, y, titlePaint)
                    y += 24f
                }
                while (lineIdx < wrappedLines.size && y <= pageHeight - margin) {
                    canvas.drawText(wrappedLines[lineIdx], margin, y, bodyPaint)
                    y += lineHeight
                    lineIdx++
                }
                document.finishPage(page)
                pageNumber++
                if (lineIdx >= wrappedLines.size) break
            }
            val out = ByteArrayOutputStream()
            document.writeTo(out)
            return out.toByteArray()
        } finally {
            document.close()
        }
    }

    private fun wrapText(text: String, maxChars: Int): List<String> {
        if (text.length <= maxChars) return listOf(text)
        val chunks = mutableListOf<String>()
        var start = 0
        while (start < text.length) {
            val end = minOf(start + maxChars, text.length)
            chunks += text.substring(start, end)
            start = end
        }
        return chunks
    }

    private fun buildSingleSheetXlsx(sheetName: String, rows: List<List<String>>): ByteArray {
        val out = ByteArrayOutputStream()
        ZipOutputStream(out).use { zip ->
            writeZipEntry(
                zip,
                "[Content_Types].xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Types xmlns="http://schemas.openxmlformats.org/package/2006/content-types">
  <Default Extension="rels" ContentType="application/vnd.openxmlformats-package.relationships+xml"/>
  <Default Extension="xml" ContentType="application/xml"/>
  <Override PartName="/xl/workbook.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.sheet.main+xml"/>
  <Override PartName="/xl/worksheets/sheet1.xml" ContentType="application/vnd.openxmlformats-officedocument.spreadsheetml.worksheet+xml"/>
</Types>"""
            )
            writeZipEntry(
                zip,
                "_rels/.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/officeDocument" Target="xl/workbook.xml"/>
</Relationships>"""
            )
            writeZipEntry(
                zip,
                "xl/workbook.xml",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<workbook xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main" xmlns:r="http://schemas.openxmlformats.org/officeDocument/2006/relationships">
  <sheets>
    <sheet name="${escapeXml(sheetName)}" sheetId="1" r:id="rId1"/>
  </sheets>
</workbook>"""
            )
            writeZipEntry(
                zip,
                "xl/_rels/workbook.xml.rels",
                """<?xml version="1.0" encoding="UTF-8" standalone="yes"?>
<Relationships xmlns="http://schemas.openxmlformats.org/package/2006/relationships">
  <Relationship Id="rId1" Type="http://schemas.openxmlformats.org/officeDocument/2006/relationships/worksheet" Target="worksheets/sheet1.xml"/>
</Relationships>"""
            )
            writeZipEntry(zip, "xl/worksheets/sheet1.xml", buildSheetXml(rows))
        }
        return out.toByteArray()
    }

    private fun buildSheetXml(rows: List<List<String>>): String {
        val sb = StringBuilder()
        sb.append("""<?xml version="1.0" encoding="UTF-8" standalone="yes"?>""")
        sb.append("""<worksheet xmlns="http://schemas.openxmlformats.org/spreadsheetml/2006/main"><sheetData>""")
        rows.forEachIndexed { rowIdx, cols ->
            val r = rowIdx + 1
            sb.append("""<row r="$r">""")
            cols.forEachIndexed { colIdx, raw ->
                val ref = "${columnRef(colIdx)}$r"
                val safe = sanitizeFormulaCell(raw)
                sb.append("""<c r="$ref" t="inlineStr"><is><t>${escapeXml(safe)}</t></is></c>""")
            }
            sb.append("</row>")
        }
        sb.append("</sheetData></worksheet>")
        return sb.toString()
    }

    private fun writeZipEntry(zip: ZipOutputStream, name: String, content: String) {
        zip.putNextEntry(ZipEntry(name))
        zip.write(content.toByteArray(StandardCharsets.UTF_8))
        zip.closeEntry()
    }

    private fun columnRef(index: Int): String {
        var n = index
        val sb = StringBuilder()
        do {
            sb.append(('A'.code + (n % 26)).toChar())
            n = (n / 26) - 1
        } while (n >= 0)
        return sb.reverse().toString()
    }

    private fun sanitizeFormulaCell(value: String): String {
        if (value.isEmpty() || value == "--") return value
        val first = value[0]
        return if (first == '=' || first == '+' || first == '@' || first == '\t' || first == '\r' ||
            (first == '-' && value.toDoubleOrNull() == null)
        ) {
            "'$value"
        } else {
            value
        }
    }

    private fun escapeXml(value: String): String =
        value.replace("&", "&amp;")
            .replace("<", "&lt;")
            .replace(">", "&gt;")
            .replace("\"", "&quot;")
            .replace("'", "&apos;")
}
