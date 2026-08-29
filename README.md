# 智能排查助手 (Troubleshoot Assistant)

面向运维/客服场景的 **Playbook 驱动排查系统**。将「先查哪张表、什么条件、怎么判断」等排查 SOP 配置为 YAML，通过 Web 页面一键执行，输出结构化结论。

## 功能特性

- **Playbook 配置化**：每种常见问题对应一个 YAML 剧本，支持步骤、条件分支、多数据源
- **多数据源 MySQL**：通过 `AbstractRoutingDataSource` 路由到 order-db / payment-db / inventory-db 等
- **只读安全**：仅允许 `SELECT`，参数化查询防注入
- **Web 排查界面**：选择问题类型 → 输入订单号 → 查看结论和每步数据
- **LLM 增强（可选）**：配置 API 后自动润色结论和建议
- **Demo 模式**：内置 H2 内存库和示例数据，开箱可体验

## 快速开始

```bash
# 需要 JDK 17+、Maven 3.8+
mvn spring-boot:run
```

浏览器访问 http://localhost:8080

### Demo 测试数据

| 订单号 | 场景 |
|--------|------|
| O20240829001 | 已支付，自动下单失败（库存不足） |
| O20240829002 | 已支付，自动下单成功 |

## 生产环境配置

1. 复制并修改 `application-prod.yml` 中的 MySQL 连接（建议使用只读账号）
2. 设置环境变量后启动：

```bash
export SPRING_PROFILES_ACTIVE=prod
export ORDER_DB_PASSWORD=xxx
export PAYMENT_DB_PASSWORD=xxx
export INVENTORY_DB_PASSWORD=xxx
# 可选 LLM
export LLM_API_URL=https://api.deepseek.com/v1/chat/completions
export LLM_API_KEY=sk-xxx
export LLM_MODEL=deepseek-chat

mvn spring-boot:run
```

## 新增排查类型

1. 复制 `src/main/resources/playbooks/_template.yml`
2. 重命名为 `your-issue.yml`（不要以 `_` 开头）
3. 按实际表结构修改 `steps` 中的 SQL 和 `datasource`
4. 重启服务即可在 Web 页面看到新类型

### Playbook 字段说明

```yaml
id: unique-id              # 唯一标识
name: 显示名称
description: 问题描述
parameters:                # 用户输入参数
  - name: orderId
    label: 订单号
    required: true
steps:
  - id: check_order        # 步骤 ID，供后续引用
    name: 查询订单主表
    datasource: order-db   # 数据源 key，对应 application.yml
    sql: SELECT ... WHERE order_id = #{orderId}
    when: "${check_order.status} == 'PAID'"   # 可选条件
    onEmpty: "未找到记录"                      # 查无数据时的提示
    stopOnEmpty: true                          # 是否终止后续步骤
conclusion_template: |     # 结论模板，支持 ${orderId} 和 ${stepId.field}
  订单状态：${check_order.status}
```

## 架构

```
Web UI → DiagnosisController → PlaybookExecutor
                                    ├── PlaybookLoader (YAML)
                                    ├── ReadOnlyQueryExecutor (多数据源)
                                    └── ConclusionService (模板 / LLM)
```

## API

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/playbooks` | 列出所有排查剧本 |
| GET | `/api/playbooks/{id}` | 获取剧本详情 |
| POST | `/api/diagnosis` | 执行排查 |

请求示例：

```json
{
  "playbookId": "order-not-auto-placed",
  "parameters": { "orderId": "O20240829001" }
}
```

## 后续扩展（群机器人）

当前 API 已就绪，接入钉钉/飞书机器人只需：

1. 接收群消息 → 正则提取订单号和意图关键词
2. 匹配 Playbook（可按 `trigger.keywords`）
3. 调用 `POST /api/diagnosis`
4. 将 `conclusion` 回复到群

## 内置 Playbook

- `order-not-auto-placed` — 订单未自动下单
- `payment-not-callback` — 支付成功但未回调
- `refund-not-arrived` — 退款未到账
- `inventory-insufficient` — 库存不足
- `order-status-stuck` — 订单状态卡住

可按此模式扩展到十几种常见问题。
