-- ============================================================
-- LuxeStay 仪表盘重构 - 数据模型扩展迁移脚本
-- 执行前请先备份数据库: mysqldump -u root -p hotel_db > backup.sql
-- ============================================================

USE hotel_db;

-- ============================================================
-- 1. 现有表新增字段
-- ============================================================

-- reservations 表新增渠道来源字段
ALTER TABLE reservations ADD COLUMN IF NOT EXISTS channel VARCHAR(30) DEFAULT 'OFFLINE' COMMENT '预订渠道: OFFLINE/CTRIP/MEITUAN/FLIGGY/MEMBER_APP/CORPORATE';
ALTER TABLE reservations ADD COLUMN IF NOT EXISTS source_type VARCHAR(20) DEFAULT 'WALK_IN' COMMENT '客源类型: WALK_IN/ONLINE_BOOKING/CORPORATE/MEMBER/OTA';

-- guests 表新增客源地和入住目的字段
ALTER TABLE guests ADD COLUMN IF NOT EXISTS source_region VARCHAR(50) DEFAULT NULL COMMENT '客源地/省份';
ALTER TABLE guests ADD COLUMN IF NOT EXISTS travel_purpose VARCHAR(20) DEFAULT 'OTHER' COMMENT '入住目的: BUSINESS/TOURISM/FAMILY/COUPLE/OTHER';

-- ============================================================
-- 2. 新建表
-- ============================================================

-- 每日经营统计聚合表
CREATE TABLE IF NOT EXISTS daily_operation_stat (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    stat_date DATE NOT NULL UNIQUE COMMENT '统计日期',
    total_rooms INT NOT NULL DEFAULT 0 COMMENT '总房间数',
    available_rooms INT NOT NULL DEFAULT 0 COMMENT '可用房间数',
    occupied_rooms INT NOT NULL DEFAULT 0 COMMENT '入住房间数',
    occupancy_rate DECIMAL(5,2) DEFAULT 0.00 COMMENT '入住率(%)',
    room_revenue DECIMAL(12,2) DEFAULT 0.00 COMMENT '客房收入',
    other_revenue DECIMAL(12,2) DEFAULT 0.00 COMMENT '其他收入',
    total_revenue DECIMAL(12,2) DEFAULT 0.00 COMMENT '总营收',
    adr DECIMAL(10,2) DEFAULT 0.00 COMMENT '平均房价(ADR)',
    revpar DECIMAL(10,2) DEFAULT 0.00 COMMENT '单房收益(RevPAR)',
    check_in_count INT DEFAULT 0 COMMENT '入住人数',
    check_out_count INT DEFAULT 0 COMMENT '退房人数',
    new_reservations INT DEFAULT 0 COMMENT '新增预订数',
    cancelled_count INT DEFAULT 0 COMMENT '取消数',
    avg_stay_nights DECIMAL(4,2) DEFAULT 0.00 COMMENT '平均住宿天数',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_stat_date (stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='每日经营统计聚合表';

-- 渠道统计表
CREATE TABLE IF NOT EXISTS channel_stat (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    stat_date DATE NOT NULL COMMENT '统计日期',
    channel VARCHAR(30) NOT NULL COMMENT '渠道',
    booking_count INT DEFAULT 0 COMMENT '订单数',
    room_nights INT DEFAULT 0 COMMENT '间夜数',
    revenue DECIMAL(12,2) DEFAULT 0.00 COMMENT '营收',
    avg_price DECIMAL(10,2) DEFAULT 0.00 COMMENT '均价',
    cancelled_count INT DEFAULT 0 COMMENT '取消数',
    cancel_rate DECIMAL(5,2) DEFAULT 0.00 COMMENT '取消率(%)',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_date_channel (stat_date, channel),
    INDEX idx_channel_date (channel, stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='渠道每日统计表';

-- 房型统计表
CREATE TABLE IF NOT EXISTS room_type_stat (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    stat_date DATE NOT NULL COMMENT '统计日期',
    room_type VARCHAR(50) NOT NULL COMMENT '房型',
    total_rooms INT DEFAULT 0 COMMENT '该房型总房间数',
    occupied_rooms INT DEFAULT 0 COMMENT '入住房间数',
    occupancy_rate DECIMAL(5,2) DEFAULT 0.00 COMMENT '入住率(%)',
    revenue DECIMAL(12,2) DEFAULT 0.00 COMMENT '营收',
    avg_price DECIMAL(10,2) DEFAULT 0.00 COMMENT '均价',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_date_room_type (stat_date, room_type),
    INDEX idx_room_type_date (room_type, stat_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房型每日统计表';

-- 月度经营目标表
CREATE TABLE IF NOT EXISTS monthly_targets (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    target_year INT NOT NULL COMMENT '年份',
    target_month INT NOT NULL COMMENT '月份(1-12)',
    revenue_target DECIMAL(12,2) DEFAULT 0.00 COMMENT '营收目标',
    occupancy_target DECIMAL(5,2) DEFAULT 0.00 COMMENT '出租率目标(%)',
    adr_target DECIMAL(10,2) DEFAULT 0.00 COMMENT 'ADR目标',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    UNIQUE KEY uk_year_month (target_year, target_month)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='月度经营目标表';

-- 渠道配置表
CREATE TABLE IF NOT EXISTS channel_config (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    channel_code VARCHAR(30) NOT NULL UNIQUE COMMENT '渠道编码',
    channel_name VARCHAR(50) NOT NULL COMMENT '渠道名称',
    commission_rate DECIMAL(5,2) DEFAULT 0.00 COMMENT '佣金比例(%)',
    is_active TINYINT DEFAULT 1 COMMENT '是否启用',
    sort_order INT DEFAULT 0 COMMENT '排序',
    remark VARCHAR(200) COMMENT '备注',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='渠道配置表';

-- 客户评价/投诉表
CREATE TABLE IF NOT EXISTS reviews (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    guest_id BIGINT DEFAULT NULL COMMENT '客户ID',
    reservation_id BIGINT DEFAULT NULL COMMENT '关联预订',
    channel VARCHAR(30) NOT NULL DEFAULT 'IN_HOUSE' COMMENT '评价来源渠道',
    rating INT NOT NULL DEFAULT 5 COMMENT '评分(1-5)',
    title VARCHAR(100) COMMENT '评价标题',
    content TEXT COMMENT '评价内容',
    review_type VARCHAR(20) DEFAULT 'POSITIVE' COMMENT '评价类型: POSITIVE/NEGATIVE/NEUTRAL',
    category VARCHAR(30) DEFAULT 'GENERAL' COMMENT '分类: ROOM/SERVICE/FACILITY/FOOD/HYGIENE/NOISE/GENERAL',
    sentiment_score DECIMAL(3,2) DEFAULT 0.00 COMMENT '情感得分(-1.0 ~ 1.0)',
    is_resolved TINYINT DEFAULT 0 COMMENT '是否已处理',
    handled_by VARCHAR(50) COMMENT '处理人',
    handled_at TIMESTAMP NULL COMMENT '处理时间',
    reply_content TEXT COMMENT '回复内容',
    review_date DATE NOT NULL COMMENT '评价日期',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_guest_id (guest_id),
    INDEX idx_reservation_id (reservation_id),
    INDEX idx_review_date (review_date),
    INDEX idx_review_type (review_type),
    FOREIGN KEY (guest_id) REFERENCES guests(id) ON DELETE SET NULL,
    FOREIGN KEY (reservation_id) REFERENCES reservations(id) ON DELETE SET NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='客户评价与投诉表';

-- 清洁任务表
CREATE TABLE IF NOT EXISTS cleaning_tasks (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    room_id BIGINT NOT NULL COMMENT '房间ID',
    assigned_to VARCHAR(50) COMMENT '分配的保洁人员',
    task_type VARCHAR(20) DEFAULT 'ROUTINE' COMMENT '任务类型: ROUTINE/DEEP_CHECK/EMERGENCY',
    status VARCHAR(20) DEFAULT 'PENDING' COMMENT '状态: PENDING/IN_PROGRESS/COMPLETED',
    priority INT DEFAULT 0 COMMENT '优先级(0-9, 越大越优先)',
    started_at TIMESTAMP NULL COMMENT '开始时间',
    completed_at TIMESTAMP NULL COMMENT '完成时间',
    scheduled_date DATE NOT NULL COMMENT '计划日期',
    remark VARCHAR(200) COMMENT '备注',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    INDEX idx_room_id (room_id),
    INDEX idx_scheduled_date (scheduled_date),
    INDEX idx_assigned_to (assigned_to),
    INDEX idx_status (status),
    FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='清洁任务表';

-- 房间价格历史表
CREATE TABLE IF NOT EXISTS room_price_history (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    room_type VARCHAR(50) NOT NULL COMMENT '房型',
    channel VARCHAR(30) NOT NULL COMMENT '渠道',
    listed_price DECIMAL(10,2) NOT NULL COMMENT '挂牌价',
    effective_date DATE NOT NULL COMMENT '生效日期',
    created_by VARCHAR(50) COMMENT '调整人',
    remark VARCHAR(200) COMMENT '调价备注',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    UNIQUE KEY uk_type_channel_date (room_type, channel, effective_date),
    INDEX idx_room_type_date (room_type, effective_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='房间价格历史记录表';

-- ============================================================
-- 3. 为现有表补建索引
-- ============================================================

CREATE INDEX idx_reservations_check_in ON reservations (check_in_date);
CREATE INDEX idx_reservations_status_date ON reservations (status, check_in_date);
CREATE INDEX idx_reservations_channel ON reservations (channel);
CREATE INDEX idx_reservations_created ON reservations (created_at);
CREATE INDEX idx_ledger_transaction_date ON ledger (transaction_date);
CREATE INDEX idx_ledger_category ON ledger (category, transaction_date);

-- ============================================================
-- 4. 初始化渠道配置数据
-- ============================================================

INSERT INTO channel_config (channel_code, channel_name, commission_rate, is_active, sort_order, remark) VALUES
('OFFLINE', '线下散客', 0.00, 1, 1, '前台直接入住'),
('MEMBER_APP', '会员直销', 0.00, 1, 2, '会员APP/小程序预订'),
('CTRIP', '携程', 15.00, 1, 3, '携程旅行网'),
('MEITUAN', '美团', 12.00, 1, 4, '美团酒店'),
('FLIGGY', '飞猪', 10.00, 1, 5, '飞猪旅行'),
('CORPORATE', '协议单位', 0.00, 1, 6, '企业协议客户'),
('OTHER_OTA', '其他OTA', 15.00, 1, 7, '其他在线渠道');

-- ============================================================
-- 5. 初始化月度目标数据 (2026年)
-- ============================================================

INSERT INTO monthly_targets (target_year, target_month, revenue_target, occupancy_target, adr_target) VALUES
(2026, 1,  280000.00, 65.00, 750.00),
(2026, 2,  250000.00, 60.00, 720.00),
(2026, 3,  300000.00, 70.00, 780.00),
(2026, 4,  320000.00, 72.00, 800.00),
(2026, 5,  350000.00, 75.00, 820.00),
(2026, 6,  380000.00, 78.00, 850.00),
(2026, 7,  400000.00, 80.00, 880.00),
(2026, 8,  400000.00, 80.00, 880.00),
(2026, 9,  350000.00, 75.00, 820.00),
(2026, 10, 380000.00, 78.00, 850.00),
(2026, 11, 300000.00, 68.00, 780.00),
(2026, 12, 320000.00, 72.00, 800.00);
