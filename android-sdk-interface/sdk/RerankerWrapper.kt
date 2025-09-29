package com.nexa.sdk

import com.nexa.sdk.bean.ProfilingData
import com.nexa.sdk.bean.RerankConfig
import com.nexa.sdk.jni.Reranker
import kotlinx.coroutines.CoroutineDispatcher
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.Closeable

class RerankerWrapper private constructor(
    private val modelPath: String,
    private val tokenizerPath: String,
    private val device: String?,
    private val dispatcher: CoroutineDispatcher
) : Closeable {

    private val reranker = Reranker()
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

        suspend fun build(): Result<RerankerWrapper> = withContext(dispatcher) {
            try {
                val wrapper = RerankerWrapper(
                    modelPath ?: throw IllegalArgumentException("modelPath required"),
                    tokenizerPath ?: throw IllegalArgumentException("tokenizerPath required"),
                    device,
                    dispatcher
                )
                wrapper.handle = wrapper.reranker.create(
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

    suspend fun rerank(
        query: String,
        documents: Array<String>,
        config: RerankConfig
    ): Result<FloatArray> = withContext(dispatcher) {
        runCatching {
            reranker.rerank(handle, query, documents, config)
                ?: throw IllegalStateException("JNI returned null rerank result")
        }
    }
//    suspend fun getProfilingData(): Result<ProfilingData> = withContext(dispatcher) {
//        runCatching {
//            val data = ProfilingData()
//            val ret = reranker.getProfilingData(handle, data)
//            if (ret == 0) data else throw RuntimeException("JNI error: $ret")
//        }
//    }
    override fun close() {
        destroy()
    }

    fun destroy() {
        if (handle != 0L) {
            reranker.destroy(handle)
            handle = 0L
        }
    }
}