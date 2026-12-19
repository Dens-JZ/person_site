package cn.djzhwq.site.controller;

import cn.djzhwq.site.common.BizException;
import cn.djzhwq.site.common.PageResult;
import cn.djzhwq.site.common.R;
import cn.djzhwq.site.entity.Article;
import cn.djzhwq.site.mapper.ArticleMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import lombok.Data;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

/**
 * 文章公开接口
 */
@RestController
@RequestMapping("/api/v1/articles")
public class ArticleController {

    private static final long MAX_PAGE_SIZE = 50;

    private final ArticleMapper articleMapper;

    public ArticleController(ArticleMapper articleMapper) {
        this.articleMapper = articleMapper;
    }

    @GetMapping
    public R<PageResult<ArticleListItem>> page(@RequestParam(defaultValue = "1") long page,
                                               @RequestParam(defaultValue = "10") long size,
                                               @RequestParam(required = false) String category,
                                               @RequestParam(required = false) String keyword) {
        long safePage = Math.max(1, page);
        long safeSize = Math.min(MAX_PAGE_SIZE, Math.max(1, size));
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<Article>()
                .select(Article::getId, Article::getTitle, Article::getSummary, Article::getCategory,
                        Article::getTags, Article::getCover, Article::getViewCount, Article::getPinned,
                        Article::getPublishDate, Article::getUpdatedAt)
                .eq(Article::getStatus, "published")
                .eq(category != null && !category.isBlank() && !"全部".equals(category), Article::getCategory, category)
                .and(keyword != null && !keyword.isBlank(),
                        w -> w.like(Article::getTitle, keyword)
                                .or().like(Article::getSummary, keyword)
                                .or().like(Article::getTags, keyword))
                .orderByDesc(Article::getPinned)
                .orderByDesc(Article::getPublishDate)
                .orderByDesc(Article::getId);
        Page<Article> result = articleMapper.selectPage(new Page<>(safePage, safeSize), wrapper);
        List<ArticleListItem> list = result.getRecords().stream().map(ArticleListItem::from).toList();
        return R.ok(new PageResult<>(list, result.getTotal(), safePage, safeSize));
    }

    /** 前台分类筛选：所有已发布文章分类 */
    @GetMapping("/categories")
    public R<List<String>> categories() {
        List<Article> list = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .select(Article::getCategory)
                .eq(Article::getStatus, "published")
                .isNotNull(Article::getCategory)
                .ne(Article::getCategory, ""));
        return R.ok(list.stream()
                .map(Article::getCategory)
                .distinct()
                .sorted()
                .toList());
    }

    @GetMapping("/all")
    public R<List<Article>> all() {
        // 兼容旧接口；前台列表已改为分页接口，不再依赖全量正文
        List<Article> list = articleMapper.selectList(new LambdaQueryWrapper<Article>()
                .eq(Article::getStatus, "published")
                .orderByDesc(Article::getPinned)
                .orderByDesc(Article::getPublishDate)
                .orderByDesc(Article::getId));
        return R.ok(list);
    }

    @GetMapping("/{id}")
    public R<Article> detail(@PathVariable String id) {
        Article article = articleMapper.selectById(id);
        if (article == null || !"published".equals(article.getStatus())) {
            throw new BizException("文章不存在或未发布");
        }
        // 阅读量 +1
        articleMapper.update(null, new LambdaUpdateWrapper<Article>()
                .eq(Article::getId, id)
                .setSql("view_count = view_count + 1"));
        article.setViewCount(article.getViewCount() + 1);
        return R.ok(article);
    }

    /** 列表项：不含 Markdown 正文，避免列表接口传输大字段 */
    @Data
    public static class ArticleListItem {
        private String id;
        private String title;
        private String summary;
        private String category;
        private List<String> tags;
        private String cover;
        private Integer viewCount;
        private Boolean pinned;
        private LocalDate publishDate;
        private LocalDateTime updatedAt;
        private LocalDateTime createdAt;

        public static ArticleListItem from(Article article) {
            ArticleListItem item = new ArticleListItem();
            item.setId(article.getId());
            item.setTitle(article.getTitle());
            item.setSummary(article.getSummary());
            item.setCategory(article.getCategory());
            item.setTags(article.getTags());
            item.setCover(article.getCover());
            item.setViewCount(article.getViewCount());
            item.setPinned(Boolean.TRUE.equals(article.getPinned()));
            item.setPublishDate(article.getPublishDate());
            item.setUpdatedAt(article.getUpdatedAt());
            item.setCreatedAt(article.getCreatedAt());
            return item;
        }
    }
}
