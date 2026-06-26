-- ========================================================================
-- 初始化数据
-- 默认管理员账号: admin / admin123  (密码为 BCrypt 哈希)
-- ========================================================================

USE particle_search;

-- 用户 (admin123 的 BCrypt 哈希)
INSERT INTO sys_user (id, username, password, nickname, status, create_time, deleted)
VALUES (1, 'admin', '$2b$10$8ReApw/Vhxx6Z8.ekJOy9OcfVtZtmkjzV84VFQiSNB.nITnqP4pmW', '超级管理员', 1, NOW(), 0),
       (2, 'viewer', '$2b$10$8ReApw/Vhxx6Z8.ekJOy9OcfVtZtmkjzV84VFQiSNB.nITnqP4pmW', '只读用户', 1, NOW(), 0)
ON DUPLICATE KEY UPDATE username = username;

-- 角色
INSERT INTO sys_role (id, name, code, remark, status, create_time, deleted)
VALUES (1, '管理员', 'ROLE_ADMIN', '拥有全部权限', 1, NOW(), 0),
       (2, '访客', 'ROLE_VIEWER', '仅可搜索/下载', 1, NOW(), 0)
ON DUPLICATE KEY UPDATE code = code;

-- 权限
INSERT INTO sys_permission (id, parent_id, name, code, type, sort, create_time, deleted)
VALUES (1, 0, '文档管理', 'doc',          2, 1, NOW(), 0),
       (2, 1, '文档搜索', 'doc:search',   3, 1, NOW(), 0),
       (3, 1, '文档上传', 'doc:upload',   3, 2, NOW(), 0),
       (4, 1, '文档下载', 'doc:download', 3, 3, NOW(), 0),
       (5, 1, '文档删除', 'doc:delete',   3, 4, NOW(), 0),
       (6, 0, '系统管理', 'system',       2, 2, NOW(), 0),
       (7, 6, '用户管理', 'sys:user',     3, 1, NOW(), 0)
ON DUPLICATE KEY UPDATE code = code;

-- 用户-角色: admin->管理员, viewer->访客
INSERT INTO sys_user_role (user_id, role_id)
VALUES (1, 1), (2, 2)
ON DUPLICATE KEY UPDATE user_id = user_id;

-- 角色-权限: 管理员拥有全部
INSERT INTO sys_role_permission (role_id, permission_id)
VALUES (1, 1), (1, 2), (1, 3), (1, 4), (1, 5), (1, 6), (1, 7),
       -- 访客: 仅搜索 + 下载
       (2, 2), (2, 4)
ON DUPLICATE KEY UPDATE role_id = role_id;
