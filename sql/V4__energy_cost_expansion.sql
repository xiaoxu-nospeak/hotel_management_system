-- ============================================================
-- V4: 能耗管理 + 收支分类扩展
-- LuxeStay Hotel Management System
-- ============================================================

-- 1. Ledger 表新增收支类型字段（INCOME/EXPENSE），默认 INCOME
ALTER TABLE ledger ADD COLUMN IF NOT EXISTS ledger_type VARCHAR(10) NOT NULL DEFAULT 'INCOME';
UPDATE ledger SET ledger_type = 'INCOME' WHERE ledger_type IS NULL OR ledger_type = '';

-- 2. 新建能耗消耗表
CREATE TABLE IF NOT EXISTS energy_consumption (
    id BIGINT AUTO_INCREMENT PRIMARY KEY,
    room_id BIGINT,
    meter_type VARCHAR(20) NOT NULL COMMENT 'ELECTRICITY/WATER/GAS/HVAC',
    consumption_value DECIMAL(12,2) NOT NULL DEFAULT 0,
    unit VARCHAR(10) NOT NULL DEFAULT 'kWh' COMMENT 'kWh/m³/hours',
    unit_cost DECIMAL(8,2) NOT NULL DEFAULT 0 COMMENT '单价',
    total_cost DECIMAL(10,2) NOT NULL DEFAULT 0 COMMENT '总费用 = value x unit_cost',
    reading_date DATE NOT NULL,
    remark VARCHAR(200),
    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP,
    updated_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
    FOREIGN KEY (room_id) REFERENCES rooms(id) ON DELETE SET NULL,
    UNIQUE KEY uk_energy_room_type_date (room_id, meter_type, reading_date)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_unicode_ci;

CREATE INDEX idx_energy_date ON energy_consumption(reading_date);
CREATE INDEX idx_energy_type ON energy_consumption(meter_type);

-- 3. 模拟能耗数据（194天，每个房间每天4种类型）
DELIMITER //
DROP PROCEDURE IF EXISTS generate_energy_data //
CREATE PROCEDURE generate_energy_data()
BEGIN
    DECLARE v_room_id BIGINT;
    DECLARE v_date DATE;
    DECLARE v_start_date DATE;
    DECLARE v_end_date DATE;
    DECLARE v_elec_val DECIMAL(12,2);
    DECLARE v_water_val DECIMAL(12,2);
    DECLARE v_gas_val DECIMAL(12,2);
    DECLARE v_hvac_val DECIMAL(12,2);
    DECLARE v_occupied INT;
    DECLARE v_factor DECIMAL(4,2);

    SET v_start_date = DATE_SUB(CURDATE(), INTERVAL 194 DAY);
    SET v_end_date = CURDATE();

    -- 遍历所有房间
    DECLARE room_cursor CURSOR FOR SELECT id FROM rooms;
    DECLARE done INT DEFAULT FALSE;
    DECLARE CONTINUE HANDLER FOR NOT FOUND SET done = TRUE;

    OPEN room_cursor;
    room_loop: LOOP
        FETCH room_cursor INTO v_room_id;
        IF done THEN LEAVE room_loop; END IF;

        SET v_date = v_start_date;
        WHILE v_date <= v_end_date DO
            -- 判断房间是否被占用（简化：根据预订记录判断）
            SELECT COUNT(*) INTO v_occupied FROM reservations
            WHERE room_id = v_room_id AND check_in_date <= v_date AND check_out_date > v_date
            AND status IN ('CHECKED_IN', 'CHECKED_OUT', 'CONFIRMED');

            -- 有人入住时能耗系数 1.4-1.8，无人时 1.0（基线）
            IF v_occupied > 0 THEN
                SET v_factor = 1.4 + (RAND() * 0.4);
            ELSE
                SET v_factor = 1.0;
            END IF;

            -- 电力: 15-80 kWh/天, 单价 0.85
            SET v_elec_val = ROUND((15 + RAND() * 65) * v_factor, 2);
            INSERT IGNORE INTO energy_consumption (room_id, meter_type, consumption_value, unit, unit_cost, total_cost, reading_date)
            VALUES (v_room_id, 'ELECTRICITY', v_elec_val, 'kWh', 0.85, ROUND(v_elec_val * 0.85, 2), v_date);

            -- 水: 0.5-3.0 m³/天, 单价 5.50
            SET v_water_val = ROUND((0.5 + RAND() * 2.5) * v_factor, 2);
            INSERT IGNORE INTO energy_consumption (room_id, meter_type, consumption_value, unit, unit_cost, total_cost, reading_date)
            VALUES (v_room_id, 'WATER', v_water_val, 'm³', 5.50, ROUND(v_water_val * 5.50, 2), v_date);

            -- 燃气: 0.2-1.5 m³/天, 单价 3.20
            SET v_gas_val = ROUND((0.2 + RAND() * 1.3) * v_factor, 2);
            INSERT IGNORE INTO energy_consumption (room_id, meter_type, consumption_value, unit, unit_cost, total_cost, reading_date)
            VALUES (v_room_id, 'GAS', v_gas_val, 'm³', 3.20, ROUND(v_gas_val * 3.20, 2), v_date);

            -- 暖通: 4-12 小时/天, 单价 15.00
            SET v_hvac_val = ROUND((4 + RAND() * 8) * v_factor, 2);
            INSERT IGNORE INTO energy_consumption (room_id, meter_type, consumption_value, unit, unit_cost, total_cost, reading_date)
            VALUES (v_room_id, 'HVAC', v_hvac_val, 'hours', 15.00, ROUND(v_hvac_val * 15.00, 2), v_date);

            SET v_date = DATE_ADD(v_date, INTERVAL 1 DAY);
        END WHILE;
    END LOOP room_loop;
    CLOSE room_cursor;
END //
DELIMITER ;

CALL generate_energy_data();
DROP PROCEDURE IF EXISTS generate_energy_data;

-- 4. 模拟支出类 Ledger 记录（近6个月，每月若干条）
INSERT INTO ledger (category, item_name, amount, transaction_date, description, created_by, ledger_type)
VALUES
('SALARY', '员工工资-前厅部', 28000.00, DATE_SUB(CURDATE(), INTERVAL 5 MONTH) + INTERVAL 1 DAY, '前厅部月度工资', '财务', 'EXPENSE'),
('SALARY', '员工工资-客房部', 35000.00, DATE_SUB(CURDATE(), INTERVAL 5 MONTH) + INTERVAL 1 DAY, '客房部月度工资', '财务', 'EXPENSE'),
('MAINTENANCE', '电梯维保', 3500.00, DATE_SUB(CURDATE(), INTERVAL 5 MONTH) + INTERVAL 10 DAY, '季度电梯维护', '工程部', 'EXPENSE'),
('SUPPLIES', '客房用品采购', 8500.00, DATE_SUB(CURDATE(), INTERVAL 4 MONTH) + INTERVAL 5 DAY, '洗漱用品+布草', '采购部', 'EXPENSE'),
('UTILITY', '水电燃气费', 15000.00, DATE_SUB(CURDATE(), INTERVAL 4 MONTH) + INTERVAL 15 DAY, '月度能源费用', '财务', 'EXPENSE'),
('MARKETING', '线上推广费', 12000.00, DATE_SUB(CURDATE(), INTERVAL 4 MONTH) + INTERVAL 20 DAY, '携程+美团推广', '市场部', 'EXPENSE'),
('SALARY', '员工工资-前厅部', 28000.00, DATE_SUB(CURDATE(), INTERVAL 3 MONTH) + INTERVAL 1 DAY, '前厅部月度工资', '财务', 'EXPENSE'),
('SALARY', '员工工资-客房部', 35000.00, DATE_SUB(CURDATE(), INTERVAL 3 MONTH) + INTERVAL 1 DAY, '客房部月度工资', '财务', 'EXPENSE'),
('MAINTENANCE', '空调系统维修', 5200.00, DATE_SUB(CURDATE(), INTERVAL 3 MONTH) + INTERVAL 12 DAY, '中央空调主机维修', '工程部', 'EXPENSE'),
('SUPPLIES', '餐饮原料采购', 6800.00, DATE_SUB(CURDATE(), INTERVAL 2 MONTH) + INTERVAL 3 DAY, '餐厅月度原料', '采购部', 'EXPENSE'),
('UTILITY', '水电燃气费', 18500.00, DATE_SUB(CURDATE(), INTERVAL 2 MONTH) + INTERVAL 15 DAY, '月度能源费用（夏季）', '财务', 'EXPENSE'),
('OTHER_EXPENSE', '保险费', 9000.00, DATE_SUB(CURDATE(), INTERVAL 2 MONTH) + INTERVAL 20 DAY, '季度财产保险', '财务', 'EXPENSE'),
('SALARY', '员工工资-前厅部', 28000.00, DATE_SUB(CURDATE(), INTERVAL 1 MONTH) + INTERVAL 1 DAY, '前厅部月度工资', '财务', 'EXPENSE'),
('SALARY', '员工工资-客房部', 36000.00, DATE_SUB(CURDATE(), INTERVAL 1 MONTH) + INTERVAL 1 DAY, '客房部月度工资（含加班）', '财务', 'EXPENSE'),
('MAINTENANCE', '消防设备检测', 2800.00, DATE_SUB(CURDATE(), INTERVAL 1 MONTH) + INTERVAL 8 DAY, '年度消防检测', '工程部', 'EXPENSE'),
('SUPPLIES', '客房用品采购', 7200.00, DATE_SUB(CURDATE(), INTERVAL 1 MONTH) + INTERVAL 10 DAY, '布草+清洁用品', '采购部', 'EXPENSE'),
('UTILITY', '水电燃气费', 21000.00, DATE_SUB(CURDATE(), INTERVAL 1 MONTH) + INTERVAL 15 DAY, '月度能源费用（夏季高峰）', '财务', 'EXPENSE'),
('MARKETING', '暑期推广活动', 18000.00, DATE_SUB(CURDATE(), INTERVAL 1 MONTH) + INTERVAL 18 DAY, '暑期促销推广', '市场部', 'EXPENSE');
