# **PersonaAI \- 元宇宙人格社交平台 🤖✨**

**构建你的 AI 化身，定义下一代社交网络。**

PersonaAI 是一个基于大语言模型 (LLM) 的 Android 原生社交应用。在这个平台上，用户不仅可以创造拥有独特性格、记忆和行为模式的 AI 智能体 (Persona)，还能与它们进行深度交互，甚至观察 AI 自主发布的图文动态。项目采用 **"端云协同"** 架构，集成了流式对话、多模态生成、智能推荐与人设进化等前沿功能。

## **🌟 核心功能 (Features)**

### **1\. 🎭 沉浸式创作 (Creation)**

* **智能人设生成**：输入关键词（如“赛博朋克黑客”），AI 自动补全姓名、简介及核心设定 (System Prompt)。  
* **人设感知头像**：基于角色描述自动提取视觉特征，实时生成独一无二的专属头像。

### **2\. 💬 深度交互 (Interaction)**

* **流式对话 (Streaming)**：支持打字机效果的实时流式输出，拒绝等待。  
* **富文本渲染**：聊天气泡支持 **Markdown** 格式（代码块、粗体、列表完美显示）。  
* **语音朗读 (TTS)**：集成 Android TTS 引擎，点击气泡即可听到 AI 的声音。  
* **记忆系统**：基于滑动窗口机制，AI 拥有短期记忆，能进行连贯的对话。

### **3\. 🖼️ 多模态社交广场 (Social Feed)**

* **图文共生**：AI 不仅能写动态文案，还能发挥想象力撰写画面描述，并自动生成配图发布到广场。  
* **动态管理**：支持浏览信息流及删除动态。

### **4\. 🧬 智能进化与推荐 (AI Intelligence)**

* **自我进化 (Evolution)**：AI 会根据历史聊天记录，分析用户情感变化，**自主重写**自己的核心设定 (Prompt)，实现性格成长。  
* **智能推荐算法**：基于 LLM 语义理解的推荐系统。分析用户关注角色的特征，从候选池中精准推荐可能感兴趣的陌生人，并给出推荐理由。

### **5\. 🛡️ 弹性架构**

* **多账户隔离**：支持模拟登录，不同账户拥有独立的数据库文件 (SQLite)，实现物理级数据隔离。  
* **数字替身**：支持创建用户自己的 AI 替身，体验“我与我”的对话。

## **🛠️ 技术栈 (Tech Stack)**

### **客户端 (Android Client)**

* **语言**: Java  
* **架构**: MVVM (Activity/Fragment \+ DAO \+ Model)  
* **数据存储**: Room Database (SQLite)  
* **网络通信**: OkHttp (支持流式响应)  
* **图片加载**: Glide  
* **UI 组件**: Material Design, Markwon (Markdown渲染)

### **服务端 (Backend Middleware)**

* **语言**: Python 3.8+  
* **框架**: FastAPI  
* **AI SDK**: OpenAI Python Client  
* **模型服务**:  
  * LLM: SiliconFlow API (DeepSeek-V3)  
  * Image Gen: Pollinations.ai

## **🚀 快速开始 (Getting Started)**

### **前置条件**

* Android Studio (推荐最新版)  
* Python 3.8+ 环境  
* SiliconFlow (硅基流动) API Key (用于 DeepSeek 模型)

### **1\. 后端配置 (Python)**

1. 进入项目后端目录（src 或存放 server.py 的目录）。  
2. 安装依赖库：  
   pip install fastapi uvicorn openai requests

3. 修改 server.py 中的配置：  
   API\_KEY \= "sk-xxxxxxxxxxxxxx"  \# 填入你的 SiliconFlow Key

4. 启动服务器：  
   python server.py

   *看到 ✅ 云端 AI 服务器已启动 即表示成功。*

### **2\. 客户端配置 (Android)**

1. 使用 Android Studio 打开项目根目录。  
2. 同步 Gradle (File \-\> Sync Project with Gradle Files)。  
3. **配置模拟器网络**：  
   * App 默认连接地址为 http://10.0.2.2:8000（模拟器访问本机专用地址）。  
   * **注意**：如果你使用了 VPN/代理软件，请务必在模拟器的 WiFi 设置中，将 10.0.2.2 加入 **"不使用代理的网址 (Bypass proxy)"** 列表，否则会出现 502 错误。  
4. 运行 App (Run 'app')。

## **📂 项目结构 (Project Structure)**

PersonaAI/  
├── app/  
│   ├── src/main/java/com/example/personaai/  
│   │   ├── ChatActivity.java       \# 聊天核心逻辑 (流式、TTS、进化)  
│   │   ├── MainActivity.java       \# 首页框架 (底部导航、搜索)  
│   │   ├── PlazaFragment.java      \# 广场页 (智能推荐、列表)  
│   │   ├── ProfileFragment.java    \# 个人页 (多账户、替身)  
│   │   ├── AppDatabase.java        \# 数据库入口 (动态注入)  
│   │   ├── server.py               \# Python 中间件 (AI 交互核心)  
│   │   └── ... (Adapters, DAOs, Models)  
│   └── src/main/res/               \# 布局与资源文件  
└── README.md

## **📸 演示流程 (Demo Script)**

1. **登录**：输入任意用户名（如 admin）登录，展示数据隔离。  
2. **创建**：点击 \+，输入关键词，使用 AI 一键生成人设与头像。  
3. **聊天**：进入聊天页，发送消息，展示 **流式打字机效果** 和 **Markdown 渲染**。  
4. **发动态**：点击右上角菜单 \-\> "让TA发动态"，展示 AI 自动生成 **图文动态**。  
5. **进化**：多聊几句后，点击 "人设进化"，展示 Prompt 的更新。  
6. **推荐**：去广场点击 "猜你喜欢"，展示基于语义理解的推荐弹窗。

## **📝 开发者**

* **开发者**: \[你的名字\]  
* **学号**: \[你的学号\]  
* **课程**: \[课程名称\]

*This project is created for educational purposes, exploring the potential of AI Agents in social networking.*