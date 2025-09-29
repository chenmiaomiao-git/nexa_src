# Android

## 概述

NexaAI Android 绑定为在 Android 平台上运行 AI 模型提供了完整的解决方案，支持大语言模型 (LLM)、视觉语言模型 (VLM)、文本嵌入和重排序任务。

## 开发状态

✅ **可用**: SDK 现已发布到 Maven Central，可用于生产环境。

**当前状态**: 生产就绪
- 核心功能已实现
- JNI 绑定完成
- Kotlin API 包装器就绪
- 已发布到 Maven Central
- 可通过依赖管理获取

## 功能特性

- **多模型支持**: LLM、VLM、嵌入模型、重排序模型
- **流式生成**: 基于 Kotlin Flow 的实时流式输出
- **协程支持**: 基于 Kotlin 协程的完全异步 API
- **构建器模式**: 简洁易用的构建器 API
- **Android 优化**: 针对 Android 优化的内存和性能管理
- **JNI 桥接**: 高效的 C++ 到 Kotlin 桥接

## 快速开始

### 1. 添加依赖

SDK 现已在 Maven Central 上可用。将依赖添加到您的 `build.gradle.kts`:

```kotlin
dependencies {
    // 来自 Maven Central 的 Nexa AI SDK
    implementation("io.github.nfl-nexa:core:0.0.2")
}
```

**注意**: 确保您的项目在 `settings.gradle.kts` 中配置了 Maven Central 仓库:

```kotlin
dependencyResolutionManagement {
    repositories {
        google()
        mavenCentral()
    }
}
```

### 2. 配置原生库 (jniLibs)

SDK 需要原生库才能正常工作。配置您的 `build.gradle.kts`:

```kotlin
android {
    // ... 其他配置
    
    sourceSets {
        getByName("main") {
            jniLibs.srcDirs("src/main/jniLibs")
        }
    }
    
    packagingOptions {
        jniLibs.useLegacyPackaging = true
    }
}
```

**重要**: 创建 `src/main/jniLibs/arm64-v8a/` 目录并添加 `libomp.so` 文件:

```bash
mkdir -p src/main/jniLibs/arm64-v8a
# 将 libomp.so 复制到此目录
```

### 3. 初始化 SDK 环境

**关键**: 在使用任何 AI 模型之前，您必须初始化 SDK 环境:

```kotlin
import android.system.Os
import java.io.File

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // 初始化 Nexa SDK 环境 - 必需
        initNexaSdk()
        
        // ... 其余代码
    }
    
    private fun initNexaSdk() {
        try {
            val nativeLibPath = applicationInfo.nativeLibraryDir
            Os.setenv("ADSP_LIBRARY_PATH", nativeLibPath, true)
            Os.setenv("LD_LIBRARY_PATH", nativeLibPath, true)
            Os.setenv("NEXA_PLUGIN_PATH", nativeLibPath, true)
            Log.d("MainActivity", "Nexa SDK environment initialized")
            Log.d("MainActivity", "Native library path: $nativeLibPath")
            
            // 验证原生库是否可用
            val libDir = File(nativeLibPath)
            if (libDir.exists() && libDir.isDirectory) {
                val files = libDir.listFiles()
                Log.d("MainActivity", "Native libraries found: ${files?.size}")
            }
        } catch (e: Exception) {
            Log.e("MainActivity", "Failed to initialize Nexa SDK environment", e)
        }
    }
}
```

**⚠️ 关键**: 如果没有正确的 SDK 初始化，模型加载将失败，错误代码为 `-100001` 和 `-100000`。

### 4. 基本用法

```kotlin
import com.nexa.sdk.*
import kotlinx.coroutines.*

class MainActivity : AppCompatActivity() {
    private var llm: LlmWrapper? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // 在后台线程中初始化模型
        lifecycleScope.launch(Dispatchers.IO) {
            llm = LlmWrapper.builder()
                .llmCreateInput(LlmCreateInput(
                    model_path = "/path/to/model.gguf",
                    config = ModelConfig()
                ))
                .build()
                .getOrThrow()
        }
    }
    
    private fun generateText() {
        lifecycleScope.launch {
            llm?.generateStreamFlow("Hello, world!", GenerationConfig())
                ?.collect { result ->
                    when (result) {
                        is LlmStreamResult.Token -> {
                            // 用生成的文本更新 UI
                            runOnUiThread { 
                                textView.append(result.text) 
                            }
                        }
                        is LlmStreamResult.Completed -> {
                            // 生成完成
                            Log.d("LLM", "Generation completed")
                        }
                        is LlmStreamResult.Error -> {
                            // 处理错误
                            Log.e("LLM", "Generation error", result.throwable)
                        }
                    }
                }
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        llm?.close() // 释放资源
    }
}
```

## API 参考

### LlmWrapper - 大语言模型

#### 创建实例

```kotlin
val llm = LlmWrapper.builder()
    .llmCreateInput(LlmCreateInput(
        model_path = "/path/to/model.gguf",
        tokenizer_path = "/path/to/tokenizer", // 可选
        config = ModelConfig(
            nGpuLayers = 0, // GPU 层数
            nCtx = 2048     // 上下文长度
        ),
        plugin_id = "llama-cpp", // 插件 ID
        device_id = "cpu"         // 设备 ID
    ))
    .dispatcher(Dispatchers.IO) // 协程调度器
    .build()
    .getOrThrow()
```

#### 流式生成

```kotlin
// 流式文本生成
llm.generateStreamFlow(prompt, GenerationConfig(
    maxTokens = 100,
    samplerConfig = SamplerConfig(
        temperature = 0.7f,
        topP = 0.9f
    )
)).collect { result ->
    when (result) {
        is LlmStreamResult.Token -> print(result.text)
        is LlmStreamResult.Completed -> println("Completed")
        is LlmStreamResult.Error -> println("Error: ${result.throwable}")
    }
}
```

#### 聊天模板

```kotlin
val messages = arrayOf(
    ChatMessage(role = "system", content = "You are a helpful assistant"),
    ChatMessage(role = "user", content = "Hello!")
)

val formattedPrompt = llm.applyChatTemplate(
    messages = messages,
    tools = null,
    enableThinking = false
).getOrThrow()

println(formattedPrompt.formattedText)
```

### EmbedderWrapper - 嵌入模型

#### 创建实例

```kotlin
val embedder = EmbedderWrapper.builder()
    .modelPath("/path/to/embedding_model")
    .tokenizerPath("/path/to/tokenizer") // 可选
    .device("cpu")
    .build()
    .getOrThrow()
```

#### 批量嵌入

```kotlin
val texts = arrayOf("Hello world", "AI is amazing")
val embeddings = embedder.embed(texts, EmbeddingConfig())
    .getOrThrow()

// 获取嵌入维度
val dim = embedder.embeddingDim().getOrThrow()
println("Embedding dimension: $dim")
```

#### LoRA 支持

```kotlin
// 添加 LoRA 适配器
val loraId = embedder.addLora("/path/to/lora.bin").getOrThrow()

// 设置当前 LoRA
embedder.setLora(loraId).getOrThrow()

// 列出所有 LoRA
val loraIds = embedder.listLoras().getOrThrow()
```

### VlmWrapper - 视觉语言模型

#### 创建实例

```kotlin
val vlm = VlmWrapper.builder()
    .vlmCreateInput(VlmCreateInput(
        model_path = "/path/to/vlm_model.gguf",
        mmproj_path = "/path/to/mmproj.gguf", // 多模态投影层
        config = ModelConfig(),
        plugin_id = "llama-cpp"
    ))
    .build()
    .getOrThrow()
```

#### 视觉问答

```kotlin
val messages = arrayOf(
    VlmChatMessage(
        role = "user",
        content = "What's in this image?",
        imagePath = "/path/to/image.jpg"
    )
)

val formattedPrompt = vlm.applyChatTemplate(messages, null, false)
    .getOrThrow()

vlm.generateStreamFlow(formattedPrompt.formattedText, GenerationConfig())
    .collect { result ->
        when (result) {
            is LlmStreamResult.Token -> print(result.text)
            is LlmStreamResult.Completed -> println("Answer completed")
            is LlmStreamResult.Error -> println("Error: ${result.throwable}")
        }
    }
```

### RerankerWrapper - 重排序模型

#### 创建实例

```kotlin
val reranker = RerankerWrapper.builder()
    .modelPath("/path/to/rerank_model")
    .tokenizerPath("/path/to/tokenizer") // 必需
    .device("cpu")
    .build()
    .getOrThrow()
```

#### 文档重排序

```kotlin
val query = "History of artificial intelligence"
val documents = arrayOf(
    "Artificial intelligence is a branch of computer science...",
    "Machine learning is a core technology of AI...",
    "Deep learning has driven rapid AI development..."
)

val scores = reranker.rerank(query, documents, RerankConfig())
    .getOrThrow()

// 按分数排序文档
val rankedDocs = documents.zip(scores.toList())
    .sortedByDescending { it.second }
    .map { it.first }
```

## 配置选项

### ModelConfig

```kotlin
ModelConfig(
    nGpuLayers = 0,          // GPU 层数 (0 = 仅 CPU)
    nCtx = 2048,            // 上下文长度
    nBatch = 512,           // 批处理大小
    nThreads = 4            // 线程数
)
```

### GenerationConfig

```kotlin
GenerationConfig(
    maxTokens = 100,         // 最大生成 token 数
    stopWords = arrayOf("</s>", "<|endoftext|>"), // 停止词
    samplerConfig = SamplerConfig(
        temperature = 0.7f,      // 温度参数
        topP = 0.9f,            // Top-p 采样
        topK = 40,              // Top-k 采样
        repetitionPenalty = 1.1f // 重复惩罚
    )
)
```

### EmbeddingConfig

```kotlin
EmbeddingConfig(
    normalize = true,        // 是否标准化
    batchSize = 32          // 批处理大小
)
```

## 最佳实践

### 1. 生命周期管理

```kotlin
class MainActivity : AppCompatActivity() {
    private var llm: LlmWrapper? = null
    
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        
        // 在后台线程中初始化
        lifecycleScope.launch(Dispatchers.IO) {
            llm = LlmWrapper.builder()
                .llmCreateInput(input)
                .build()
                .getOrThrow()
        }
    }
    
    override fun onDestroy() {
        super.onDestroy()
        llm?.close() // 重要: 释放资源
    }
}
```

### 2. 错误处理

```kotlin
lifecycleScope.launch {
    val result = llm?.generateStreamFlow(prompt, config)
        ?.catch { e ->
            Log.e("LLM", "Generation error", e)
            // 处理错误
        }
        ?.collect { streamResult ->
            when (streamResult) {
                is LlmStreamResult.Token -> updateUI(streamResult.text)
                is LlmStreamResult.Completed -> onComplete()
                is LlmStreamResult.Error -> handleError(streamResult.throwable)
            }
        }
}
```

### 3. 性能优化

```kotlin
// 使用适当的调度器
val llm = LlmWrapper.builder()
    .llmCreateInput(input)
    .dispatcher(Dispatchers.IO) // 用于 I/O 密集型操作
    .build()
    .getOrThrow()

// 嵌入的批处理
val embeddings = embedder.embed(texts, config)
    .getOrThrow()
```

### 4. 内存管理

```kotlin
// 及时释放资源
try {
    val llm = LlmWrapper.builder()
        .llmCreateInput(input)
        .build()
        .getOrThrow()
    
    // 使用模型...
    
} finally {
    llm?.close() // 确保资源被释放
}
```

## 构建配置

### Gradle 配置

```kotlin
android {
    compileSdk = 35
    minSdk = 27
    
    defaultConfig {
        ndk {
            abiFilters += listOf("arm64-v8a")
        }
    }
    
    externalNativeBuild {
        cmake {
            cppFlags += "-std=c++17"
            arguments += listOf(
                "-DNEXA_DL=ON",
                "-DNEXA_ANDROID=ON"
            )
        }
    }
}
```

### 必需权限

```xml
<uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE" />
<uses-permission android:name="android.permission.WRITE_EXTERNAL_STORAGE" />
```

## 示例项目

查看 `Example` 目录获取完整的示例项目，展示如何在实际应用中使用 NexaAI Android 绑定。

## 故障排除

### 常见问题

#### 1. 模型加载失败，错误代码 -100001/-100000

**问题**: 模型初始化失败，错误代码为 `-100001` (无效输入) 或 `-100000` (未知错误)。

**解决方案**: 
1. 确保 SDK 环境正确初始化:
   ```kotlin
   // 必须在使用任何 AI 模型之前调用
   initNexaSdk()
   ```

2. 验证原生库配置正确:
   ```kotlin
   // 检查 build.gradle.kts 中是否配置了 jniLibs
   sourceSets {
       getByName("main") {
           jniLibs.srcDirs("src/main/jniLibs")
       }
   }
   ```

3. 确保 `libomp.so` 存在于 `src/main/jniLibs/arm64-v8a/`

#### 2. 找不到原生库

**问题**: `UnsatisfiedLinkError` 或类似的原生库错误。

**解决方案**:
1. 验证 Maven 依赖包含原生库:
   ```bash
   # 检查依赖是否正确解析
   ./gradlew app:dependencies | grep "io.github.nfl-nexa"
   ```

2. 检查 build.gradle.kts 中的 jniLibs 配置

3. 确保正确的打包选项:
   ```kotlin
   packagingOptions {
       jniLibs.useLegacyPackaging = true
   }
   ```

#### 3. 找不到模型文件

**问题**: 无法从外部存储加载模型文件。

**解决方案**:
1. 使用存储访问框架 (SAF) 进行文件选择
2. 将文件复制到内部缓存目录
3. 确保授予适当的权限

### 调试检查清单

- [ ] SDK 环境已初始化 (调用了 `initNexaSdk()`)
- [ ] 原生库已配置 (设置了 `jniLibs.srcDirs`)
- [ ] `libomp.so` 存在于 jniLibs 目录中
- [ ] Maven 依赖正确解析
- [ ] 模型文件可访问且有效
- [ ] 授予了适当的权限 (存储、相机等)

## 支持

如有问题或建议，请访问:
- GitHub Issues: [nexasdk-bridge/issues](https://github.com/nexai-ai/nexasdk-bridge/issues)
- 文档: [NexaAI Documentation](https://docs.nexa.ai)