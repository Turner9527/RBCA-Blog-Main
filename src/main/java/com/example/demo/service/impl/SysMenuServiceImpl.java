package com.example.demo.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.example.demo.Entity.SysMenu;
import com.example.demo.Entity.SysRoleMenu;
import com.example.demo.Entity.SysUserRole;
import com.example.demo.mapper.SysMenuMapper;
import com.example.demo.mapper.SysRoleMenuMapper;
import com.example.demo.mapper.SysUserRoleMapper;
import com.example.demo.service.SysMenuService;
import jakarta.annotation.Resource;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.stream.Collectors;

@Service
public class SysMenuServiceImpl extends ServiceImpl<SysMenuMapper, SysMenu> implements SysMenuService {

    @Resource
    private SysUserRoleMapper sysUserRoleMapper;

    @Resource
    private SysRoleMenuMapper sysRoleMenuMapper;

    @Resource
    private SysMenuMapper sysMenuMapper;

    @Override
    public List<SysMenu> listMenuTreeByUserId(Long userId) {
        List<SysMenu> menus = listMenusByUserId(userId);
        return buildTree(menus, 0L);
    }

    private List<SysMenu> listMenusByUserId(Long userId) {
        // 1、用户拥有的角色
        List<SysUserRole> userRoles = sysUserRoleMapper.selectList(
                new LambdaQueryWrapper<SysUserRole>().eq(SysUserRole::getUserId, userId));
        if (userRoles.isEmpty()) {
            return new ArrayList<>();
        }

        // 2、角色拥有的菜单
        List<Long> roleIds = userRoles.stream().map(SysUserRole::getRoleId).collect(Collectors.toList());
        List<SysRoleMenu> roleMenus = sysRoleMenuMapper.selectList(
                new LambdaQueryWrapper<SysRoleMenu>().in(SysRoleMenu::getRoleId, roleIds));
        if (roleMenus.isEmpty()) {
            return new ArrayList<>();
        }

        // 3、菜单数据，只保留目录(M)和菜单(C)，按钮(F)不出现在侧边栏
        List<Long> menuIds = roleMenus.stream().map(SysRoleMenu::getMenuId).distinct().collect(Collectors.toList());
        return sysMenuMapper.selectBatchIds(menuIds).stream()
                .filter(m -> m.getStatus() != null && m.getStatus() == 1)
                .filter(m -> "M".equals(m.getMenuType()) || "C".equals(m.getMenuType()))
                .sorted(Comparator.comparing(SysMenu::getSortOrder, Comparator.nullsLast(Integer::compareTo))
                        .thenComparing(SysMenu::getId))
                .collect(Collectors.toList());
    }

    private List<SysMenu> buildTree(List<SysMenu> menus, Long parentId) {
        List<SysMenu> tree = new ArrayList<>();
        for (SysMenu menu : menus) {
            if (parentId.equals(menu.getParentId())) {
                menu.setChildren(buildTree(menus, menu.getId()));
                tree.add(menu);
            }
        }
        return tree;
    }
}
