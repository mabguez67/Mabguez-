package com.example

import com.example.data.m3u.M3uParser
import com.example.data.m3u.PasteKind
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class M3uParserTest {

    @Test
    fun parseStandardAndExtendedM3u() {
        val sample = """
            #EXTM3U
            #EXTINF:-1 tvg-id="tf1.fr" tvg-name="TF1 HD" tvg-logo="https://img.example.com/tf1.png" group-title="France",TF1 Direct
            https://stream.example.com/tf1/master.m3u8
            #EXTINF:-1 group-title="Sport",BeIN Sports 1
            #EXTVLCOPT:http-user-agent=CustomAgent/2.0
            #EXTVLCOPT:http-referrer=https://example.com
            https://stream.example.com/bein1.ts
            #EXTINF:-1,Arte
            #EXTGRP:Culture
            https://stream.example.com/arte.m3u8|User-Agent=KodiUA&Referer=https://arte.tv
        """.trimIndent()

        val channels = M3uParser.parse(sample)
        assertEquals(3, channels.size)

        assertEquals("TF1 Direct", channels[0].name)
        assertEquals("France", channels[0].groupTitle)
        assertEquals("tf1.fr", channels[0].tvgId)
        assertEquals("https://img.example.com/tf1.png", channels[0].logoUrl)
        assertEquals("https://stream.example.com/tf1/master.m3u8", channels[0].streamUrl)

        assertEquals("BeIN Sports 1", channels[1].name)
        assertEquals("CustomAgent/2.0", channels[1].userAgent)
        assertEquals("https://example.com", channels[1].referrer)

        assertEquals("Arte", channels[2].name)
        assertEquals("Culture", channels[2].groupTitle)
        assertEquals("https://stream.example.com/arte.m3u8", channels[2].streamUrl)
        assertEquals("KodiUA", channels[2].userAgent)
        assertEquals("https://arte.tv", channels[2].referrer)

        val exported = M3uParser.exportToM3u(channels)
        assertTrue(exported.startsWith("#EXTM3U"))
        assertTrue(exported.contains("TF1 Direct"))
        assertTrue(exported.contains("https://stream.example.com/tf1/master.m3u8"))
    }

    @Test
    fun inspectPasteTypes() {
        assertEquals(PasteKind.EMPTY, M3uParser.inspectPastedInput("   ").kind)
        assertEquals(
            PasteKind.PLAYLIST_URL,
            M3uParser.inspectPastedInput("https://example.com/tv/list.m3u").kind
        )
        assertEquals(
            PasteKind.DIRECT_STREAM_URL,
            M3uParser.inspectPastedInput("https://example.com/live/channel.m3u8").kind
        )
        val m3u = "#EXTM3U\n#EXTINF:-1,Demo\nhttps://example.com/demo.m3u8"
        val inspection = M3uParser.inspectPastedInput(m3u)
        assertEquals(PasteKind.M3U_CONTENT, inspection.kind)
        assertEquals(1, inspection.detectedEntries)
    }
}
