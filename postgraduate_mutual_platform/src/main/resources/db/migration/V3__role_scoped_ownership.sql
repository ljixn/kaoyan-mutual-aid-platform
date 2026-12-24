DROP PROCEDURE IF EXISTS migrate_role_scoped_ownership;
DELIMITER $$
CREATE PROCEDURE migrate_role_scoped_ownership()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND COLUMN_NAME = 'user_role') THEN
        ALTER TABLE `order` ADD COLUMN user_role VARCHAR(16) NOT NULL DEFAULT 'student' AFTER user_id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'address' AND COLUMN_NAME = 'user_role') THEN
        ALTER TABLE address ADD COLUMN user_role VARCHAR(16) NOT NULL DEFAULT 'student' AFTER user_id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'cart' AND COLUMN_NAME = 'user_role') THEN
        ALTER TABLE cart ADD COLUMN user_role VARCHAR(16) NOT NULL DEFAULT 'student' AFTER user_id;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'commodity' AND COLUMN_NAME = 'owner_role') THEN
        ALTER TABLE commodity ADD COLUMN owner_role VARCHAR(16) NOT NULL DEFAULT 'student' AFTER created_by;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'material' AND COLUMN_NAME = 'owner_role') THEN
        ALTER TABLE material ADD COLUMN owner_role VARCHAR(16) NOT NULL DEFAULT 'student' AFTER created_by;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'experience' AND COLUMN_NAME = 'owner_role') THEN
        ALTER TABLE experience ADD COLUMN owner_role VARCHAR(16) NOT NULL DEFAULT 'student' AFTER created_by;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'information' AND COLUMN_NAME = 'owner_role') THEN
        ALTER TABLE information ADD COLUMN owner_role VARCHAR(16) NOT NULL DEFAULT 'student' AFTER created_by;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'forum' AND COLUMN_NAME = 'owner_role') THEN
        ALTER TABLE forum ADD COLUMN owner_role VARCHAR(16) NOT NULL DEFAULT 'student' AFTER created_by;
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'store' AND COLUMN_NAME = 'owner_role') THEN
        ALTER TABLE store ADD COLUMN owner_role VARCHAR(16) NOT NULL DEFAULT 'student' AFTER created_by;
    END IF;

    UPDATE `order` t SET user_role = CASE
        WHEN EXISTS (SELECT 1 FROM student s WHERE s.id = t.user_id) THEN 'student'
        WHEN EXISTS (SELECT 1 FROM teacher tc WHERE tc.id = t.user_id) THEN 'teacher'
        WHEN EXISTS (SELECT 1 FROM admin a WHERE a.id = t.user_id) THEN 'admin'
        ELSE 'student' END;
    UPDATE address t SET user_role = CASE
        WHEN EXISTS (SELECT 1 FROM student s WHERE s.id = t.user_id) THEN 'student'
        WHEN EXISTS (SELECT 1 FROM teacher tc WHERE tc.id = t.user_id) THEN 'teacher'
        WHEN EXISTS (SELECT 1 FROM admin a WHERE a.id = t.user_id) THEN 'admin'
        ELSE 'student' END;
    UPDATE cart t SET user_role = CASE
        WHEN EXISTS (SELECT 1 FROM student s WHERE s.id = t.user_id) THEN 'student'
        WHEN EXISTS (SELECT 1 FROM teacher tc WHERE tc.id = t.user_id) THEN 'teacher'
        WHEN EXISTS (SELECT 1 FROM admin a WHERE a.id = t.user_id) THEN 'admin'
        ELSE 'student' END;

    UPDATE commodity t SET owner_role = CASE
        WHEN EXISTS (SELECT 1 FROM student s WHERE s.id = t.created_by) THEN 'student'
        WHEN EXISTS (SELECT 1 FROM teacher tc WHERE tc.id = t.created_by) THEN 'teacher'
        WHEN EXISTS (SELECT 1 FROM admin a WHERE a.id = t.created_by) THEN 'admin'
        ELSE 'student' END;
    UPDATE material t SET owner_role = CASE
        WHEN EXISTS (SELECT 1 FROM student s WHERE s.id = t.created_by) THEN 'student'
        WHEN EXISTS (SELECT 1 FROM teacher tc WHERE tc.id = t.created_by) THEN 'teacher'
        WHEN EXISTS (SELECT 1 FROM admin a WHERE a.id = t.created_by) THEN 'admin'
        ELSE 'student' END;
    UPDATE experience t SET owner_role = CASE
        WHEN EXISTS (SELECT 1 FROM student s WHERE s.id = t.created_by) THEN 'student'
        WHEN EXISTS (SELECT 1 FROM teacher tc WHERE tc.id = t.created_by) THEN 'teacher'
        WHEN EXISTS (SELECT 1 FROM admin a WHERE a.id = t.created_by) THEN 'admin'
        ELSE 'student' END;
    UPDATE information t SET owner_role = CASE
        WHEN EXISTS (SELECT 1 FROM student s WHERE s.id = t.created_by) THEN 'student'
        WHEN EXISTS (SELECT 1 FROM teacher tc WHERE tc.id = t.created_by) THEN 'teacher'
        WHEN EXISTS (SELECT 1 FROM admin a WHERE a.id = t.created_by) THEN 'admin'
        ELSE 'student' END;
    UPDATE forum t SET owner_role = CASE
        WHEN EXISTS (SELECT 1 FROM student s WHERE s.id = t.created_by) THEN 'student'
        WHEN EXISTS (SELECT 1 FROM teacher tc WHERE tc.id = t.created_by) THEN 'teacher'
        WHEN EXISTS (SELECT 1 FROM admin a WHERE a.id = t.created_by) THEN 'admin'
        ELSE 'student' END;
    UPDATE store t SET owner_role = CASE
        WHEN EXISTS (SELECT 1 FROM student s WHERE s.id = t.created_by) THEN 'student'
        WHEN EXISTS (SELECT 1 FROM teacher tc WHERE tc.id = t.created_by) THEN 'teacher'
        WHEN EXISTS (SELECT 1 FROM admin a WHERE a.id = t.created_by) THEN 'admin'
        ELSE 'student' END;

    IF EXISTS (SELECT 1 FROM information_schema.STATISTICS WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'order' AND INDEX_NAME = 'uk_order_user_idempotency') THEN
        ALTER TABLE `order` DROP INDEX uk_order_user_idempotency;
    END IF;
    ALTER TABLE `order` ADD UNIQUE KEY uk_order_user_idempotency (user_role, user_id, idempotency_key);
END$$
DELIMITER ;
CALL migrate_role_scoped_ownership();
DROP PROCEDURE migrate_role_scoped_ownership;
