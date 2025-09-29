package com.nexa.sdk

import android.util.Log
import com.nexa.sdk.bean.ChatMessage
import com.nexa.sdk.bean.GenerationConfig
import com.nexa.sdk.bean.LLMTokenCallback
import com.nexa.sdk.bean.LlmCreateInput
import com.nexa.sdk.bean.LlmGenerateResult
import com.nexa.sdk.bean.LlmStreamResult
import com.nexa.sdk.bean.ModelConfig
import com.nexa.sdk.bean.ProfilingData
import com.nexa.sdk.bean.SamplerConfig
import com.nexa.sdk.jni.Qnn
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.Closeable

class QnnWrapper private constructor(
    private val llmCreateInput: LlmCreateInput,
    private val dispatcher: CoroutineDispatcher
) : Closeable {

    private val qnn = Qnn()
    private var handle: Long = 0

    companion object {
        @JvmStatic
        fun builder() = Builder()
    }

    class Builder {
        private var llmCreateInput: LlmCreateInput? = null
        private var dispatcher: CoroutineDispatcher = Dispatchers.IO

        fun llmCreateInput(llmCreateInput: LlmCreateInput) =
            apply { this.llmCreateInput = llmCreateInput }

        fun dispatcher(dispatcher: CoroutineDispatcher) = apply { this.dispatcher = dispatcher }

        suspend fun build(): Result<QnnWrapper> = withContext(dispatcher) {
            try {
                val input = llmCreateInput ?: throw IllegalArgumentException("modelPath required")
                val wrapper = QnnWrapper(input, dispatcher)
                wrapper.handle = wrapper.qnn.create(input)
                Result.success(wrapper)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    fun generateStreamFlow(
        prompt: String,
        config: GenerationConfig
    ): Flow<LlmStreamResult> = callbackFlow {
        withContext(dispatcher) {
            val callback = object : LLMTokenCallback {
                override fun onToken(token: String): Boolean {
                    trySend(LlmStreamResult.Token(token))
                    return true
                }

                override fun onComplete(result: LlmGenerateResult) {
                    trySend(LlmStreamResult.Completed(result.profileData))
                    close()
                }
            }
            try {
                qnn.generate(handle, prompt, config, callback)
            } catch (e: Exception) {
                trySend(LlmStreamResult.Error(e))
                close()
            }

        }
        awaitClose {
            close()
        }
    }

    override fun close() {
        destroy()
    }

    suspend fun stopStream() = withContext(dispatcher) {
        runCatching { qnn.stopStream(handle) }
    }

    fun destroy() {
        if (handle != 0L) {
            qnn.destroy(handle)
            handle = 0L
        }
    }
}