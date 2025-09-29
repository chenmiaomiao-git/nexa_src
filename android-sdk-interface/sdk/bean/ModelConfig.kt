package com.nexa.sdk.bean

/**
 * Model configuration corresponding to the native `ml_ModelConfig` struct.
 */
data class ModelConfig(
    /** Text context size, 0 = use model default */
    var nCtx: Int = 0,

    /** Number of threads used for text generation */
    var nThreads: Int = 0,

    /** Number of threads used for batch processing */
    var nThreadsBatch: Int = 0,

    /** Maximum logical batch size submitted to llama_decode */
    var nBatch: Int = 512,

    /** Maximum physical batch size supported by backend */
    var nUBatch: Int = 512,

    /** Maximum number of distinct sequences (states) */
    var nSeqMax: Int = 1,

    /** Number of layers to offload to GPU, 0 = all on CPU */
    var nGpuLayers: Int = 0,

    /** Path to the chat template file (optional) */
    val chat_template_path: String = "",

    /** Content of the chat template file (optional) */
    val chat_template_content: String = "",

    /** System library path for QNN (optional) */
    val system_library_path: String = "",

    /** Backend library path for QNN (optional) */
    val backend_library_path: String = "",

    /** Extension library path for QNN (optional) */
    val extension_library_path: String = "",

    /** Config file path for QNN (optional) */
    val config_file_path: String = "",

    /** Embedded tokens path for QNN (optional) */
    val embedded_tokens_path: String = "",

    /** Maximum number of tokens to generate */
    val max_tokens: Int = 0,

    /** Enable "thinking" mode for more detailed reasoning */
    val enable_thinking: Boolean = true,

    val verbose: Boolean = false
)