package com.lastro.core.data

import com.lastro.core.model.AssetKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class QuoteParsingTest {

    @Test
    fun `simbolos do yahoo para B3, cripto e exterior`() {
        assertEquals("PETR4.SA", YahooQuoteRepository.yahooSymbol("petr4", AssetKind.STOCK))
        assertEquals("MXRF11.SA", YahooQuoteRepository.yahooSymbol(" MXRF11 ", AssetKind.REIT))
        assertEquals("AAPL34.SA", YahooQuoteRepository.yahooSymbol("AAPL34", AssetKind.STOCK))
        assertEquals("BTC-BRL", YahooQuoteRepository.yahooSymbol("btc", AssetKind.CRYPTO))
        assertEquals("ETH-USD", YahooQuoteRepository.yahooSymbol("ETH-USD", AssetKind.CRYPTO))
        assertEquals("AAPL", YahooQuoteRepository.yahooSymbol("AAPL", AssetKind.STOCK))
    }

    @Test
    fun `simbolos da brapi so para B3`() {
        assertEquals("PETR4", brapiSymbol("PETR4.SA", AssetKind.STOCK))
        assertEquals("HGLG11", brapiSymbol("hglg11", AssetKind.REIT))
        assertNull(brapiSymbol("BTC", AssetKind.CRYPTO))
        assertNull(brapiSymbol("VOD.L", AssetKind.STOCK))
        assertNull(brapiSymbol("AAPL", AssetKind.STOCK))
        assertNull(brapiSymbol("Tesouro IPCA+ 2035", AssetKind.TREASURY))
    }

    @Test
    fun `le o grafico do yahoo`() {
        val body = """
            {"chart":{"result":[{"meta":{"currency":"BRL","symbol":"PETR4.SA","exchangeName":"SAO",
            "regularMarketPrice":38.47,"regularMarketTime":1765569600,"chartPreviousClose":37.9,
            "previousClose":37.95,"longName":"Petróleo Brasileiro S.A. - Petrobras","shortName":"PETROBRAS PN"},
            "timestamp":[1765310400,1765396800,1765483200],
            "indicators":{"quote":[{"close":[37.5,null,38.47],"open":[37.1,37.6,37.9]}]}}],"error":null}}
        """.trimIndent()
        val q = assertNotNull(QuoteParsing.yahooChart(body))
        assertEquals("PETR4.SA", q.symbol)
        assertEquals(38.47, q.price, 1e-9)
        assertEquals(37.95, q.previousClose!!, 1e-9)
        assertEquals("BRL", q.currency)
        assertEquals("Petróleo Brasileiro S.A. - Petrobras", q.name)
        assertEquals(1765569600_000L, q.marketTimeMillis)
        assertEquals(listOf(37.5, 38.47), q.history)
    }

    @Test
    fun `yahoo sem resultado vira null`() {
        val body = """{"chart":{"result":null,"error":{"code":"Not Found","description":"No data found, symbol may be delisted"}}}"""
        assertNull(QuoteParsing.yahooChart(body))
        assertNull(QuoteParsing.yahooChart("não é json"))
    }

    @Test
    fun `le a cotacao da brapi`() {
        val body = """
            {"results":[{"currency":"BRL","shortName":"PETROBRAS   PN","longName":"Petróleo Brasileiro S.A. - Petrobras",
            "regularMarketPrice":38.47,"regularMarketPreviousClose":37.95,"regularMarketTime":"2026-12-12T20:07:00.000Z","symbol":"PETR4"}],
            "requestedAt":"2026-12-13T12:00:00.000Z","took":"0ms"}
        """.trimIndent()
        val q = assertNotNull(QuoteParsing.brapiQuote(body))
        assertEquals(38.47, q.price, 1e-9)
        assertEquals(37.95, q.previousClose!!, 1e-9)
        assertEquals("brapi", q.source)
        assertNotNull(q.marketTimeMillis)
    }

    private fun <T> assertNotNull(v: T?): T {
        org.junit.Assert.assertNotNull(v)
        return v!!
    }
}
