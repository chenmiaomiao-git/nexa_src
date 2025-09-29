package com.nexa.sdk.bean

data class LlmCreateInput(
    override val model_path: String,
    val tokenizer_path: String? = null,
    override val config: ModelConfig,
    override val plugin_id: String? = null,
    override val device_id: String?= null,
) : CreateInputBase
