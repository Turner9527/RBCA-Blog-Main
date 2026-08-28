package com.example.demo.controller;

import cn.dev33.satoken.stp.SaTokenInfo;
import cn.dev33.satoken.stp.StpUtil;
import com.example.demo.Entity.SysUser;
import com.example.demo.common.Result;
import com.example.demo.dto.LoginDTO;
import com.example.demo.service.SysMenuService;
import com.example.demo.service.SysUserService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@Tag(name = "认证管理", description = "登录、退出、查询登录状态、用户信息与菜单")
@RestController
@RequestMapping("/auth")
public class AuthController {

    @Resource
    private SysUserService sysUserService;

    @Resource
    private SysMenuService sysMenuService;

    @Resource
    private BCryptPasswordEncoder passwordEncoder;

    @Operation(summary = "登录", description = "根据用户名和密码登录，成功后返回 Sa-Token 会话信息")
    @PostMapping("/login")
    public Result login(@RequestBody LoginDTO loginDTO) {
        SysUser user = sysUserService.lambdaQuery()
                .eq(SysUser::getUsername, loginDTO.getUsername())
                .one();

        if (user == null || !passwordEncoder.matches(loginDTO.getPassword(), user.getPassword())) {
            return Result.error("用户名或密码错误");
        }

        if (user.getStatus() == null || user.getStatus() != 1) {
            return Result.error("账号已被禁用");
        }

        StpUtil.login(user.getId());
        SaTokenInfo tokenInfo = StpUtil.getTokenInfo();
        return Result.success(tokenInfo);
    }

    @Operation(summary = "查询登录状态")
    @GetMapping("/isLogin")
    public Result isLogin() {
        return Result.success("当前会话是否登录：" + StpUtil.isLogin());
    }

    @Operation(summary = "查询当前用户信息与权限")
    @GetMapping("/info")
    public Result info() {
        Object loginId = StpUtil.getLoginId();
        SysUser user = sysUserService.getById(Long.valueOf(loginId.toString()));

        Map<String, Object> userInfo = new HashMap<>();
        if (user != null) {
            userInfo.put("id", user.getId());
            userInfo.put("username", user.getUsername());
            userInfo.put("nickname", user.getNickname());
            userInfo.put("avatar", user.getAvatar());
        }

        Map<String, Object> data = new HashMap<>();
        data.put("userInfo", userInfo);
        data.put("permissions", StpUtil.getPermissionList());
        data.put("roles", StpUtil.getRoleList());
        return Result.success(data);
    }

    @Operation(summary = "查询当前用户的菜单树", description = "用于前端动态生成侧边栏菜单")
    @GetMapping("/menus")
    public Result menus() {
        Long userId = Long.valueOf(StpUtil.getLoginId().toString());
        return Result.success(sysMenuService.listMenuTreeByUserId(userId));
    }

    @Operation(summary = "退出登录")
    @PostMapping("/logout")
    public Result logout() {
        StpUtil.logout();
        return Result.success();
    }
}
