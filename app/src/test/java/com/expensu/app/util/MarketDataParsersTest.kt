package com.expensu.app.util

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class MarketDataParsersTest {

    private val amfiSample = """
        Scheme Code;ISIN Div Payout/ ISIN Growth;ISIN Div Reinvestment;Scheme Name;Plan;Option;Net Asset Value;Date
        Open Ended Schemes(Equity Scheme - Large Cap Fund)
        Axis Mutual Fund
        120503;INF846K01EW2;-;Axis Bluechip Fund;Direct Plan;Growth Option;52.34;18-Dec-2026
        120465;INF846K01DL5;-;Axis Bluechip Fund;Regular Plan;Growth Option;48.12;18-Dec-2026
        Nippon India Mutual Fund
        118989;-;INF204K01FR3;Nippon India Nifty 50 Index Fund;Direct Plan;Growth Option;31.05;18-Dec-2026
    """.trimIndent()

    @Test
    fun `amfi rows are parsed and header or section lines skipped`() {
        val rows = MarketDataParsers.parseAmfiNav(amfiSample)
        assertEquals(3, rows.size)
        assertEquals(52.34, rows[0].nav, 0.0001)
        assertTrue(rows[0].schemeName.contains("Axis Bluechip Fund"))
        assertEquals("18-Dec-2026", rows[0].date)
    }

    @Test
    fun `yahoo price is read from chart meta`() {
        val json = """{"chart":{"result":[{"meta":{"regularMarketPrice":1246.0,"currency":"INR","symbol":"RELIANCE.NS"}}],"error":null}}"""
        assertEquals(1246.0, MarketDataParsers.parseYahooPrice(json)!!, 0.0001)
    }

    @Test
    fun `yahoo quote exposes previous close and change percent`() {
        val json = """{"chart":{"result":[{"meta":{"regularMarketPrice":1246.0,"chartPreviousClose":1230.0}}]}}"""
        val q = MarketDataParsers.parseYahooQuote(json)!!
        assertEquals(1246.0, q.price, 0.0001)
        assertEquals(1230.0, q.previousClose!!, 0.0001)
        assertEquals(1.30, q.changePct!!, 0.01)
    }

    @Test
    fun `last traded close wins over stale meta price`() {
        val json = """{"chart":{"result":[{"meta":{"regularMarketPrice":18.25,"chartPreviousClose":18.1},
            "indicators":{"quote":[{"close":[18.16,18.11,null,18.22]}]}}]}}"""
        val q = MarketDataParsers.parseYahooQuote(json)!!
        assertEquals(18.22, q.price, 0.0001)
    }

    @Test
    fun `malformed yahoo payload yields null`() {
        assertNull(MarketDataParsers.parseYahooPrice("""{"chart":{"result":[],"error":{"code":"Not Found"}}}"""))
        assertNull(MarketDataParsers.parseYahooPrice("not json"))
    }

    @Test
    fun `best match picks the closest scheme by token overlap`() {
        val rows = MarketDataParsers.parseAmfiNav(amfiSample)
        val match = MarketDataParsers.bestAmfiMatch("Nifty 50 Index Fund", rows)
        assertTrue(match!!.schemeName.startsWith("Nippon India Nifty 50 Index Fund"))
    }

    @Test
    fun `no confident match returns null`() {
        val rows = MarketDataParsers.parseAmfiNav(amfiSample)
        assertNull(MarketDataParsers.bestAmfiMatch("Quantum Gold Fund", rows))
    }
}
