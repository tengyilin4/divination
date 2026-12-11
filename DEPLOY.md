# 部署与打包指南

本项目线上跑在**阿里云 ECS**，后端同时托管前端静态文件，所以一个端口就能访问整个应用。
APK 打包需要：**后端已部署且公网可访问** + **Capacitor 打包**。

---

## ⚠️ 密钥管理（先读这条）

**永远不要把 API 密钥写进任何会被提交的文件。** 本项目是公开仓库，`DEPLOY.md`、`README.md`、`js/*.js` 都会被所有人看到。

正确做法只有两种：

1. 服务器上创建 `backend/.env`（已在 `.gitignore` 中），写入密钥
2. 启动进程时用环境变量注入

仓库里只保留 `backend/.env.example` 这种占位符模板。

> 历史提示：本文件早期版本曾包含真实密钥并已被公开提交，该密钥应当作废并重新生成。

---

## 一、阿里云 ECS 部署

### 1. 准备

- ECS 实例（本项目用 2 核 2G 足够）
- 安全组放行 **5001** 端口（或你反代后的 80/443）
- 已安装 Docker 与 Docker Compose

### 2. 拉取代码

```bash
git clone https://github.com/tengyilin4/divination.git
cd divination
```

### 3. 配置密钥

```bash
cp backend/.env.example backend/.env
vim backend/.env
```

填入：

```env
LONGCAT_API_KEY=你的密钥
ZHANBU_SECRET_KEY=随机长字符串
ZHANBU_PASSWORD_SALT=随机盐值
```

生成随机串：

```bash
python3 -c "import secrets; print(secrets.token_urlsafe(32))"
```

### 4. 启动

```bash
export LONGCAT_API_KEY=$(grep LONGCAT_API_KEY backend/.env | cut -d= -f2)
export ZHANBU_SECRET_KEY=$(grep ZHANBU_SECRET_KEY backend/.env | cut -d= -f2)
export ZHANBU_PASSWORD_SALT=$(grep ZHANBU_PASSWORD_SALT backend/.env | cut -d= -f2)

docker compose up -d --build
docker compose exec web python create_admin.py admin 你的密码
```

### 5. 验证

```bash
curl http://127.0.0.1:5001/api/health
# 期望：{"status":"ok","model":"LongCat-2.5"}
```

浏览器访问 `http://服务器公网IP:5001` 应能看到「观象 - 探索命运之谜」首页。

### 当前线上环境

| 项 | 值 |
|---|---|
| 平台 | 阿里云 ECS |
| 访问地址 | <http://8.136.153.12:5001> |
| 后端 API | `http://8.136.153.12:5001/api` |
| 健康检查 | `/api/health` |

> 目前是 **HTTP + 裸 IP + 非标准端口**。如果要写进简历或对外分享，建议绑定域名并用 Nginx 反代 443 上 HTTPS —— 阿里云有免费 DV 证书，浏览器不会再提示「不安全」。

---

## 二、打包 APK

### 前提

- 已安装 Android Studio（自带 Android SDK）
- 后端已部署完成，拿到地址

### 一键打包

```bash
cd D:\桌面\占卜
node build-apk.js http://8.136.153.12:5001
```

脚本会自动完成：

1. 把后端地址写入 `js/api.js`
2. 复制前端文件到 `www/`
3. 同步到 Android 项目
4. 调用 Gradle 生成 APK

### 输出位置

```
android\app\build\outputs\apk\debug\app-debug.apk
```

### 安装到手机

1. 把 `app-debug.apk` 发到手机（微信 / QQ / 数据线均可）
2. 点击安装
3. 首次安装需允许「安装未知来源应用」

### 原生客户端（Kotlin）

另有一套 Kotlin + Jetpack Compose 的纯原生实现，见 [ANDROID-NATIVE.md](ANDROID-NATIVE.md)。

签名配置从 `android-native/local.properties` 读取，**不要**写回 `build.gradle`：

```properties
RELEASE_STORE_FILE=../guanxiang.jks
RELEASE_STORE_PASSWORD=你的密码
RELEASE_KEY_ALIAS=guanxiang
RELEASE_KEY_PASSWORD=你的密码
```

`*.jks` / `*.keystore` 已在 `.gitignore` 中，签名文件不会进仓库。

---

## 三、手动打包（可选）

如果一键脚本失败，可以手动操作：

```bash
# 1. 改 API 地址（编辑 js/api.js 第 6 行）
const BACKEND_URL = 'http://8.136.153.12:5001/api';

# 2. 用 Android Studio 打开 android 目录

# 3. 菜单：Build → Build Bundle(s) / APK(s) → Build APK(s)

# 4. 等待构建完成，APK 在：
#    android\app\build\outputs\apk\debug\app-debug.apk
```

---

## 常见问题

### Q: 构建报错 "SDK location not found"？

A: 在 Android Studio 里确认 SDK 已安装：
File → Settings → Appearance & Behavior → System Settings → Android SDK

### Q: 手机安装后打不开 / 白屏？

A: 依次检查：

1. 后端地址是否正确（`js/api.js` 第 6 行）
2. 后端是否已部署且公网可访问（`curl 地址/api/health`）
3. 阿里云安全组是否放行了对应端口
4. 手机网络是否正常

### Q: 前端页面能打开但 AI 功能报错？

A: 多半是没配 `LONGCAT_API_KEY`。检查容器环境变量：

```bash
docker compose exec web env | grep LONGCAT
```

### Q: 数据库会不会因为容器重启丢失？

A: 不会。`docker-compose.yml` 把 `backend/data.db` 挂载到宿主机，重建容器数据仍在。

### Q: 想换服务器 / 换域名怎么办？

A: 改三处：`js/api.js` 的 `BACKEND_URL`、`capacitor.config.json`、重新打 APK。

---

## 项目结构（部署相关）

```
占卜/
├── backend/
│   ├── .env.example        ← 密钥模板（入库）
│   ├── .env                ← 真实密钥（不入库）
│   └── data.db             ← SQLite 数据（不入库）
├── js/api.js               ← API 地址在这里改
├── capacitor.config.json   ← Capacitor 配置
├── android/                ← Android 原生项目（不提交到 git）
├── www/                    ← 前端副本，打包用（不提交到 git）
├── android-native/         ← Kotlin 原生客户端
├── build-apk.js            ← 一键打包脚本
├── Dockerfile
├── docker-compose.yml
└── nginx.conf
```
