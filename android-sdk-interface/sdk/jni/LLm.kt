package com.nexa.sdk.jni

import com.nexa.sdk.bean.ChatMessage
import com.nexa.sdk.bean.GenerationConfig
import com.nexa.sdk.bean.LLMTokenCallback
import com.nexa.sdk.bean.LlmApplyChatTemplateOutput
import com.nexa.sdk.bean.LlmCreateInput
import com.nexa.sdk.bean.LlmGenerateResult
import com.nexa.sdk.bean.ModelConfig
import com.nexa.sdk.bean.SamplerConfig
import com.nexa.sdk.bean.ProfilingData

internal class Llm {

    external fun create(
        llmCreateInput: LlmCreateInput
    ): Long

    external fun destroy(handle: Long)
    external fun generate(
        handle: Long,
        prompt: String,
        config: GenerationConfig,
        cb: LLMTokenCallback
    ): LlmGenerateResult

    external fun reset(handle: Long)
    external fun applyChatTemplate(
        handle: Long,
        messages: Array<ChatMessage>,
        tools: String?,
        enableThinking: Boolean
    ): LlmApplyChatTemplateOutput

    external fun stopStream(handle: Long)

    companion object {
        init {
            System.loadLibrary("llm_jni")
        }
    }
//    external fun saveKvCache(handle: Long, path: String): Int
//    external fun loadKvCache(handle: Long, path: String): Int
//
//    external fun setLora(handle: Long, id: Int)
//    external fun addLora(handle: Long, path: String): Int
//    external fun removeLora(handle: Long, id: Int)
    // TODO: Implement LoRA listing when LoRA support is added.
    // external fun listLoras(handle: Long): IntArray

    //    external fun setSampler(handle: Long, cfg: SamplerConfig)
//    external fun resetSampler(handle: Long)

}