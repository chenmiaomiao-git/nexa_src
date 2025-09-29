package com.nexa.sdk.jni

import com.nexa.sdk.bean.RerankConfig
import com.nexa.sdk.bean.ProfilingData

class Reranker {
    external fun create(modelPath: String, tokenizerPath: String, device: String?): Long
    external fun destroy(handle: Long)
    external fun rerank(
        handle: Long,
        query: String,
        documents: Array<String>,
        config: RerankConfig
    ): FloatArray?
    external fun getProfilingData(handle: Long, outData: ProfilingData): Int
    companion object {
        init {
            System.loadLibrary("llm_jni")
        }
    }
}