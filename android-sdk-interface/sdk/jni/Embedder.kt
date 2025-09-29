package com.nexa.sdk.jni

import com.nexa.sdk.bean.EmbeddingConfig
import com.nexa.sdk.bean.ProfilingData
internal class Embedder {

    external fun create(modelPath: String, tokenizerPath: String?, device: String?): Long
    external fun destroy(handle: Long)
    external fun embed(handle: Long, texts: Array<String>, config: EmbeddingConfig): FloatArray
    external fun embeddingDim(handle: Long): Int
    external fun setLora(handle: Long, loraId: Int)
    external fun addLora(handle: Long, loraPath: String): Int
    external fun removeLora(handle: Long, loraId: Int)
    external fun listLoras(handle: Long): IntArray
    external fun getProfilingData(handle: Long, outData: ProfilingData): Int
    companion object {
        init {
            System.loadLibrary("llm_jni")
        }
    }
}