-- 创建数据库
CREATE DATABASE IF NOT EXISTS hotel_db
    CHARACTER SET utf8mb4
    COLLATE utf8mb4_unicode_ci;

USE hotel_db;

-- 房间表
CREATE TABLE IF NOT EXISTS rooms (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    room_number VARCHAR(10) NOT NULL UNIQUE,
    room_type VARCHAR(50) NOT NULL,
    floor VARCHAR(10) NOT NULL,
    price DECIMAL(10, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'AVAILABLE',
    capacity INT DEFAULT 2,
    description TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 客户表
CREATE TABLE IF NOT EXISTS guests (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    name VARCHAR(100) NOT NULL,
    phone VARCHAR(20) NOT NULL,
    email VARCHAR(100),
    id_card VARCHAR(18) UNIQUE,
    member_level VARCHAR(20) DEFAULT 'REGULAR',
    total_visits INT DEFAULT 0,
    total_spent DECIMAL(12, 2) DEFAULT 0.00,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 预订表
CREATE TABLE IF NOT EXISTS reservations (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    booking_no VARCHAR(20) NOT NULL UNIQUE,
    guest_id BIGINT NOT NULL,
    room_id BIGINT NOT NULL,
    check_in_date DATE NOT NULL,
    check_out_date DATE NOT NULL,
    nights INT NOT NULL,
    amount DECIMAL(10, 2) NOT NULL,
    status VARCHAR(20) NOT NULL DEFAULT 'PENDING',
    remark TEXT,
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (guest_id) REFERENCES guests(id) ON DELETE CASCADE,
    FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE CASCADE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 员工/用户表
CREATE TABLE IF NOT EXISTS staff (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    username VARCHAR(50) NOT NULL UNIQUE,
    password VARCHAR(255) NOT NULL,
    name VARCHAR(100) NOT NULL,
    role VARCHAR(50) NOT NULL,
    department VARCHAR(50),
    phone VARCHAR(20),
    email VARCHAR(100),
    status VARCHAR(20) DEFAULT 'ACTIVE',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

-- 财务流水表
CREATE TABLE IF NOT EXISTS ledger (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    category VARCHAR(50) NOT NULL COMMENT '收入类别：餐饮/会议/其他',
    item_name VARCHAR(100) NOT NULL COMMENT '项目名称',
    amount DECIMAL(10, 2) NOT NULL COMMENT '金额',
    transaction_date DATE NOT NULL COMMENT '交易日期',
    description TEXT COMMENT '备注说明',
    created_by VARCHAR(50) COMMENT '记录人',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='财务流水表';


-- 插入示例房间数据
INSERT INTO rooms (room_number, room_type, floor, price, status, capacity, description) VALUES
('1205', '豪华大床房', '12F', 880.00, 'OCCUPIED', 2, '带城市景观， king size床'),
('808', '海景房', '8F', 1280.00, 'OCCUPIED', 2, '180度海景，独立阳台'),
('1502', '行政套房', '15F', 1880.00, 'AVAILABLE', 2, '独立客厅，行政酒廊权益'),
('602', '标准双床房', '6F', 580.00, 'CLEANING', 2, '标准双床配置'),
('1001', '豪华大床房', '10F', 880.00, 'AVAILABLE', 2, '带城市景观'),
('1103', '总统套房', '11F', 3880.00, 'MAINTENANCE', 4, '顶级配置，全景落地窗'),
('905', '海景房', '9F', 1280.00, 'OCCUPIED', 2, '海景双床房'),
('301', '标准双床房', '3F', 580.00, 'AVAILABLE', 2, '经济型双床房'),
('1208', '豪华大床房', '12F', 880.00, 'AVAILABLE', 2, '带城市景观'),
('1505', '行政套房', '15F', 1880.00, 'AVAILABLE', 2, '独立客厅');
INSERT INTO rooms (room_number, room_type, floor, price, status, capacity, description) VALUES
-- 七楼房间
('701', '标准双床房', '7F', 580.00, 'AVAILABLE', 2, '标准双床配置，安静城景'),
('702', '豪华大床房', '7F', 880.00, 'OCCUPIED', 2, '舒适大床，高层城市视野'),
('703', '行政套房', '7F', 1880.00, 'AVAILABLE', 2, '独立会客区，享行政酒廊权益'),
('705', '海景房', '7F', 1280.00, 'CLEANING', 2, '侧面海景，带独立小阳台'),
('706', '豪华大床房', '7F', 880.00, 'AVAILABLE', 2, '安静角落，城市景观大床房'),
('708', '标准双床房', '7F', 580.00, 'MAINTENANCE', 2, '标准双床，正在升级设施'),
-- 十楼房间（注意 1001 已存在）
('1002', '豪华大床房', '10F', 880.00, 'AVAILABLE', 2, '带城市景观，king size床'),
('1003', '海景房', '10F', 1280.00, 'OCCUPIED', 2, '正海景，180度视野，独立阳台'),
('1005', '行政套房', '10F', 1880.00, 'AVAILABLE', 2, '独立客厅，景观浴室，行政酒廊权益'),
('1006', '标准双床房', '10F', 580.00, 'OCCUPIED', 2, '标准双床，适合家庭入住'),
('1008', '总统套房', '10F', 3880.00, 'AVAILABLE', 4, '全景落地窗，独立餐厅，顶级配置'),
('1010', '海景房', '10F', 1280.00, 'CLEANING', 2, '高层海景双床房，视野无遮挡');

-- 插入示例客户数据
INSERT INTO guests (name, phone, email, id_card, member_level, total_visits, total_spent) VALUES
('王先生', '139-1234-5678', 'wang@example.com', '110101199001011234', 'DIAMOND', 12, 45800.00),
('李女士', '138-8765-4321', 'li@example.com', '310101199002022345', 'PLATINUM', 8, 32600.00),
('张先生', '137-9999-8888', 'zhang@example.com', '440101199003033456', 'GOLD', 5, 18900.00),
('赵女士', '136-6666-5555', 'zhao@example.com', '500101199004044567', 'SILVER', 3, 8900.00),
('刘先生', '135-4444-3333', 'liu@example.com', '610101199005055678', 'REGULAR', 1, 3200.00);

-- 插入示例预订数据
INSERT INTO reservations (booking_no, guest_id, room_id, check_in_date, check_out_date, nights, amount, status, remark) VALUES
('BK2026050901', 1, 1, '2026-05-09', '2026-05-12', 3, 2640.00, 'CHECKED_IN', 'VIP客户，安排高楼层'),
('BK2026050802', 2, 7, '2026-05-08', '2026-05-13', 5, 6400.00, 'CHECKED_IN', '长住客户'),
('BK2026050903', 3, 2, '2026-05-09', '2026-05-11', 2, 2560.00, 'CHECKED_IN', NULL),
('BK2026050904', 4, 3, '2026-05-12', '2026-05-15', 3, 5640.00, 'CONFIRMED', '需要接机服务'),
('BK2026050905', 5, 5, '2026-05-10', '2026-05-14', 4, 3520.00, 'PENDING', NULL);

-- 插入示例员工数据
INSERT INTO staff (username, password, name, role, department, phone, email, status) VALUES
('admin', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '陈经理', 'MANAGER', '前厅部', '138-0000-0001', 'chen@hotel.com', 'ACTIVE'),
('staff001', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '林主管', 'SUPERVISOR', '客房部', '138-0000-0002', 'lin@hotel.com', 'ACTIVE'),
('staff002', '$2a$10$N.zmdr9k7uOCQb376NoUnuTJ8iAt6Z5EHsM8lE9lBOsl7iAt6Z5EO', '小张', 'RECEPTIONIST', '前厅部', '138-0000-0003', 'zhang@hotel.com', 'ACTIVE');

-- 插入示例自定义收入数据
INSERT INTO ledger (category, item_name, amount, transaction_date, description, created_by) VALUES
('餐饮收入', '中餐厅午市', 2580.00, '2026-05-09', '团队用餐12人', '陈经理'),
('餐饮收入', '西餐厅晚市', 1860.00, '2026-05-09', '散客用餐', '陈经理'),
('会议/宴会', '多功能厅A半天', 3200.00, '2026-05-09', '企业培训会议', '林主管'),
('其他服务', 'SPA按摩服务', 680.00, '2026-05-09', '客人消费', '小张'),
('餐饮收入', '大堂吧饮品', 420.00, '2026-05-09', '下午茶', '陈经理'),
('会议/宴会', '婚宴定金', 5000.00, '2026-05-10', '5月20日婚宴预订', '林主管'),
('其他服务', '洗衣服务', 180.00, '2026-05-10', '客人洗衣', '小张'),
('餐饮收入', '中餐厅晚市', 3200.00, '2026-05-10', '商务宴请', '陈经理');


-- 财务流水表
CREATE TABLE IF NOT EXISTS ledger (
                                      id BIGINT AUTO_INCREMENT PRIMARY KEY,
                                      category VARCHAR(50) NOT NULL COMMENT '收入类别：餐饮/会议/其他',
    item_name VARCHAR(100) NOT NULL COMMENT '项目名称',
    amount DECIMAL(10, 2) NOT NULL COMMENT '金额',
    transaction_date DATE NOT NULL COMMENT '交易日期',
    description TEXT COMMENT '备注说明',
    created_by VARCHAR(50) COMMENT '记录人',
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP
    ) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='财务流水表';

-- 插入示例自定义收入数据
INSERT INTO ledger (category, item_name, amount, transaction_date, description, created_by) VALUES
('餐饮收入', '中餐厅午市', 2580.00, '2026-05-09', '团队用餐12人', '陈经理'),
('餐饮收入', '西餐厅晚市', 1860.00, '2026-05-09', '散客用餐', '陈经理'),
('会议/宴会', '多功能厅A半天', 3200.00, '2026-05-09', '企业培训会议', '林主管'),
('其他服务', 'SPA按摩服务', 680.00, '2026-05-09', '客人消费', '小张'),
('餐饮收入', '大堂吧饮品', 420.00, '2026-05-09', '下午茶', '陈经理'),
('会议/宴会', '婚宴定金', 5000.00, '2026-05-10', '5月20日婚宴预订', '林主管'),
('其他服务', '洗衣服务', 180.00, '2026-05-10', '客人洗衣', '小张'),
('餐饮收入', '中餐厅晚市', 3200.00, '2026-05-10', '商务宴请', '陈经理');


-- 创建排序后的房间视图，用于解决酒店管理系统中客房管理排序的逻辑问题
CREATE OR REPLACE VIEW v_rooms_sorted AS
SELECT
    id,
    room_number,
    room_type,
    floor,
    price,
    status,
    capacity,
    description,
    created_at,
    updated_at
FROM rooms
ORDER BY
    CAST(SUBSTRING(floor, 1, LENGTH(floor)-1) AS UNSIGNED) ASC,
    CAST(room_number AS UNSIGNED) ASC;