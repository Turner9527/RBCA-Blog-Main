package com.example.demo.Entity;

import com.baomidou.mybatisplus.annotation.*;
import com.fasterxml.jackson.annotation.JsonFormat;
import io.swagger.v3.oas.annotations.media.Schema;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Data
@Schema(description = "用户实体")
@TableName("`user`")
@NoArgsConstructor
@AllArgsConstructor
public class User {

    @Schema(description = "主键 id")
    @TableId(type = IdType.AUTO)
    private Long id;

    @Schema(description = "姓名", example = "zhang")
    private String name;

    @Schema(description = "年龄", example = "18")
    private Integer age;

    @Schema(description = "邮箱", example = "zhang@example.com")
    private String email;

    @Schema(description = "创建时间")
    @TableField(value = "create_time", fill = FieldFill.INSERT)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createTime;

    @Schema(description = "更新时间")
    @TableField(value = "update_time", fill = FieldFill.UPDATE)
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime updateTime;
}
