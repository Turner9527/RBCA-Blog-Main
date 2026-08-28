package com.example.demo.controller;

import cn.dev33.satoken.annotation.SaCheckPermission;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.Entity.SysUser;
import com.example.demo.Entity.SysUserRole;
import com.example.demo.common.Result;
import com.example.demo.mapper.SysRoleMapper;
import com.example.demo.mapper.SysUserRoleMapper;
import com.example.demo.service.SysUserService;
import com.example.demo.vo.SysUserVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Map;

import com.example.demo.Entity.SysRole;
import com.example.demo.mapper.SysRoleMapper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Tag(name = "用户管理", description = "系统用户的增删改查与角色分配")
@RestController
@RequestMapping("/system/user")
public class SysUserController {

    @Resource
    private SysUserService sysUserService;

    @Resource
    private SysUserRoleMapper sysUserRoleMapper;

    @Resource
    private BCryptPasswordEncoder passwordEncoder;

    @Resource
    private SysRoleMapper sysRoleMapper;

    @Operation(summary = "分页查询用户", description = "支持按用户名模糊查询")
    @SaCheckPermission("system:user:list")
    @GetMapping("/page")
    public Result page(
            @RequestParam(defaultValue = "1") Integer pageNum,
            @RequestParam(defaultValue = "10") Integer pageSize,
            @RequestParam(defaultValue = "") String username) {

        LambdaQueryWrapper<SysUser> wrapper = new LambdaQueryWrapper<>();
        if (username != null && !username.isEmpty()) {
            wrapper.like(SysUser::getUsername, username);
        }
        wrapper.orderByDesc(SysUser::getId);

        Page<SysUser> page = sysUserService.page(new Page<>(pageNum, pageSize), wrapper);
        List<SysUserVO> voList = page.getRecords().stream()
                .map(this::toVO)
                .collect(Collectors.toList());

        // 批量查询这些用户的角色
        if (!voList.isEmpty()) {
            List<Long> userIds = voList.stream()
                    .map(SysUserVO::getId)
                    .collect(Collectors.toList());

            List<SysUserRole> userRoles = sysUserRoleMapper.selectList(
                    new LambdaQueryWrapper<SysUserRole>().in(SysUserRole::getUserId, userIds));

            List<Long> roleIds = userRoles.stream()
                    .map(SysUserRole::getRoleId)
                    .distinct()
                    .collect(Collectors.toList());

            Map<Long, String> roleNameMap = new HashMap<>();
            if (!roleIds.isEmpty()) {
                roleNameMap = sysRoleMapper.selectBatchIds(roleIds).stream()
                        .collect(Collectors.toMap(SysRole::getId, SysRole::getRoleName));
            }

            Map<Long, List<String>> userRoleNamesMap = new HashMap<>();
            for (SysUserRole ur : userRoles) {
                String roleName = roleNameMap.get(ur.getRoleId());
                if (roleName != null) {
                    userRoleNamesMap
                            .computeIfAbsent(ur.getUserId(), k -> new ArrayList<>())
                            .add(roleName);
                }
            }

            for (SysUserVO vo : voList) {
                vo.setRoleNames(userRoleNamesMap.getOrDefault(vo.getId(), new ArrayList<>()));
            }
        }

        Page<SysUserVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(voList);
        return Result.success(voPage);
    }

    @Operation(summary = "根据 id 查询用户")
    @SaCheckPermission("system:user:query")
    @GetMapping("/{id}")
    public Result getById(
            @Parameter(description = "用户 id", required = true, example = "1") @PathVariable Long id) {
        SysUser user = sysUserService.getById(id);
        return Result.success(user == null ? null : toVO(user));
    }

    @Operation(summary = "新增用户")
    @SaCheckPermission("system:user:add")
    @PostMapping
    public Result save(@RequestBody SysUser sysUser) {
        sysUser.setId(null);
        if (sysUser.getStatus() == null) {
            sysUser.setStatus(1);
        }
        sysUser.setPassword(passwordEncoder.encode(sysUser.getPassword()));
        return Result.success(sysUserService.save(sysUser));
    }

    @Operation(summary = "修改用户")
    @SaCheckPermission("system:user:edit")
    @PutMapping("/{id}")
    public Result update(
            @Parameter(description = "用户 id", required = true, example = "1") @PathVariable Long id,
            @RequestBody SysUser sysUser) {
        sysUser.setId(id);
        // 密码为空表示不修改密码
        if (sysUser.getPassword() == null || sysUser.getPassword().isEmpty()) {
            sysUser.setPassword(null);
        } else {
            sysUser.setPassword(passwordEncoder.encode(sysUser.getPassword()));
        }
        return Result.success(sysUserService.updateById(sysUser));
    }

    @Operation(summary = "删除用户")
    @SaCheckPermission("system:user:remove")
    @DeleteMapping("/{id}")
    public Result delete(
            @Parameter(description = "用户 id", required = true, example = "1") @PathVariable Long id) {
        sysUserRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        return Result.success(sysUserService.removeById(id));
    }

    @Operation(summary = "查询用户拥有的角色 id")
    @SaCheckPermission("system:user:query")
    @GetMapping("/{id}/roles")
    public Result getRoleIds(
            @Parameter(description = "用户 id", required = true, example = "1") @PathVariable Long id) {
        List<Long> roleIds = sysUserRoleMapper.selectList(
                        new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id))
                .stream().map(SysUserRole::getRoleId).collect(Collectors.toList());
        return Result.success(roleIds);
    }

    @Operation(summary = "给用户分配角色")
    @SaCheckPermission("system:user:edit")
    @PutMapping("/{id}/roles")
    public Result assignRoles(
            @Parameter(description = "用户 id", required = true, example = "1") @PathVariable Long id,
            @RequestBody List<Long> roleIds) {
        sysUserRoleMapper.delete(new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, id));
        if (roleIds != null) {
            for (Long roleId : roleIds) {
                SysUserRole userRole = new SysUserRole();
                userRole.setUserId(id);
                userRole.setRoleId(roleId);
                sysUserRoleMapper.insert(userRole);
            }
        }
        return Result.success();
    }

    private SysUserVO toVO(SysUser user) {
        SysUserVO vo = new SysUserVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setStatus(user.getStatus());
        vo.setCreateTime(user.getCreateTime());
        vo.setUpdateTime(user.getUpdateTime());
        return vo;
    }
}
