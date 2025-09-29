package com.nexa.sdk.bean


data class VlmCreateInput(
    override val model_path: String?, // Path to the model file
    val mmproj_path: String?,         // Path to the mmproj file
    override val config: ModelConfig,   // Model configuration
    override val plugin_id: String?,  // Plugin to use for the model
    override val device_id: String? = null, // Device to use for the model
) : CreateInputBase
