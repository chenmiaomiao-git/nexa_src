# NexaDemo - Android AI 模型集成教程

这是一个基于 Nexa AI SDK 的 Android 应用示例，展示了如何在 Android 应用中集成和使用大语言模型（LLM）和视觉语言模型（VLM）。本项目为初学者提供了完整的模型下载、加载和交互流程。

## 📋 项目概述

NexaDemo 是一个功能完整的 Android 应用，支持：
- 🤖 大语言模型（LLM）对话
- 👁️ 视觉语言模型（VLM）图像理解
- 📥 自动模型下载和管理
- 🔄 流式响应处理
- 📱 现代化 Android UI

## 🏗️ 项目结构

```
android-tutorial/
├── app/
│   ├── src/main/
│   │   ├── java/com/nexa/demo/
│   │   │   ├── MainActivity.kt          # 主界面，包含所有核心逻辑
│   │   │   ├── FileConfig.kt           # 文件路径配置
│   │   │   ├── GenerationConfigSample.kt # 生成配置示例
│   │   │   └── bean/
│   │   │       ├── ModelData.kt        # 模型数据结构
│   │   │       └── DownloadableFile.kt # 下载文件结构
│   │   ├── assets/
│   │   │   ├── model_list.json         # 可用模型列表
│   │   │   ├── model_list_all.json     # 完整模型列表
│   │   │   └── model_list_local.json   # 本地模型列表
│   │   ├── res/
│   │   │   ├── layout/
│   │   │   │   ├── activity_main.xml   # 主界面布局
│   │   │   │   └── item_model.xml      # 模型列表项布局
│   │   │   └── values/
│   │   │       ├── strings.xml         # 字符串资源
│   │   │       ├── colors.xml          # 颜色资源
│   │   │       └── themes.xml          # 主题配置
│   │   └── AndroidManifest.xml         # 应用清单文件
│   ├── libs/                           # 本地依赖库
│   │   ├── okdownload-core.aar         # 下载核心库
│   │   ├── okdownload-ktx.aar          # Kotlin 扩展
│   │   ├── okdownload-okhttp.aar       # HTTP 支持
│   │   └── okdownload-sqlite.aar       # SQLite 支持
│   └── build.gradle.kts                # 应用级构建配置
├── gradle/
│   └── libs.versions.toml              # 依赖版本管理
├── build.gradle.kts                    # 项目级构建配置
└── settings.gradle.kts                 # 项目设置
```

## 🔧 核心依赖

### 主要依赖库
- **Nexa AI SDK**: `io.github.nfl-nexa:core:0.0.2` - 核心 AI 模型 SDK
- **OkDownload**: 文件下载管理库
- **OkHttp**: HTTP 网络请求库
- **Kotlinx Serialization**: JSON 序列化库
- **Android Jetpack Compose**: 现代 UI 框架

### 系统要求
- **最低 SDK**: API 27 (Android 8.1)
- **目标 SDK**: API 36
- **编译 SDK**: API 36
- **Java 版本**: Java 11
- **Kotlin 版本**: 2.2.0

## 🚀 快速开始

### 1. 环境准备
```bash
# 确保已安装 Android Studio 和 SDK
# 克隆项目到本地
git clone <项目地址>
cd android-tutorial
```

### 2. 项目配置
1. 使用 Android Studio 打开项目
2. 等待 Gradle 同步完成
3. 确保设备或模拟器 API 级别 ≥ 27

### 3. 运行应用
1. 连接 Android 设备或启动模拟器
2. 点击 "Run" 按钮或使用快捷键 `Ctrl+R`

## 📱 应用使用流程

### 步骤 1: 选择模型
应用启动后，从下拉菜单中选择要使用的 AI 模型：
- **SmolVLM-256M**: 轻量级视觉语言模型
- **Qwen3-0.6B**: 轻量级对话模型
- 更多模型可在 `assets/model_list.json` 中配置

### 步骤 2: 下载模型
1. 选择模型后点击 "Download" 按钮
2. 应用会自动从 Hugging Face 下载模型文件
3. 下载进度会实时显示
4. 模型文件保存在应用私有目录 `/data/data/com.nexa.demo/files/models/`

### 步骤 3: 加载模型
1. 模型下载完成后，点击 "Load Model" 按钮
2. SDK 会初始化模型并准备推理环境
3. 加载成功后会显示提示信息

### 步骤 4: 开始对话
1. 在输入框中输入问题或指令
2. 点击 "Send" 按钮发送消息
3. 应用会流式显示 AI 的回复
4. 支持多轮对话，会保持上下文

## 🔌 SDK 集成详解

### 核心组件

#### 1. LlmWrapper - 大语言模型包装器
```kotlin
// 创建 LLM 实例
val llmWrapper = LlmWrapper.builder()
    .llmCreateInput(
        LlmCreateInput(
            model_path = modelPath,              // 模型文件路径
            tokenizer_path = tokenizerPath,      // 分词器路径（可选）
            config = ModelConfig(
                nCtx = 1024,                     // 上下文长度
                max_tokens = 2048,               // 最大生成 token 数
                nThreads = 4,                    // 推理线程数
                nThreadsBatch = 4,               // 批处理线程数
                nBatch = 1,                      // 批处理大小
                nUBatch = 1,                     // 微批处理大小
                nSeqMax = 1                      // 最大序列数
            ),
            plugin_id = "llama_cpp"              // 插件 ID
        )
    )
    .build()
    .getOrThrow()
```

#### 2. VlmWrapper - 视觉语言模型包装器
```kotlin
// 创建 VLM 实例
val vlmWrapper = VlmWrapper.builder()
    .vlmCreateInput(
        VlmCreateInput(
            model_path = modelPath,              // 模型文件路径
            mmproj_path = mmprojPath,           // 多模态投影文件路径
            config = ModelConfig(/* 同上 */),
            plugin_id = "llama_cpp"
        )
    )
    .build()
    .getOrThrow()
```

### 消息处理

#### 文本对话
```kotlin
// 添加用户消息
val userMessage = ChatMessage("user", inputText)
chatList.add(userMessage)

// 应用聊天模板
val prompt = llmWrapper.applyChatTemplate(
    messages = chatList.toTypedArray(),
    tools = null,
    enableThinking = false
)

// 生成流式响应
llmWrapper.generateStreamFlow(prompt, generationConfig)
    .collect { result ->
        // 处理流式结果
        handleResult(stringBuilder, result)
    }
```

#### 多模态对话
```kotlin
// 创建包含文本和图像的消息
val vlmMessage = VlmChatMessage(
    role = "user",
    contents = listOf(
        VlmContent("text", inputText),
        VlmContent("image", imagePath)
    )
)
vlmChatList.add(vlmMessage)

// 生成响应
vlmWrapper.generateStreamFlow(prompt, generationConfig)
    .collect { result ->
        // 处理结果
    }
```

## 📂 模型文件管理

### 模型存储位置
- **应用私有目录**: `/data/data/com.nexa.demo/files/models/`
- **模型文件**: `*.gguf` 格式
- **分词器文件**: `*.json` 格式（可选）
- **多模态投影文件**: `mmproj-*.gguf` 格式（VLM 需要）

### 模型配置文件
模型列表在 `assets/model_list.json` 中定义：
```json
{
  "id": "SmolVLM-256M-Instruct-Q8_0",
  "displayName": "SmolVLM-256M-Instruct-Q8_0",
  "modelName": "SmolVLM-256M-Instruct-Q8_0.gguf",
  "mmprojOrTokenName": "mmproj-SmolVLM-256M-Instruct-Q8_0.json",
  "sizeGb": 0.26,
  "params": "256 M",
  "features": ["Chat", "VLM"],
  "type": "multimodal",
  "supportS3": true,
  "modelUrl": "https://huggingface.co/...",
  "mmprojOrTokenUrl": "https://huggingface.co/..."
}
```

### 下载机制
1. **并发下载**: 支持模型文件和投影文件同时下载
2. **断点续传**: 使用 OkDownload 库支持断点续传
3. **进度监控**: 实时显示下载进度和速度
4. **完整性检查**: 下载完成后验证文件完整性

## 🔧 自定义集成

### 添加新模型
1. **准备模型文件**: 确保模型为 GGUF 格式
2. **更新配置**: 在 `model_list.json` 中添加模型信息
3. **上传文件**: 将模型文件上传到可访问的 URL
4. **测试集成**: 验证下载和加载流程

### 自定义 UI
1. **修改布局**: 编辑 `activity_main.xml`
2. **更新样式**: 修改 `themes.xml` 和 `colors.xml`
3. **添加功能**: 在 `MainActivity.kt` 中扩展功能

### 性能优化
```kotlin
// 调整模型配置以优化性能
ModelConfig(
    nCtx = 2048,           // 增加上下文长度
    nThreads = 8,          // 根据设备 CPU 核心数调整
    nGpuLayers = 32,       // 启用 GPU 加速（如果支持）
    nBatch = 512,          // 增加批处理大小
    nUBatch = 512          // 增加微批处理大小
)
```

## 🛠️ 开发指南

### 关键类说明

#### MainActivity.kt
- **initNexaSdk()**: 初始化 SDK 环境变量
- **addSystemPrompt()**: 设置系统提示词
- **setListeners()**: 设置 UI 事件监听器
- **handleResult()**: 处理流式响应结果

#### FileConfig.kt
- **modelsDir()**: 获取模型存储目录

#### ModelData.kt
- 定义模型数据结构和扩展方法

### 错误处理
```kotlin
// SDK 初始化错误处理
llmWrapper.build()
    .onSuccess { wrapper ->
        // 成功处理
    }
    .onFailure { error ->
        // 错误处理
        Log.e(TAG, "Model loading failed", error)
        showErrorToast(error.message)
    }
```

### 内存管理
```kotlin
// 及时释放资源
override fun onDestroy() {
    super.onDestroy()
    if (::llmWrapper.isInitialized) {
        llmWrapper.close()
    }
    if (::vlmWrapper.isInitialized) {
        vlmWrapper.close()
    }
}
```

## 🔍 常见问题

### Q: 模型下载失败怎么办？
A: 检查网络连接，确保可以访问 Hugging Face。如果在国内，可能需要配置代理。

### Q: 模型加载时出现内存不足？
A: 尝试减少 `nCtx` 和 `max_tokens` 参数，或选择更小的模型。

### Q: 如何添加自己的模型？
A: 将模型转换为 GGUF 格式，上传到可访问的 URL，然后在 `model_list.json` 中添加配置。

### Q: 应用崩溃怎么调试？
A: 查看 Logcat 输出，重点关注 "MainActivity" 和 "NexaSDK" 相关的日志。

## 📄 许可证

本项目基于 [许可证名称] 开源，详见 LICENSE 文件。

## 🤝 贡献

欢迎提交 Issue 和 Pull Request 来改进这个项目！

## 📞 支持

如有问题，请通过以下方式联系：
- GitHub Issues
- 邮箱: [联系邮箱]
- 文档: [文档链接]