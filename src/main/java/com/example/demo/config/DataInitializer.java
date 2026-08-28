package com.example.demo.config;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.demo.Entity.SysMenu;
import com.example.demo.Entity.SysRole;
import com.example.demo.Entity.SysRoleMenu;
import com.example.demo.Entity.SysUser;
import com.example.demo.Entity.SysUserRole;
import com.example.demo.mapper.SysRoleMenuMapper;
import com.example.demo.mapper.SysUserRoleMapper;
import com.example.demo.service.SysMenuService;
import com.example.demo.service.SysRoleService;
import com.example.demo.service.SysUserService;
import jakarta.annotation.Resource;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;

@Slf4j
@Component
public class DataInitializer implements CommandLineRunner {

    @Resource
    private SysUserService sysUserService;

    @Resource
    private SysRoleService sysRoleService;

    @Resource
    private SysMenuService sysMenuService;

    @Resource
    private SysUserRoleMapper sysUserRoleMapper;

    @Resource
    private SysRoleMenuMapper sysRoleMenuMapper;

    @Resource
    private BCryptPasswordEncoder passwordEncoder;

    @Override
    public void run(String... args) {
        // 1、初始化用户
        Long adminUserId = createUserIfAbsent("admin", "123456", "管理员");
        Long zhangUserId = createUserIfAbsent("zhang", "123456", "张三");
        // guest 只创建用户、不分配角色，用来测试无权限场景
        createUserIfAbsent("guest", "123456", "访客");

        // 2、初始化角色
        SysRole adminRole = createRoleIfAbsent("admin", "超级管理员", 1);
        createRoleIfAbsent("common", "普通用户", 2);

        // 3、初始化菜单：系统管理 -> 角色管理 / 菜单管理
        SysMenu systemMenu = createMenuIfAbsent(0L, "系统管理", "M", "/system", null, null, "system", 1);

        SysMenu roleMenu = createMenuIfAbsent(systemMenu.getId(), "角色管理", "C", "role", "system/role/index", "system:role:list", null, 1);
        createMenuIfAbsent(roleMenu.getId(), "角色查询", "F", null, null, "system:role:query", null, 1);
        createMenuIfAbsent(roleMenu.getId(), "角色新增", "F", null, null, "system:role:add", null, 2);
        createMenuIfAbsent(roleMenu.getId(), "角色修改", "F", null, null, "system:role:edit", null, 3);
        createMenuIfAbsent(roleMenu.getId(), "角色删除", "F", null, null, "system:role:remove", null, 4);

        SysMenu menuMenu = createMenuIfAbsent(systemMenu.getId(), "菜单管理", "C", "menu", "system/menu/index", "system:menu:list", null, 2);
        createMenuIfAbsent(menuMenu.getId(), "菜单查询", "F", null, null, "system:menu:query", null, 1);
        createMenuIfAbsent(menuMenu.getId(), "菜单新增", "F", null, null, "system:menu:add", null, 2);
        createMenuIfAbsent(menuMenu.getId(), "菜单修改", "F", null, null, "system:menu:edit", null, 3);
        createMenuIfAbsent(menuMenu.getId(), "菜单删除", "F", null, null, "system:menu:remove", null, 4);

        SysMenu userMenu = createMenuIfAbsent(systemMenu.getId(), "用户管理", "C", "user", "system/user/index", "system:user:list", null, 3);
        createMenuIfAbsent(userMenu.getId(), "用户查询", "F", null, null, "system:user:query", null, 1);
        createMenuIfAbsent(userMenu.getId(), "用户新增", "F", null, null, "system:user:add", null, 2);
        createMenuIfAbsent(userMenu.getId(), "用户修改", "F", null, null, "system:user:edit", null, 3);
        createMenuIfAbsent(userMenu.getId(), "用户删除", "F", null, null, "system:user:remove", null, 4);

        // 4、把全部菜单分配给 admin 角色
        List<SysMenu> allMenus = sysMenuService.list();
        for (SysMenu menu : allMenus) {
            createRoleMenuIfAbsent(adminRole.getId(), menu.getId());
        }

        // 5、给 admin / zhang 分配 admin 角色
        createUserRoleIfAbsent(adminUserId, adminRole.getId());
        createUserRoleIfAbsent(zhangUserId, adminRole.getId());

        log.info("RBAC 初始化完成");
    }

    private Long createUserIfAbsent(String username, String rawPassword, String nickname) {
        SysUser exists = sysUserService.lambdaQuery()
                .eq(SysUser::getUsername, username)
                .one();
        if (exists != null) {
            return exists.getId();
        }
        SysUser user = new SysUser();
        user.setUsername(username);
        user.setPassword(passwordEncoder.encode(rawPassword));
        user.setNickname(nickname);
        user.setStatus(1);
        sysUserService.save(user);
        log.info("初始化用户成功：{}", username);
        return user.getId();
    }

    private SysRole createRoleIfAbsent(String roleKey, String roleName, int sortOrder) {
        SysRole exists = sysRoleService.lambdaQuery()
                .eq(SysRole::getRoleKey, roleKey)
                .one();
        if (exists != null) {
            return exists;
        }
        SysRole role = new SysRole();
        role.setRoleKey(roleKey);
        role.setRoleName(roleName);
        role.setSortOrder(sortOrder);
        role.setStatus(1);
        sysRoleService.save(role);
        log.info("初始化角色成功：{}", roleKey);
        return role;
    }

    private SysMenu createMenuIfAbsent(Long parentId, String menuName, String menuType,
                                       String path, String component, String perms,
                                       String icon, int sortOrder) {
        SysMenu exists = sysMenuService.lambdaQuery()
                .eq(SysMenu::getParentId, parentId)
                .eq(SysMenu::getMenuName, menuName)
                .one();
        if (exists != null) {
            return exists;
        }
        SysMenu menu = new SysMenu();
        menu.setParentId(parentId);
        menu.setMenuName(menuName);
        menu.setMenuType(menuType);
        menu.setPath(path);
        menu.setComponent(component);
        menu.setPerms(perms);
        menu.setIcon(icon);
        menu.setSortOrder(sortOrder);
        menu.setStatus(1);
        sysMenuService.save(menu);
        return menu;
    }

    private void createUserRoleIfAbsent(Long userId, Long roleId) {
        Long count = sysUserRoleMapper.selectCount(new LambdaQueryWrapper<SysUserRole>()
                .eq(SysUserRole::getUserId, userId)
                .eq(SysUserRole::getRoleId, roleId));
        if (count == null || count == 0) {
            SysUserRole userRole = new SysUserRole();
            userRole.setUserId(userId);
            userRole.setRoleId(roleId);
            sysUserRoleMapper.insert(userRole);
        }
    }

    private void createRoleMenuIfAbsent(Long roleId, Long menuId) {
        Long count = sysRoleMenuMapper.selectCount(new LambdaQueryWrapper<SysRoleMenu>()
                .eq(SysRoleMenu::getRoleId, roleId)
                .eq(SysRoleMenu::getMenuId, menuId));
        if (count == null || count == 0) {
            SysRoleMenu roleMenu = new SysRoleMenu();
            roleMenu.setRoleId(roleId);
            roleMenu.setMenuId(menuId);
            sysRoleMenuMapper.insert(roleMenu);
        }
    }
}
