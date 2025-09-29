package com.nexa.sdk

import com.nexa.sdk.bean.EmbeddingConfig
import com.nexa.sdk.bean.ProfilingData
import com.nexa.sdk.jni.Embedder
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.Closeable

class EmbedderWrapper private constructor(
    private val modelPath: String,
    private val tokenizerPath: String?,
    private val device: String?,
    private val dispatcher: CoroutineDispatcher
) : Closeable {

    private val embedder = Embedder()
    private var handle: Long = 0

    companion object {
        fun builder() = Builder()
    }

    class Builder {
        var modelPath: String? = null
        var tokenizerPath: String? = null
        var device: String? = null
        var dispatcher: CoroutineDispatcher = Dispatchers.IO

        fun modelPath(path: String) = apply { this.modelPath = path }
        fun tokenizerPath(path: String) = apply { this.tokenizerPath = path }
        fun device(dev: String) = apply { this.device = dev }
        fun dispatcher(dispatcher: CoroutineDispatcher) = apply { this.dispatcher = dispatcher }

        suspend fun build(): Result<EmbedderWrapper> = withContext(dispatcher) {
            try {
                val wrapper = EmbedderWrapper(
                    modelPath ?: throw IllegalArgumentException("modelPath required"),
                    tokenizerPath,
                    device,
                    dispatcher
                )
                wrapper.handle = wrapper.embedder.create(
                    wrapper.modelPath,
                    wrapper.tokenizerPath,
                    wrapper.device
                )
                Result.success(wrapper)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }
    }

    suspend fun embed(texts: Array<String>, config: EmbeddingConfig): Result<FloatArray> =
        withContext(dispatcher) {
            runCatching { embedder.embed(handle, texts, config) }
        }

    suspend fun embeddingDim(): Result<Int> = withContext(dispatcher) {
        runCatching { embedder.embeddingDim(handle) }
    }

    suspend fun setLora(loraId: Int): Result<Unit> = withContext(dispatcher) {
        runCatching { embedder.setLora(handle, loraId) }
    }

    suspend fun addLora(loraPath: String): Result<Int> = withContext(dispatcher) {
        runCatching { embedder.addLora(handle, loraPath) }
    }

    suspend fun removeLora(loraId: Int): Result<Unit> = withContext(dispatcher) {
        runCatching { embedder.removeLora(handle, loraId) }
    }

    suspend fun listLoras(): Result<IntArray> = withContext(dispatcher) {
        runCatching { embedder.listLoras(handle) }
    }
//    suspend fun getProfilingData(): Result<ProfilingData> = withContext(dispatcher) {
//        runCatching {
//            val data = ProfilingData()
//            val ret = embedder.getProfilingData(handle, data)
//            if (ret == 0) data else throw RuntimeException("JNI error: $ret")
//        }
//    }
    override fun close() {
        destroy()
    }

    fun destroy() {
        if (handle != 0L) {
            embedder.destroy(handle)
            handle = 0L
        }
    }
}