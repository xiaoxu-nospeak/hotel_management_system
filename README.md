# LuxeStay 酒店管理系统 — 下一阶段开发规划

> 文档版本：v4.0 | 日期：2026-07-14 | 基于当前项目状态评估

---

## 一、项目现状总览

经过前期开发，项目已完成以下基础设施：

| 已完成模块 | 说明 |
|-----------|------|
| 数据模型扩展 | V2 SQL：8 张新表 + 2 张 ALTER TABLE + 6 个索引 |
| 模拟历史数据 | V3 SQL：~1500 预订、~800 流水、~300 评价、~2000 清洁任务 |
| 仪表盘 V2 API | DashboardServiceV2：基础指标 + ADR/RevPAR + 趋势 + 目标进度 + 渠道分布 + 房型排行 + 异常预警 |
| 数据聚合服务 | DataAggregationService：每日 01:00 定时聚合 + 手动触发端点 |
| 预订分页 | 后端 Spring Data Pageable + 前端分页 UI + 状态筛选 + 关键词搜索 |
| 前端可视化 | ECharts 5.5.0 集成：营收趋势、房间状态环形图、渠道玫瑰图、房型条形图、目标进度、预警横幅 |
| Bug 修复 | 渠道聚合数组越界、房型映射错误、GuestService 重复注入、countCheckedInToday 语义修正 |

当前 Java 文件总数：75 个。前端文件：index.html（~600 行）+ app.js（~1700 行）。

---

## 二、开发路线图（6 个阶段）

整体分为基础设施补建、4 个业务模块开发、能源数据模型扩展。建议按顺序推进，每个阶段内部闭环。

```
阶段 0        阶段 1        阶段 2        阶段 3        阶段 4        阶段 5
后端补建  →  房间运营  →  营收/渠道  →  客户/会员  →  服务质量  →  能源/成本
(2-3 天)     (3-4 天)     (3-4 天)     (2-3 天)     (3-4 天)     (3-4 天)
```

预计总工期：16-22 个工作日（约 3-4 周）。

---

## 三、阶段 0：后端基础设施补建（2-3 天）

### 目标

当前有 5 个实体（Review、CleaningTask、ChannelConfig、RoomPriceHistory、MonthlyTarget）拥有完整的 Entity + Repository，但缺少 Service 和 Controller 层，无法通过 API 访问。本阶段为它们补建标准 CRUD 接口。

### 新增文件清单

| 类型 | 文件名 | 说明 |
|------|--------|------|
| Service | `ReviewService.java` | 评价 CRUD + 分页查询 + 回复/标记已处理 |
| Service | `CleaningTaskService.java` | 清洁任务 CRUD + 状态流转（PENDING→IN_PROGRESS→COMPLETED） |
| Service | `ChannelConfigService.java` | 渠道配置 CRUD |
| Service | `RoomPriceHistoryService.java` | 价格历史查询（只读，追加写入） |
| Service | `MonthlyTargetService.java` | 月度目标 CRUD |
| Controller | `ReviewController.java` | `/api/reviews` REST 端点 |
| Controller | `CleaningTaskController.java` | `/api/cleaning-tasks` REST 端点 |
| Controller | `ChannelConfigController.java` | `/api/channels` REST 端点 |
| Controller | `RoomPriceHistoryController.java` | `/api/price-history` REST 端点（只读） |
| Controller | `MonthlyTargetController.java` | `/api/targets` REST 端点 |
| DTO | `ReviewRequest.java` | 评价创建/更新请求 |
| DTO | `CleaningTaskRequest.java` | 清洁任务创建/更新请求 |
| DTO | `ChannelConfigRequest.java` | 渠道配置请求 |
| DTO | `MonthlyTargetRequest.java` | 月度目标请求 |

### 核心 API 端点设计

**评价管理 `/api/reviews`**

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/reviews?page=0&size=10&type=&category=&resolved=` | 分页查询（支持类型/分类/是否已处理筛选） |
| GET | `/api/reviews/{id}` | 获取单条评价详情 |
| POST | `/api/reviews` | 创建评价 |
| PUT | `/api/reviews/{id}` | 更新评价内容 |
| POST | `/api/reviews/{id}/reply` | 回复评价（设置 replyContent + handledBy + handledAt） |
| POST | `/api/reviews/{id}/resolve` | 标记为已处理 |
| DELETE | `/api/reviews/{id}` | 删除评价 |
| GET | `/api/reviews/stats?days=30` | 评价统计（评分分布、分类统计、平均分趋势） |

**清洁任务 `/api/cleaning-tasks`**

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/cleaning-tasks?page=0&size=10&status=&date=` | 分页查询（支持状态/日期筛选） |
| POST | `/api/cleaning-tasks` | 创建任务 |
| POST | `/api/cleaning-tasks/{id}/start` | 开始任务（状态→IN_PROGRESS，记录 startedAt） |
| POST | `/api/cleaning-tasks/{id}/complete` | 完成任务（状态→COMPLETED，记录 completedAt，房间→AVAILABLE） |
| PUT | `/api/cleaning-tasks/{id}` | 更新任务信息 |
| DELETE | `/api/cleaning-tasks/{id}` | 删除任务 |
| GET | `/api/cleaning-tasks/today` | 今日任务概览 |

**渠道配置 `/api/channels`**

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/channels` | 获取全部渠道配置 |
| GET | `/api/channels/active` | 获取启用中的渠道 |
| POST | `/api/channels` | 新增渠道 |
| PUT | `/api/channels/{id}` | 更新渠道配置（名称/佣金率/排序） |
| DELETE | `/api/channels/{id}` | 删除渠道 |

**月度目标 `/api/targets`**

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/targets?year=2026` | 获取某年全部月度目标 |
| GET | `/api/targets/{year}/{month}` | 获取指定月份目标 |
| POST | `/api/targets` | 设置/更新目标 |
| PUT | `/api/targets/{id}` | 修改目标值 |

**价格历史 `/api/price-history`**

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/price-history?roomType=&channel=&start=&end=` | 查询价格历史 |
| POST | `/api/price-history` | 录入新价格（追加，不修改历史记录） |

### 业务逻辑要点

ReviewService 的 reply 方法需同时设置 `replyContent`、`handledBy`（从 SecurityContext 获取当前用户）、`handledAt`（当前时间），并将 `isResolved` 设为 true。

CleaningTaskService 的 complete 方法在完成清洁后，应将关联房间的 status 从 CLEANING 改为 AVAILABLE（通过 RoomService），同时释放房间供后续预订使用。

MonthlyTargetService 的创建方法应校验同一年月不能重复设置目标（利用 Repository 的 findByTargetYearAndTargetMonth 做唯一性检查）。

---

## 四、阶段 1：房间运营模块（3-4 天）

### 目标

新增「房间运营」导航页面，提供清洁任务管理看板、房间状态时间线和入住/退房日历视图。

### 前端变更

**导航栏新增项目：**

在「客房管理」和「预订管理」之间插入「房间运营」导航项，图标 `fa-tasks`，`data-page="operations"`。

**新增页面 `page-operations`：**

页面分为三个区域：

**区域 1 — 今日运营概览（顶部 4 卡片）**

| 卡片 | 数据来源 | 说明 |
|------|---------|------|
| 今日待清洁 | `GET /api/cleaning-tasks/today` → PENDING 数 | 显示待处理清洁任务数 |
| 清洁中 | `GET /api/cleaning-tasks/today` → IN_PROGRESS 数 | 正在进行的清洁任务 |
| 今日入住 | `GET /api/dashboard/stats/v2` → checkedInToday | 今日到店客人 |
| 今日退房 | 从 daily_operation_stat 查询 | 今日退房数 |

**区域 2 — 清洁任务看板（主体）**

采用看板（Kanban）式布局，三列：待处理 | 进行中 | 已完成。

- 每列内卡片显示：房间号、任务类型（常规/深度/退房/紧急）、优先级（高/中/低）、分配人员
- 支持拖拽状态变更（可选，初期可用按钮替代）
- 顶部筛选器：日期选择、任务类型、分配人员
- 新建任务按钮 → 弹出模态框（选择房间、任务类型、优先级、分配人员、备注）

**区域 3 — 今日入住/退房时间线**

以时间线形式展示今日预订动态：

- 左侧时间轴（08:00 - 22:00）
- 入住标记（蓝色圆点 + 房间号 + 客人姓名）
- 退房标记（橙色圆点 + 房间号 + 客人姓名）
- 数据来源：`GET /api/reservations?date=today`（需新增按日期查询端点）

### 后端新增

| 端点 | 说明 |
|------|------|
| `GET /api/reservations/today` | 查询今日入住+退房的预订列表 |
| `GET /api/reservations/upcoming` | 查询未来 7 天即将入住的已确认预订 |

ReservationRepository 已有 `findByCheckInDate` 和 `findUpcomingConfirmed` 方法，只需在 Controller 暴露即可。

### ECharts 图表

清洁任务完成率环形图（今日完成 / 今日总数），放在页面右上角。

---

## 五、阶段 2：收入/渠道分析页（3-4 天）

### 目标

新增独立的「营收分析」页面，提供渠道营收对比、佣金核算、房型价格日历和渠道绩效排行。

### 前端变更

**导航栏新增项目：**

在「财务统计」后插入「营收分析」，图标 `fa-chart-pie`，`data-page="revenue"`。

**新增页面 `page-revenue`：**

**区域 1 — 时间范围选择器 + 汇总指标**

顶部提供时间范围选择器（近 7 天 / 近 30 天 / 本月 / 自定义日期范围），下方展示 4 个汇总指标卡片：总营收、客房收入、非客房收入、平均佣金率。

**区域 2 — 渠道营收对比（ECharts 堆叠柱状图）**

X 轴为日期，Y 轴为营收额，每种渠道一种颜色的堆叠柱状图。鼠标悬停显示各渠道明细。

数据来源：`GET /api/channels/stats?start=&end=`（新增端点，按日返回各渠道营收）。

**区域 3 — 渠道绩效排行表**

| 列 | 说明 |
|----|------|
| 渠道名称 | channelName |
| 预订数 | bookingCount |
| 间夜数 | roomNights |
| 营收 | revenue |
| 间夜均价 | avgPrice |
| 取消率 | cancelRate |
| 佣金率 | commissionRate（来自 channel_config） |
| 净营收 | revenue × (1 - commissionRate) |

数据来源：`GET /api/dashboard/stats/v2` 的 channelDistribution + ChannelConfig 的佣金率合并计算。

**区域 4 — 房型价格日历（热力图）**

ECharts 日历热力图：X 轴为日期，Y 轴为房型，颜色深浅表示当日该房型均价。

数据来源：`GET /api/price-history?roomType=&start=&end=`。

### 后端新增

| 端点 | 说明 |
|------|------|
| `GET /api/channels/stats?start=&end=` | 按日返回各渠道的营收/预订数/间夜数 |
| `GET /api/revenue/summary?start=&end=` | 汇总指标（总收入、客房收入、非客房收入、平均佣金率） |

ChannelStatRepository 已有 `findByChannelAndDateRange` 方法，新增 Service 层聚合即可。

---

## 六、阶段 3：客户/会员分析（2-3 天）

### 目标

新增「客户分析」页面，提供会员等级分布、客源地理分析、消费排行、出行目的分析。

### 前端变更

**导航栏新增项目：**

在「客户管理」后插入「客户分析」，图标 `fa-user-chart`（或 `fa-chart-simple`），`data-page="customer-analytics"`。

**新增页面 `page-customer-analytics`：**

**区域 1 — 会员等级分布（ECharts 饼图 + 统计表）**

饼图展示各等级会员占比（钻石/白金/黄金/白银/普通），右侧表格显示各等级的人数、平均消费、平均入住次数。

数据来源：新增 `GET /api/guests/analytics/levels`。

**区域 2 — 客源地理分析（水平条形图）**

按 sourceRegion 分组的条形图，显示各地区客人数量和消费总额。

数据来源：新增 `GET /api/guests/analytics/regions`。

**区域 3 — 出行目的分析（雷达图或饼图）**

展示商务/旅游/亲子/情侣/其他各目的的预订占比和平均消费。

数据来源：新增 `GET /api/guests/analytics/purposes`。

**区域 4 — 消费排行榜（TOP 20 表格）**

按 totalSpent 降序排列的客户列表，显示姓名、等级、总消费、总入住次数、最近入住日期。

数据来源：新增 `GET /api/guests/analytics/top-spenders?limit=20`。

### 后端新增

| 端点 | 说明 |
|------|------|
| `GET /api/guests/analytics/levels` | 按会员等级分组统计 |
| `GET /api/guests/analytics/regions` | 按客源地区分组统计 |
| `GET /api/guests/analytics/purposes` | 按出行目的分组统计 |
| `GET /api/guests/analytics/top-spenders?limit=20` | 消费排行榜 |

### GuestRepository 新增查询

```java
@Query("SELECT g.memberLevel, COUNT(g), AVG(g.totalSpent), AVG(g.totalVisits) FROM Guest g GROUP BY g.memberLevel")
List<Object[]> groupByMemberLevel();

@Query("SELECT g.sourceRegion, COUNT(g), SUM(g.totalSpent) FROM Guest g WHERE g.sourceRegion IS NOT NULL GROUP BY g.sourceRegion ORDER BY SUM(g.totalSpent) DESC")
List<Object[]> groupBySourceRegion();

@Query("SELECT g.travelPurpose, COUNT(g), AVG(g.totalSpent) FROM Guest g GROUP BY g.travelPurpose")
List<Object[]> groupByTravelPurpose();

@Query("SELECT g FROM Guest g ORDER BY g.totalSpent DESC")
List<Guest> findTopSpenders(Pageable pageable);
```

---

## 七、阶段 4：服务质量 — 评价管理（3-4 天）

### 目标

新增「服务质量」页面，展示评价列表、评分趋势、差评预警和分类统计。依赖阶段 0 完成的 ReviewService / ReviewController。

### 前端变更

**导航栏新增项目：**

在「员工管理」后插入「服务质量」，图标 `fa-star-half-alt`，`data-page="reviews"`。

**新增页面 `page-reviews`：**

**区域 1 — 评价指标卡片（4 个）**

| 卡片 | 说明 |
|------|------|
| 平均评分 | 近 30 天平均 rating（星级显示） |
| 好评率 | POSITIVE 占比 |
| 差评数 | NEGATIVE 数量 + 未处理数 |
| 待处理 | isResolved = false 的评价数 |

**区域 2 — 评分趋势（ECharts 折线图）**

X 轴为日期，Y 轴为每日平均评分（1-5），辅助线标注 4.0 基准线。

数据来源：`GET /api/reviews/stats?days=30`。

**区域 3 — 评价分类分布（ECharts 环形图）**

按 category（房间/服务/设施/餐饮/卫生/噪音/综合）分组的环形图，不同颜色区分。

**区域 4 — 评价列表（带交互）**

- 筛选器：评价类型（好评/差评/中性）、分类、是否已处理、日期范围
- 每条评价卡片显示：客人姓名、评分星级、评价内容、分类标签、日期、渠道来源
- 操作按钮：「回复」（弹出输入框）、「标记已处理」
- 差评卡片高亮显示（红色左边框）
- 分页加载

### 后端补充

ReviewService 的 stats 端点需返回：

- 评分分布（1-5 星各多少条）
- 分类统计（各 category 的数量）
- 每日平均评分时间序列
- 未处理差评数量

```java
// ReviewRepository 新增
@Query("SELECT r.rating, COUNT(r) FROM Review r WHERE r.reviewDate BETWEEN :start AND :end GROUP BY r.rating")
List<Object[]> countByRatingInRange(@Param("start") LocalDate start, @Param("end") LocalDate end);

@Query("SELECT r.reviewDate, AVG(r.rating) FROM Review r WHERE r.reviewDate BETWEEN :start AND :end GROUP BY r.reviewDate ORDER BY r.reviewDate")
List<Object[]> avgRatingByDay(@Param("start") LocalDate start, @Param("end") LocalDate end);
```

---

## 八、阶段 5：能源/成本数据模型扩展（3-4 天）

### 目标

当前 Ledger 表仅记录收入项（餐饮、会议、其他服务），无法支撑能耗和成本分析。本阶段扩展数据模型，新增能源消耗表和 Ledger 收支类型字段。

### SQL 迁移脚本（V4）

**变更 1 — Ledger 表增加收支类型**

```sql
ALTER TABLE ledger ADD COLUMN IF NOT EXISTS ledger_type VARCHAR(10) NOT NULL DEFAULT 'INCOME';
```

`ledger_type` 取值：`INCOME`（收入）、`EXPENSE`（支出）。现有数据默认全部为 INCOME。

**变更 2 — 新建能源消耗表**

```sql
CREATE TABLE IF NOT EXISTS energy_consumption (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    room_id BIGINT,
    meter_type VARCHAR(20) NOT NULL COMMENT 'ELECTRICITY/WATER/GAS/HVAC',
    consumption_value DECIMAL(12,2) NOT NULL DEFAULT 0,
    unit VARCHAR(10) NOT NULL DEFAULT 'kWh' COMMENT 'kWh/m³/小时',
    unit_cost DECIMAL(8,2) NOT NULL DEFAULT 0 COMMENT '单价',
    total_cost DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '总费用 = value × unit_cost',
    reading_date DATE NOT NULL,
    remark VARCHAR(200),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE SET NULL,
    UNIQUE KEY uk_energy_room_type_date (room_id, meter_type, reading_date)
);

CREATE INDEX idx_energy_date ON energy_consumption(reading_date);
CREATE INDEX idx_energy_type ON energy_consumption(meter_type);
```

**变更 3 — 模拟能耗数据**

在 V4 脚本中用存储过程为每间房生成 194 天的能耗数据：

| meter_type | 范围 | 单位 | 单价 |
|-----------|------|------|------|
| ELECTRICITY | 15-80 kWh/天 | kWh | 0.85 元 |
| WATER | 0.5-3.0 m³/天 | m³ | 5.50 元 |
| GAS | 0.2-1.5 m³/天 | m³ | 3.20 元 |
| HVAC | 4-12 小时/天 | 小时 | 15.00 元 |

入住状态下能耗上浮 40-80%，空置房间维持基础能耗。

**变更 4 — 模拟支出流水**

向 Ledger 表插入 EXPENSE 类型记录：

| category | 示例 itemName |
|----------|--------------|
| SALARY | 员工月薪 |
| MAINTENANCE | 设备维修 |
| SUPPLIES | 客房用品采购 |
| UTILITY | 水电气费 |
| MARKETING | 营销推广费 |
| OTHER_EXPENSE | 杂项支出 |

### 新增 Java 文件

| 类型 | 文件名 | 说明 |
|------|--------|------|
| Enum | `LedgerType.java` | INCOME, EXPENSE |
| Enum | `MeterType.java` | ELECTRICITY, WATER, GAS, HVAC |
| Entity | `EnergyConsumption.java` | 映射 energy_consumption 表 |
| Repository | `EnergyConsumptionRepository.java` | 按房间/类型/日期范围查询 + 分组聚合 |
| Service | `EnergyService.java` | 能耗查询 + 成本统计 + 趋势计算 |
| Controller | `EnergyController.java` | `/api/energy` REST 端点 |
| DTO | `EnergyRecordRequest.java` | 能耗录入请求 |

### 修改现有文件

**Ledger.java** — 新增 `ledgerType` 字段（`@Enumerated(STRING)`, default `INCOME`）。

**LedgerRepository.java** — 新增按类型查询：

```java
@Query("SELECT l.category, SUM(l.amount) FROM Ledger l WHERE l.ledgerType = :type AND l.transactionDate BETWEEN :start AND :end GROUP BY l.category")
List<Object[]> sumByCategoryAndType(@Param("type") LedgerType type, @Param("start") LocalDate start, @Param("end") LocalDate end);
```

**LedgerService.java** — 创建/更新方法增加 ledgerType 处理。

### 前端 — 财务页面扩展

在现有「财务统计」页面新增「支出分析」标签页：

- 收支对比柱状图（收入 vs 支出，按月）
- 支出分类饼图（薪资/维修/用品/能耗/营销/其他）
- 能耗趋势折线图（电费/水费/燃气/空调，按月）
- 单房能耗排行（哪间房能耗最高，辅助发现设备问题）

---

## 九、导航栏最终结构

完成全部开发后，侧边栏导航将包含 9 个页面：

```
仪表盘          (fa-th-large)       → page-dashboard       [已完成]
客房管理        (fa-bed)            → page-rooms           [已完成]
房间运营        (fa-tasks)          → page-operations      [阶段 1]
预订管理        (fa-calendar-check) → page-reservations    [已完成]
客户管理        (fa-users)          → page-guests          [已完成]
客户分析        (fa-chart-simple)   → page-customer-analytics [阶段 3]
财务统计        (fa-chart-line)     → page-finance         [已完成 + 阶段 5 扩展]
营收分析        (fa-chart-pie)      → page-revenue         [阶段 2]
服务质量        (fa-star-half-alt)  → page-reviews         [阶段 4]
员工管理        (fa-user-tie)       → page-staff           [已完成]
```

---

## 十、风险与注意事项

**数据量增长：** V3 脚本已生成约 1500 条预订记录。随着各模块开发，前端表格/列表必须使用分页，避免一次性加载全量数据。已有的分页框架（PageResult + Spring Data Pageable）可直接复用。

**ECharts 性能：** 趋势图在 30 天模式下渲染 30 个数据点，性能无问题。如果后续扩展到 365 天，需考虑数据采样或降采样。

**前端单文件维护：** app.js 目前已达 ~1700 行，新增 5 个模块后将超过 3500 行。建议按模块拆分函数区域，用 `// ==================== 模块名 ====================` 注释分隔。如果后续维护困难，可考虑提取为独立 JS 文件（如 `dashboard.js`、`operations.js`、`revenue.js`），通过 `<script>` 标签引入。

**安全权限：** 新增的 Controller 端点默认需要 JWT 认证（已有 SecurityConfig 拦截 `/api/**`）。涉及数据修改的端点（POST/PUT/DELETE）建议添加 `@PreAuthorize("hasRole('MANAGER')")` 限制，仅管理员可操作。

**SQL 迁移顺序：** V4 脚本必须在 V2、V3 之后执行。建议在执行前备份数据库。
