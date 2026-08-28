package com.example.demo.controller;

import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.example.demo.Entity.Article;
import com.example.demo.Entity.SysUser;
import com.example.demo.common.Result;
import com.example.demo.dto.ProfileDTO;
import com.example.demo.service.ArticleService;
import com.example.demo.service.SysUserService;
import com.example.demo.vo.ArticleVO;
import com.example.demo.vo.UserProfileVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.io.File;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Collectors;

@Tag(name = "个人主页", description = "公开个人主页、资料编辑与头像上传")
@RestController
public class ProfileController {

    @Resource
    private SysUserService sysUserService;

    @Resource
    private ArticleService articleService;

    @Operation(summary = "公开个人主页")
    @GetMapping("/public/profile/{id}")
    public Result profile(@PathVariable Long id) {
        SysUser user = sysUserService.getById(id);
        if (user == null) {
            return Result.error("用户不存在");
        }

        List<Article> articles = articleService.list(
                new LambdaQueryWrapper<Article>()
                        .eq(Article::getAuthorId, id)
                        .eq(Article::getStatus, Article.STATUS_APPROVED)
                        .orderByDesc(Article::getAuditTime)
                        .orderByDesc(Article::getId));

        String authorName = user.getNickname() != null ? user.getNickname() : user.getUsername();
        List<ArticleVO> articleVOs = articles.stream()
                .map(a -> toArticleVO(a, authorName, user.getAvatar()))
                .collect(Collectors.toList());

        Map<String, Object> data = new HashMap<>();
        data.put("userInfo", toProfileVO(user));
        data.put("articles", articleVOs);
        return Result.success(data);
    }

    @Operation(summary = "修改个人资料")
    @PutMapping("/user/profile")
    public Result update(@RequestBody ProfileDTO dto) {
        Long userId = Long.valueOf(StpUtil.getLoginId().toString());
        SysUser user = sysUserService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }
        user.setBio(dto.getBio());
        user.setGithubUrl(dto.getGithubUrl());
        user.setBilibiliUrl(dto.getBilibiliUrl());
        sysUserService.updateById(user);
        return Result.success();
    }

    @Operation(summary = "上传头像")
    @PostMapping("/user/avatar")
    public Result uploadAvatar(@RequestParam("file") MultipartFile file) {
        if (file == null || file.isEmpty()) {
            return Result.error("请选择图片");
        }
        String contentType = file.getContentType();
        if (contentType == null || !contentType.startsWith("image/")) {
            return Result.error("只能上传图片");
        }
        if (file.getSize() > 5 * 1024 * 1024) {
            return Result.error("图片不能超过 5MB");
        }

        Long userId = Long.valueOf(StpUtil.getLoginId().toString());
        SysUser user = sysUserService.getById(userId);
        if (user == null) {
            return Result.error("用户不存在");
        }

        try {
            String original = file.getOriginalFilename();
            String ext = original != null && original.contains(".")
                    ? original.substring(original.lastIndexOf("."))
                    : ".png";
            String filename = UUID.randomUUID().toString().replace("-", "") + ext;

            File dir = new File(System.getProperty("user.dir"), "uploads/avatar");
            if (!dir.exists()) {
                dir.mkdirs();
            }
            File dest = new File(dir, filename);
            file.transferTo(dest);

            String avatar = "/uploads/avatar/" + filename;
            user.setAvatar(avatar);
            sysUserService.updateById(user);
            return Result.success(avatar);
        } catch (Exception e) {
            return Result.error("上传失败");
        }
    }

    private UserProfileVO toProfileVO(SysUser user) {
        UserProfileVO vo = new UserProfileVO();
        vo.setId(user.getId());
        vo.setUsername(user.getUsername());
        vo.setNickname(user.getNickname());
        vo.setBio(user.getBio());
        vo.setGithubUrl(user.getGithubUrl());
        vo.setBilibiliUrl(user.getBilibiliUrl());
        vo.setAvatar(user.getAvatar());
        vo.setCreateTime(user.getCreateTime());
        return vo;
    }

    private ArticleVO toArticleVO(Article article, String authorName, String authorAvatar) {
        ArticleVO vo = new ArticleVO();
        vo.setId(article.getId());
        vo.setTitle(article.getTitle());
        vo.setContent(null);
        vo.setAuthorId(article.getAuthorId());
        vo.setAuthorName(authorName);
        vo.setAuthorAvatar(authorAvatar);
        vo.setStatus(article.getStatus());
        vo.setAuditComment(article.getAuditComment());
        vo.setCreateTime(article.getCreateTime());
        vo.setUpdateTime(article.getUpdateTime());
        vo.setAuditTime(article.getAuditTime());
        return vo;
    }
}
