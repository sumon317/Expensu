package com.expensu.app.util

import com.expensu.app.data.local.entity.TransactionEntity
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter
import java.util.Locale

class CsvExporterTest {

    private val zone: ZoneId = ZoneId.systemDefault()
    private val dateFormat: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm", Locale.US)

    private fun tx(
        id: Long = 1,
        type: String = "expense",
        amount: Double = 12.5,
        date: Long = LocalDate.of(2026, 2, 15).atTime(10, 0).atZone(zone).toInstant().toEpochMilli(),
        category: String = "Food",
        note: String = "",
        place: String = "",
        paymentMethod: String = "UPI"
    ) = TransactionEntity(
        id = id,
        type = type,
        amount = amount,
        date = date,
        category = category,
        note = note,
        place = place,
        paymentMethod = paymentMethod
    )

    private fun rows(csv: String): List<String> =
        csv.replace("\r\n", "\n").trimEnd('\n').split("\n")

    @Test
    fun `the exported csv starts with a utf8 bom`() {
        val csv = CsvExporter.transactionsToCsv(listOf(tx()))
        assertTrue(csv.startsWith("\uFEFF"))
        assertArrayEquals(
            byteArrayOf(0xEF.toByte(), 0xBB.toByte(), 0xBF.toByte()),
            csv.toByteArray(Charsets.UTF_8).copyOfRange(0, 3)
        )
    }

    @Test
    fun `the header row lists every exported column`() {
        val csv = CsvExporter.transactionsToCsv(emptyList())
        val header = rows(csv).single().removePrefix("\uFEFF")
        assertEquals("id,type,amount,date,category,note,place,paymentMethod", header)
    }

    @Test
    fun `a row keeps the expected column values`() {
        val date = LocalDate.of(2026, 2, 15).atTime(10, 0).atZone(zone).toInstant().toEpochMilli()
        val csv = CsvExporter.transactionsToCsv(
            listOf(
                tx(
                    id = 42,
                    type = "income",
                    amount = 99.0,
                    date = date,
                    category = "Salary",
                    note = "Monthly",
                    place = "Office",
                    paymentMethod = "Bank"
                )
            )
        )
        val row = rows(csv)[1].removePrefix("\uFEFF")
        val expectedDate = Instant.ofEpochMilli(date).atZone(zone).format(dateFormat)
        assertEquals("42,income,99.00,$expectedDate,Salary,Monthly,Office,Bank", row)
    }

    @Test
    fun `rfc 4180 escaping quotes commas quotes and newlines`() {
        val csv = CsvExporter.transactionsToCsv(
            listOf(
                tx(note = "Lunch, team"),
                tx(note = "He said \"hi\""),
                tx(note = "line1\nline2")
            )
        )
        assertTrue(csv.contains("\"Lunch, team\""))
        assertTrue(csv.contains("\"He said \"\"hi\"\"\""))
        assertTrue(csv.contains("\"line1\nline2\""))
    }

    @Test
    fun `every formula trigger is neutralised`() {
        listOf("=", "+", "-", "@", "\t", "\r").forEach { trigger ->
            val csv = CsvExporter.transactionsToCsv(listOf(tx(note = "${trigger}payload")))
            assertTrue(csv.contains("'$trigger" + "payload"))
        }
    }

    @Test
    fun `negative amounts are formula guarded`() {
        val csv = CsvExporter.transactionsToCsv(listOf(tx(amount = -5.0)))
        assertTrue(csv.contains("'-5.00"))
    }

    @Test
    fun `parses splitwise style csv rows cleanly`() {
        val sample = """
            Date,Description,Category,Cost,Currency,Paid By
            2026-11-10,Beach Villa,Stay,8400.00,INR,Me
            2026-11-11,"Dinner, Seaside",Food,3200.50,INR,Aarav
            2026-11-12,Total balance,,0.00,INR,
        """.trimIndent()

        val parsed = CsvExporter.parseCsvImport(sample)
        assertEquals(2, parsed.size)
        assertEquals("Beach Villa", parsed[0].title)
        assertEquals(8400.0, parsed[0].amount, 1e-6)
        assertEquals("Me", parsed[0].payerName)
        assertEquals("Dinner, Seaside", parsed[1].title)
        assertEquals(3200.5, parsed[1].amount, 1e-6)
        assertEquals("Aarav", parsed[1].payerName)
    }
}
