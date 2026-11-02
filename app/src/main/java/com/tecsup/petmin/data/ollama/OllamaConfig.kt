package com.tecsup.petmin.data.ollama

import com.tecsup.petmin.BuildConfig

object OllamaConfig {
    val baseUrl: String = BuildConfig.OLLAMA_BASE_URL
    val model: String = BuildConfig.OLLAMA_MODEL
}
