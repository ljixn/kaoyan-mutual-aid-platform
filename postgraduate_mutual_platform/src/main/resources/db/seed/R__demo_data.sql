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
        NULL, '保密', '软件工程', 'demo_peer@example.invalid', '00000000003', 100.00, NOW(), 90001, '1', '1'),
       (90020, '演示理工同学一', 'demo_science_1', '$2a$10$YPyhdZt.S2QdAX7Bl4ITBuHaXfaAO4fSpggo0dJiP9ZbpGqqcAWge',
        NULL, '保密', '计算机科学', 'demo_science_1@example.invalid', '00000000020', 100.00, NOW(), 90001, '1', '1'),
       (90021, '演示理工同学二', 'demo_science_2', '$2a$10$YPyhdZt.S2QdAX7Bl4ITBuHaXfaAO4fSpggo0dJiP9ZbpGqqcAWge',
        NULL, '保密', '软件工程', 'demo_science_2@example.invalid', '00000000021', 100.00, NOW(), 90001, '1', '1'),
       (90022, '演示文管同学一', 'demo_humanities_1', '$2a$10$YPyhdZt.S2QdAX7Bl4ITBuHaXfaAO4fSpggo0dJiP9ZbpGqqcAWge',
        NULL, '保密', '教育学', 'demo_humanities_1@example.invalid', '00000000022', 100.00, NOW(), 90001, '1', '1'),
       (90023, '演示文管同学二', 'demo_humanities_2', '$2a$10$YPyhdZt.S2QdAX7Bl4ITBuHaXfaAO4fSpggo0dJiP9ZbpGqqcAWge',
        NULL, '保密', '心理学', 'demo_humanities_2@example.invalid', '00000000023', 100.00, NOW(), 90001, '1', '1'),
       (90024, '演示文管同学三', 'demo_humanities_3', '$2a$10$YPyhdZt.S2QdAX7Bl4ITBuHaXfaAO4fSpggo0dJiP9ZbpGqqcAWge',
        NULL, '保密', '管理学', 'demo_humanities_3@example.invalid', '00000000024', 100.00, NOW(), 90001, '1', '1'),
       (90025, '演示文管同学四', 'demo_humanities_4', '$2a$10$YPyhdZt.S2QdAX7Bl4ITBuHaXfaAO4fSpggo0dJiP9ZbpGqqcAWge',
        NULL, '保密', '汉语言文学', 'demo_humanities_4@example.invalid', '00000000025', 100.00, NOW(), 90001, '1', '1')
ON DUPLICATE KEY UPDATE account = account;

INSERT INTO teacher (id, user_name, account, password, avatar, gender, position, email, phone, money, created_time, admin_id, status, del_flag)
VALUES (90004, '演示教师', 'demo_teacher', '$2a$10$YPyhdZt.S2QdAX7Bl4ITBuHaXfaAO4fSpggo0dJiP9ZbpGqqcAWge',
        NULL, '保密', '讲师', 'demo_teacher@example.invalid', '00000000004', 100.00, NOW(), 90001, '1', '1')
ON DUPLICATE KEY UPDATE account = account;

INSERT INTO address (id, user_id, user_role, detail_address, user_name, phone, user_phone, is_default, created_time, del_flag)
VALUES (90005, 90002, 'student', '示例市示例区演示路 1 号', '演示考生', '13800000002', '13800000002', '是', NOW(), '1')
ON DUPLICATE KEY UPDATE phone = '13800000002', user_phone = '13800000002', user_role = 'student';

INSERT INTO commoditycategory (id, category_name, description, status, created_time, updated_time, del_flag)
VALUES (90006, '二手教材', '脱敏演示分类', '正常', NOW(), NOW(), '1')
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO materialcategory (id, category_name, description, status, created_time, updated_time, del_flag)
VALUES (90007, '公共课资料', '脱敏演示分类', '正常', NOW(), NOW(), '1'),
       (90201, '数学资料', '合成数学复习资料', '正常', NOW(), NOW(), '1'),
       (90202, '计算机资料', '合成计算机专业课资料', '正常', NOW(), NOW(), '1'),
       (90203, '综合备考', '合成文管专业课资料', '正常', NOW(), NOW(), '1')
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO informationcategory (id, category_name, description, status, created_time, del_flag)
VALUES (90008, '备考资讯', '脱敏演示分类', '正常', NOW(), '1')
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO category (id, description, category_name, created_time, status, del_flag)
VALUES (90009, '脱敏演示分类', '复习经验', NOW(), '正常', '1')
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO commodity (id, name, category_name, picture, price, stock, introduction, created_by, owner_role, created_time, status, del_flag, result)
VALUES (90010, '演示数学复习全书', '二手教材', 'img/commodity/books/kaoyan-math-review.png', 20.00, 5,
        '仅用于展示购买流程的虚构商品。', 90003, 'student', NOW(), '通过', '1', '演示数据')
ON DUPLICATE KEY UPDATE owner_role = 'student';

INSERT INTO material (id, title, category_name, picture, content, down_num, price, stock, introduction, created_by, owner_role, created_time, status, del_flag, result)
VALUES (90011, '演示英语复习提纲', '公共课资料', 'img/commodity/books/kaoyan-english-exam-analysis.png', 'demo.txt', 0, 10.00, 5,
        '仅用于展示资料列表与推荐流程的虚构资料。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90101, '演示英语阅读训练', '公共课资料', NULL, 'demo.txt', 0, 8.00, 10,
        '合成演示资料，包含虚构的英语阅读复习安排。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90102, '演示政治原理提纲', '公共课资料', NULL, 'demo.txt', 0, 6.00, 10,
        '合成演示资料，包含虚构的政治原理复习提纲。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90103, '演示公共课复习计划', '公共课资料', NULL, 'demo.txt', 0, 5.00, 10,
        '合成演示资料，包含虚构的公共课时间规划。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90104, '演示高等数学基础', '数学资料', NULL, 'demo.txt', 0, 10.00, 10,
        '合成演示资料，包含虚构的高等数学基础提纲。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90105, '演示线性代数整理', '数学资料', NULL, 'demo.txt', 0, 8.00, 10,
        '合成演示资料，包含虚构的线性代数复习提纲。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90106, '演示概率统计笔记', '数学资料', NULL, 'demo.txt', 0, 9.00, 10,
        '合成演示资料，包含虚构的概率统计复习笔记。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90107, '演示数学综合训练', '数学资料', NULL, 'demo.txt', 0, 12.00, 10,
        '合成演示资料，包含虚构的数学综合训练安排。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90108, '演示数据结构提纲', '计算机资料', NULL, 'demo.txt', 0, 10.00, 10,
        '合成演示资料，包含虚构的数据结构复习提纲。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90109, '演示操作系统笔记', '计算机资料', NULL, 'demo.txt', 0, 9.00, 10,
        '合成演示资料，包含虚构的操作系统复习笔记。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90110, '演示计算机网络整理', '计算机资料', NULL, 'demo.txt', 0, 8.00, 10,
        '合成演示资料，包含虚构的计算机网络复习提纲。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90111, '演示计算机组成原理', '计算机资料', NULL, 'demo.txt', 0, 10.00, 10,
        '合成演示资料，包含虚构的计算机组成原理提纲。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90112, '演示教育学基础提纲', '综合备考', NULL, 'demo.txt', 0, 7.00, 10,
        '合成演示资料，包含虚构的教育学基础复习提纲。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90113, '演示教育史复习笔记', '综合备考', NULL, 'demo.txt', 0, 8.00, 10,
        '合成演示资料，包含虚构的教育史复习笔记。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90114, '演示心理学基础整理', '综合备考', NULL, 'demo.txt', 0, 9.00, 10,
        '合成演示资料，包含虚构的心理学基础复习提纲。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90115, '演示教育研究方法', '综合备考', NULL, 'demo.txt', 0, 10.00, 10,
        '合成演示资料，包含虚构的教育研究方法提纲。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90116, '演示管理学原理提纲', '综合备考', NULL, 'demo.txt', 0, 8.00, 10,
        '合成演示资料，包含虚构的管理学原理复习提纲。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90117, '演示公共管理笔记', '综合备考', NULL, 'demo.txt', 0, 9.00, 10,
        '合成演示资料，包含虚构的公共管理复习笔记。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90118, '演示现代汉语整理', '综合备考', NULL, 'demo.txt', 0, 7.00, 10,
        '合成演示资料，包含虚构的现代汉语复习提纲。', 90004, 'teacher', NOW(), '通过', '1', '演示数据'),
       (90119, '演示文学理论提纲', '综合备考', NULL, 'demo.txt', 0, 8.00, 10,
        '合成演示资料，包含虚构的文学理论复习提纲。', 90004, 'teacher', NOW(), '通过', '1', '演示数据')
ON DUPLICATE KEY UPDATE owner_role = 'teacher';

INSERT INTO information (id, title, category_name, picture, content, click_num, created_by, owner_role, created_time, status, del_flag, publish_time)
VALUES (90012, '演示备考规划', '备考资讯', NULL, '<p>这是一条虚构的演示资讯，用于验证页面展示。</p>', 0,
         90001, 'admin', NOW(), '正常', '1', NOW())
ON DUPLICATE KEY UPDATE owner_role = 'admin';

INSERT INTO experience (id, title, category_name, picture, content, store_num, click_num, created_by, owner_role, created_time, publish_time, status, del_flag, result)
VALUES (90013, '演示复习经验', '复习经验', NULL, '<p>这是一条虚构的经验分享，用于验证审核与展示。</p>', 0, 0,
         90003, 'student', NOW(), NOW(), '通过', '1', '演示数据')
ON DUPLICATE KEY UPDATE owner_role = 'student';

INSERT INTO user_behavior (id, user_id, resource_id, resource_type, behavior_type, behavior_time, duration, weight, event_key, del_flag)
VALUES (90014, 90002, 90011, 'material', 'view', NOW(), 60, 1.0, 'demo-initial-view', '1')
ON DUPLICATE KEY UPDATE id = id;

INSERT INTO user_behavior (id, user_id, resource_id, resource_type, behavior_type, behavior_time, duration, weight, event_key, del_flag)
VALUES (91001, 90002, 90011, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 480 HOUR), 60, 1.5, 'demo-reco-0001', '1'),
       (91002, 90002, 90101, 'material', 'download', DATE_SUB(NOW(), INTERVAL 479 HOUR), 60, 2.0, 'demo-reco-0002', '1'),
       (91003, 90002, 90102, 'material', 'view', DATE_SUB(NOW(), INTERVAL 478 HOUR), 60, 0.5, 'demo-reco-0003', '1'),
       (91004, 90002, 90103, 'material', 'share', DATE_SUB(NOW(), INTERVAL 477 HOUR), 60, 1.0, 'demo-reco-0004', '1'),
       (91005, 90002, 90104, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 476 HOUR), 60, 1.5, 'demo-reco-0005', '1'),
       (91006, 90002, 90105, 'material', 'download', DATE_SUB(NOW(), INTERVAL 475 HOUR), 60, 2.0, 'demo-reco-0006', '1'),
       (91007, 90002, 90106, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 474 HOUR), 60, 1.5, 'demo-reco-0007', '1'),
       (91008, 90002, 90107, 'material', 'view', DATE_SUB(NOW(), INTERVAL 473 HOUR), 60, 0.5, 'demo-reco-0008', '1'),
       (91009, 90003, 90011, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 472 HOUR), 60, 1.5, 'demo-reco-0009', '1'),
       (91010, 90003, 90101, 'material', 'download', DATE_SUB(NOW(), INTERVAL 471 HOUR), 60, 2.0, 'demo-reco-0010', '1'),
       (91011, 90003, 90102, 'material', 'view', DATE_SUB(NOW(), INTERVAL 470 HOUR), 60, 0.5, 'demo-reco-0011', '1'),
       (91012, 90003, 90103, 'material', 'share', DATE_SUB(NOW(), INTERVAL 469 HOUR), 60, 1.0, 'demo-reco-0012', '1'),
       (91013, 90003, 90106, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 468 HOUR), 60, 1.5, 'demo-reco-0013', '1'),
       (91014, 90003, 90107, 'material', 'download', DATE_SUB(NOW(), INTERVAL 467 HOUR), 60, 2.0, 'demo-reco-0014', '1'),
       (91015, 90003, 90108, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 466 HOUR), 60, 1.5, 'demo-reco-0015', '1'),
       (91016, 90003, 90109, 'material', 'view', DATE_SUB(NOW(), INTERVAL 465 HOUR), 60, 0.5, 'demo-reco-0016', '1'),
       (91017, 90020, 90011, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 464 HOUR), 60, 1.5, 'demo-reco-0017', '1'),
       (91018, 90020, 90101, 'material', 'download', DATE_SUB(NOW(), INTERVAL 463 HOUR), 60, 2.0, 'demo-reco-0018', '1'),
       (91019, 90020, 90102, 'material', 'view', DATE_SUB(NOW(), INTERVAL 462 HOUR), 60, 0.5, 'demo-reco-0019', '1'),
       (91020, 90020, 90103, 'material', 'share', DATE_SUB(NOW(), INTERVAL 461 HOUR), 60, 1.0, 'demo-reco-0020', '1'),
       (91021, 90020, 90108, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 460 HOUR), 60, 1.5, 'demo-reco-0021', '1'),
       (91022, 90020, 90109, 'material', 'download', DATE_SUB(NOW(), INTERVAL 459 HOUR), 60, 2.0, 'demo-reco-0022', '1'),
       (91023, 90020, 90110, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 458 HOUR), 60, 1.5, 'demo-reco-0023', '1'),
       (91024, 90020, 90111, 'material', 'view', DATE_SUB(NOW(), INTERVAL 457 HOUR), 60, 0.5, 'demo-reco-0024', '1'),
       (91025, 90021, 90011, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 456 HOUR), 60, 1.5, 'demo-reco-0025', '1'),
       (91026, 90021, 90101, 'material', 'download', DATE_SUB(NOW(), INTERVAL 455 HOUR), 60, 2.0, 'demo-reco-0026', '1'),
       (91027, 90021, 90102, 'material', 'view', DATE_SUB(NOW(), INTERVAL 454 HOUR), 60, 0.5, 'demo-reco-0027', '1'),
       (91028, 90021, 90103, 'material', 'share', DATE_SUB(NOW(), INTERVAL 453 HOUR), 60, 1.0, 'demo-reco-0028', '1'),
       (91029, 90021, 90110, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 452 HOUR), 60, 1.5, 'demo-reco-0029', '1'),
       (91030, 90021, 90111, 'material', 'download', DATE_SUB(NOW(), INTERVAL 451 HOUR), 60, 2.0, 'demo-reco-0030', '1'),
       (91031, 90021, 90104, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 450 HOUR), 60, 1.5, 'demo-reco-0031', '1'),
       (91032, 90021, 90105, 'material', 'view', DATE_SUB(NOW(), INTERVAL 449 HOUR), 60, 0.5, 'demo-reco-0032', '1'),
       (91033, 90022, 90011, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 448 HOUR), 60, 1.5, 'demo-reco-0033', '1'),
       (91034, 90022, 90101, 'material', 'download', DATE_SUB(NOW(), INTERVAL 447 HOUR), 60, 2.0, 'demo-reco-0034', '1'),
       (91035, 90022, 90102, 'material', 'view', DATE_SUB(NOW(), INTERVAL 446 HOUR), 60, 0.5, 'demo-reco-0035', '1'),
       (91036, 90022, 90103, 'material', 'share', DATE_SUB(NOW(), INTERVAL 445 HOUR), 60, 1.0, 'demo-reco-0036', '1'),
       (91037, 90022, 90112, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 444 HOUR), 60, 1.5, 'demo-reco-0037', '1'),
       (91038, 90022, 90113, 'material', 'download', DATE_SUB(NOW(), INTERVAL 443 HOUR), 60, 2.0, 'demo-reco-0038', '1'),
       (91039, 90022, 90114, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 442 HOUR), 60, 1.5, 'demo-reco-0039', '1'),
       (91040, 90022, 90115, 'material', 'view', DATE_SUB(NOW(), INTERVAL 441 HOUR), 60, 0.5, 'demo-reco-0040', '1'),
       (91041, 90023, 90011, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 440 HOUR), 60, 1.5, 'demo-reco-0041', '1'),
       (91042, 90023, 90101, 'material', 'download', DATE_SUB(NOW(), INTERVAL 439 HOUR), 60, 2.0, 'demo-reco-0042', '1'),
       (91043, 90023, 90102, 'material', 'view', DATE_SUB(NOW(), INTERVAL 438 HOUR), 60, 0.5, 'demo-reco-0043', '1'),
       (91044, 90023, 90103, 'material', 'share', DATE_SUB(NOW(), INTERVAL 437 HOUR), 60, 1.0, 'demo-reco-0044', '1'),
       (91045, 90023, 90114, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 436 HOUR), 60, 1.5, 'demo-reco-0045', '1'),
       (91046, 90023, 90115, 'material', 'download', DATE_SUB(NOW(), INTERVAL 435 HOUR), 60, 2.0, 'demo-reco-0046', '1'),
       (91047, 90023, 90116, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 434 HOUR), 60, 1.5, 'demo-reco-0047', '1'),
       (91048, 90023, 90117, 'material', 'view', DATE_SUB(NOW(), INTERVAL 433 HOUR), 60, 0.5, 'demo-reco-0048', '1'),
       (91049, 90024, 90011, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 432 HOUR), 60, 1.5, 'demo-reco-0049', '1'),
       (91050, 90024, 90101, 'material', 'download', DATE_SUB(NOW(), INTERVAL 431 HOUR), 60, 2.0, 'demo-reco-0050', '1'),
       (91051, 90024, 90102, 'material', 'view', DATE_SUB(NOW(), INTERVAL 430 HOUR), 60, 0.5, 'demo-reco-0051', '1'),
       (91052, 90024, 90103, 'material', 'share', DATE_SUB(NOW(), INTERVAL 429 HOUR), 60, 1.0, 'demo-reco-0052', '1'),
       (91053, 90024, 90116, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 428 HOUR), 60, 1.5, 'demo-reco-0053', '1'),
       (91054, 90024, 90117, 'material', 'download', DATE_SUB(NOW(), INTERVAL 427 HOUR), 60, 2.0, 'demo-reco-0054', '1'),
       (91055, 90024, 90118, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 426 HOUR), 60, 1.5, 'demo-reco-0055', '1'),
       (91056, 90024, 90119, 'material', 'view', DATE_SUB(NOW(), INTERVAL 425 HOUR), 60, 0.5, 'demo-reco-0056', '1'),
       (91057, 90025, 90011, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 424 HOUR), 60, 1.5, 'demo-reco-0057', '1'),
       (91058, 90025, 90101, 'material', 'download', DATE_SUB(NOW(), INTERVAL 423 HOUR), 60, 2.0, 'demo-reco-0058', '1'),
       (91059, 90025, 90102, 'material', 'view', DATE_SUB(NOW(), INTERVAL 422 HOUR), 60, 0.5, 'demo-reco-0059', '1'),
       (91060, 90025, 90103, 'material', 'share', DATE_SUB(NOW(), INTERVAL 421 HOUR), 60, 1.0, 'demo-reco-0060', '1'),
       (91061, 90025, 90118, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 420 HOUR), 60, 1.5, 'demo-reco-0061', '1'),
       (91062, 90025, 90119, 'material', 'download', DATE_SUB(NOW(), INTERVAL 419 HOUR), 60, 2.0, 'demo-reco-0062', '1'),
       (91063, 90025, 90112, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 418 HOUR), 60, 1.5, 'demo-reco-0063', '1'),
       (91064, 90025, 90113, 'material', 'view', DATE_SUB(NOW(), INTERVAL 417 HOUR), 60, 0.5, 'demo-reco-0064', '1'),
       (91065, 90002, 90108, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 48 HOUR), 60, 1.5, 'demo-reco-0065', '1'),
       (91066, 90002, 90109, 'material', 'download', DATE_SUB(NOW(), INTERVAL 47 HOUR), 60, 2.0, 'demo-reco-0066', '1'),
       (91067, 90003, 90110, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 46 HOUR), 60, 1.5, 'demo-reco-0067', '1'),
       (91068, 90003, 90111, 'material', 'download', DATE_SUB(NOW(), INTERVAL 45 HOUR), 60, 2.0, 'demo-reco-0068', '1'),
       (91069, 90020, 90104, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 44 HOUR), 60, 1.5, 'demo-reco-0069', '1'),
       (91070, 90020, 90105, 'material', 'download', DATE_SUB(NOW(), INTERVAL 43 HOUR), 60, 2.0, 'demo-reco-0070', '1'),
       (91071, 90021, 90106, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 42 HOUR), 60, 1.5, 'demo-reco-0071', '1'),
       (91072, 90021, 90107, 'material', 'download', DATE_SUB(NOW(), INTERVAL 41 HOUR), 60, 2.0, 'demo-reco-0072', '1'),
       (91073, 90022, 90116, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 40 HOUR), 60, 1.5, 'demo-reco-0073', '1'),
       (91074, 90022, 90117, 'material', 'download', DATE_SUB(NOW(), INTERVAL 39 HOUR), 60, 2.0, 'demo-reco-0074', '1'),
       (91075, 90023, 90118, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 38 HOUR), 60, 1.5, 'demo-reco-0075', '1'),
       (91076, 90023, 90119, 'material', 'download', DATE_SUB(NOW(), INTERVAL 37 HOUR), 60, 2.0, 'demo-reco-0076', '1'),
       (91077, 90024, 90112, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 36 HOUR), 60, 1.5, 'demo-reco-0077', '1'),
       (91078, 90024, 90113, 'material', 'download', DATE_SUB(NOW(), INTERVAL 35 HOUR), 60, 2.0, 'demo-reco-0078', '1'),
       (91079, 90025, 90114, 'material', 'collect', DATE_SUB(NOW(), INTERVAL 34 HOUR), 60, 1.5, 'demo-reco-0079', '1'),
       (91080, 90025, 90115, 'material', 'download', DATE_SUB(NOW(), INTERVAL 33 HOUR), 60, 2.0, 'demo-reco-0080', '1')
ON DUPLICATE KEY UPDATE id = id;
