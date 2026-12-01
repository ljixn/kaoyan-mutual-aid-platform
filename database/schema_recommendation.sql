-- Recommendation module supplemental schema
-- Database: kaoyan_platform

CREATE TABLE IF NOT EXISTS user_behavior (
    id BIGINT(20) NOT NULL PRIMARY KEY COMMENT 'primary key',
    user_id BIGINT(20) NOT NULL COMMENT 'user id',
    resource_id BIGINT(20) NOT NULL COMMENT 'resource id',
    resource_type VARCHAR(20) NOT NULL COMMENT 'resource type',
    behavior_type VARCHAR(20) NOT NULL COMMENT 'behavior type',
    behavior_time DATETIME NOT NULL COMMENT 'behavior time',
    duration INT(11) NULL COMMENT 'duration seconds',
    weight DOUBLE NULL COMMENT 'behavior weight',
    event_key VARCHAR(32) NULL COMMENT 'five-minute deduplication key',
    del_flag CHAR(1) NOT NULL DEFAULT '1' COMMENT 'logical delete flag',
    INDEX idx_user_behavior_user (user_id, resource_type, behavior_time),
    INDEX idx_user_behavior_resource (resource_id, resource_type),
    INDEX idx_user_behavior_time (behavior_time),
    UNIQUE KEY uk_user_behavior_event (event_key)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='user behavior table';

CREATE TABLE IF NOT EXISTS user_rating (
    id BIGINT(20) NOT NULL PRIMARY KEY COMMENT 'primary key',
    user_id BIGINT(20) NOT NULL COMMENT 'user id',
    resource_id BIGINT(20) NOT NULL COMMENT 'resource id',
    resource_type VARCHAR(20) NOT NULL COMMENT 'resource type',
    rating INT(11) NOT NULL COMMENT 'rating 1-5',
    rating_time DATETIME NOT NULL COMMENT 'rating time',
    comment VARCHAR(255) NULL COMMENT 'rating comment',
    del_flag CHAR(1) NOT NULL DEFAULT '1' COMMENT 'logical delete flag',
    UNIQUE KEY uk_user_rating (user_id, resource_id, resource_type),
    INDEX idx_user_rating_resource (resource_id, resource_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='user rating table';

CREATE TABLE IF NOT EXISTS recommendation (
    id BIGINT(20) NOT NULL PRIMARY KEY COMMENT 'primary key',
    user_id BIGINT(20) NOT NULL COMMENT 'user id',
    resource_id BIGINT(20) NOT NULL COMMENT 'recommended resource id',
    resource_type VARCHAR(20) NOT NULL COMMENT 'resource type',
    score DOUBLE NOT NULL DEFAULT 0 COMMENT 'recommendation score',
    recommend_time DATETIME NOT NULL COMMENT 'recommendation time',
    recommend_type VARCHAR(20) NOT NULL COMMENT 'recommendation type',
    batch_id VARCHAR(32) NULL COMMENT 'published recommendation batch',
    del_flag CHAR(1) NOT NULL DEFAULT '1' COMMENT 'logical delete flag',
    INDEX idx_recommendation_user (user_id, batch_id, score),
    INDEX idx_recommendation_resource (resource_id, resource_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='recommendation result table';

-- Run this migration once before deploying stage three. Back up the database first.
DROP PROCEDURE IF EXISTS migrate_recommendation_stage_three;
DELIMITER $$
CREATE PROCEDURE migrate_recommendation_stage_three()
BEGIN
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_behavior' AND COLUMN_NAME = 'event_key') THEN
        ALTER TABLE user_behavior ADD COLUMN event_key VARCHAR(32) NULL COMMENT 'five-minute deduplication key';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_behavior' AND INDEX_NAME = 'uk_user_behavior_event') THEN
        ALTER TABLE user_behavior ADD UNIQUE KEY uk_user_behavior_event (event_key);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_behavior' AND INDEX_NAME = 'idx_user_behavior_user') THEN
        ALTER TABLE user_behavior ADD INDEX idx_user_behavior_user (user_id, resource_type, behavior_time);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_behavior' AND INDEX_NAME = 'idx_user_behavior_resource') THEN
        ALTER TABLE user_behavior ADD INDEX idx_user_behavior_resource (resource_id, resource_type);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'user_behavior' AND INDEX_NAME = 'idx_user_behavior_time') THEN
        ALTER TABLE user_behavior ADD INDEX idx_user_behavior_time (behavior_time);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.COLUMNS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'recommendation' AND COLUMN_NAME = 'batch_id') THEN
        ALTER TABLE recommendation ADD COLUMN batch_id VARCHAR(32) NULL COMMENT 'published recommendation batch';
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'recommendation' AND INDEX_NAME = 'idx_recommendation_batch') THEN
        ALTER TABLE recommendation ADD INDEX idx_recommendation_batch (batch_id);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'recommendation' AND INDEX_NAME = 'idx_recommendation_publication') THEN
        ALTER TABLE recommendation ADD INDEX idx_recommendation_publication (user_id, batch_id, del_flag, score);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'recommendation' AND INDEX_NAME = 'idx_recommendation_user') THEN
        ALTER TABLE recommendation ADD INDEX idx_recommendation_user (user_id, score);
    END IF;
    IF NOT EXISTS (SELECT 1 FROM information_schema.STATISTICS
                   WHERE TABLE_SCHEMA = DATABASE() AND TABLE_NAME = 'recommendation' AND INDEX_NAME = 'idx_recommendation_resource') THEN
        ALTER TABLE recommendation ADD INDEX idx_recommendation_resource (resource_id, resource_type);
    END IF;
END$$
DELIMITER ;
CALL migrate_recommendation_stage_three();
DROP PROCEDURE migrate_recommendation_stage_three;

CREATE TABLE IF NOT EXISTS recommendation_batch (
    id VARCHAR(32) NOT NULL PRIMARY KEY COMMENT 'batch id',
    user_id BIGINT(20) NOT NULL COMMENT 'user id',
    status VARCHAR(16) NOT NULL COMMENT 'BUILDING, ACTIVE or REPLACED',
    item_count INT(11) NOT NULL DEFAULT 0 COMMENT 'number of recommendations',
    created_time DATETIME NOT NULL COMMENT 'batch creation time',
    active_user_id BIGINT(20) GENERATED ALWAYS AS
        (CASE WHEN status = 'ACTIVE' THEN user_id ELSE NULL END) STORED,
    UNIQUE KEY uk_recommendation_active_user (active_user_id),
    INDEX idx_recommendation_batch_user (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='atomic recommendation publication';

INSERT INTO recommendation_batch (id, user_id, status, item_count, created_time)
SELECT CONCAT('legacy', LPAD(user_id, 26, '0')), user_id, 'ACTIVE', COUNT(*), MAX(recommend_time)
FROM recommendation
WHERE batch_id IS NULL
GROUP BY user_id
ON DUPLICATE KEY UPDATE id = id;

UPDATE recommendation r
INNER JOIN recommendation_batch b ON b.user_id = r.user_id AND b.id = CONCAT('legacy', LPAD(r.user_id, 26, '0'))
SET r.batch_id = b.id
WHERE r.batch_id IS NULL;
