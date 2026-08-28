package com.example.demo.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.example.demo.Entity.SysMenu;

import java.util.List;

public interface SysMenuService extends IService<SysMenu> {

    /**
     * 查询指定用户拥有的菜单树（只包含目录和菜单，不包含按钮）
     */
    List<SysMenu> listMenuTreeByUserId(Long userId);
}
