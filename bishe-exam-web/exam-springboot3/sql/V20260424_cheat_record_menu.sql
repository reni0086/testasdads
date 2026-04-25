-- 作弊记录管理菜单 SQL
-- 父菜单：考试业务管理 (parent_id=2025)

-- 主菜单：作弊记录管理
INSERT INTO `sys_menu` VALUES (2050, '作弊记录管理', 2025, 5, 'cheatRecord', 'exam/cheatRecord/index', NULL, '', 1, 1, 'C', '0', '0', 'exam:cheatRecord:list', 'alarm', 'admin', NOW(), 'admin', NOW(), '作弊记录管理菜单');

-- 按钮：作弊记录查询
INSERT INTO `sys_menu` VALUES (2051, '作弊记录查询', 2050, 1, '#', '', NULL, '', 1, 0, 'F', '0', '0', 'exam:cheatRecord:query', '#', 'admin', NOW(), NULL, NULL);

-- 按钮：作弊记录导出
INSERT INTO `sys_menu` VALUES (2052, '作弊记录导出', 2050, 2, '#', '', NULL, '', 1, 0, 'F', '0', '0', 'exam:cheatRecord:export', '#', 'admin', NOW(), NULL, NULL);

-- 按钮：作弊记录删除
INSERT INTO `sys_menu` VALUES (2053, '作弊记录删除', 2050, 3, '#', '', NULL, '', 1, 0, 'F', '0', '0', 'exam:cheatRecord:remove', '#', 'admin', NOW(), NULL, NULL);
