-- 题目难度、防作弊与考试过程字段扩展

ALTER TABLE `questions`
    ADD COLUMN `difficulty_level` varchar(20) NOT NULL DEFAULT '中等' COMMENT '难度等级(简单/中等/困难)' AFTER `type`;

ALTER TABLE `eu`
    ADD COLUMN `start_time` datetime NULL COMMENT '开始考试时间' AFTER `status`,
    ADD COLUMN `submit_time` datetime NULL COMMENT '交卷时间' AFTER `start_time`,
    ADD COLUMN `duration_seconds` int NULL DEFAULT 0 COMMENT '考试耗时(秒)' AFTER `submit_time`,
    ADD COLUMN `leave_count` int NOT NULL DEFAULT 0 COMMENT '离开考试页面次数' AFTER `duration_seconds`,
    ADD COLUMN `is_timeout` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否超时' AFTER `leave_count`,
    ADD COLUMN `is_cheat` tinyint(1) NOT NULL DEFAULT 0 COMMENT '是否舞弊' AFTER `is_timeout`,
    ADD COLUMN `cheat_reason` varchar(255) NULL COMMENT '舞弊原因' AFTER `is_cheat`;

CREATE TABLE IF NOT EXISTS `exam_behavior_log` (
    `log_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '行为日志ID',
    `exam_id` varchar(255) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '考试ID',
    `user_id` bigint NOT NULL COMMENT '用户ID',
    `event_type` varchar(50) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NOT NULL COMMENT '事件类型',
    `event_time` datetime NOT NULL DEFAULT CURRENT_TIMESTAMP COMMENT '事件时间',
    `event_payload` text CHARACTER SET utf8mb4 COLLATE utf8mb4_bin NULL COMMENT '事件扩展信息(JSON字符串)',
    PRIMARY KEY (`log_id`) USING BTREE
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_bin COMMENT='考试行为日志';

INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `remark`)
VALUES (104, '题目难度', 'question_difficulty', '0', 'admin', NOW(), '题目难度字典')
ON DUPLICATE KEY UPDATE `dict_name` = VALUES(`dict_name`);

INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `list_class`, `is_default`, `status`, `create_by`, `create_time`)
VALUES
    (111, 1, '简单', '简单', 'question_difficulty', 'success', 'N', '0', 'admin', NOW()),
    (112, 2, '中等', '中等', 'question_difficulty', 'warning', 'Y', '0', 'admin', NOW()),
    (113, 3, '困难', '困难', 'question_difficulty', 'danger', 'N', '0', 'admin', NOW())
ON DUPLICATE KEY UPDATE `dict_label` = VALUES(`dict_label`);

INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `remark`)
VALUES (105, '考试行为事件', 'exam_behavior_event', '0', 'admin', NOW(), '考试行为监控事件')
ON DUPLICATE KEY UPDATE `dict_name` = VALUES(`dict_name`);

INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `list_class`, `is_default`, `status`, `create_by`, `create_time`)
VALUES
    (114, 1, '离开页面', 'LEAVE_PAGE', 'exam_behavior_event', 'warning', 'N', '0', 'admin', NOW()),
    (115, 2, '返回页面', 'BACK_PAGE', 'exam_behavior_event', 'primary', 'N', '0', 'admin', NOW()),
    (116, 3, '主动交卷', 'SUBMIT_EXAM', 'exam_behavior_event', 'success', 'N', '0', 'admin', NOW()),
    (117, 4, '超时交卷', 'TIMEOUT_SUBMIT', 'exam_behavior_event', 'danger', 'N', '0', 'admin', NOW()),
    (118, 5, '疑似舞弊', 'CHEAT_FLAG', 'exam_behavior_event', 'danger', 'N', '0', 'admin', NOW())
ON DUPLICATE KEY UPDATE `dict_label` = VALUES(`dict_label`);

INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `list_class`, `is_default`, `status`, `create_by`, `create_time`)
VALUES (119, 4, '已终止', '已终止', 'exam_status', 'danger', 'N', '0', 'admin', NOW())
ON DUPLICATE KEY UPDATE `dict_label` = VALUES(`dict_label`);
