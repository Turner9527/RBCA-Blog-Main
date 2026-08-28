package com.example.demo.controller;

import cn.dev33.satoken.annotation.SaCheckRole;
import cn.dev33.satoken.stp.StpUtil;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.demo.Entity.Article;
import com.example.demo.Entity.SysUser;
import com.example.demo.common.Result;
import com.example.demo.dto.AuditDTO;
import com.example.demo.service.ArticleService;
import com.example.demo.service.MarkdownService;
import com.example.demo.service.SysUserService;
import com.example.demo.vo.ArticleVO;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

@Tag(name = "文章管理", description = "文章发布、查询、审核")
@RestController
public class ArticleController {

    @Resource
    private ArticleService articleService;

    @Resource
    private SysUserService sysUserService;

    @Resource
    private MarkdownService markdownService;

    @Operation(summary = "已通过文章列表")
    @GetMapping("/public/article")
    public Result publicList(@RequestParam(defaultValue = "1") Integer pageNum,
                             @RequestParam(defaultValue = "10") Integer pageSize) {
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Article::getStatus, Article.STATUS_APPROVED)
                .orderByDesc(Article::getAuditTime)
                .orderByDesc(Article::getId);
        Page<Article> page = articleService.page(new Page<>(pageNum, pageSize), wrapper);
        Page<ArticleVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(toVOList(page.getRecords()));
        return Result.success(voPage);
    }

    @Operation(summary = "已通过文章详情")
    @GetMapping("/public/article/{id}")
    public Result publicDetail(@PathVariable Long id) {
        Article article = articleService.getById(id);
        if (article == null || !Article.STATUS_APPROVED.equals(article.getStatus())) {
            return Result.error("文章不存在或未通过审核");
        }
        return Result.success(toVO(article));
    }

    @Operation(summary = "获取自己文章的原始内容")
    @GetMapping("/article/{id}")
    public Result getById(@PathVariable Long id) {
        Long userId = Long.valueOf(StpUtil.getLoginId().toString());
        Article db = articleService.getById(id);
        if (db == null) return Result.error("文章不存在");
        if (!db.getAuthorId().equals(userId)) return Result.error("只能查看自己的文章");
        return Result.success(db);
    }

    @Operation(summary = "Markdown 预览")
    @PostMapping("/article/preview")
    public Result preview(@RequestBody Map<String, String> body) {
        return Result.success(markdownService.render(body.get("content")));
    }

    @Operation(summary = "发布文章")
    @PostMapping("/article")
    public Result publish(@RequestBody Article article) {
        if (article.getTitle() == null || article.getTitle().isEmpty()
                || article.getContent() == null || article.getContent().isEmpty()) {
            return Result.error("标题和正文不能为空");
        }
        Long userId = Long.valueOf(StpUtil.getLoginId().toString());
        article.setId(null);
        article.setAuthorId(userId);
        article.setStatus(Article.STATUS_PENDING);
        article.setAuditComment(null);
        article.setAuditTime(null);
        articleService.save(article);
        return Result.success();
    }

    @Operation(summary = "我的文章列表")
    @GetMapping("/article/my")
    public Result myList(@RequestParam(defaultValue = "1") Integer pageNum,
                         @RequestParam(defaultValue = "10") Integer pageSize) {
        Long userId = Long.valueOf(StpUtil.getLoginId().toString());
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<>();
        wrapper.eq(Article::getAuthorId, userId).orderByDesc(Article::getId);
        Page<Article> page = articleService.page(new Page<>(pageNum, pageSize), wrapper);
        Page<ArticleVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(toVOList(page.getRecords()));
        return Result.success(voPage);
    }

    @Operation(summary = "编辑文章")
    @PutMapping("/article/{id}")
    public Result update(@PathVariable Long id, @RequestBody Article article) {
        Long userId = Long.valueOf(StpUtil.getLoginId().toString());
        Article db = articleService.getById(id);
        if (db == null) return Result.error("文章不存在");
        if (!db.getAuthorId().equals(userId)) return Result.error("只能编辑自己的文章");
        if (!Article.STATUS_REJECTED.equals(db.getStatus())) return Result.error("只有被驳回的文章才能编辑");
        if (article.getTitle() == null || article.getTitle().isEmpty()
                || article.getContent() == null || article.getContent().isEmpty()) {
            return Result.error("标题和正文不能为空");
        }
        db.setTitle(article.getTitle());
        db.setContent(article.getContent());
        db.setStatus(Article.STATUS_PENDING);
        db.setAuditComment(null);
        db.setAuditTime(null);
        articleService.updateById(db);
        return Result.success();
    }

    @Operation(summary = "删除文章")
    @DeleteMapping("/article/{id}")
    public Result delete(@PathVariable Long id) {
        Long userId = Long.valueOf(StpUtil.getLoginId().toString());
        Article db = articleService.getById(id);
        if (db == null) return Result.error("文章不存在");
        boolean isAdmin = StpUtil.hasRole("admin");
        if (!db.getAuthorId().equals(userId) && !isAdmin) {
            return Result.error("只能删除自己的文章");
        }
        articleService.removeById(id);
        return Result.success();
    }

    @Operation(summary = "审核列表")
    @SaCheckRole("admin")
    @GetMapping("/article/audit")
    public Result auditList(@RequestParam(defaultValue = "1") Integer pageNum,
                            @RequestParam(defaultValue = "10") Integer pageSize,
                            @RequestParam(defaultValue = "") String status) {
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<>();
        if (status != null && !status.isEmpty()) {
            wrapper.eq(Article::getStatus, status);
        }
        wrapper.orderByAsc(Article::getCreateTime).orderByAsc(Article::getId);
        Page<Article> page = articleService.page(new Page<>(pageNum, pageSize), wrapper);
        Page<ArticleVO> voPage = new Page<>(page.getCurrent(), page.getSize(), page.getTotal());
        voPage.setRecords(toVOList(page.getRecords()));
        return Result.success(voPage);
    }

    @Operation(summary = "审核文章")
    @SaCheckRole("admin")
    @PutMapping("/article/{id}/audit")
    public Result audit(@PathVariable Long id, @RequestBody AuditDTO dto) {
        Article db = articleService.getById(id);
        if (db == null) return Result.error("文章不存在");
        if (dto.getApproved() == null) return Result.error("请指定审核结果");
        if (Boolean.TRUE.equals(dto.getApproved())) {
            db.setStatus(Article.STATUS_APPROVED);
            db.setAuditComment(dto.getComment());
        } else {
            db.setStatus(Article.STATUS_REJECTED);
            db.setAuditComment(dto.getComment() == null || dto.getComment().isEmpty() ? "未通过" : dto.getComment());
        }
        db.setAuditTime(LocalDateTime.now());
        articleService.updateById(db);
        return Result.success();
    }

    private List<ArticleVO> toVOList(List<Article> articles) {
        if (articles == null || articles.isEmpty()) return new ArrayList<>();
        List<Long> authorIds = articles.stream().map(Article::getAuthorId).distinct().collect(Collectors.toList());
        List<SysUser> authors = sysUserService.listByIds(authorIds);
        Map<Long, String> nameMap = authors.stream()
                .collect(Collectors.toMap(SysUser::getId, u -> u.getNickname() != null ? u.getNickname() : u.getUsername()));
        Map<Long, String> avatarMap = new HashMap<>();
        for (SysUser author : authors) {
            avatarMap.put(author.getId(), author.getAvatar());
        }
        return articles.stream().map(a -> toVO(a, nameMap, avatarMap)).collect(Collectors.toList());
    }

    private ArticleVO toVO(Article article) {
        return toVO(article, null, null);
    }

    private ArticleVO toVO(Article article, Map<Long, String> nameMap, Map<Long, String> avatarMap) {
        ArticleVO vo = new ArticleVO();
        vo.setId(article.getId());
        vo.setTitle(article.getTitle());
        vo.setContent(article.getContent());
        vo.setContentHtml(markdownService.render(article.getContent()));
        vo.setAuthorId(article.getAuthorId());
        vo.setStatus(article.getStatus());
        vo.setAuditComment(article.getAuditComment());
        vo.setCreateTime(article.getCreateTime());
        vo.setUpdateTime(article.getUpdateTime());
        vo.setAuditTime(article.getAuditTime());
        if (nameMap != null && avatarMap != null) {
            vo.setAuthorName(nameMap.get(article.getAuthorId()));
            vo.setAuthorAvatar(avatarMap.get(article.getAuthorId()));
        } else if (article.getAuthorId() != null) {
            SysUser author = sysUserService.getById(article.getAuthorId());
            if (author != null) {
                vo.setAuthorName(author.getNickname() != null ? author.getNickname() : author.getUsername());
                vo.setAuthorAvatar(author.getAvatar());
            }
        }
        return vo;
    }
}
