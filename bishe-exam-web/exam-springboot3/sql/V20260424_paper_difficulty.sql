-- 试卷难度字段扩展 (简单/中等/困难)
ALTER TABLE `exam`
    ADD COLUMN `paper_difficulty` varchar(20) NULL DEFAULT NULL COMMENT '试卷难度: simple=简单卷 medium=中等卷 hard=困难卷' AFTER `pass_score`;

-- 字典数据: 试卷难度
INSERT INTO `sys_dict_type` (`dict_id`, `dict_name`, `dict_type`, `status`, `create_by`, `create_time`, `remark`)
VALUES (120, '试卷难度', 'paper_difficulty', '0', 'admin', NOW(), '自动组卷时试卷难度配置')
ON DUPLICATE KEY UPDATE `dict_name` = VALUES(`dict_name`);

INSERT INTO `sys_dict_data` (`dict_code`, `dict_sort`, `dict_label`, `dict_value`, `dict_type`, `list_class`, `is_default`, `status`, `create_by`, `create_time`)
VALUES
    (120, 1, '简单卷', 'simple',   'paper_difficulty', 'success', 'N', '0', 'admin', NOW()),
    (121, 2, '中等卷', 'medium',   'paper_difficulty', 'warning', 'Y', '0', 'admin', NOW()),
    (122, 3, '困难卷', 'hard',    'paper_difficulty', 'danger',  'N', '0', 'admin', NOW())
ON DUPLICATE KEY UPDATE `dict_label` = VALUES(`dict_label`);
