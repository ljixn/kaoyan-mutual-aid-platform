-- MySQL 8 / InnoDB. Back up the database before applying this migration.
-- Existing approved products start with one item; edit stock after migration as needed.

ALTER TABLE commodity
    ADD COLUMN stock INT NOT NULL DEFAULT 1 COMMENT 'available stock' AFTER price;

ALTER TABLE material
    ADD COLUMN stock INT NOT NULL DEFAULT 1 COMMENT 'available stock' AFTER price;

UPDATE commodity SET stock = 0 WHERE status = '已购买';
UPDATE material SET stock = 0 WHERE status = '已购买';

ALTER TABLE `order`
    MODIFY COLUMN order_id VARCHAR(32) NOT NULL COMMENT 'server generated order number',
    ADD COLUMN idempotency_key VARCHAR(64) NULL COMMENT 'buyer scoped idempotency key' AFTER status,
    ADD COLUMN payment_method VARCHAR(32) NULL COMMENT 'SIMULATED_BALANCE means simulated balance payment' AFTER idempotency_key,
    ADD COLUMN address_id BIGINT NULL COMMENT 'address snapshot source' AFTER idempotency_key;

UPDATE `order` SET status = '待支付' WHERE status = '未支付';
UPDATE `order` SET idempotency_key = CONCAT('legacy-', order_id) WHERE idempotency_key IS NULL;
UPDATE `order` SET payment_method = 'SIMULATED_BALANCE' WHERE status IN ('已支付', '已发货', '已完成');
UPDATE `order` SET payment_method = 'SIMULATED_REFUND' WHERE status = '已退款';

ALTER TABLE `order`
    MODIFY COLUMN idempotency_key VARCHAR(64) NOT NULL,
    ADD UNIQUE KEY uk_order_user_idempotency (user_id, idempotency_key),
    ADD CONSTRAINT ck_order_status CHECK (status IN ('待支付', '已支付', '已发货', '已完成', '已取消', '已退款')),
    ADD CONSTRAINT ck_order_quantity CHECK (quantity > 0),
    ADD CONSTRAINT ck_order_price CHECK (price >= 0 AND total_price >= 0),
    ADD CONSTRAINT ck_order_payment CHECK (payment_method IS NULL OR payment_method IN ('SIMULATED_BALANCE', 'SIMULATED_REFUND'));

ALTER TABLE commodity ADD CONSTRAINT ck_commodity_stock CHECK (stock >= 0);
ALTER TABLE material ADD CONSTRAINT ck_material_stock CHECK (stock >= 0);
ALTER TABLE student ADD CONSTRAINT ck_student_balance CHECK (money IS NULL OR money >= 0);
ALTER TABLE teacher ADD CONSTRAINT ck_teacher_balance CHECK (money IS NULL OR money >= 0);
