package com.example.demo.controller;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.Entity.User;
import com.example.demo.common.Result;
import com.example.demo.service.UserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

@Tag(name = "用户管理", description = "用户的增删改查接口")
@RestController
@RequestMapping("/user")
public class UserController {

    @Resource
    private UserService userService;

    @Operation(summary = "新增用户", description = "新增一条用户记录，id 自动生成，创建/更新时间自动填充")
    @PostMapping
    public Result saveUser(@RequestBody User user) {
        return Result.success(userService.save(user));
    }

    @Operation(summary = "查询所有用户")
    @GetMapping
    public Result getAllUser() {
        return Result.success(userService.list());
    }

    @Operation(summary = "根据 id 查询用户")
    @GetMapping("/{id}")
    public Result getUserById(
            @Parameter(description = "用户 id", required = true, example = "1")
            @PathVariable long id) {
        return Result.success(userService.getById(id));
    }

    @Operation(summary = "修改用户", description = "根据路径中的 id 更新用户信息")
    @PutMapping("/{id}")
    public Result updateUser(
            @Parameter(description = "用户 id", required = true, example = "1")
            @PathVariable long id,
            @RequestBody User user) {
        user.setId(id);
        return Result.success(userService.updateById(user));
    }

    @Operation(summary = "删除用户")
    @DeleteMapping("/{id}")
    public Result deleteUser(
            @Parameter(description = "用户 id", required = true, example = "1")
            @PathVariable long id) {
        return Result.success(userService.removeById(id));
    }

    @Operation(summary = "分页查询用户", description = "支持按姓名精确查询，默认第 1 页，每页 10 条")
    @GetMapping("/page")
    public Result findPage(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数", example = "10") @RequestParam(defaultValue = "10") Integer pageSize,
            @Parameter(description = "姓名，可选") @RequestParam(defaultValue = "") String name) {
        LambdaQueryWrapper<User> wrapper = new LambdaQueryWrapper<>();
        if (name != null && !name.isEmpty()) {
            wrapper.eq(User::getName, name);
        }
        return Result.success(userService.page(new Page<>(pageNum, pageSize), wrapper));
    }
}
