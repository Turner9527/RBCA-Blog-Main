-- 个人主页功能：给已有 sys_user 表补充字段
ALTER TABLE sys_user ADD COLUMN bio VARCHAR(500) DEFAULT NULL COMMENT '个人简介';
ALTER TABLE sys_user ADD COLUMN github_url VARCHAR(200) DEFAULT NULL COMMENT 'GitHub主页';
ALTER TABLE sys_user ADD COLUMN bilibili_url VARCHAR(200) DEFAULT NULL COMMENT 'Bilibili主页';
