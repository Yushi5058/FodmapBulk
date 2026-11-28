package com.fodmapbulk.app

import com.fodmapbulk.app.data.remote.AiProvider
import com.fodmapbulk.app.data.remote.normalizeAiBaseUrl
import com.fodmapbulk.app.data.repository.AiConfigStore
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AiProviderConfigTest {

    @Test
    fun defaultProviderIsFreeOllamaButOffUntilEnabled() {
        val store = AiConfigStore(null)
        assertEquals(AiProvider.OLLAMA, store.provider)
        assertEquals("gpt-oss:20b", store.model)
        assertTrue(store.baseUrl.endsWith("/v1/"))
        assertFalse(store.enabled)
        assertFalse(store.isCloudReady())
        assertEquals("Offline coach · Ollama disabled", store.configurationStatus())

        store.setEnabled(true)
        assertTrue(store.isCloudReady())
        assertEquals("Ollama · gpt-oss:20b", store.configurationStatus())
    }

    @Test
    fun providerSwitchUpdatesStatusAndKeyRules() {
        val store = AiConfigStore(null)

        store.applySettings(
            provider = AiProvider.XAI,
            baseUrl = "https://api.x.ai/v1",
            model = "grok-4.7",
            apiKey = "test-key",
            enabled = true
        )
        assertEquals(AiProvider.XAI, store.provider)
        assertEquals("https://api.x.ai/v1/", store.baseUrl)
        assertEquals("Grok · grok-4.7", store.configurationStatus())
        assertTrue(store.isCloudReady())

        store.setApiKey("")
        assertFalse(store.isCloudReady())
        assertEquals("Offline coach · no Grok key", store.configurationStatus())

        store.applySettings(
            provider = AiProvider.OLLAMA,
            baseUrl = "http://192.168.1.20:11434/v1",
            model = "gpt-oss:20b",
            apiKey = "",
            enabled = true
        )
        assertEquals(AiProvider.OLLAMA, store.provider)
        assertEquals("http://192.168.1.20:11434/v1/", store.baseUrl)
        assertEquals("Ollama · gpt-oss:20b", store.configurationStatus())
        assertTrue(store.isCloudReady())
    }

    @Test
    fun unknownProviderFallsBackToOllamaAndCustomBaseUrlCanBeBlank() {
        assertEquals(AiProvider.OLLAMA, AiProvider.fromRaw("whatever"))
        assertEquals(AiProvider.XAI, AiProvider.fromRaw("grok"))
        assertEquals("", normalizeAiBaseUrl("", AiProvider.CUSTOM))
        assertEquals(
            "http://localhost:11434/v1/",
            normalizeAiBaseUrl("", AiProvider.OLLAMA)
        )
    }
}
