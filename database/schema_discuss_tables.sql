-- Discuss tables supplemental schema
-- Database: kaoyan_platform

CREATE TABLE IF NOT EXISTS discussmaterial (
    id BIGINT(20) NOT NULL PRIMARY KEY COMMENT 'primary key',
    refid BIGINT(20) NOT NULL COMMENT 'material id',
    content VARCHAR(255) NULL COMMENT 'comment content',
    user_id BIGINT(20) NOT NULL COMMENT 'user id',
    add_time DATETIME NOT NULL COMMENT 'comment time'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='material comment table';

CREATE TABLE IF NOT EXISTS discussinformation (
    id BIGINT(20) NOT NULL PRIMARY KEY COMMENT 'primary key',
    refid BIGINT(20) NOT NULL COMMENT 'information id',
    content VARCHAR(255) NULL COMMENT 'comment content',
    user_id BIGINT(20) NOT NULL COMMENT 'user id',
    add_time DATETIME NOT NULL COMMENT 'comment time'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='information comment table';

CREATE TABLE IF NOT EXISTS discussexperience (
    id BIGINT(20) NOT NULL PRIMARY KEY COMMENT 'primary key',
    refid BIGINT(20) NOT NULL COMMENT 'experience id',
    content VARCHAR(255) NULL COMMENT 'comment content',
    user_id BIGINT(20) NOT NULL COMMENT 'user id',
    add_time DATETIME NOT NULL COMMENT 'comment time'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='experience comment table';

CREATE TABLE IF NOT EXISTS discusscommodity (
    id BIGINT(20) NOT NULL PRIMARY KEY COMMENT 'primary key',
    refid BIGINT(20) NOT NULL COMMENT 'commodity id',
    content VARCHAR(255) NULL COMMENT 'comment content',
    user_id BIGINT(20) NOT NULL COMMENT 'user id',
    add_time DATETIME NOT NULL COMMENT 'comment time'
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='commodity comment table';
