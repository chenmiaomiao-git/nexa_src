package com.nexa.sdk

import com.nexa.sdk.bean.*
import com.nexa.sdk.jni.Vlm
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.withContext
import java.io.Closeable

/**
 * Wrapper class around the native VLM (Vision-Language Model) interface.
 *
 * Manages native VLM lifecycle, generation requests, streaming output,
 * and chat template application.
 */
class VlmWrapper private constructor(
    private val vlmCreateInput: VlmCreateInput,
    private val dispatcher: CoroutineDispatcher
) : Closeable {

    private val vlm = Vlm()
    private var handle: Long = 0

    companion object {
        fun builder() = Builder()
    }

    /**
     * Builder for creating a [VlmWrapper] instance.
     *
     * Example:
     * ```
     * val wrapper = VlmWrapper.builder()
     *     .vlmCreateInput(input)
     *     .dispatcher(Dispatchers.IO)
     *     .build()
     * ```
     */
    class Builder {
        private var vlmCreateInput: VlmCreateInput? = null
        private var dispatcher: CoroutineDispatcher = Dispatchers.IO

        /** Sets the VLM creation input (required). */
        fun vlmCreateInput(vlmCreateInput: VlmCreateInput) =
            apply { this.vlmCreateInput = vlmCreateInput }

        /** Sets the coroutine dispatcher (default = [Dispatchers.IO]). */
        fun dispatcher(dispatcher: CoroutineDispatcher) = apply { this.dispatcher = dispatcher }

        /**
         * Builds a [VlmWrapper] instance asynchronously.
         *
         * @return [Result] containing either a successfully created [VlmWrapper]
         *         or an exception if creation fails.
         */
        suspend fun build(): Result<VlmWrapper> = withContext(dispatcher) {
            try {
                val input = vlmCreateInput ?: throw IllegalArgumentException("modelPath required")
                val wrapper = VlmWrapper(input, dispatcher)
                wrapper.handle = wrapper.vlm.create(input)
                Result.success(wrapper)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    /**
     * Generates tokens in a streaming fashion as a [Flow].
     *
     * - Uses [callbackFlow] to receive tokens from native VLM callbacks.
     * - Sends [LlmStreamResult.Token] events for each new token.
     * - Emits [LlmStreamResult.Completed] when generation finishes.
     * - Emits [LlmStreamResult.Error] if an exception occurs.
     *
     * @param prompt Input text prompt.
     * @param config Generation configuration.
     */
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
                vlm.generate(handle, prompt, config, callback)
            } catch (e: Exception) {
                trySend(LlmStreamResult.Error(e))
                close()
            }
        }
        awaitClose { close() }
    }

    /**
     * Applies a chat template on a set of chat messages.
     *
     * @param messages Array of [VlmChatMessage].
     * @param tools JSON string describing tools, nullable.
     * @param enableThinking Whether to enable "thinking" mode.
     *
     * @return [Result] containing [LlmApplyChatTemplateOutput].
     */
    suspend fun applyChatTemplate(
        messages: Array<VlmChatMessage>,
        tools: String?,
        enableThinking: Boolean
    ): Result<LlmApplyChatTemplateOutput> =
        withContext(dispatcher) {
            runCatching {
                vlm.applyChatTemplate(handle, messages, tools, enableThinking)
            }
        }

    /** Resets the VLM state. */
    suspend fun reset() = withContext(dispatcher) { vlm.reset(handle) }

    /**
     * Stops an ongoing streaming generation if any.
     *
     * @return [Result] indicating success or failure.
     */
    suspend fun stopStream() = withContext(dispatcher) {
        runCatching { vlm.stopStream(handle) }
    }

    /** Releases native resources when closed. */
    override fun close() {
        destroy()
    }

    /** Destroys the native VLM instance and clears the handle. */
    fun destroy() {
        if (handle != 0L) {
            vlm.destroy(handle)
            handle = 0L
        }
    }
}