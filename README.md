# 浑水摸鱼论坛 · Android 客户端

「浑水摸鱼论坛」的 Android 客户端，一个自由、开放的社区论坛 App。
官网与下载页面：<https://forumidea.pages.dev>

> 本仓库**只开源客户端的功能与界面（UI）**。后端服务代码、线上数据库、Cloudflare 配置、密钥、签名证书、混淆映射文件均不在开源范围内。

## 功能概览

- **首页**：综合 / 18+ 分区（年龄确认）、最新 / 最热 / 热议排序、搜索、标签筛选、公告、站点数据统计
- **帖子与评论**：图文 / 语音 / 文件附件、仅自己可见、投票、接龙、引用、收藏、举报；帖子详情合并分段操作栏；作者可在发布后把帖子设为私密或公开；评论支持楼中楼回复（回复通知、级联删除）
- **个人主页**：关注 / 粉丝 / 互关 / 获赞 / 发帖 / 评论等数据，关注与私信（非互关私信有回复限制），TA 管理的群聊（可预览、直接加入或提交申请）
- **消息**：
  - 私信 / 群聊，QQ × 抖音风格聊天气泡与操作面板
  - 长按消息弹出小菜单：复制、引用、撤回、多选、删除
  - 发出的消息 10 分钟内可撤回，撤回后显示「撤回了一条消息」
  - 群资料：群成员宫格、群主移除成员 / 加人、公告、**主页展示开关**、**加群需要申请开关**与入群申请审批
- **账号与安全**：注册 / 登录、本机设备码快捷登录、封禁提示与申诉、修改资料
- **通知**：站内通知（回复 / 点赞 / 关注 / 入群申请等）、前台服务轮询 + 系统通知栏、公告历史
- **热更新**：启动 / 回到前台 / 定时检查新版本，弹窗下载并安装 APK
- **热注入**：云端 JSON UI 描述，客户端内置组件动态渲染弹窗 / 面板 / 横幅
- **其他**：深色模式跟随系统、反馈、功能投稿、开源协议、自愿捐赠、制作者管理后台（举报 / 反馈 / 申诉处理、封禁、热注入、版本发布等）

## 技术栈

| 项 | 说明 |
|---|---|
| 语言 | Kotlin 2.4.20 |
| UI | Jetpack Compose + [Miuix](https://github.com/top-yukonga/miuix) 0.9.4（KMP UI 组件库） |
| 网络 | OkHttp 4.12 + Coroutines |
| 构建 | Android Gradle Plugin 9.1.0 / Gradle 9.3.1 / JDK 21 |
| 系统 | minSdk 26（Android 8.0+），targetSdk 36，compileSdk 37 |
| 正式包 | R8 混淆 + 资源压缩（规则见 `app/proguard-rules.pro`） |

## 目录结构

```
app/src/main/java/org/forumidea/free/
├── MainActivity.kt          # 入口 Activity
├── data/                    # Api 客户端、AppState、数据模型
├── service/                 # NotifyService 前台通知轮询
├── ui/
│   ├── AppRoot.kt           # 根路由、底部导航、热更新 / 热注入 / 封禁页
│   ├── component/           # 通用组件、帖子卡片、弹窗、注入渲染
│   ├── screen/              # 首页、帖子详情、发布、消息/群聊、个人主页、设置、管理后台等
│   └── theme/               # Miuix 主题（浅色 / 深色）
└── util/                    # 设备码文件、图片压缩与水印保存、更新安装等
```

## 构建

环境要求：**JDK 21**、Android SDK（compileSdk 37 / Build-Tools 36.0.0）、网络可访问 Maven 仓库。

```bash
git clone https://github.com/Uwa-Temperate/ForumIdea.git
cd ForumIdea

# 调试包
./gradlew assembleDebug

# 发布包（开启 R8 混淆）
./gradlew assembleRelease
```

Windows 下使用 `gradlew.bat`。

### 签名配置（可选）

仓库不包含任何签名密钥。要打正式签名包，在仓库根目录创建 `keystore.properties`（已在 `.gitignore` 中）：

```properties
storeFile=path/to/your.keystore
storePassword=你的密码
keyAlias=你的别名
keyPassword=你的密码
```

没有该文件时，`release` 构建会回退使用本机 debug 签名。

### 服务端地址

客户端默认连接官方服务 `https://forumidea.pages.dev`，地址写在
`app/src/main/java/org/forumidea/free/data/Api.kt`。如需连接自建服务，请修改该文件的 BASE 地址。
（后端代码与数据不随本仓库提供。）

## 开源协议

客户端功能与界面以 [MIT License](LICENSE) 开源，可自由使用、修改与分发。
后端服务、线上数据与配置不在开源范围内。
