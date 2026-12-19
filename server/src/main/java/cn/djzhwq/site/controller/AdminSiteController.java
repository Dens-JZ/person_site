package cn.djzhwq.site.controller;

import cn.djzhwq.site.common.R;
import cn.djzhwq.site.entity.SiteConfig;
import cn.djzhwq.site.entity.Skill;
import cn.djzhwq.site.mapper.SiteConfigMapper;
import cn.djzhwq.site.mapper.SkillMapper;
import cn.djzhwq.site.service.FooterLinksService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.Data;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 管理端：站点配置 / 技能管理
 */
@RestController
@RequestMapping("/api/admin")
public class AdminSiteController {

    private final SiteConfigMapper configMapper;
    private final SkillMapper skillMapper;
    private final FooterLinksService footerLinksService;

    public AdminSiteController(SiteConfigMapper configMapper, SkillMapper skillMapper,
                               FooterLinksService footerLinksService) {
        this.configMapper = configMapper;
        this.skillMapper = skillMapper;
        this.footerLinksService = footerLinksService;
    }

    @GetMapping("/site/config")
    public R<Map<String, String>> config() {
        Map<String, String> kv = new java.util.LinkedHashMap<>();
        configMapper.selectList(null).forEach(c -> kv.put(c.getConfigKey(), c.getConfigValue()));
        return R.ok(kv);
    }

    @PutMapping("/site/config")
    @Transactional
    public R<Void> saveConfig(@RequestBody Map<String, String> kv) {
        kv.forEach((k, v) -> {
            if (configMapper.selectById(k) == null) {
                SiteConfig config = new SiteConfig();
                config.setConfigKey(k);
                config.setConfigValue(v);
                configMapper.insert(config);
            } else {
                SiteConfig config = new SiteConfig();
                config.setConfigKey(k);
                config.setConfigValue(v);
                configMapper.updateById(config);
            }
        });
        return R.ok();
    }

    /** 页脚链接：分组 + 链接整体读取/保存 */
    @GetMapping("/site/footer-links")
    public R<List<FooterLinksService.FooterLinkGroup>> footerLinks() {
        return R.ok(footerLinksService.get());
    }

    @PutMapping("/site/footer-links")
    public R<List<FooterLinksService.FooterLinkGroup>> saveFooterLinks(
            @RequestBody List<FooterLinksService.FooterLinkGroup> groups) {
        return R.ok(footerLinksService.save(groups));
    }

    /** 技能整体保存（全量替换） */
    @PutMapping("/skills")
    @Transactional
    public R<Void> saveSkills(@RequestBody List<SkillGroupReq> groups) {
        skillMapper.delete(null);
        long groupSort = 0;
        for (SkillGroupReq group : groups) {
            groupSort++;
            long itemSort = 0;
            for (String item : group.getItems()) {
                Skill skill = new Skill();
                skill.setId("skill-" + groupSort + "-" + (++itemSort));
                skill.setGroupName(group.getName());
                skill.setItem(item);
                skill.setSortOrder((int) itemSort);
                skillMapper.insert(skill);
            }
        }
        return R.ok();
    }

    @Data
    public static class SkillGroupReq {
        private String name;
        private List<String> items;
    }
}
