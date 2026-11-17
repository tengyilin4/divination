# 观象 · 安卓原生客户端

用 **Kotlin + Jetpack Compose** 重写的安卓原生客户端，复用原有 Flask 后端。
不是 WebView 套壳：所有界面由 Compose 原生绘制，网络层直接用 `HttpURLConnection` 手写 SSE 流式解析。

---

## 一、产物位置

| 文件 | 说明 |
|------|------|
| `dist/观象-v2.0.1.apk` | **已签名正式包（6.2 MB）**，发给手机安装用这个 |
| `android-native/app/build/outputs/apk/release/app-release.apk` | 编译产物（6.2 MB），与上面一致 |
| `android-native/app/build/outputs/apk/debug/app-debug.apk` | 调试包，可调试用 |
| `android-native/` | 完整 Android Studio 工程源码 |

签名信息：keystore `android-native/guanxiang.jks`，别名 `guanxiang`，口令 `guanxiang2026`。

---

## 二、手机安装

1. 把 `app-release.apk` 通过微信/QQ/数据线传到手机
2. 点击安装，首次会提示「允许安装未知来源应用」→ 允许
3. 桌面出现「观象」图标

---

## 三、让手机连上后端（关键）

手机是客户端，数据在电脑上的 Flask 后端。**手机和电脑必须连同一个 WiFi。**

### 1. 启动后端

```bat
cd /d "D:\桌面\占卜\backend"
D:\py\Python3\python.exe app.py
```

看到 `[API] http://localhost:5001` 即成功。

> 注意：不要用 `python app.py`（PATH 里的 python 没装 flask），
> 要么用上面的绝对路径，要么双击项目根目录的 `start.bat`。

### 2. 确认电脑局域网 IP

```bat
ipconfig
```

当前这台电脑是 **192.168.1.99**（以太网）。如果换了网络，IP 会变，需要在 App 里同步改。

### 3. App 里填服务器地址

打开 App → 登录页底部显示 `http://192.168.1.99:5001` →
点「修改」→ 填入你电脑的实际 IP → 点「**测试连接**」→ 显示绿色「已连接」即可。

地址会记住，下次不用再填。

### 4. 如果连不上

| 现象 | 处理 |
|------|------|
| 测试连接一直失败 | 确认后端窗口没关；确认手机和电脑同一 WiFi（手机别开流量） |
| 电脑能开网页、手机不行 | Windows 防火墙拦截。已加放行规则「Guanxiang Backend 5001」，若仍不行，把网络类型改为「专用网络」 |
| 换 WiFi 后连不上 | 电脑 IP 变了，App 里改地址 |
| 用模拟器测试 | 模拟器要用 `10.0.2.2:5001`（映射到电脑本机），不是局域网 IP |

---

## 四、录屏脚本（建议 2 分钟）

按这个顺序录，一条线走完，面试官能看到完整链路：

| 时间 | 画面 | 说明词 |
|------|------|--------|
| 0:00-0:10 | 手机桌面点开「观象」图标 | 安卓原生应用，Kotlin + Jetpack Compose |
| 0:10-0:25 | 登录页 → 输入账号登录 | 展示太极图标、JWT 登录 |
| 0:25-0:40 | 首页：功能宫格、最近记录 | 原生 UI 渲染，无 WebView |
| 0:40-1:15 | 八字：填生日 → 开始排盘 → 四柱/五行/大运 → 生成 AI 解读（流式逐字出现） | 排盘引擎在服务端，AI 走 SSE 流式 |
| 1:15-1:35 | 塔罗：选牌阵 → 洗牌 → 点牌翻转 → AI 解读 | 78 张牌本地资源，3D 翻转动画 |
| 1:35-1:50 | 解梦：搜索「蛇」→ 点开词条 → AI 解读 | 315 条知识库 + BM25 检索 |
| 1:50-2:10 | AI 助手：发一条消息，看逐字回复 | 多轮会话持久化 |

录屏用手机自带的「屏幕录制」即可（下拉控制中心）。

---

## 五、面试时怎么说

**核心一句话**：这是 Kotlin + Jetpack Compose 写的安卓原生应用，不是网页套壳。

可以展开讲的技术点（都是这个项目真实存在的）：

1. **原生 UI**：Compose 声明式 UI，Material3 主题，Canvas 手绘太极图标，`graphicsLayer` 实现卡牌 3D 翻转
2. **SSE 流式解析**：不依赖第三方库，用 `HttpURLConnection` 逐行读取 `data:` 帧，通过 Kotlin `Flow` 向上游发射，Compose 侧边收边渲染 —— 所以 AI 回答是逐字出现的
3. **网络层**：`HttpURLConnection` + 协程 `Dispatchers.IO`，异常统一翻译成用户可读提示
4. **状态管理**：`mutableStateOf` / `SnapshotStateList` 驱动重组，登录态用 SharedPreferences 持久化
5. **前后端分离**：安卓端只做渲染与交互，八字排盘（节气、真太阳时）、RAG 检索、大模型调用都在 Flask 后端，接口是 REST + SSE
6. **工程化**：Gradle 8.9 + AGP 8.7.3，release 包已签名，APK 6.2 MB

**如果被问「为什么不直接用 Capacitor 打包网页」**：
WebView 套壳的性能和交互都受限，而且不是原生开发；改用 Compose 后动画、列表滚动、输入法处理都是系统原生的，也能直接调用安卓能力。

---

## 六、工程结构

```
android-native/
├── app/src/main/
│   ├── java/com/guanxiang/app/
│   │   ├── MainActivity.kt          # 入口 + 底部导航
│   │   ├── data/
│   │   │   ├── Net.kt               # HTTP + SSE 客户端
│   │   │   ├── Models.kt            # 数据模型
│   │   │   └── TarotRepo.kt         # 78 张牌读取与抽牌
│   │   └── ui/
│   │       ├── Theme.kt             # 配色与主题
│   │       ├── Common.kt            # 卡片/按钮/Markdown 渲染/太极图
│   │       ├── AuthScreen.kt        # 登录注册
│   │       ├── HomeScreen.kt        # 首页
│   │       ├── BaziScreen.kt        # 八字排盘
│   │       ├── TarotScreen.kt       # 塔罗
│   │       ├── DreamScreen.kt       # 解梦
│   │       └── AssistantScreen.kt   # AI 助手
│   ├── assets/tarot.json            # 78 张牌数据（离线）
│   └── res/                         # 图标、主题、网络安全配置
├── guanxiang.jks                    # 签名证书
└── build.gradle
```

## 七、重新编译

```bat
cd /d "D:\桌面\占卜\android-native"
gradle assembleRelease
```

或用 Android Studio 打开 `android-native` 目录直接 Build。

> 编译环境：JDK 21、Android SDK 位于 `D:\AndroidSDK`（platform 37 / build-tools 36）、Gradle 8.9。
> 项目路径含中文，已在 `gradle.properties` 里加 `android.overridePathCheck=true` 跳过路径检查。
