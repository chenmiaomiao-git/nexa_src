package com.nexa.sdk

import com.nexa.sdk.bean.*
import com.nexa.sdk.jni.Llm
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.Closeable

/**
 * Wrapper around the native LLM JNI facade.
 *
 * Responsibilities:
 * - Manage native handle lifecycle (create/destroy/reset).
 * - Provide streaming generation as a Kotlin [Flow].
 * - Expose chat-template formatting with tool support.
 */
class LlmWrapper private constructor(
    private val llmCreateInput: LlmCreateInput,
    private val dispatcher: CoroutineDispatcher
) : Closeable {

    private val llm = Llm()
    private var handle: Long = 0

    companion object {
        @JvmStatic
        fun builder() = Builder()
    }

    /**
     * Builder for [LlmWrapper].
     *
     * Usage:
     * ```
     * val wrapper = LlmWrapper.builder()
     *   .llmCreateInput(input)
     *   .dispatcher(Dispatchers.IO)
     *   .build()
     *   .getOrThrow()
     * ```
     */
    class Builder {
        private var llmCreateInput: LlmCreateInput? = null
        private var dispatcher: CoroutineDispatcher = Dispatchers.IO

        fun llmCreateInput(llmCreateInput: LlmCreateInput) =
            apply { this.llmCreateInput = llmCreateInput }

        fun dispatcher(dispatcher: CoroutineDispatcher) =
            apply { this.dispatcher = dispatcher }

        /**
         * Creates and initializes the native LLM handle off the main thread.
         */
        suspend fun build(): Result<LlmWrapper> = withContext(dispatcher) {
            runCatching {
                val input = llmCreateInput ?: error("modelPath required")
                val wrapper = LlmWrapper(input, dispatcher)
                wrapper.handle = wrapper.llm.create(input)
                wrapper
            }
        }
    }

    /**
     * Streaming text generation exposed as a [Flow].
     *
     * Emissions:
     * - [LlmStreamResult.Token] for each token.
     * - [LlmStreamResult.Completed] when done (with profiling if available).
     * - [LlmStreamResult.Error] on failure.
     *
     * Cancelling the flow will call [stopStream] to notify native code.
     */
    fun generateStreamFlow(
        prompt: String,
        config: GenerationConfig
    ): Flow<LlmStreamResult> = callbackFlow {
        withContext(dispatcher) {
            if (handle == 0L) {
                trySend(LlmStreamResult.Error(IllegalStateException("LLM not initialized")))
                close()
                return@withContext
            }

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
                llm.generate(handle, prompt, config, callback)
            } catch (e: Exception) {
                trySend(LlmStreamResult.Error(e))
                close()
            }
        }

        awaitClose {
           close()
        }
    }

    /**
     * Formats a chat prompt using the model's chat template.
     *
     * @param messages Chat message array expected by the native side.
     * @param tools Optional tool JSON; pass null for no tools.
     * @param enableThinking Enables “thinking” mode if supported by the backend.
     */
    suspend fun applyChatTemplate(
        messages: Array<ChatMessage>,
        tools: String?,
        enableThinking: Boolean
    ): Result<LlmApplyChatTemplateOutput> =
        withContext(dispatcher) {
            if (handle == 0L) {
                return@withContext Result.failure(IllegalStateException("LLM not initialized"))
            }
            runCatching { llm.applyChatTemplate(handle, messages, tools, enableThinking) }
        }

    /** Requests cancellation of an active streaming generation. */
    suspend fun stopStream() = withContext(dispatcher) {
        if (handle == 0L) return@withContext Result.success(Unit)
        runCatching { llm.stopStream(handle) }
    }

    /** Resets the native model/session state. */
    suspend fun reset() = withContext(dispatcher) {
        if (handle != 0L) llm.reset(handle)
    }

    /** Releases native resources. */
    override fun close() {
        destroy()
    }

    /** Destroys the native instance and clears the handle. */
    fun destroy() {
        if (handle != 0L) {
            llm.destroy(handle)
            handle = 0L
        }
    }
}