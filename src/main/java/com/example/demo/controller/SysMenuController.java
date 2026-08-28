package com.example.demo.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.demo.Entity.SysMenu;
import com.example.demo.common.Result;
import com.example.demo.service.SysMenuService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

@Tag(name = "菜单管理", description = "系统菜单/权限的增删改查")
@RestController
@RequestMapping("/system/menu")
public class SysMenuController {

    @Resource
    private SysMenuService sysMenuService;

    @Operation(summary = "查询菜单列表")
    @SaCheckPermission("system:menu:list")
    @GetMapping
    public Result list() {
        LambdaQueryWrapper<SysMenu> wrapper = new LambdaQueryWrapper<>();
        wrapper.orderByAsc(SysMenu::getSortOrder).orderByAsc(SysMenu::getId);
        return Result.success(sysMenuService.list(wrapper));
    }

    @Operation(summary = "根据 id 查询菜单")
    @SaCheckPermission("system:menu:query")
    @GetMapping("/{id}")
    public Result getById(
            @Parameter(description = "菜单 id", required = true, example = "1") @PathVariable Long id) {
        return Result.success(sysMenuService.getById(id));
    }

    @Operation(summary = "新增菜单")
    @SaCheckPermission("system:menu:add")
    @PostMapping
    public Result save(@RequestBody SysMenu sysMenu) {
        return Result.success(sysMenuService.save(sysMenu));
    }

    @Operation(summary = "修改菜单")
    @SaCheckPermission("system:menu:edit")
    @PutMapping("/{id}")
    public Result update(
            @Parameter(description = "菜单 id", required = true, example = "1") @PathVariable Long id,
            @RequestBody SysMenu sysMenu) {
        sysMenu.setId(id);
        return Result.success(sysMenuService.updateById(sysMenu));
    }

    @Operation(summary = "删除菜单")
    @SaCheckPermission("system:menu:remove")
    @DeleteMapping("/{id}")
    public Result delete(
            @Parameter(description = "菜单 id", required = true, example = "1") @PathVariable Long id) {
        return Result.success(sysMenuService.removeById(id));
    }
}
