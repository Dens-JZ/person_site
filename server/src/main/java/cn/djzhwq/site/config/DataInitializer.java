package cn.djzhwq.site.config;

import cn.djzhwq.site.entity.Article;
import cn.djzhwq.site.entity.Education;
import cn.djzhwq.site.entity.Honor;
import cn.djzhwq.site.entity.Project;
import cn.djzhwq.site.entity.SiteConfig;
import cn.djzhwq.site.entity.Skill;
import cn.djzhwq.site.entity.SkillIcon;
import cn.djzhwq.site.entity.SysUser;
import cn.djzhwq.site.entity.WorkExperience;
import cn.djzhwq.site.mapper.ArticleMapper;
import cn.djzhwq.site.mapper.EducationMapper;
import cn.djzhwq.site.mapper.HonorMapper;
import cn.djzhwq.site.mapper.ProjectMapper;
import cn.djzhwq.site.mapper.SiteConfigMapper;
import cn.djzhwq.site.mapper.SkillIconMapper;
import cn.djzhwq.site.mapper.SkillMapper;
import cn.djzhwq.site.mapper.SysUserMapper;
import cn.djzhwq.site.mapper.WorkExperienceMapper;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Component;

import java.util.List;
import java.util.Map;

/**
 * 首次启动（文章表为空时）自动导入种子数据，便于演示与本地开发。
 */
@Slf4j
@Order(50)
@Component
public class DataInitializer implements CommandLineRunner {

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SeedData {
        public UserSeed user;
        public Map<String, String> siteConfig;
        public List<SkillGroup> skillGroups;
        public List<SkillIconSeed> skillIcons;
        public List<Education> education;
        public List<WorkExperience> work;
        public List<Honor> honors;
        public List<Project> projects;
        public List<Article> articles;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class UserSeed {
        public String username;
        public String password;
        public String nickname;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SkillGroup {
        public String name;
        public List<String> items;
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public static class SkillIconSeed {
        public String name;
        public String icon;
        public Integer sortOrder;
    }

    private final ObjectMapper objectMapper;
    private final SysUserMapper userMapper;
    private final ArticleMapper articleMapper;
    private final ProjectMapper projectMapper;
    private final HonorMapper honorMapper;
    private final EducationMapper educationMapper;
    private final WorkExperienceMapper workMapper;
    private final SkillMapper skillMapper;
    private final SkillIconMapper skillIconMapper;
    private final SiteConfigMapper configMapper;

    public DataInitializer(ObjectMapper objectMapper, SysUserMapper userMapper, ArticleMapper articleMapper,
                           ProjectMapper projectMapper, HonorMapper honorMapper, EducationMapper educationMapper,
                           WorkExperienceMapper workMapper, SkillMapper skillMapper, SkillIconMapper skillIconMapper,
                           SiteConfigMapper configMapper) {
        this.objectMapper = objectMapper;
        this.userMapper = userMapper;
        this.articleMapper = articleMapper;
        this.projectMapper = projectMapper;
        this.honorMapper = honorMapper;
        this.educationMapper = educationMapper;
        this.workMapper = workMapper;
        this.skillMapper = skillMapper;
        this.skillIconMapper = skillIconMapper;
        this.configMapper = configMapper;
    }

    @Override
    public void run(String... args) throws Exception {
        if (articleMapper.selectCount(null) > 0) {
            log.info("[种子数据] 已存在数据，跳过初始化");
            return;
        }
        SeedData seed = objectMapper.readValue(
                new ClassPathResource("seed/seed.json").getInputStream(), SeedData.class);

        // 管理员账号
        SysUser user = new SysUser();
        user.setUsername(seed.user.username);
        user.setPassword(new BCryptPasswordEncoder().encode(seed.user.password));
        user.setNickname(seed.user.nickname);
        userMapper.insert(user);

        // 站点配置
        seed.siteConfig.forEach((k, v) -> {
            SiteConfig config = new SiteConfig();
            config.setConfigKey(k);
            config.setConfigValue(v);
            configMapper.insert(config);
        });

        // 技能（分组）
        long groupSort = 0;
        for (SkillGroup group : seed.skillGroups) {
            groupSort++;
            long itemSort = 0;
            for (String item : group.items) {
                Skill skill = new Skill();
                skill.setId("skill-" + groupSort + "-" + (++itemSort));
                skill.setGroupName(group.name);
                skill.setItem(item);
                skill.setSortOrder((int) itemSort);
                skillMapper.insert(skill);
            }
        }

        // 技能图标（前台滚动流）
        if (seed.skillIcons != null) {
            for (SkillIconSeed s : seed.skillIcons) {
                SkillIcon icon = new SkillIcon();
                icon.setId("sicon-" + s.icon);
                icon.setName(s.name);
                icon.setIcon(s.icon);
                icon.setSortOrder(s.sortOrder == null ? 99 : s.sortOrder);
                icon.setEnabled(true);
                skillIconMapper.insert(icon);
            }
        }

        seed.education.forEach(educationMapper::insert);
        seed.work.forEach(workMapper::insert);
        seed.honors.forEach(honorMapper::insert);
        seed.projects.forEach(projectMapper::insert);
        seed.articles.forEach(articleMapper::insert);

        log.info("[种子数据] 初始化完成：文章 {} 篇，项目 {} 个，荣誉 {} 条",
                seed.articles.size(), seed.projects.size(), seed.honors.size());
    }
}
