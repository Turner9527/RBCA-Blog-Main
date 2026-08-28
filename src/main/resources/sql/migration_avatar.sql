-- 头像功能：给已有 sys_user 表补充 avatar 字段
ALTER TABLE sys_user ADD COLUMN avatar VARCHAR(200) DEFAULT NULL COMMENT '头像路径';
