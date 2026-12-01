-- Synthetic demo data only. Names, contact details and content are fictitious.
-- This repeatable script never changes an existing account's password.

INSERT INTO admin (id, user_name, account, password, avatar, gender, email, phone, created_time, status, del_flag)
VALUES (90001, '演示管理员', 'demo_admin', '$2a$10$YPyhdZt.S2QdAX7Bl4ITBuHaXfaAO4fSpggo0dJiP9ZbpGqqcAWge',
        NULL, '保密', 'demo_admin@example.invalid', '00000000001', NOW(), '1', '1')
ON DUPLICATE KEY UPDATE account = account;

INSERT INTO student (id, user_name, account, password, avatar, gender, major, email, phone, money, created_time, admin_id, status, del_flag)
VALUES (90002, '演示考生', 'demo_student', '$2a$10$YPyhdZt.S2QdAX7Bl4ITBuHaXfaAO4fSpggo0dJiP9ZbpGqqcAWge',
        NULL, '保密', '计算机科学', 'demo_student@example.invalid', '00000000002', 500.00, NOW(), 90001, '1', '1'),
       (90003, '演示同学', 'demo_peer', '$2a$10$YPyhdZt.S2QdAX7Bl4ITBuHaXfaAO4fSpggo0dJiP9ZbpGqqcAWge',
        NULL, '保密', '软件工程', 'demo_peer@example.invalid', '00000000003', 100.00, NOW(), 90001, '1', '1')
ON DUPLICATE KEY UPDATE account = account;

INSERT INTO teacher (id, user_name, account, password, avatar, gender, position, email, phone, money, created_time, admin_id, status, del_flag)
VALUES (90004, '演示教师', 'demo_teacher', '$2a$10$YPyhdZt.S2QdAX7Bl4ITBuHaXfaAO4fSpggo0dJiP9ZbpGqqcAWge',
        NULL, '保密', '讲师', 'demo_teacher@example.invalid', '00000000004', 100.00, NOW(), 90001, '1', '1')
ON DUPLICATE KEY UPDATE account = account;

INSERT INTO address (id, user_id, detail_address, user_name, phone, user_phone, is_default, created_time, del_flag)
VALUES (90005, 90002, '示例市示例区演示路 1 号', '演示考生', '00000000002', '00000000002', '是', NOW(), '1')
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO commoditycategory (id, category_name, description, status, created_time, updated_time, del_flag)
VALUES (90006, '二手教材', '脱敏演示分类', '正常', NOW(), NOW(), '1')
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO materialcategory (id, category_name, description, status, created_time, updated_time, del_flag)
VALUES (90007, '公共课资料', '脱敏演示分类', '正常', NOW(), NOW(), '1')
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO informationcategory (id, category_name, description, status, created_time, del_flag)
VALUES (90008, '备考资讯', '脱敏演示分类', '正常', NOW(), '1')
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO category (id, description, category_name, created_time, status, del_flag)
VALUES (90009, '脱敏演示分类', '复习经验', NOW(), '正常', '1')
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO commodity (id, name, category_name, picture, price, stock, introduction, created_by, created_time, status, del_flag, result)
VALUES (90010, '演示数学复习全书', '二手教材', 'img/commodity/books/kaoyan-math-review.png', 20.00, 5,
        '仅用于展示购买流程的虚构商品。', 90003, NOW(), '通过', '1', '演示数据')
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO material (id, title, category_name, picture, content, down_num, price, stock, introduction, created_by, created_time, status, del_flag, result)
VALUES (90011, '演示英语复习提纲', '公共课资料', 'img/commodity/books/kaoyan-english-exam-analysis.png', 'demo.txt', 0, 10.00, 5,
        '仅用于展示资料列表与推荐流程的虚构资料。', 90004, NOW(), '通过', '1', '演示数据')
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO information (id, title, category_name, picture, content, click_num, created_by, created_time, status, del_flag, publish_time)
VALUES (90012, '演示备考规划', '备考资讯', NULL, '<p>这是一条虚构的演示资讯，用于验证页面展示。</p>', 0,
        90001, NOW(), '正常', '1', NOW())
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO experience (id, title, category_name, picture, content, store_num, click_num, created_by, created_time, publish_time, status, del_flag, result)
VALUES (90013, '演示复习经验', '复习经验', NULL, '<p>这是一条虚构的经验分享，用于验证审核与展示。</p>', 0, 0,
        90003, NOW(), NOW(), '通过', '1', '演示数据')
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO user_behavior (id, user_id, resource_id, resource_type, behavior_type, behavior_time, duration, weight, event_key, del_flag)
VALUES (90014, 90002, 90011, 'material', 'view', NOW(), 60, 1.0, 'demo-initial-view', '1')
ON DUPLICATE KEY UPDATE id = id;
