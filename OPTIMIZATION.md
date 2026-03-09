# 项目优化建议（企业级标准）

## 1. 性能优化

### 1.1 数据库查询优化

**当前问题：**
- 获取会话列表时存在 N+1 查询问题（N个会话需要查询N次用户表）

**优化方案：**
```java
// 方案A：批量查询用户信息
List<Long> userIds = conversations.stream()
    .map(conv -> parseOtherUserId(conv.getId(), userId))
    .collect(Collectors.toList());
Map<Long, User> userMap = userMapper.selectBatchIds(userIds)
    .stream()
    .collect(Collectors.toMap(User::getId, u -> u));

// 方案B：使用JOIN查询（需要修改Mapper）
// 一次查询获取所有数据

// 方案C：添加Redis缓存
// 缓存用户基本信息（昵称、头像）
```

**预期收益：**
- 查询时间从 O(N) 降低到 O(1)
- 减少数据库连接开销
- 提升会话列表加载速度 50%+

### 1.2 缓存策略

**需要缓存的数据：**
1. 用户基本信息（昵称、头像）- TTL: 1小时
2. 会话列表 - TTL: 5分钟
3. 热点消息 - TTL: 30分钟

**实现方案：**
```java
@Cacheable(value = "user:info", key = "#userId", unless = "#result == null")
public User getUserInfo(Long userId) {
    return userMapper.selectById(userId);
}

@CacheEvict(value = "user:info", key = "#userId")
public void updateUserInfo(Long userId, User user) {
    userMapper.updateById(user);
}
```

### 1.3 WebSocket 优化

**当前问题：**
- 每个客户端都维护独立的WebSocket连接
- 没有连接池管理
- 没有消息队列缓冲

**优化方案：**
1. 添加消息队列（RabbitMQ/Kafka）解耦消息发送
2. 实现连接池管理，限制最大连接数
3. 添加消息持久化，防止消息丢失
4. 实现消息确认机制（ACK）

## 2. 架构优化

### 2.1 服务拆分

**当前架构：**
- 单体应用，所有功能在一个服务中

**优化方案：**
```
用户服务（User Service）
  - 用户注册、登录、信息管理

消息服务（Message Service）
  - 消息发送、接收、存储

会话服务（Conversation Service）
  - 会话管理、成员管理

推送服务（Push Service）
  - WebSocket管理、消息推送

文件服务（File Service）
  - 图片、视频上传、存储
```

### 2.2 数据库优化

**分库分表策略：**
```sql
-- 消息表按会话ID分表
messages_0, messages_1, ..., messages_15

-- 分表规则
table_index = hash(conversation_id) % 16

-- 会话表按用户ID分表
conversations_0, conversations_1, ..., conversations_7
```

**索引优化：**
```sql
-- 消息表
CREATE INDEX idx_conversation_created ON messages(conversation_id, created_at DESC);
CREATE INDEX idx_sender_created ON messages(sender_id, created_at DESC);

-- 会话成员表
CREATE INDEX idx_user_joined ON conversation_members(user_id, joined_at DESC);
```

### 2.3 消息队列引入

**使用场景：**
1. 异步消息发送
2. 消息持久化
3. 削峰填谷
4. 解耦服务

**实现方案：**
```java
// 消息发送流程
Client -> API -> MQ -> Message Service -> WebSocket -> Client
                  ↓
              Database (异步持久化)
```

## 3. 安全优化

### 3.1 认证授权

**当前问题：**
- JWT token 没有刷新机制
- 没有token黑名单
- WebSocket 认证较弱

**优化方案：**
```java
// 1. 实现 Access Token + Refresh Token 机制
// Access Token: 15分钟
// Refresh Token: 7天

// 2. 添加 Token 黑名单（Redis）
// 用户登出时将token加入黑名单

// 3. WebSocket 认证增强
// 定期验证token有效性
// 异常连接自动断开
```

### 3.2 数据加密

**需要加密的数据：**
1. 用户密码 - BCrypt
2. 敏感消息内容 - AES-256
3. 传输数据 - HTTPS/WSS

### 3.3 防刷限流

**实现方案：**
```java
// 使用 Redis + Lua 实现令牌桶算法
@RateLimiter(rate = 10, per = "1m") // 每分钟10次
public Result sendMessage(SendMessageDTO dto) {
    // ...
}

// IP限流
@IpRateLimiter(rate = 100, per = "1m")
public Result login(LoginDTO dto) {
    // ...
}
```

## 4. 代码质量优化

### 4.1 异常处理

**当前问题：**
- 异常处理不统一
- 错误信息不够详细
- 没有异常监控

**优化方案：**
```java
// 1. 统一异常处理
@ControllerAdvice
public class GlobalExceptionHandler {
    @ExceptionHandler(BusinessException.class)
    public Result handleBusinessException(BusinessException e) {
        log.error("Business error: {}", e.getMessage(), e);
        return Result.error(e.getCode(), e.getMessage());
    }
}

// 2. 自定义业务异常
public enum ErrorCode {
    USER_NOT_FOUND(1001, "用户不存在"),
    MESSAGE_SEND_FAILED(2001, "消息发送失败"),
    // ...
}

// 3. 添加异常监控（Sentry/ELK）
```

### 4.2 日志规范

**优化方案：**
```java
// 1. 统一日志格式
log.info("[{}] User {} performed action: {}",
    traceId, userId, action);

// 2. 添加链路追踪（TraceId）
// 使用 SLF4J MDC

// 3. 日志分级
// ERROR: 系统错误，需要立即处理
// WARN: 业务异常，需要关注
// INFO: 关键业务操作
// DEBUG: 调试信息
```

### 4.3 单元测试

**测试覆盖率目标：**
- Service层：80%+
- Controller层：70%+
- Util层：90%+

**测试框架：**
```java
// JUnit 5 + Mockito + AssertJ
@SpringBootTest
class MessageServiceTest {
    @Mock
    private MessageMapper messageMapper;

    @InjectMocks
    private MessageService messageService;

    @Test
    void testSendMessage() {
        // Given
        SendMessageDTO dto = new SendMessageDTO();
        // When
        // Then
    }
}
```

## 5. 可维护性优化

### 5.1 文档完善

**需要补充的文档：**
1. API文档（Swagger/OpenAPI）
2. 数据库设计文档
3. 部署文档
4. 运维手册
5. 故障排查手册

### 5.2 监控告警

**监控指标：**
```yaml
# 应用监控
- JVM内存使用率
- GC频率和耗时
- 线程池状态
- 接口响应时间
- 错误率

# 业务监控
- 消息发送成功率
- WebSocket连接数
- 在线用户数
- 消息延迟

# 基础设施监控
- CPU使用率
- 内存使用率
- 磁盘IO
- 网络流量
```

**告警规则：**
```yaml
# 示例
- name: high_error_rate
  condition: error_rate > 5%
  duration: 5m
  action: send_alert_to_oncall

- name: high_response_time
  condition: p99_response_time > 1000ms
  duration: 3m
  action: send_alert_to_oncall
```

### 5.3 CI/CD

**流程优化：**
```yaml
# .gitlab-ci.yml
stages:
  - test
  - build
  - deploy

test:
  stage: test
  script:
    - mvn test
    - mvn jacoco:report
  coverage: '/Total.*?([0-9]{1,3})%/'

build:
  stage: build
  script:
    - mvn clean package
    - docker build -t app:$CI_COMMIT_SHA .

deploy:
  stage: deploy
  script:
    - kubectl apply -f k8s/
  only:
    - master
```

## 6. 客户端优化

### 6.1 网络优化

**优化方案：**
1. 图片压缩和缩略图
2. 消息分页加载
3. 离线消息缓存
4. 断线重连优化

### 6.2 内存优化

**优化方案：**
1. 图片内存缓存（LRU）
2. 消息列表复用（RecyclerView优化）
3. 及时释放资源
4. 避免内存泄漏

### 6.3 电量优化

**优化方案：**
1. WebSocket心跳间隔优化（30s -> 60s）
2. 后台时降低刷新频率
3. 使用JobScheduler批量处理任务

## 7. 数据一致性优化

### 7.1 分布式事务

**场景：**
- 发送消息时需要同时更新消息表和会话表

**解决方案：**
```java
// 使用本地消息表 + 定时任务
// 或使用 Seata 分布式事务框架
```

### 7.2 数据同步

**场景：**
- 用户修改昵称/头像后，需要同步更新相关数据

**解决方案：**
```java
// 1. 消息队列异步更新
// 2. Canal监听binlog变更
// 3. 定时任务批量同步
```

## 8. 成本优化

### 8.1 存储优化

**优化方案：**
1. 历史消息归档（超过3个月的消息迁移到冷存储）
2. 图片CDN加速
3. 消息压缩存储

### 8.2 带宽优化

**优化方案：**
1. 消息内容压缩（gzip）
2. 图片WebP格式
3. 增量更新

## 优先级建议

### P0（立即优化）
1. 数据库查询优化（N+1问题）
2. 异常处理统一
3. 日志规范

### P1（近期优化）
1. Redis缓存
2. 单元测试
3. API文档

### P2（中期优化）
1. 服务拆分
2. 消息队列
3. 监控告警

### P3（长期优化）
1. 分库分表
2. 微服务架构
3. 容器化部署

---

**更新日期：** 2026-02-25
**维护者：** Claude
