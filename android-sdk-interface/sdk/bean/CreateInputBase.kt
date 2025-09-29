package com.nexa.sdk.bean

interface CreateInputBase {
    val model_path: String?
    val config: ModelConfig
    val plugin_id: String?
    val device_id: String?
}