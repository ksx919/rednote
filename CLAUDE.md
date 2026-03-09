# CLAUDE.md

本文件为 Claude Code (claude.ai/code) 在此代码仓库中工作时提供指导。

## 项目概述

RedNote 是一个全栈 Android 社交媒体应用（小红书仿写），使用 Kotlin（Android 客户端）和 Java Spring Boot（后端）构建。应用包含瀑布流 Feed、图文发布与图片上传、富文本详情页、评论系统、点赞收藏以及用户认证等功能。

## 构建与开发命令

### Android 客户端

**构建应用：**
```bash
./gradlew assembleDebug
```

**构建 Release 版本（启用 R8 优化）：**
```bash
./gradlew assembleRelease
```

**运行测试：**
```bash
./gradlew test
```

**运行设备测试：**
```bash
./gradlew connectedAndroidTest
```

**清理构建：**
```bash
./gradlew clean
```

### 后端（Java Spring Boot）

首先进入 `java-backend` 目录。

**运行后端服务：**
```bash
mvn spring-boot:run
```

**构建后端：**
```bash
mvn clean package
```

**运行测试：**
```bash
mvn test
```

## 配置要求

### Android 客户端配置

1. **后端 URL**：在 `app/src/main/java/com/rednote/data/api/RetrofitClient.kt` 中更新 `BASE_URL` 指向你的后端服务器
   - 模拟器使用：`http://10.0.2.2:8080/rednote/`
   - 真机使用：使用你电脑的 IP 地址

2. **高德地图 API Key**（可选，用于定位功能）：在 `local.properties` 中添加：
   ```properties
   AMAP_WEB_API_KEY=your_web_api_key
   AMAP_API_KEY=your_android_api_key
   ```

### 后端配置

配置 `java-backend/src/main/resources/application.yml`：
- MySQL 数据库连接
- 阿里云 OSS 凭证（用于图片存储）

## 架构设计

### Android 客户端（MVVM 模式）

**核心架构组件：**

- **基类**：所有 Activity 继承 `BaseActivity`，Fragment 继承 `BaseFragment`，ViewModel 继承 `BaseViewModel`
  - `BaseActivity` 处理加载状态和 Toast 消息
  - `BaseViewModel` 提供协程异常处理

- **网络层**：
  - `RetrofitClient.kt` 是所有 API 服务实例的单一来源
  - `AuthInterceptor.kt` 自动为请求添加 JWT token
  - `NetworkErrorInterceptor.kt` 全局处理网络错误

- **API 服务**：每个功能模块都有专门的 API 服务接口：
  - `LoginApiService` - 认证
  - `PostApiService` - 帖子/Feed
  - `CommentApiService` - 评论
  - `UserApiService` - 用户信息

- **数据模型**：
  - `BaseResponse<T>` 以标准格式封装所有 API 响应
  - `data/model/*/` 中的 DTO 用于请求/响应对象
  - Entity 映射到数据库表

### 性能优化

- **FeedViewPool**：预创建并复用 `FeedItemView` 实例，减少滚动时的视图创建开销
  - 在 `RedNoteApp.kt` 中使用 `IdleHandler` 初始化，避免阻塞 UI
  - 在适配器中通过 `FeedViewPool.get()` 获取

- **EventBus**：基于 Kotlin Flow 的简单事件总线，用于跨组件通信
  - 用于 Tab 点击刷新事件
  - 通过 `EventBus.emitRefresh()` 和 `EventBus.refreshEvent` 访问

- **图片加载**：全局使用 Glide 进行高效的图片加载和缓存

### 后端（Spring Boot 分层架构）

**标准流程**：Controller → Service → Mapper → Database

- **Controllers**（`controller/`）：处理 HTTP 请求，验证输入
- **Services**（`service/`）：业务逻辑实现
- **Mappers**（`mapper/`）：MyBatis-Plus 数据访问层
- **Entities**：
  - DTO 用于接收数据
  - VO 用于返回数据
  - POJO 用于数据库映射

**认证方式**：基于 JWT，使用拦截器进行 token 验证

## 数据库设计

核心表：`users`、`posts`、`comments`、`post_likes`、`comment_likes`

主要关系：
- 用户创建帖子和评论
- 帖子包含多条评论
- 评论通过 `parent_id`、`root_parent_id` 和 `reply_to_user_id` 支持嵌套回复
- 点赞记录在独立的关联表中，使用唯一约束

完整的 SQL 建表语句和类图请参见 `ARCHITECTURE.md`。

## 重要实现说明

### 处理 Feed 流时

- 首页 Feed 使用 `StaggeredGridLayoutManager` 实现瀑布流布局
- Feed 项目预先测量以提升性能 - 参见 `FeedUIConfig.kt` 和 `TextMeasureUtils.kt`
- 创建新的 Feed 相关视图时始终使用 `FeedViewPool`

### 处理评论时

- 评论通过 `parent_id` 和 `root_parent_id` 支持无限嵌套
- 评论布局计算由 `CommentLayoutCalculator.kt` 处理
- 评论可以包含图片，图片尺寸存储在数据库中

### 处理认证时

- JWT token 由 `TokenManager.kt` 管理（存储在 MMKV 中）
- 用户会话信息由 `UserManager.kt` 管理
- 所有需要认证的请求通过 `AuthInterceptor` 自动包含 token

### 处理图片上传时

- 图片上传到阿里云 OSS
- `PostUploadManager.kt` 使用 WorkManager 处理后台上传
- 草稿帖子通过 `DraftManager.kt` 和 `DraftDbHelper.kt` 本地保存

## 技术栈参考

**Android**：Kotlin、MVVM、Retrofit、OkHttp、Glide、Coroutines、Flow、MMKV、WorkManager、Material Design

**后端**：Java 21、Spring Boot 3.3.5、MyBatis-Plus、MySQL 8.0、Druid、阿里云 OSS、JJWT

**构建工具**：Android 使用 Gradle（Kotlin DSL），后端使用 Maven
