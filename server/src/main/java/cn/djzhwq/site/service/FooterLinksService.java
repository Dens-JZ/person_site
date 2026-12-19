package cn.djzhwq.site.service;

import cn.djzhwq.site.common.BizException;
import cn.djzhwq.site.entity.SiteConfig;
import cn.djzhwq.site.mapper.SiteConfigMapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * 页脚外链配置：分组 + 链接，整体存 site_config 的 JSON 字段。
 * 单站数据量小，不做单独的表；整组保存即可。
 */
@Service
public class FooterLinksService {

    public static final String CONFIG_KEY = "footer_links";
    private static final int MAX_GROUPS = 8;
    private static final int MAX_LINKS_PER_GROUP = 12;
    private static final Set<String> ICONS = Set.of("github", "gitee", "none");

    private final SiteConfigMapper configMapper;
    private final ObjectMapper objectMapper;

    public FooterLinksService(SiteConfigMapper configMapper, ObjectMapper objectMapper) {
        this.configMapper = configMapper;
        this.objectMapper = objectMapper;
    }

    /** 公开读取：配置缺失/损坏时回退默认链接 */
    public List<FooterLinkGroup> get() {
        String raw = read();
        if (raw == null || raw.isBlank()) {
            return defaults();
        }
        try {
            List<FooterLinkGroup> groups = objectMapper.readValue(raw, new TypeReference<List<FooterLinkGroup>>() {});
            if (groups == null) return defaults();
            List<FooterLinkGroup> sanitized = sanitize(groups);
            // [] 是合法的“清空”，非空但全部无效则回退默认
            if (sanitized.isEmpty() && !groups.isEmpty()) return defaults();
            return sanitized;
        } catch (Exception e) {
            return defaults();
        }
    }

    @Transactional
    public List<FooterLinkGroup> save(List<FooterLinkGroup> groups) {
        List<FooterLinkGroup> normalized = validate(groups);
        try {
            upsert(objectMapper.writeValueAsString(normalized));
        } catch (Exception e) {
            throw new BizException("页脚链接保存失败");
        }
        return normalized;
    }

    private List<FooterLinkGroup> validate(List<FooterLinkGroup> groups) {
        if (groups == null) {
            throw new BizException("页脚链接不能为空");
        }
        if (groups.size() > MAX_GROUPS) {
            throw new BizException("最多只能配置 " + MAX_GROUPS + " 个分组");
        }
        List<FooterLinkGroup> result = new ArrayList<>();
        for (FooterLinkGroup group : groups) {
            String title = group == null || group.getTitle() == null ? "" : group.getTitle().trim();
            if (title.isEmpty()) {
                throw new BizException("分组标题不能为空");
            }
            if (title.length() > 30) {
                throw new BizException("分组标题不能超过 30 个字符");
            }
            if (group.getLinks() == null || group.getLinks().isEmpty()) {
                throw new BizException("分组「" + title + "」至少需要一个链接");
            }
            if (group.getLinks().size() > MAX_LINKS_PER_GROUP) {
                throw new BizException("每个分组最多 " + MAX_LINKS_PER_GROUP + " 个链接");
            }
            List<FooterLink> links = new ArrayList<>();
            for (FooterLink link : group.getLinks()) {
                String label = link == null || link.getLabel() == null ? "" : link.getLabel().trim();
                String url = link == null || link.getUrl() == null ? "" : link.getUrl().trim();
                if (label.isEmpty()) {
                    throw new BizException("链接标题不能为空");
                }
                if (label.length() > 40) {
                    throw new BizException("链接标题不能超过 40 个字符");
                }
                if (!url.toLowerCase().startsWith("http://") && !url.toLowerCase().startsWith("https://")) {
                    throw new BizException("链接「" + label + "」的地址必须以 http:// 或 https:// 开头");
                }
                if (url.length() > 500) {
                    throw new BizException("链接地址过长");
                }
                links.add(new FooterLink(label, url, normalizeIcon(link.getIcon())));
            }
            result.add(new FooterLinkGroup(title, links));
        }
        return result;
    }

    private List<FooterLinkGroup> sanitize(List<FooterLinkGroup> groups) {
        List<FooterLinkGroup> result = new ArrayList<>();
        for (FooterLinkGroup group : groups) {
            if (group == null || group.getTitle() == null || group.getTitle().isBlank()) continue;
            List<FooterLink> links = new ArrayList<>();
            if (group.getLinks() != null) {
                for (FooterLink link : group.getLinks()) {
                    if (link == null || link.getLabel() == null || link.getLabel().isBlank()) continue;
                    String url = link.getUrl() == null ? "" : link.getUrl().trim();
                    String lower = url.toLowerCase();
                    if (!lower.startsWith("http://") && !lower.startsWith("https://")) continue;
                    links.add(new FooterLink(link.getLabel().trim(), url, normalizeIcon(link.getIcon())));
                }
            }
            if (!links.isEmpty()) {
                result.add(new FooterLinkGroup(group.getTitle().trim(), links));
            }
            if (result.size() >= MAX_GROUPS) break;
        }
        return result;
    }

    private String normalizeIcon(String icon) {
        return icon != null && ICONS.contains(icon) ? icon : "none";
    }

    private String read() {
        SiteConfig config = configMapper.selectById(CONFIG_KEY);
        return config == null ? null : config.getConfigValue();
    }

    private void upsert(String value) {
        SiteConfig existing = configMapper.selectById(CONFIG_KEY);
        SiteConfig config = new SiteConfig();
        config.setConfigKey(CONFIG_KEY);
        config.setConfigValue(value);
        if (existing == null) {
            configMapper.insert(config);
        } else {
            configMapper.updateById(config);
        }
    }

    private List<FooterLinkGroup> defaults() {
        return List.of(
                new FooterLinkGroup("友情链接", List.of(
                        new FooterLink("tgneo.com", "https://tgneo.com", "none"))),
                new FooterLinkGroup("源码", List.of(
                        new FooterLink("GitHub", "https://github.com", "github"),
                        new FooterLink("Gitee", "https://gitee.com", "gitee"))),
                new FooterLinkGroup("工具与云", List.of(
                        new FooterLink("OpenCode", "https://opencode.ai", "none"),
                        new FooterLink("阿里云", "https://www.aliyun.com", "none")))
        );
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FooterLinkGroup {
        private String title;
        private List<FooterLink> links;
    }

    @Data
    @NoArgsConstructor
    @AllArgsConstructor
    public static class FooterLink {
        private String label;
        private String url;
        private String icon;
    }
}
