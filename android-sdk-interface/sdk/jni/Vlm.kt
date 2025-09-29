package com.nexa.sdk.jni

import com.nexa.sdk.bean.ChatMessage
import com.nexa.sdk.bean.GenerationConfig
import com.nexa.sdk.bean.LLMTokenCallback
import com.nexa.sdk.bean.LlmApplyChatTemplateOutput
import com.nexa.sdk.bean.LlmCreateInput
import com.nexa.sdk.bean.LlmGenerateResult
import com.nexa.sdk.bean.SamplerConfig
import com.nexa.sdk.bean.ProfilingData
import com.nexa.sdk.bean.VlmChatMessage
import com.nexa.sdk.bean.VlmCreateInput

internal class Vlm {
    external fun create(
        vlmCreateInput: VlmCreateInput
    ): Long

    external fun destroy(handle: Long)
    external fun reset(handle: Long)


    external fun generate(
        handle: Long,
        prompt: String,
        config: GenerationConfig,
        cb: LLMTokenCallback
    ): LlmGenerateResult

    external fun applyChatTemplate(
        handle: Long,
        messages: Array<VlmChatMessage>,
        tools: String?,
        enableThinking: Boolean
    ): LlmApplyChatTemplateOutput

    external fun stopStream(handle: Long)

    //    external fun embed(handle: Long, texts: Array<String>): FloatArray?
//    external fun setSampler(handle: Long, cfg: SamplerConfig)
//    external fun resetSampler(handle: Long)
    //    external fun encode(handle: Long, text: String, outTokens: IntArray): Int
//    external fun decode(handle: Long, tokens: IntArray, length: Int): String?

    companion object {
        init {
            System.loadLibrary("llm_jni")
        }
    }
}