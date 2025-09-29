# NexaAI Android SDK 集成指南

## 项目概述

本项目是一个基于 NexaAI Android SDK 的演示应用，展示了如何在 Android 平台上集成和使用 AI 模型，包括大语言模型（LLM）和视觉语言模型（VLM）。

## 项目结构

```
android-binding/
├── app/
│   ├── src/main/java/com/nexa/android/demo/
│   │   ├── MainActivity.kt              # 主活动，应用入口
│   │   ├── data/                        # 数据类定义
│   │   │   ├── AIModelState.kt         # AI模型状态
│   │   │   └── GenerationState.kt      # 生成状态
│   │   ├── service/                     # 服务层
│   │   │   ├── LLMService.kt           # LLM服务
│   │   │   └── VLMService.kt           # VLM服务
│   │   ├── ui/                         # UI组件
│   │   │   ├── ModelLoadingScreen.kt   # 模型加载界面
│   │   │   ├── ChatScreen.kt           # LLM聊天界面
│   │   │   ├── VLMChatScreen.kt        # VLM聊天界面
│   │   │   └── ...                     # 其他UI组件
│   │   ├── utils/                      # 工具类
│   │   │   └── ModelFileManager.kt     # 模型文件管理
│   │   └── viewmodel/                  # 视图模型
│   │       └── AIViewModel.kt          # AI功能视图模型
│   └── build.gradle.kts                # 应用级构建配置
├── build.gradle.kts                    # 项目级构建配置
└── README.md                           # 项目说明文档
```

## SDK 集成方式

### 1. 依赖配置

在 `app/build.gradle.kts` 中添加 SDK 依赖：

```kotlin
dependencies {
    // NexaAI SDK 核心库
    implementation("io.github.nfl-nexa:core:0.0.2")
    
    // 其他必要依赖
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-android:1.7.3")
    // ...
}
```

### 2. 原生库配置

配置 JNI 库路径：

```kotlin
android {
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

### 3. 环境初始化

在 `MainActivity.kt` 中初始化 SDK 环境：

```kotlin
private fun initNexaSdk() {
    val nativeLibraryDir = applicationInfo.nativeLibraryDir
    
    // 设置环境变量
    System.setProperty("ADSP_LIBRARY_PATH", nativeLibraryDir)
    System.setProperty("LD_LIBRARY_PATH", nativeLibraryDir)
    System.setProperty("NEXA_PLUGIN_PATH", nativeLibraryDir)
}
```

## 核心接口和 API

### 1. LlmWrapper - 大语言模型

#### 创建实例
```kotlin
val llmWrapper = LlmWrapper.builder()
    .llmCreateInput(LlmCreateInput(
        model_path = "/path/to/model.gguf",
        tokenizer_path = null,  // 可选
        config = ModelConfig(
            nCtx = 1024,           // 上下文长度
            max_tokens = 2048,     // 最大生成token数
            nThreads = 4,          // 线程数
            nThreadsBatch = 4,     // 批处理线程数
            nBatch = 1,            // 批大小
            nUBatch = 1,           // 微批大小
            nSeqMax = 1,           // 最大序列数
            nGpuLayers = 0,        // GPU层数（0=仅CPU）
            verbose = true         // 详细日志
        ),
        plugin_id = "llama_cpp"
    ))
    .dispatcher(Dispatchers.IO)
    .build()
    .getOrThrow()
```

#### 流式文本生成
```kotlin
llmWrapper.generateStreamFlow(prompt, GenerationConfig(
    maxTokens = 128,
    stopWords = arrayOf("</s>", "<|endoftext|>")
)).collect { result ->
    when (result) {
        is LlmStreamResult.Token -> {
            // 处理生成的token
            updateUI(result.text)
        }
        is LlmStreamResult.Completed -> {
            // 生成完成
        }
        is LlmStreamResult.Error -> {
            // 处理错误
        }
    }
}
```

### 2. VlmWrapper - 视觉语言模型

#### 创建实例
```kotlin
val vlmWrapper = VlmWrapper.builder()
    .vlmCreateInput(VlmCreateInput(
        model_path = "/path/to/vlm_model.gguf",
        mmproj_path = "/path/to/mmproj.json",  // 多模态投影层
        tokenizer_path = null,
        config = ModelConfig(...),
        plugin_id = "llama_cpp"
    ))
    .build()
    .getOrThrow()
```

#### 视觉问答
```kotlin
val messages = arrayOf(
    VlmChatMessage(
        role = "user",
        contents = listOf(
            VlmContent(type = "text", text = "这张图片里有什么？"),
            VlmContent(type = "image", text = "/path/to/image.jpg")
        )
    )
)

// 应用聊天模板
val formattedPrompt = vlmWrapper.applyChatTemplate(
    messages, 
    null, 
    true  // 启用thinking模式
).getOrThrow()

// 生成回答
vlmWrapper.generateStreamFlow(
    formattedPrompt.formattedText, 
    GenerationConfig(maxTokens = 32)
).collect { result ->
    // 处理结果...
}
```

## 用户交互方式

### 1. 界面导航

应用使用抽屉式导航，包含三个主要界面：

- **Model Loading**: 模型加载和管理
- **LLM Chat**: 大语言模型聊天
- **VLM Chat**: 视觉语言模型聊天

### 2. 模型加载界面

用户可以通过以下方式加载模型：

1. 点击"Select Model Directory"按钮
2. 选择包含模型文件的目录
3. 应用自动扫描并识别模型文件
4. 自动初始化相应的模型

### 3. LLM 聊天界面

- 输入文本消息
- 实时显示生成的回复
- 支持流式输出

### 4. VLM 聊天界面

- 输入文本消息
- 选择图片（相机拍照或相册选择）
- 发送图文混合消息
- 获取视觉问答结果

## 模型文件管理

### 1. 模型下载和获取

**注意**: 本项目不包含自动下载功能，用户需要手动获取模型文件。

推荐的模型文件：
- **LLM模型**: Qwen系列模型（.gguf格式）
- **VLM模型**: SmolVLM系列模型（.gguf格式）
- **投影层**: mmproj文件（.json格式）

### 2. 文件存储位置

由于 Android 10+ 的作用域存储限制，应用采用以下存储策略：

1. **用户选择**: 通过系统文件选择器选择模型目录
2. **临时复制**: 将选中的文件复制到应用缓存目录
3. **路径转换**: 使用 `ModelFileManager` 处理 URI 到文件路径的转换

```kotlin
// 文件存储路径
val tempDir = File(context.cacheDir, "models")
val modelFile = File(tempDir, fileName)
```

### 3. 文件格式要求

- **LLM模型**: GGUF格式，文件头必须是"GGUF"
- **VLM模型**: GGUF格式，包含视觉编码器
- **投影层**: JSON格式，包含多模态投影参数
- **图片**: 支持 JPG、PNG 等常见格式

## 模型加载流程

### 1. 文件选择和验证

```kotlin
// 1. 用户选择文件
val fileLauncher = rememberLauncherForActivityResult(
    contract = ActivityResultContracts.StartActivityForResult()
) { result ->
    // 处理选择的文件
}

// 2. 文件验证
private fun validateModelFile(file: File): Boolean {
    if (!file.exists() || file.length() == 0L) return false
    
    // 检查GGUF文件头
    val header = ByteArray(4)
    file.inputStream().use { it.read(header) }
    return String(header).startsWith("GGUF")
}
```

### 2. 模型初始化

```kotlin
// LLM初始化
fun initializeLLM(modelPath: String, config: ModelConfig) {
    viewModelScope.launch {
        _llmState.value = AIModelState.Loading
        val result = llmService.initialize(modelPath, null, config)
        if (result.isSuccess) {
            _llmState.value = AIModelState.Ready
        } else {
            _llmState.value = AIModelState.Error(result.exceptionOrNull()?.message ?: "初始化失败")
        }
    }
}
```

### 3. 状态管理

应用使用 StateFlow 管理模型状态：

```kotlin
sealed class AIModelState {
    object Idle : AIModelState()
    object Loading : AIModelState()
    object Ready : AIModelState()
    data class Error(val message: String) : AIModelState()
}
```

## 输入输出要求

### 1. LLM 输入输出

#### 输入格式
```kotlin
// 聊天消息格式
data class ChatMessage(
    val role: String,    // "system", "user", "assistant"
    val content: String  // 消息内容
)

// 生成配置
data class GenerationConfig(
    val maxTokens: Int = 128,           // 最大生成token数
    val stopWords: Array<String>? = null // 停止词
)
```

#### 输出格式
```kotlin
sealed class LlmStreamResult {
    data class Token(val text: String) : LlmStreamResult()
    object Completed : LlmStreamResult()
    data class Error(val throwable: Throwable) : LlmStreamResult()
}
```

### 2. VLM 输入输出

#### 输入格式
```kotlin
// VLM聊天消息
data class VlmChatMessage(
    val role: String,                    // "user", "assistant"
    val contents: List<VlmContent>       // 内容列表
)

// VLM内容
data class VlmContent(
    val type: String,    // "text" 或 "image"
    val text: String?    // 文本内容或图片路径
)
```

#### 图片要求
- **格式**: JPG, PNG, WebP
- **大小**: 建议不超过 10MB
- **分辨率**: 建议不超过 2048x2048
- **路径**: 必须是应用可访问的本地路径

### 3. 配置参数

#### ModelConfig 参数说明
```kotlin
data class ModelConfig(
    val nCtx: Int = 1024,           // 上下文窗口大小
    val max_tokens: Int = 2048,     // 最大生成token数
    val nThreads: Int = 4,          // CPU线程数
    val nThreadsBatch: Int = 4,     // 批处理线程数
    val nBatch: Int = 1,            // 批大小
    val nUBatch: Int = 1,           // 微批大小
    val nSeqMax: Int = 1,           // 最大序列数
    val nGpuLayers: Int = 0,        // GPU层数（Android通常为0）
    val config_file_path: String = "", // 配置文件路径
    val verbose: Boolean = true     // 是否输出详细日志
)
```

## 开发指南

### 1. 添加新功能

#### 添加新的AI服务
1. 在 `service/` 目录创建新的服务类
2. 实现相应的 Wrapper 接口
3. 在 `AIViewModel` 中集成新服务
4. 创建对应的 UI 界面

#### 扩展现有功能
1. 修改相应的 Service 类
2. 更新 ViewModel 中的状态管理
3. 调整 UI 组件以支持新功能

### 2. 错误处理

#### 常见错误类型
```kotlin
sealed class GenerationState {
    object Idle : GenerationState()
    object Generating : GenerationState()
    data class Token(val text: String) : GenerationState()
    object Completed : GenerationState()
    data class Error(val message: String) : GenerationState()
}
```

#### 错误处理策略
1. **模型初始化失败**: 检查文件路径和格式
2. **生成过程错误**: 记录日志并显示用户友好的错误信息
3. **内存不足**: 调整模型配置参数
4. **文件访问错误**: 确保文件权限和路径正确

### 3. 性能优化

#### 内存管理
```kotlin
override fun onDestroy() {
    super.onDestroy()
    llmWrapper?.close()  // 释放模型资源
    vlmWrapper?.close()
}
```

#### 线程管理
- 使用 `Dispatchers.IO` 进行模型操作
- 在主线程更新UI
- 合理设置线程数量

### 4. 调试技巧

#### 日志记录
```kotlin
Log.d("LLMService", "Initializing model: $modelPath")
Log.e("VLMService", "Generation error", exception)
```

#### 状态监控
- 监控模型状态变化
- 记录生成过程的关键信息
- 跟踪文件操作结果

## 常见问题解答

### Q1: 模型加载失败怎么办？
**A**: 检查以下几点：
1. 文件格式是否正确（GGUF）
2. 文件是否完整（检查文件大小）
3. 应用是否有文件访问权限
4. 设备内存是否充足

### Q2: 生成速度很慢怎么优化？
**A**: 可以尝试：
1. 减少 `nCtx` 上下文长度
2. 调整 `nThreads` 线程数
3. 降低 `maxTokens` 生成长度
4. 使用更小的模型

### Q3: VLM 无法识别图片怎么办？
**A**: 检查：
1. 图片格式是否支持
2. 图片路径是否正确
3. mmproj 文件是否匹配模型
4. 图片是否过大或损坏

### Q4: 如何添加新的模型类型？
**A**: 参考现有的 LLM 和 VLM 实现：
1. 创建对应的 Service 类
2. 定义输入输出数据结构
3. 实现 Wrapper 接口
4. 添加 UI 支持

### Q5: 应用崩溃怎么排查？
**A**: 查看日志：
1. 检查模型初始化日志
2. 查看内存使用情况
3. 确认文件操作是否成功
4. 验证配置参数是否合理

## 总结

本 SDK 集成指南涵盖了 NexaAI Android SDK 的核心功能和使用方法。通过理解项目结构、API 接口、模型管理和用户交互方式，开发者可以快速上手并根据需求进行定制开发。

关键要点：
- 正确配置依赖和环境
- 理解模型加载和管理流程
- 掌握输入输出格式要求
- 合理处理错误和优化性能
- 遵循 Android 开发最佳实践

希望这份指南能帮助您成功集成和使用 NexaAI SDK！