CREATE TABLE IF NOT EXISTS admin (
    id BIGINT NOT NULL PRIMARY KEY, user_name VARCHAR(50) NOT NULL, account VARCHAR(30) NOT NULL,
    password VARCHAR(200) NOT NULL, avatar VARCHAR(255), gender CHAR(10), email VARCHAR(50) NOT NULL,
    phone VARCHAR(50) NOT NULL, created_time DATETIME NOT NULL, status CHAR(1) NOT NULL, del_flag CHAR(1) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS student (
    id BIGINT NOT NULL PRIMARY KEY, user_name VARCHAR(50) NOT NULL, account VARCHAR(50) NOT NULL,
    password VARCHAR(200) NOT NULL, avatar VARCHAR(255), gender CHAR(10), major VARCHAR(20), email VARCHAR(50),
    phone VARCHAR(50) NOT NULL, money DECIMAL(12,2), created_time DATETIME NOT NULL, admin_id BIGINT DEFAULT 1,
    status VARCHAR(10) DEFAULT '1', del_flag VARCHAR(1) DEFAULT '1', UNIQUE KEY uk_student_account (account)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS teacher (
    id BIGINT NOT NULL PRIMARY KEY, user_name VARCHAR(50) NOT NULL, account VARCHAR(30) NOT NULL,
    password VARCHAR(200) NOT NULL, avatar VARCHAR(255), gender CHAR(10), position VARCHAR(10),
    email VARCHAR(50) NOT NULL, phone VARCHAR(50) NOT NULL, money DECIMAL(12,2), created_time DATETIME NOT NULL,
    admin_id BIGINT DEFAULT 1, status VARCHAR(10) DEFAULT '1', del_flag VARCHAR(1) DEFAULT '1',
    UNIQUE KEY uk_teacher_account (account)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS token (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, user_id BIGINT NOT NULL, account VARCHAR(255),
    table_name VARCHAR(255), role VARCHAR(255), token VARCHAR(255) NOT NULL,
    expired_time DATETIME, created_time DATETIME, UNIQUE KEY uk_token_value (token),
    UNIQUE KEY uk_token_user_role (user_id, role)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS information (
    id BIGINT NOT NULL PRIMARY KEY, title VARCHAR(50) NOT NULL, category_name VARCHAR(10), picture VARCHAR(255),
    content LONGTEXT, click_num INT DEFAULT 0, created_by BIGINT NOT NULL, created_time DATETIME NOT NULL,
    updated_by BIGINT, updated_time DATETIME, status VARCHAR(10) NOT NULL, del_flag CHAR(1) NOT NULL, publish_time DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS forum (
    id BIGINT NOT NULL PRIMARY KEY, user_name VARCHAR(50) NOT NULL, title VARCHAR(20) NOT NULL, content LONGTEXT,
    parent_id BIGINT, status CHAR(1) NOT NULL, created_by BIGINT NOT NULL, created_time DATETIME NOT NULL,
    del_flag CHAR(1) NOT NULL, is_done VARCHAR(10) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS material (
    id BIGINT NOT NULL PRIMARY KEY, title VARCHAR(50) NOT NULL, category_name VARCHAR(10), picture VARCHAR(255),
    content VARCHAR(255), down_num INT DEFAULT 0, price DECIMAL(12,2), stock INT NOT NULL DEFAULT 1,
    introduction VARCHAR(250), created_by BIGINT NOT NULL, created_time DATETIME NOT NULL,
    status VARCHAR(10) NOT NULL, del_flag CHAR(1) NOT NULL, result VARCHAR(200)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS experience (
    id BIGINT NOT NULL PRIMARY KEY, title VARCHAR(50) NOT NULL, category_name VARCHAR(10), picture VARCHAR(255),
    content LONGTEXT, store_num INT DEFAULT 0, click_num INT DEFAULT 0, created_by BIGINT NOT NULL,
    created_time DATETIME NOT NULL, publish_time DATETIME NOT NULL, status VARCHAR(10) NOT NULL,
    del_flag CHAR(1) NOT NULL, result VARCHAR(200)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS commodity (
    id BIGINT NOT NULL PRIMARY KEY, name VARCHAR(50) NOT NULL, category_name VARCHAR(10), picture VARCHAR(255),
    price DECIMAL(12,2), stock INT NOT NULL DEFAULT 1, introduction VARCHAR(250), created_by BIGINT NOT NULL,
    created_time DATETIME NOT NULL, status VARCHAR(10) NOT NULL, del_flag CHAR(1) NOT NULL, result VARCHAR(200)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS `order` (
    id BIGINT NOT NULL PRIMARY KEY, order_id VARCHAR(32) NOT NULL, table_name VARCHAR(10) NOT NULL,
    user_id BIGINT NOT NULL, user_name VARCHAR(20) NOT NULL, phone VARCHAR(20) NOT NULL,
    good_id BIGINT NOT NULL, good_name VARCHAR(50) NOT NULL, picture VARCHAR(255), quantity INT NOT NULL,
    total_price DECIMAL(12,2) NOT NULL, price DECIMAL(12,2) NOT NULL, status VARCHAR(10) NOT NULL,
    idempotency_key VARCHAR(64) NOT NULL, payment_method VARCHAR(32), address_id BIGINT,
    detail_address VARCHAR(500) NOT NULL, created_time DATETIME NOT NULL, del_flag CHAR(1) NOT NULL, link VARCHAR(250),
    UNIQUE KEY uk_order_user_idempotency (user_id, idempotency_key),
    CONSTRAINT ck_order_status CHECK (status IN ('待支付','已支付','已发货','已完成','已取消','已退款')),
    CONSTRAINT ck_order_quantity CHECK (quantity > 0),
    CONSTRAINT ck_order_price CHECK (price >= 0 AND total_price >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS cart (
    id BIGINT NOT NULL PRIMARY KEY, user_id BIGINT NOT NULL, good_id BIGINT NOT NULL, good_name VARCHAR(50) NOT NULL,
    picture VARCHAR(255), quantity INT NOT NULL, created_time DATETIME NOT NULL, price DECIMAL(12,2),
    del_flag CHAR(1) NOT NULL, table_name VARCHAR(50) NOT NULL, add_time DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS address (
    id BIGINT NOT NULL PRIMARY KEY, user_id BIGINT NOT NULL, detail_address VARCHAR(500),
    user_name VARCHAR(20) NOT NULL, phone VARCHAR(20), user_phone VARCHAR(20), is_default VARCHAR(1) NOT NULL,
    created_time DATETIME NOT NULL, del_flag VARCHAR(1) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS store (
    id BIGINT NOT NULL PRIMARY KEY, title VARCHAR(50) NOT NULL, refid BIGINT NOT NULL, picture VARCHAR(255),
    created_by BIGINT NOT NULL, created_time DATETIME NOT NULL, del_flag CHAR(1) NOT NULL, table_name VARCHAR(200) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS comment (
    id BIGINT NOT NULL PRIMARY KEY, refid BIGINT NOT NULL, created_by BIGINT NOT NULL,
    created_time DATETIME NOT NULL, content VARCHAR(255), del_flag CHAR(1) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS category (
    id BIGINT NOT NULL PRIMARY KEY, description VARCHAR(200) NOT NULL, category_name VARCHAR(200) NOT NULL,
    created_time DATETIME NOT NULL, status VARCHAR(10) NOT NULL, del_flag CHAR(1) NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS commoditycategory (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, category_name VARCHAR(50), description VARCHAR(200),
    status VARCHAR(10), created_time DATETIME, updated_time DATETIME, del_flag CHAR(1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS materialcategory (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, category_name VARCHAR(50), description VARCHAR(200),
    status VARCHAR(10), created_time DATETIME, updated_time DATETIME, del_flag CHAR(1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS informationcategory (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, category_name VARCHAR(50), description VARCHAR(255),
    status VARCHAR(10), created_time DATETIME, del_flag VARCHAR(1)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS config (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, name VARCHAR(255), value VARCHAR(2000),
    UNIQUE KEY uk_config_name (name)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS chat (
    id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY, user_id BIGINT, admin_id BIGINT, ask TEXT, reply TEXT,
    is_reply INT, add_time DATETIME
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS user_behavior (
    id BIGINT NOT NULL PRIMARY KEY, user_id BIGINT NOT NULL, resource_id BIGINT NOT NULL,
    resource_type VARCHAR(20) NOT NULL, behavior_type VARCHAR(20) NOT NULL, behavior_time DATETIME NOT NULL,
    duration INT, weight DOUBLE, event_key VARCHAR(32), del_flag CHAR(1) NOT NULL DEFAULT '1',
    UNIQUE KEY uk_user_behavior_event (event_key),
    INDEX idx_user_behavior_user (user_id, resource_type, behavior_time),
    INDEX idx_user_behavior_resource (resource_id, resource_type), INDEX idx_user_behavior_time (behavior_time)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS user_rating (
    id BIGINT NOT NULL PRIMARY KEY, user_id BIGINT NOT NULL, resource_id BIGINT NOT NULL,
    resource_type VARCHAR(20) NOT NULL, rating INT NOT NULL, rating_time DATETIME NOT NULL,
    comment VARCHAR(1000), del_flag CHAR(1) NOT NULL DEFAULT '1',
    UNIQUE KEY uk_user_rating (user_id, resource_id, resource_type),
    INDEX idx_user_rating_resource (resource_id, resource_type), CONSTRAINT ck_user_rating CHECK (rating BETWEEN 1 AND 5)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS recommendation (
    id BIGINT NOT NULL PRIMARY KEY, user_id BIGINT NOT NULL, resource_id BIGINT NOT NULL,
    resource_type VARCHAR(20) NOT NULL, score DOUBLE NOT NULL DEFAULT 0, recommend_time DATETIME NOT NULL,
    recommend_type VARCHAR(20) NOT NULL, batch_id VARCHAR(32), del_flag CHAR(1) NOT NULL DEFAULT '1',
    INDEX idx_recommendation_publication (user_id, batch_id, del_flag, score),
    INDEX idx_recommendation_resource (resource_id, resource_type)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS recommendation_batch (
    id VARCHAR(32) NOT NULL PRIMARY KEY, user_id BIGINT NOT NULL, status VARCHAR(16) NOT NULL,
    item_count INT NOT NULL DEFAULT 0, created_time DATETIME NOT NULL,
    active_user_id BIGINT GENERATED ALWAYS AS (CASE WHEN status = 'ACTIVE' THEN user_id ELSE NULL END) STORED,
    UNIQUE KEY uk_recommendation_active_user (active_user_id), INDEX idx_recommendation_batch_user (user_id, status)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;

CREATE TABLE IF NOT EXISTS discussmaterial (
    id BIGINT NOT NULL PRIMARY KEY, refid BIGINT NOT NULL, content VARCHAR(255), user_id BIGINT NOT NULL, add_time DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS discussinformation (
    id BIGINT NOT NULL PRIMARY KEY, refid BIGINT NOT NULL, content VARCHAR(255), user_id BIGINT NOT NULL, add_time DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS discussexperience (
    id BIGINT NOT NULL PRIMARY KEY, refid BIGINT NOT NULL, content VARCHAR(255), user_id BIGINT NOT NULL, add_time DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
CREATE TABLE IF NOT EXISTS discusscommodity (
    id BIGINT NOT NULL PRIMARY KEY, refid BIGINT NOT NULL, content VARCHAR(255), user_id BIGINT NOT NULL, add_time DATETIME NOT NULL
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;
