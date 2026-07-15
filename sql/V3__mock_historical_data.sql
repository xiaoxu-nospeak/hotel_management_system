-- ============================================================
-- LuxeStay 历史数据模拟脚本
-- 生成 2026-01-01 ~ 2026-07-13 (约 194 天) 的模拟运营数据
-- 包含: 扩展客户池、历史预订、财务流水、评价、清洁任务、聚合统计
--
-- 使用方法:
--   1. 先执行 V2__dashboard_expansion.sql 创建新表和字段
--   2. 再执行本脚本
--   3. 启动应用后调用 POST /api/dashboard/aggregate?start=2026-01-01&end=2026-07-13
--      将历史预订数据聚合到 channel_stat / room_type_stat 表
--
-- 注意: 此脚本使用 MySQL 存储过程生成数据，可重复执行（先清理后插入）
-- ============================================================

USE hotel_db;

-- 清理旧的模拟数据（保留原始种子数据 ID <= 5）
DELETE FROM reviews WHERE id > 0;
DELETE FROM cleaning_tasks WHERE id > 0;
DELETE FROM room_price_history WHERE id > 0;
DELETE FROM daily_operation_stat WHERE id > 0;
DELETE FROM channel_stat WHERE id > 0;
DELETE FROM room_type_stat WHERE id > 0;
DELETE FROM ledger WHERE id > 8;  -- 保留原始 8 条
DELETE FROM reservations WHERE id > 5;  -- 保留原始 5 条
DELETE FROM guests WHERE id > 5;  -- 保留原始 5 条

-- 更新原始客户的客源地和入住目的
UPDATE guests SET source_region = '北京', travel_purpose = 'BUSINESS' WHERE id = 1;
UPDATE guests SET source_region = '上海', travel_purpose = 'TOURISM' WHERE id = 2;
UPDATE guests SET source_region = '广东', travel_purpose = 'BUSINESS' WHERE id = 3;
UPDATE guests SET source_region = '重庆', travel_purpose = 'FAMILY' WHERE id = 4;
UPDATE guests SET source_region = '陕西', travel_purpose = 'OTHER' WHERE id = 5;

-- ============================================================
-- 1. 扩展客户池（新增 45 位客户，共 50 位）
-- ============================================================

INSERT INTO guests (name, phone, email, id_card, member_level, total_visits, total_spent, source_region, travel_purpose) VALUES
('陈明',   '139-2001-0001', 'chen.m@example.com',   '110101198801011001', 'GOLD',     7, 25800.00, '北京',   'BUSINESS'),
('杨光',   '139-2001-0002', 'yang.g@example.com',   '310101198802021002', 'PLATINUM', 10, 42000.00, '上海',   'TOURISM'),
('黄丽',   '139-2001-0003', 'huang.l@example.com',  '440101198803031003', 'DIAMOND',  15, 68000.00, '广东',   'BUSINESS'),
('周杰',   '139-2001-0004', 'zhou.j@example.com',   '500101198804041004', 'SILVER',    4, 12000.00, '重庆',   'FAMILY'),
('吴芳',   '139-2001-0005', 'wu.f@example.com',     '610101198805051005', 'REGULAR',   2, 5600.00,  '陕西',   'TOURISM'),
('郑强',   '139-2001-0006', 'zheng.q@example.com',  '330101198806061006', 'GOLD',      6, 19500.00, '浙江',   'BUSINESS'),
('孙莉',   '139-2001-0007', 'sun.l@example.com',    '320101198807071007', 'SILVER',    3, 8200.00,  '江苏',   'COUPLE'),
('马超',   '139-2001-0008', 'ma.c@example.com',     '510101198808081008', 'REGULAR',   1, 2800.00,  '四川',   'TOURISM'),
('朱静',   '139-2001-0009', 'zhu.j@example.com',    '420101198809091009', 'PLATINUM',  9, 35600.00, '湖北',   'BUSINESS'),
('胡伟',   '139-2001-0010', 'hu.w@example.com',     '210101198810101010', 'GOLD',      5, 16800.00, '辽宁',   'BUSINESS'),
('林雪',   '139-2001-0011', 'lin.x@example.com',    '350101198811111011', 'SILVER',    4, 11200.00, '福建',   'TOURISM'),
('何磊',   '139-2001-0012', 'he.l@example.com',     '370101198812121012', 'REGULAR',   2, 6500.00,  '山东',   'FAMILY'),
('罗琳',   '139-2001-0013', 'luo.l@example.com',    '430101198901131013', 'DIAMOND',  12, 52000.00, '湖南',   'BUSINESS'),
('梁飞',   '139-2001-0014', 'liang.f@example.com',  '130101198902141014', 'GOLD',      8, 28900.00, '河北',   'COUPLE'),
('宋雅',   '139-2001-0015', 'song.y@example.com',   '230101198903151015', 'PLATINUM',  7, 24500.00, '黑龙江', 'TOURISM'),
('唐明',   '139-2001-0016', 'tang.m@example.com',   '340101198904161016', 'REGULAR',   3, 7800.00,  '安徽',   'BUSINESS'),
('韩冬',   '139-2001-0017', 'han.d@example.com',    '360101198905171017', 'SILVER',    5, 14200.00, '江西',   'OTHER'),
('冯媛',   '139-2001-0018', 'feng.y@example.com',   '410101198906181018', 'GOLD',      6, 21000.00, '河南',   'FAMILY'),
('董杰',   '139-2001-0019', 'dong.j@example.com',   '530101198907191019', 'REGULAR',   1, 3200.00,  '云南',   'TOURISM'),
('萧红',   '139-2001-0020', 'xiao.h@example.com',   '520101198908201020', 'PLATINUM',  8, 31500.00, '贵州',   'BUSINESS'),
('程刚',   '139-2001-0021', 'cheng.g@example.com',  '120101198909211021', 'DIAMOND',  11, 48000.00, '天津',   'BUSINESS'),
('曹芳',   '139-2001-0022', 'cao.f@example.com',    '140101198910221022', 'SILVER',    4, 10800.00, '山西',   'COUPLE'),
('袁伟',   '139-2001-0023', 'yuan.w@example.com',   '620101198911231023', 'REGULAR',   2, 4500.00,  '甘肃',   'TOURISM'),
('邓丽',   '139-2001-0024', 'deng.l@example.com',   '450101198912241024', 'GOLD',      7, 23800.00, '广西',   'FAMILY'),
('许明',   '139-2001-0025', 'xu.m@example.com',     '460101199001251025', 'PLATINUM',  9, 38000.00, '海南',   'TOURISM'),
('傅强',   '139-2001-0026', 'fu.q@example.com',     '630101199002261026', 'REGULAR',   1, 2200.00,  '青海',   'OTHER'),
('沈静',   '139-2001-0027', 'shen.j@example.com',   '640101199003271027', 'SILVER',    3, 9500.00,  '宁夏',   'BUSINESS'),
('曾涛',   '139-2001-0028', 'zeng.t@example.com',   '650101199004281028', 'GOLD',      5, 17500.00, '新疆',   'BUSINESS'),
('彭丽',   '139-2001-0029', 'peng.l@example.com',   '150101199005291029', 'DIAMOND',  14, 62000.00, '内蒙古', 'BUSINESS'),
('吕波',   '139-2001-0030', 'lv.b@example.com',     '220101199006301030', 'REGULAR',   2, 5800.00,  '吉林',   'TOURISM'),
('苏晴',   '139-2001-0031', 'su.q@example.com',     '310101199007311031', 'PLATINUM',  6, 22000.00, '上海',   'COUPLE'),
('蒋华',   '139-2001-0032', 'jiang.h@example.com',  '440101199008011032', 'GOLD',      8, 29500.00, '广东',   'BUSINESS'),
('蔡文',   '139-2001-0033', 'cai.w@example.com',    '110101199009021033', 'SILVER',    4, 13000.00, '北京',   'BUSINESS'),
('贾慧',   '139-2001-0034', 'jia.h@example.com',    '330101199010031034', 'REGULAR',   1, 1800.00,  '浙江',   'OTHER'),
('丁宁',   '139-2001-0035', 'ding.n@example.com',   '320101199011041035', 'PLATINUM',  7, 26000.00, '江苏',   'FAMILY'),
('魏峰',   '139-2001-0036', 'wei.f@example.com',    '510101199012051036', 'GOLD',      6, 20000.00, '四川',   'BUSINESS'),
('薛莹',   '139-2001-0037', 'xue.y@example.com',    '420101199101061037', 'SILVER',    3, 8800.00,  '湖北',   'TOURISM'),
('叶辉',   '139-2001-0038', 'ye.h@example.com',     '210101199102071038', 'REGULAR',   2, 6200.00,  '辽宁',   'FAMILY'),
('阎敏',   '139-2001-0039', 'yan.m@example.com',    '350101199103081039', 'DIAMOND',  13, 55000.00, '福建',   'BUSINESS'),
('余军',   '139-2001-0040', 'yu.j@example.com',     '370101199104091040', 'GOLD',      5, 15500.00, '山东',   'COUPLE'),
('潘婷',   '139-2001-0041', 'pan.t@example.com',    '430101199105101041', 'PLATINUM',  8, 33000.00, '湖南',   'TOURISM'),
('戴亮',   '139-2001-0042', 'dai.l@example.com',    '130101199106111042', 'SILVER',    4, 11800.00, '河北',   'BUSINESS'),
('夏荷',   '139-2001-0043', 'xia.h@example.com',    '230101199107121043', 'REGULAR',   1, 2500.00,  '黑龙江', 'OTHER'),
('钟毅',   '139-2001-0044', 'zhong.y@example.com',  '340101199108131044', 'GOLD',      9, 31000.00, '安徽',   'BUSINESS'),
('田甜',   '139-2001-0045', 'tian.t@example.com',   '360101199109141045', 'DIAMOND',  16, 72000.00, '江西',   'FAMILY');

-- ============================================================
-- 2. 历史预订数据（使用存储过程生成 ~1500 条）
-- ============================================================

DELIMITER //

DROP PROCEDURE IF EXISTS generate_historical_reservations//

CREATE PROCEDURE generate_historical_reservations()
BEGIN
    DECLARE v_date DATE DEFAULT '2026-01-01';
    DECLARE v_end_date DATE DEFAULT '2026-07-13';
    DECLARE v_guest_id BIGINT;
    DECLARE v_room_id BIGINT;
    DECLARE v_channel VARCHAR(30);
    DECLARE v_source VARCHAR(20);
    DECLARE v_status VARCHAR(20);
    DECLARE v_nights INT;
    DECLARE v_amount DECIMAL(10,2);
    DECLARE v_price DECIMAL(10,2);
    DECLARE v_booking_no VARCHAR(20);
    DECLARE v_rand FLOAT;
    DECLARE v_day_of_week INT;
    DECLARE v_month INT;
    DECLARE v_daily_bookings INT;
    DECLARE v_i INT;
    DECLARE v_room_type VARCHAR(50);
    DECLARE v_remark TEXT;

    -- 房间价格映射
    -- 标准双床房: 580, 豪华大床房: 880, 海景房: 1280, 行政套房: 1880, 总统套房: 3880

    WHILE v_date <= v_end_date DO
        SET v_day_of_week = DAYOFWEEK(v_date);  -- 1=Sunday, 7=Saturday
        SET v_month = MONTH(v_date);

        -- 根据季节和星期确定当日预订数（周末和旺季更多）
        -- 旺季: 5-10月, 淡季: 11-4月
        IF v_month >= 5 AND v_month <= 10 THEN
            -- 旺季
            IF v_day_of_week = 6 OR v_day_of_week = 7 THEN
                SET v_daily_bookings = FLOOR(5 + RAND() * 5);  -- 5-9
            ELSE
                SET v_daily_bookings = FLOOR(3 + RAND() * 4);  -- 3-6
            END IF;
        ELSE
            -- 淡季
            IF v_day_of_week = 6 OR v_day_of_week = 7 THEN
                SET v_daily_bookings = FLOOR(2 + RAND() * 4);  -- 2-5
            ELSE
                SET v_daily_bookings = FLOOR(1 + RAND() * 3);  -- 1-3
            END IF;
        END IF;

        -- 春节/五一/十一等特殊日期加成
        IF (v_month = 1 AND DAY(v_date) >= 25 AND DAY(v_date) <= 31)
           OR (v_month = 2 AND DAY(v_date) <= 7)
           OR (v_month = 5 AND DAY(v_date) <= 5)
           OR (v_month = 10 AND DAY(v_date) <= 7) THEN
            SET v_daily_bookings = v_daily_bookings + FLOOR(2 + RAND() * 3);
        END IF;

        SET v_i = 0;
        WHILE v_i < v_daily_bookings DO
            -- 随机选择客户 (1-50)
            SET v_guest_id = FLOOR(1 + RAND() * 50);

            -- 随机选择房间 (1-22)
            SET v_room_id = FLOOR(1 + RAND() * 22);

            -- 确定房型和价格
            SELECT room_type, price INTO v_room_type, v_price FROM rooms WHERE id = v_room_id;

            -- 随机渠道（加权：线下 25%, 携程 25%, 美团 20%, 会员APP 15%, 飞猪 8%, 协议 7%）
            SET v_rand = RAND();
            IF v_rand < 0.25 THEN
                SET v_channel = 'OFFLINE';
                SET v_source = 'WALK_IN';
            ELSEIF v_rand < 0.50 THEN
                SET v_channel = 'CTRIP';
                SET v_source = 'OTA';
            ELSEIF v_rand < 0.70 THEN
                SET v_channel = 'MEITUAN';
                SET v_source = 'OTA';
            ELSEIF v_rand < 0.85 THEN
                SET v_channel = 'MEMBER_APP';
                SET v_source = 'MEMBER';
            ELSEIF v_rand < 0.93 THEN
                SET v_channel = 'FLIGGY';
                SET v_source = 'OTA';
            ELSE
                SET v_channel = 'CORPORATE';
                SET v_source = 'CORPORATE';
            END IF;

            -- 随机住宿天数 (1-5晚, 偏态分布偏向 1-2 晚)
            SET v_rand = RAND();
            IF v_rand < 0.40 THEN SET v_nights = 1;
            ELSEIF v_rand < 0.70 THEN SET v_nights = 2;
            ELSEIF v_rand < 0.85 THEN SET v_nights = 3;
            ELSEIF v_rand < 0.95 THEN SET v_nights = 4;
            ELSE SET v_nights = 5;
            END IF;

            -- 旺季价格上浮 10-30%
            IF v_month >= 5 AND v_month <= 10 THEN
                SET v_price = v_price * (1.0 + RAND() * 0.2);
            END IF;
            -- 周末价格上浮 15-25%
            IF v_day_of_week = 6 OR v_day_of_week = 7 THEN
                SET v_price = v_price * (1.0 + RAND() * 0.1);
            END IF;

            SET v_amount = ROUND(v_price * v_nights, 2);

            -- 状态分布（越久远的越多 CHECKED_OUT，近期的有 CHECKED_IN/PENDING/CONFIRMED）
            SET v_rand = RAND();
            IF v_date < DATE_SUB(CURDATE(), INTERVAL 7 DAY) THEN
                IF v_rand < 0.80 THEN SET v_status = 'CHECKED_OUT';
                ELSEIF v_rand < 0.92 THEN SET v_status = 'CANCELLED';
                ELSE SET v_status = 'CHECKED_OUT';
                END IF;
            ELSEIF v_date < CURDATE() THEN
                IF v_rand < 0.60 THEN SET v_status = 'CHECKED_OUT';
                ELSEIF v_rand < 0.75 THEN SET v_status = 'CHECKED_IN';
                ELSEIF v_rand < 0.88 THEN SET v_status = 'CANCELLED';
                ELSE SET v_status = 'CONFIRMED';
                END IF;
            ELSE
                IF v_rand < 0.50 THEN SET v_status = 'CONFIRMED';
                ELSEIF v_rand < 0.70 THEN SET v_status = 'PENDING';
                ELSEIF v_rand < 0.85 THEN SET v_status = 'CHECKED_IN';
                ELSE SET v_status = 'CANCELLED';
                END IF;
            END IF;

            -- 生成预订号
            SET v_booking_no = CONCAT('BK', DATE_FORMAT(v_date, '%Y%m%d'), LPAD(FLOOR(RAND() * 9999), 4, '0'));

            -- 随机备注
            SET v_rand = RAND();
            IF v_rand < 0.70 THEN SET v_remark = NULL;
            ELSEIF v_rand < 0.80 THEN SET v_remark = 'VIP客户';
            ELSEIF v_rand < 0.85 THEN SET v_remark = '需要接机服务';
            ELSEIF v_rand < 0.90 THEN SET v_remark = '长住客户';
            ELSEIF v_rand < 0.95 THEN SET v_remark = '商务会议入住';
            ELSE SET v_remark = '蜜月旅行';
            END IF;

            -- 插入预订（使用 INSERT IGNORE 避免 booking_no 冲突）
            INSERT IGNORE INTO reservations
                (booking_no, guest_id, room_id, check_in_date, check_out_date, nights, amount, status, channel, source_type, remark, created_at, updated_at)
            VALUES (
                v_booking_no, v_guest_id, v_room_id,
                v_date, DATE_ADD(v_date, INTERVAL v_nights DAY),
                v_nights, v_amount, v_status, v_channel, v_source, v_remark,
                TIMESTAMP(v_date, SEC_TO_TIME(FLOOR(RAND() * 43200) + 28800)),
                TIMESTAMP(v_date, SEC_TO_TIME(FLOOR(RAND() * 43200) + 28800))
            );

            SET v_i = v_i + 1;
        END WHILE;

        SET v_date = DATE_ADD(v_date, INTERVAL 1 DAY);
    END WHILE;
END//

DELIMITER ;

CALL generate_historical_reservations();
DROP PROCEDURE IF EXISTS generate_historical_reservations;

-- ============================================================
-- 3. 历史财务流水（每天 2-6 条，涵盖餐饮/会议/SPA/洗衣等）
-- ============================================================

DELIMITER //

DROP PROCEDURE IF EXISTS generate_historical_ledger//

CREATE PROCEDURE generate_historical_ledger()
BEGIN
    DECLARE v_date DATE DEFAULT '2026-01-01';
    DECLARE v_end_date DATE DEFAULT '2026-07-13';
    DECLARE v_entries INT;
    DECLARE v_i INT;
    DECLARE v_category VARCHAR(50);
    DECLARE v_item VARCHAR(100);
    DECLARE v_amount DECIMAL(10,2);
    DECLARE v_rand FLOAT;
    DECLARE v_created_by VARCHAR(50);
    DECLARE v_desc TEXT;

    WHILE v_date <= v_end_date DO
        SET v_entries = FLOOR(2 + RAND() * 5);  -- 2-6 条/天
        SET v_i = 0;

        WHILE v_i < v_entries DO
            SET v_rand = RAND();
            -- 随机选择类别和项目
            IF v_rand < 0.40 THEN
                SET v_category = '餐饮收入';
                SET v_rand = RAND();
                IF v_rand < 0.30 THEN SET v_item = '中餐厅午市'; SET v_amount = 800 + RAND() * 3000;
                ELSEIF v_rand < 0.55 THEN SET v_item = '西餐厅晚市'; SET v_amount = 600 + RAND() * 2500;
                ELSEIF v_rand < 0.75 THEN SET v_item = '大堂吧饮品'; SET v_amount = 200 + RAND() * 600;
                ELSE SET v_item = '客房送餐服务'; SET v_amount = 100 + RAND() * 400;
                END IF;
            ELSEIF v_rand < 0.60 THEN
                SET v_category = '会议/宴会';
                SET v_rand = RAND();
                IF v_rand < 0.40 THEN SET v_item = '多功能厅A半天'; SET v_amount = 2000 + RAND() * 5000;
                ELSEIF v_rand < 0.70 THEN SET v_item = '会议室B全天'; SET v_amount = 1500 + RAND() * 3000;
                ELSE SET v_item = '宴会厅包场'; SET v_amount = 8000 + RAND() * 12000;
                END IF;
            ELSE
                SET v_category = '其他服务';
                SET v_rand = RAND();
                IF v_rand < 0.35 THEN SET v_item = 'SPA按摩服务'; SET v_amount = 300 + RAND() * 800;
                ELSEIF v_rand < 0.60 THEN SET v_item = '洗衣服务'; SET v_amount = 50 + RAND() * 200;
                ELSEIF v_rand < 0.80 THEN SET v_item = '商务中心打印'; SET v_amount = 30 + RAND() * 150;
                ELSE SET v_item = '迷你吧消费'; SET v_amount = 50 + RAND() * 300;
                END IF;
            END IF;

            SET v_amount = ROUND(v_amount, 2);

            SET v_rand = RAND();
            IF v_rand < 0.50 THEN SET v_created_by = '陈经理';
            ELSEIF v_rand < 0.80 THEN SET v_created_by = '林主管';
            ELSE SET v_created_by = '小张';
            END IF;

            INSERT INTO ledger (category, item_name, amount, transaction_date, description, created_by, created_at, updated_at)
            VALUES (v_category, v_item, v_amount, v_date, NULL, v_created_by,
                    TIMESTAMP(v_date, SEC_TO_TIME(FLOOR(RAND() * 36000) + 28800)),
                    TIMESTAMP(v_date, SEC_TO_TIME(FLOOR(RAND() * 36000) + 28800)));

            SET v_i = v_i + 1;
        END WHILE;

        SET v_date = DATE_ADD(v_date, INTERVAL 1 DAY);
    END WHILE;
END//

DELIMITER ;

CALL generate_historical_ledger();
DROP PROCEDURE IF EXISTS generate_historical_ledger;

-- ============================================================
-- 4. 历史评价数据（约 300 条，正负面比 7:2:1）
-- ============================================================

DELIMITER //

DROP PROCEDURE IF EXISTS generate_historical_reviews//

CREATE PROCEDURE generate_historical_reviews()
BEGIN
    DECLARE v_date DATE DEFAULT '2026-01-01';
    DECLARE v_end_date DATE DEFAULT '2026-07-13';
    DECLARE v_entries INT;
    DECLARE v_i INT;
    DECLARE v_guest_id BIGINT;
    DECLARE v_rating INT;
    DECLARE v_type VARCHAR(20);
    DECLARE v_category VARCHAR(30);
    DECLARE v_content TEXT;
    DECLARE v_sentiment DECIMAL(3,2);
    DECLARE v_channel VARCHAR(30);
    DECLARE v_rand FLOAT;

    WHILE v_date <= v_end_date DO
        -- 每天 0-3 条评价
        SET v_entries = FLOOR(RAND() * 4);
        SET v_i = 0;

        WHILE v_i < v_entries DO
            SET v_guest_id = FLOOR(1 + RAND() * 50);
            SET v_rand = RAND();

            -- 评分分布
            IF v_rand < 0.50 THEN
                SET v_rating = 5; SET v_type = 'POSITIVE'; SET v_sentiment = 0.70 + RAND() * 0.30;
            ELSEIF v_rand < 0.70 THEN
                SET v_rating = 4; SET v_type = 'POSITIVE'; SET v_sentiment = 0.40 + RAND() * 0.30;
            ELSEIF v_rand < 0.82 THEN
                SET v_rating = 3; SET v_type = 'NEUTRAL'; SET v_sentiment = -0.10 + RAND() * 0.20;
            ELSEIF v_rand < 0.93 THEN
                SET v_rating = 2; SET v_type = 'NEGATIVE'; SET v_sentiment = -0.50 + RAND() * 0.20;
            ELSE
                SET v_rating = 1; SET v_type = 'NEGATIVE'; SET v_sentiment = -0.80 + RAND() * 0.20;
            END IF;

            -- 分类
            SET v_rand = RAND();
            IF v_rand < 0.25 THEN SET v_category = 'ROOM';
            ELSEIF v_rand < 0.45 THEN SET v_category = 'SERVICE';
            ELSEIF v_rand < 0.60 THEN SET v_category = 'FACILITY';
            ELSEIF v_rand < 0.75 THEN SET v_category = 'FOOD';
            ELSEIF v_rand < 0.88 THEN SET v_category = 'HYGIENE';
            ELSE SET v_category = 'NOISE';
            END IF;

            -- 来源渠道
            SET v_rand = RAND();
            IF v_rand < 0.30 THEN SET v_channel = 'CTRIP';
            ELSEIF v_rand < 0.50 THEN SET v_channel = 'MEITUAN';
            ELSEIF v_rand < 0.65 THEN SET v_channel = 'FLIGGY';
            ELSE SET v_channel = 'IN_HOUSE';
            END IF;

            -- 评价内容
            IF v_type = 'POSITIVE' THEN
                SET v_rand = RAND();
                IF v_rand < 0.20 THEN SET v_content = '房间非常干净整洁，服务态度很好，下次还会来住。';
                ELSEIF v_rand < 0.40 THEN SET v_content = '位置很好，出行方便，早餐种类丰富，性价比很高。';
                ELSEIF v_rand < 0.60 THEN SET v_content = '前台小姐姐很热情，办理入住很快，房间景观不错。';
                ELSEIF v_rand < 0.80 THEN SET v_content = '酒店设施很新，床很舒服，隔音效果好，睡得很香。';
                ELSE SET v_content = '商务出差的首选，行政酒廊很安静，网络速度快。';
                END IF;
            ELSEIF v_type = 'NEGATIVE' THEN
                SET v_rand = RAND();
                IF v_rand < 0.25 THEN SET v_content = '隔音效果太差了，隔壁说话都能听到，严重影响休息。';
                ELSEIF v_rand < 0.45 THEN SET v_content = '早餐品种太少，而且不够新鲜，跟价位不匹配。';
                ELSEIF v_rand < 0.65 THEN SET v_content = '空调噪音很大，晚上根本睡不着，找前台换房也很慢。';
                ELSEIF v_rand < 0.85 THEN SET v_content = '卫生间热水不稳定，忽冷忽热，洗浴体验很差。';
                ELSE SET v_content = '服务态度有待改善，前台等候时间太长，效率很低。';
                END IF;
            ELSE
                SET v_rand = RAND();
                IF v_rand < 0.33 THEN SET v_content = '整体还行，房间一般，没有特别惊艳也没有特别差。';
                ELSEIF v_rand < 0.66 THEN SET v_content = '中规中矩的商务酒店，基本需求能满足，但细节还可以改进。';
                ELSE SET v_content = '位置不错但设施有些老旧，性价比一般。';
                END IF;
            END IF;

            INSERT INTO reviews (guest_id, channel, rating, title, content, review_type, category,
                                 sentiment_score, is_resolved, review_date, created_at, updated_at)
            VALUES (v_guest_id, v_channel, v_rating, NULL, v_content, v_type, v_category,
                    ROUND(v_sentiment, 2),
                    IF(v_type = 'NEGATIVE' AND RAND() < 0.6, 1, 0),
                    v_date,
                    TIMESTAMP(v_date, SEC_TO_TIME(FLOOR(RAND() * 43200) + 28800)),
                    TIMESTAMP(v_date, SEC_TO_TIME(FLOOR(RAND() * 43200) + 28800)));

            SET v_i = v_i + 1;
        END WHILE;

        SET v_date = DATE_ADD(v_date, INTERVAL 1 DAY);
    END WHILE;
END//

DELIMITER ;

CALL generate_historical_reviews();
DROP PROCEDURE IF EXISTS generate_historical_reviews;

-- ============================================================
-- 5. 历史清洁任务（每天 8-15 条）
-- ============================================================

DELIMITER //

DROP PROCEDURE IF EXISTS generate_historical_cleaning//

CREATE PROCEDURE generate_historical_cleaning()
BEGIN
    DECLARE v_date DATE DEFAULT '2026-01-01';
    DECLARE v_end_date DATE DEFAULT '2026-07-13';
    DECLARE v_entries INT;
    DECLARE v_i INT;
    DECLARE v_room_id BIGINT;
    DECLARE v_assignee VARCHAR(50);
    DECLARE v_type VARCHAR(20);
    DECLARE v_status VARCHAR(20);
    DECLARE v_priority INT;
    DECLARE v_rand FLOAT;

    WHILE v_date <= v_end_date DO
        SET v_entries = FLOOR(8 + RAND() * 8);  -- 8-15 条/天
        SET v_i = 0;

        WHILE v_i < v_entries DO
            SET v_room_id = FLOOR(1 + RAND() * 22);

            -- 保洁人员（4 位）
            SET v_rand = RAND();
            IF v_rand < 0.25 THEN SET v_assignee = '王阿姨';
            ELSEIF v_rand < 0.50 THEN SET v_assignee = '李阿姨';
            ELSEIF v_rand < 0.75 THEN SET v_assignee = '张阿姨';
            ELSE SET v_assignee = '刘阿姨';
            END IF;

            -- 任务类型
            SET v_rand = RAND();
            IF v_rand < 0.60 THEN SET v_type = 'CHECKOUT';
            ELSEIF v_rand < 0.80 THEN SET v_type = 'ROUTINE';
            ELSEIF v_rand < 0.92 THEN SET v_type = 'DEEP_CLEAN';
            ELSE SET v_type = 'EMERGENCY';
            END IF;

            -- 状态（历史日期基本都已完成）
            SET v_rand = RAND();
            IF v_date < CURDATE() THEN
                IF v_rand < 0.92 THEN SET v_status = 'COMPLETED';
                ELSE SET v_status = 'COMPLETED';  -- 历史任务全部标记完成
                END IF;
            ELSE
                IF v_rand < 0.40 THEN SET v_status = 'COMPLETED';
                ELSEIF v_rand < 0.70 THEN SET v_status = 'IN_PROGRESS';
                ELSE SET v_status = 'PENDING';
                END IF;
            END IF;

            SET v_priority = FLOOR(RAND() * 10);

            INSERT INTO cleaning_tasks (room_id, assigned_to, task_type, status, priority,
                                        scheduled_date, started_at, completed_at, created_at, updated_at)
            VALUES (v_room_id, v_assignee, v_type, v_status, v_priority, v_date,
                    IF(v_status != 'PENDING', TIMESTAMP(v_date, SEC_TO_TIME(FLOOR(RAND() * 28800) + 28800)), NULL),
                    IF(v_status = 'COMPLETED', TIMESTAMP(v_date, SEC_TO_TIME(FLOOR(RAND() * 14400) + 36000)), NULL),
                    TIMESTAMP(v_date, SEC_TO_TIME(FLOOR(RAND() * 14400) + 21600)),
                    TIMESTAMP(v_date, SEC_TO_TIME(FLOOR(RAND() * 14400) + 21600)));

            SET v_i = v_i + 1;
        END WHILE;

        SET v_date = DATE_ADD(v_date, INTERVAL 1 DAY);
    END WHILE;
END//

DELIMITER ;

CALL generate_historical_cleaning();
DROP PROCEDURE IF EXISTS generate_historical_cleaning;

-- ============================================================
-- 6. 房间价格历史（每月初记录各房型各渠道挂牌价）
-- ============================================================

DELIMITER //

DROP PROCEDURE IF EXISTS generate_price_history//

CREATE PROCEDURE generate_price_history()
BEGIN
    DECLARE v_date DATE DEFAULT '2026-01-01';
    DECLARE v_end_date DATE DEFAULT '2026-07-13';
    DECLARE v_month INT;
    DECLARE v_season_factor DECIMAL(4,2);

    -- 每月 1 日和 15 日各记录一次价格调整
    WHILE v_date <= v_end_date DO
        IF DAY(v_date) = 1 OR DAY(v_date) = 15 THEN
            SET v_month = MONTH(v_date);
            -- 季节价格系数
            IF v_month >= 5 AND v_month <= 10 THEN SET v_season_factor = 1.15;
            ELSEIF v_month = 1 OR v_month = 2 THEN SET v_season_factor = 1.10;  -- 春节档
            ELSE SET v_season_factor = 1.00;
            END IF;

            -- 标准双床房
            INSERT INTO room_price_history (room_type, channel, listed_price, effective_date, created_by, remark, created_at)
            VALUES
            ('标准双床房', 'OFFLINE',   ROUND(580 * v_season_factor, 0), v_date, 'admin', '月度调价', TIMESTAMP(v_date, '09:00:00')),
            ('标准双床房', 'CTRIP',     ROUND(550 * v_season_factor, 0), v_date, 'admin', 'OTA渠道价', TIMESTAMP(v_date, '09:00:00')),
            ('标准双床房', 'MEITUAN',   ROUND(540 * v_season_factor, 0), v_date, 'admin', 'OTA渠道价', TIMESTAMP(v_date, '09:00:00')),
            ('标准双床房', 'MEMBER_APP', ROUND(520 * v_season_factor, 0), v_date, 'admin', '会员价', TIMESTAMP(v_date, '09:00:00')),
            -- 豪华大床房
            ('豪华大床房', 'OFFLINE',   ROUND(880 * v_season_factor, 0), v_date, 'admin', '月度调价', TIMESTAMP(v_date, '09:00:00')),
            ('豪华大床房', 'CTRIP',     ROUND(850 * v_season_factor, 0), v_date, 'admin', 'OTA渠道价', TIMESTAMP(v_date, '09:00:00')),
            ('豪华大床房', 'MEITUAN',   ROUND(830 * v_season_factor, 0), v_date, 'admin', 'OTA渠道价', TIMESTAMP(v_date, '09:00:00')),
            ('豪华大床房', 'MEMBER_APP', ROUND(800 * v_season_factor, 0), v_date, 'admin', '会员价', TIMESTAMP(v_date, '09:00:00')),
            -- 海景房
            ('海景房', 'OFFLINE',       ROUND(1280 * v_season_factor, 0), v_date, 'admin', '月度调价', TIMESTAMP(v_date, '09:00:00')),
            ('海景房', 'CTRIP',         ROUND(1250 * v_season_factor, 0), v_date, 'admin', 'OTA渠道价', TIMESTAMP(v_date, '09:00:00')),
            ('海景房', 'MEITUAN',       ROUND(1220 * v_season_factor, 0), v_date, 'admin', 'OTA渠道价', TIMESTAMP(v_date, '09:00:00')),
            ('海景房', 'MEMBER_APP',    ROUND(1180 * v_season_factor, 0), v_date, 'admin', '会员价', TIMESTAMP(v_date, '09:00:00')),
            -- 行政套房
            ('行政套房', 'OFFLINE',     ROUND(1880 * v_season_factor, 0), v_date, 'admin', '月度调价', TIMESTAMP(v_date, '09:00:00')),
            ('行政套房', 'CTRIP',       ROUND(1850 * v_season_factor, 0), v_date, 'admin', 'OTA渠道价', TIMESTAMP(v_date, '09:00:00')),
            ('行政套房', 'MEITUAN',     ROUND(1800 * v_season_factor, 0), v_date, 'admin', 'OTA渠道价', TIMESTAMP(v_date, '09:00:00')),
            ('行政套房', 'MEMBER_APP',  ROUND(1750 * v_season_factor, 0), v_date, 'admin', '会员价', TIMESTAMP(v_date, '09:00:00')),
            -- 总统套房
            ('总统套房', 'OFFLINE',     ROUND(3880 * v_season_factor, 0), v_date, 'admin', '月度调价', TIMESTAMP(v_date, '09:00:00')),
            ('总统套房', 'CTRIP',       ROUND(3800 * v_season_factor, 0), v_date, 'admin', 'OTA渠道价', TIMESTAMP(v_date, '09:00:00')),
            ('总统套房', 'MEITUAN',     ROUND(3700 * v_season_factor, 0), v_date, 'admin', 'OTA渠道价', TIMESTAMP(v_date, '09:00:00')),
            ('总统套房', 'MEMBER_APP',  ROUND(3600 * v_season_factor, 0), v_date, 'admin', '会员价', TIMESTAMP(v_date, '09:00:00'));
        END IF;

        SET v_date = DATE_ADD(v_date, INTERVAL 1 DAY);
    END WHILE;
END//

DELIMITER ;

CALL generate_price_history();
DROP PROCEDURE IF EXISTS generate_price_history;

-- ============================================================
-- 7. 更新原始客户的 total_visits 和 total_spent
-- ============================================================

UPDATE guests g SET
    g.total_visits = (SELECT COUNT(*) FROM reservations r WHERE r.guest_id = g.id AND r.status IN ('CHECKED_IN', 'CHECKED_OUT')),
    g.total_spent = (SELECT COALESCE(SUM(r.amount), 0) FROM reservations r WHERE r.guest_id = g.id AND r.status IN ('CHECKED_IN', 'CHECKED_OUT'));

-- ============================================================
-- 完成提示
-- ============================================================

SELECT CONCAT(
    '历史数据生成完成!\n',
    '客户总数: ', (SELECT COUNT(*) FROM guests), '\n',
    '预订总数: ', (SELECT COUNT(*) FROM reservations), '\n',
    '财务流水: ', (SELECT COUNT(*) FROM ledger), '\n',
    '评价总数: ', (SELECT COUNT(*) FROM reviews), '\n',
    '清洁任务: ', (SELECT COUNT(*) FROM cleaning_tasks), '\n',
    '价格历史: ', (SELECT COUNT(*) FROM room_price_history), '\n',
    '\n下一步:\n',
    '1. 启动 Spring Boot 应用\n',
    '2. 调用 POST /api/dashboard/aggregate?start=2026-01-01&end=2026-07-13\n',
    '   将预订数据聚合到 daily_operation_stat / channel_stat / room_type_stat 表'
) AS result;
