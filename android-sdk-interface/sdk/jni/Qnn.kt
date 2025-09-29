package com.nexa.sdk.jni

import com.nexa.sdk.bean.ChatMessage
import com.nexa.sdk.bean.GenerationConfig
import com.nexa.sdk.bean.LLMTokenCallback
import com.nexa.sdk.bean.LlmCreateInput
import com.nexa.sdk.bean.LlmGenerateResult
import com.nexa.sdk.bean.ModelConfig
import com.nexa.sdk.bean.SamplerConfig
import com.nexa.sdk.bean.ProfilingData

internal class Qnn {

    external fun create(llmCreateInputObj: LlmCreateInput): Long

    external fun destroy(handle: Long)
    external fun stopStream(handle: Long)
    external fun generate(
        handle: Long,
        prompt: String,
        config: GenerationConfig,
        cb: LLMTokenCallback
    ): LlmGenerateResult

    companion object {
        init {
            System.loadLibrary("qnn_jni")
        }
    }
}