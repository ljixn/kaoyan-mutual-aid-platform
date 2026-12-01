DROP PROCEDURE IF EXISTS migrate_stage_four;
DELIMITER $$
CREATE PROCEDURE migrate_stage_four()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND COLUMN_NAME = 'user_id') THEN
        ALTER TABLE `order` ADD COLUMN user_id BIGINT NULL AFTER table_name;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND COLUMN_NAME = 'quantity') THEN
        ALTER TABLE `order` ADD COLUMN quantity INT NOT NULL DEFAULT 1 AFTER picture;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND COLUMN_NAME = 'total_price') THEN
        ALTER TABLE `order` ADD COLUMN total_price DECIMAL(12,2) NOT NULL DEFAULT 0 AFTER quantity;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND COLUMN_NAME = 'good_name') THEN
        ALTER TABLE `order` ADD COLUMN good_name VARCHAR(50) NOT NULL DEFAULT '历史商品' AFTER good_id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND COLUMN_NAME = 'detail_address') THEN
        ALTER TABLE `order` ADD COLUMN detail_address VARCHAR(500) NOT NULL DEFAULT '历史订单地址';
    END IF;
    UPDATE `order` SET user_id = 0 WHERE user_id IS NULL;
    UPDATE `order` SET total_price = price * quantity WHERE total_price = 0 AND price > 0;
    UPDATE `order` SET good_name = '历史商品' WHERE good_name IS NULL OR good_name = '';
    UPDATE `order` SET detail_address = '历史订单地址' WHERE detail_address IS NULL OR detail_address = '';
    ALTER TABLE `order` MODIFY COLUMN user_id BIGINT NOT NULL,
        MODIFY COLUMN total_price DECIMAL(12,2) NOT NULL;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'commodity' AND COLUMN_NAME = 'stock') THEN
        ALTER TABLE commodity ADD COLUMN stock INT NOT NULL DEFAULT 1 AFTER price;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'material' AND COLUMN_NAME = 'stock') THEN
        ALTER TABLE material ADD COLUMN stock INT NOT NULL DEFAULT 1 AFTER price;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'commodity' AND COLUMN_NAME = 'result') THEN
        ALTER TABLE commodity ADD COLUMN result VARCHAR(200) NULL;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND COLUMN_NAME = 'table_name') THEN
        ALTER TABLE `order` ADD COLUMN table_name VARCHAR(10) NOT NULL DEFAULT 'commodity';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND COLUMN_NAME = 'price') THEN
        ALTER TABLE `order` ADD COLUMN price DECIMAL(12,2) NOT NULL DEFAULT 0;
        UPDATE `order` SET price = total_price / NULLIF(quantity, 0);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND COLUMN_NAME = 'idempotency_key') THEN
        ALTER TABLE `order` ADD COLUMN idempotency_key VARCHAR(64) NULL AFTER status;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND COLUMN_NAME = 'payment_method') THEN
        ALTER TABLE `order` ADD COLUMN payment_method VARCHAR(32) NULL AFTER idempotency_key;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND COLUMN_NAME = 'address_id') THEN
        ALTER TABLE `order` ADD COLUMN address_id BIGINT NULL AFTER payment_method;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'address' AND COLUMN_NAME = 'phone') THEN
        ALTER TABLE address ADD COLUMN phone VARCHAR(20) NULL AFTER user_name;
    END IF;
    IF EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'address' AND COLUMN_NAME = 'user_phone') THEN
        UPDATE address SET phone = user_phone WHERE phone IS NULL;
    END IF;

    ALTER TABLE `order` MODIFY COLUMN order_id VARCHAR(32) NOT NULL;
    ALTER TABLE `order` MODIFY COLUMN good_name VARCHAR(50) NOT NULL;
    ALTER TABLE `order` MODIFY COLUMN detail_address VARCHAR(500) NOT NULL;
    UPDATE `order` SET status = '待支付' WHERE status = '未支付';
    UPDATE `order` SET status = '已取消' WHERE status NOT IN ('待支付','已支付','已发货','已完成','已取消','已退款') OR status IS NULL;
    UPDATE `order` SET idempotency_key = CONCAT('legacy-', order_id) WHERE idempotency_key IS NULL OR idempotency_key = '';
    UPDATE `order` SET payment_method = 'SIMULATED_BALANCE'
        WHERE payment_method IS NULL AND status IN ('已支付','已发货','已完成');
    UPDATE `order` SET payment_method = 'SIMULATED_REFUND' WHERE payment_method IS NULL AND status = '已退款';
    UPDATE commodity SET stock = 0 WHERE status = '已购买';
    UPDATE material SET stock = 0 WHERE status = '已购买';

    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND INDEX_NAME = 'uk_order_user_idempotency') THEN
        ALTER TABLE `order` MODIFY COLUMN idempotency_key VARCHAR(64) NOT NULL,
            ADD UNIQUE KEY uk_order_user_idempotency (user_id, idempotency_key);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND CONSTRAINT_NAME = 'ck_order_status') THEN
        ALTER TABLE `order` ADD CONSTRAINT ck_order_status CHECK (status IN ('待支付','已支付','已发货','已完成','已取消','已退款'));
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND CONSTRAINT_NAME = 'ck_order_quantity') THEN
        ALTER TABLE `order` ADD CONSTRAINT ck_order_quantity CHECK (quantity > 0);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND CONSTRAINT_NAME = 'ck_order_price') THEN
        ALTER TABLE `order` ADD CONSTRAINT ck_order_price CHECK (price >= 0 AND total_price >= 0);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'commodity' AND CONSTRAINT_NAME = 'ck_commodity_stock') THEN
        ALTER TABLE commodity ADD CONSTRAINT ck_commodity_stock CHECK (stock >= 0);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'material' AND CONSTRAINT_NAME = 'ck_material_stock') THEN
        ALTER TABLE material ADD CONSTRAINT ck_material_stock CHECK (stock >= 0);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'student' AND CONSTRAINT_NAME = 'ck_student_balance') THEN
        ALTER TABLE student ADD CONSTRAINT ck_student_balance CHECK (money IS NULL OR money >= 0);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.TABLE_CONSTRAINTS WHERE CONSTRAINT_SCHEMA = DATABASE() AND TABLE_NAME = 'teacher' AND CONSTRAINT_NAME = 'ck_teacher_balance') THEN
        ALTER TABLE teacher ADD CONSTRAINT ck_teacher_balance CHECK (money IS NULL OR money >= 0);
    END IF;

    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_rating' AND INDEX_NAME = 'uk_user_rating') THEN
        DELETE duplicate_rating FROM user_rating duplicate_rating
            INNER JOIN user_rating original_rating
            ON original_rating.user_id = duplicate_rating.user_id
            AND original_rating.resource_id = duplicate_rating.resource_id
            AND original_rating.resource_type = duplicate_rating.resource_type
            AND original_rating.id < duplicate_rating.id;
        ALTER TABLE user_rating ADD UNIQUE KEY uk_user_rating (user_id, resource_id, resource_type);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'recommendation' AND INDEX_NAME = 'idx_recommendation_publication') THEN
        ALTER TABLE recommendation ADD INDEX idx_recommendation_publication (user_id, batch_id, del_flag, score);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'token' AND INDEX_NAME = 'uk_token_value') THEN
        ALTER TABLE token ADD UNIQUE KEY uk_token_value (token);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'token' AND INDEX_NAME = 'uk_token_user_role') THEN
        DELETE duplicate_token FROM token duplicate_token
            INNER JOIN token original_token ON original_token.user_id = duplicate_token.user_id
            AND original_token.role <=> duplicate_token.role AND original_token.id < duplicate_token.id;
        ALTER TABLE token ADD UNIQUE KEY uk_token_user_role (user_id, role);
    END IF;
END$$
DELIMITER ;
CALL migrate_stage_four();
DROP PROCEDURE migrate_stage_four;
