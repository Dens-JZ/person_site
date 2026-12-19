package cn.djzhwq.site.controller;

import cn.djzhwq.site.common.BizException;
import cn.djzhwq.site.common.R;
import cn.djzhwq.site.entity.Article;
import cn.djzhwq.site.mapper.ArticleMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.conditions.update.LambdaUpdateWrapper;
import lombok.Data;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端：文章管理
 */
@RestController
@RequestMapping("/api/admin/articles")
public class AdminArticleController {

    private final ArticleMapper articleMapper;

    public AdminArticleController(ArticleMapper articleMapper) {
        this.articleMapper = articleMapper;
    }

    @GetMapping
    public R<List<Article>> list(@RequestParam(required = false) String keyword,
                                 @RequestParam(required = false) String category) {
        LambdaQueryWrapper<Article> wrapper = new LambdaQueryWrapper<Article>()
                .and(keyword != null && !keyword.isBlank(), w -> w.like(Article::getTitle, keyword))
                .eq(category != null && !category.isBlank(), Article::getCategory, category)
                .orderByDesc(Article::getPinned)
                .orderByDesc(Article::getPublishDate)
                .orderByDesc(Article::getId);
        return R.ok(articleMapper.selectList(wrapper));
    }

    @PostMapping
    public R<Void> create(@RequestBody Article article) {
        checkContent(article);
        article.setIsDeleted(0);
        article.setPinned(false);
        article.setCreatedAt(null);
        article.setUpdatedAt(null);
        articleMapper.insert(article);
        return R.ok();
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable String id, @RequestBody Article article) {
        if (articleMapper.selectById(id) == null) {
            throw new BizException("文章不存在");
        }
        article.setId(id);
        checkContent(article);
        // 时间戳由后端控制；置顶走独立接口，避免普通保存误改置顶状态
        article.setCreatedAt(null);
        article.setUpdatedAt(null);
        article.setPinned(null);
        articleMapper.updateById(article);
        return R.ok();
    }

    /** 置顶 / 取消置顶：只允许一篇，且不改变文章更新时间 */
    @PutMapping("/{id}/pin")
    @Transactional
    public R<Void> pin(@PathVariable String id, @RequestBody PinReq req) {
        if (articleMapper.selectById(id) == null) {
            throw new BizException("文章不存在");
        }
        boolean pinned = Boolean.TRUE.equals(req.getPinned());
        if (pinned) {
            articleMapper.update(null, new LambdaUpdateWrapper<Article>()
                    .set(Article::getPinned, false));
        }
        articleMapper.update(null, new LambdaUpdateWrapper<Article>()
                .eq(Article::getId, id)
                .set(Article::getPinned, pinned));
        return R.ok();
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable String id) {
        articleMapper.deleteById(id);
        return R.ok();
    }

    @Data
    public static class PinReq {
        private Boolean pinned;
    }

    private void checkContent(Article article) {
        if (article.getTitle() == null || article.getTitle().isBlank()) {
            throw new BizException("标题不能为空");
        }
        if (article.getStatus() == null || article.getStatus().isBlank()) {
            article.setStatus("published");
        }
    }
}
