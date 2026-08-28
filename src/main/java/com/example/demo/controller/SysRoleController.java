package com.example.demo.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.Entity.SysRole;
import com.example.demo.Entity.SysRoleMenu;
import com.example.demo.common.Result;
import com.example.demo.mapper.SysRoleMenuMapper;
import com.example.demo.service.SysRoleService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@Tag(name = "角色管理", description = "系统角色的增删改查与菜单分配")
@RestController
@RequestMapping("/system/role")
public class SysRoleController {

    @Resource
    private SysRoleService sysRoleService;

    @Resource
    private SysRoleMenuMapper sysRoleMenuMapper;

    @Operation(summary = "分页查询角色", description = "支持按角色名称模糊查询")
    @SaCheckPermission("system:role:list")
    @GetMapping("/page")
    public Result page(
            @Parameter(description = "页码", example = "1") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "每页条数", example = "10") @RequestParam(defaultValue = "10") Integer pageSize,
            @Parameter(description = "角色名称，可选") @RequestParam(defaultValue = "") String roleName) {
        LambdaQueryWrapper<SysRole> wrapper = new LambdaQueryWrapper<>();
        if (roleName != null && !roleName.isEmpty()) {
            wrapper.like(SysRole::getRoleName, roleName);
        }
        wrapper.orderByAsc(SysRole::getSortOrder).orderByDesc(SysRole::getId);
        return Result.success(sysRoleService.page(new Page<>(pageNum, pageSize), wrapper));
    }

    @Operation(summary = "查询所有角色")
    @SaCheckPermission("system:role:list")
    @GetMapping
    public Result list() {
        return Result.success(sysRoleService.list());
    }

    @Operation(summary = "根据 id 查询角色")
    @SaCheckPermission("system:role:query")
    @GetMapping("/{id}")
    public Result getById(
            @Parameter(description = "角色 id", required = true, example = "1") @PathVariable Long id) {
        return Result.success(sysRoleService.getById(id));
    }

    @Operation(summary = "新增角色")
    @SaCheckPermission("system:role:add")
    @PostMapping
    public Result save(@RequestBody SysRole sysRole) {
        if (sysRole.getStatus() == null) {
            sysRole.setStatus(1);
        }
        return Result.success(sysRoleService.save(sysRole));
    }

    @Operation(summary = "修改角色")
    @SaCheckPermission("system:role:edit")
    @PutMapping("/{id}")
    public Result update(
            @Parameter(description = "角色 id", required = true, example = "1") @PathVariable Long id,
            @RequestBody SysRole sysRole) {
        sysRole.setId(id);
        return Result.success(sysRoleService.updateById(sysRole));
    }

    @Operation(summary = "删除角色")
    @SaCheckPermission("system:role:remove")
    @DeleteMapping("/{id}")
    public Result delete(
            @Parameter(description = "角色 id", required = true, example = "1") @PathVariable Long id) {
        sysRoleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id));
        return Result.success(sysRoleService.removeById(id));
    }

    @Operation(summary = "查询角色拥有的菜单 id")
    @SaCheckPermission("system:role:query")
    @GetMapping("/{id}/menus")
    public Result getMenuIds(
            @Parameter(description = "角色 id", required = true, example = "1") @PathVariable Long id) {
        List<Long> menuIds = sysRoleMenuMapper.selectList(
                        new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id))
                .stream().map(SysRoleMenu::getMenuId).collect(Collectors.toList());
        return Result.success(menuIds);
    }

    @Operation(summary = "给角色分配菜单")
    @SaCheckPermission("system:role:edit")
    @PutMapping("/{id}/menus")
    public Result assignMenus(
            @Parameter(description = "角色 id", required = true, example = "1") @PathVariable Long id,
            @RequestBody List<Long> menuIds) {
        sysRoleMenuMapper.delete(new LambdaQueryWrapper<SysRoleMenu>().eq(SysRoleMenu::getRoleId, id));
        if (menuIds != null) {
            for (Long menuId : menuIds) {
                SysRoleMenu roleMenu = new SysRoleMenu();
                roleMenu.setRoleId(id);
                roleMenu.setMenuId(menuId);
                sysRoleMenuMapper.insert(roleMenu);
            }
        }
        return Result.success();
    }
}
