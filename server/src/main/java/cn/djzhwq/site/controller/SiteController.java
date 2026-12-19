package cn.djzhwq.site.controller;

import cn.djzhwq.site.common.R;
import cn.djzhwq.site.entity.Education;
import cn.djzhwq.site.entity.Skill;
import cn.djzhwq.site.entity.SkillIcon;
import cn.djzhwq.site.entity.SiteConfig;
import cn.djzhwq.site.entity.WorkExperience;
import cn.djzhwq.site.mapper.EducationMapper;
import cn.djzhwq.site.mapper.SiteConfigMapper;
import cn.djzhwq.site.mapper.SkillIconMapper;
import cn.djzhwq.site.mapper.SkillMapper;
import cn.djzhwq.site.mapper.WorkExperienceMapper;
import cn.djzhwq.site.service.FooterLinksService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.Data;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 站点公开数据：个人简介、技能、教育/工作经历
 */
@RestController
@RequestMapping("/api/v1/site")
public class SiteController {

    private final SiteConfigMapper configMapper;
    private final SkillMapper skillMapper;
    private final SkillIconMapper skillIconMapper;
    private final EducationMapper educationMapper;
    private final WorkExperienceMapper workMapper;
    private final FooterLinksService footerLinksService;

    public SiteController(SiteConfigMapper configMapper, SkillMapper skillMapper, SkillIconMapper skillIconMapper,
                          EducationMapper educationMapper, WorkExperienceMapper workMapper,
                          FooterLinksService footerLinksService) {
        this.configMapper = configMapper;
        this.skillMapper = skillMapper;
        this.skillIconMapper = skillIconMapper;
        this.educationMapper = educationMapper;
        this.workMapper = workMapper;
        this.footerLinksService = footerLinksService;
    }

    /** 前台首页数据：对齐前端 profile + skillGroups 结构 */
    @GetMapping
    public R<SiteVo> site() {
        Map<String, String> kv = new LinkedHashMap<>();
        configMapper.selectList(null).forEach(c -> kv.put(c.getConfigKey(), c.getConfigValue()));

        List<Skill> skills = skillMapper.selectList(
                new LambdaQueryWrapper<Skill>().orderByAsc(Skill::getGroupName).orderByAsc(Skill::getSortOrder));
        Map<String, List<String>> groups = new LinkedHashMap<>();
        for (Skill s : skills) {
            groups.computeIfAbsent(s.getGroupName(), k -> new ArrayList<>()).add(s.getItem());
        }
        List<SkillGroupVo> skillGroups = groups.entrySet().stream()
                .map(e -> new SkillGroupVo(e.getKey(), e.getValue()))
                .toList();

        String typingJson = kv.getOrDefault("typing", "[]");
        List<String> typing = new ArrayList<>();
        try {
            for (com.fasterxml.jackson.databind.JsonNode node :
                    new com.fasterxml.jackson.databind.ObjectMapper().readTree(typingJson)) {
                typing.add(node.asText());
            }
        } catch (Exception ignored) {
        }

        SiteVo vo = new SiteVo();
        ProfileVo profile = new ProfileVo();
        profile.setLogoText(kv.getOrDefault("logo_text", "D"));
        profile.setLogoImage(kv.getOrDefault("logo_image", ""));
        profile.setAvatarImage(kv.getOrDefault("avatar_image", ""));
        profile.setName(kv.getOrDefault("name", ""));
        profile.setMotto(kv.getOrDefault("motto", ""));
        profile.setTyping(typing);
        profile.setIntro(kv.getOrDefault("intro", ""));
        profile.setBeian(kv.getOrDefault("beian", ""));
        profile.setBeianPolice(kv.getOrDefault("beian_police", ""));
        profile.setCopyright(kv.getOrDefault("copyright", ""));
        profile.contact = new ProfileVo.ContactVo();
        profile.contact.email = kv.getOrDefault("contact_email", "");
        profile.contact.phone = kv.getOrDefault("contact_phone", "");
        profile.contact.github = kv.getOrDefault("contact_github", "");
        profile.contact.location = kv.getOrDefault("contact_location", "");
        vo.setProfile(profile);

        QrCodeVo qr = new QrCodeVo();
        qr.wechat = kv.getOrDefault("qr_wechat", "");
        qr.douyin = kv.getOrDefault("qr_douyin", "");
        qr.xiaohongshu = kv.getOrDefault("qr_xiaohongshu", "");
        vo.setQrCodes(qr);
        vo.setSkillGroups(skillGroups);
        vo.setSkillIcons(skillIconMapper.selectList(new LambdaQueryWrapper<SkillIcon>()
                .eq(SkillIcon::getEnabled, true)
                .orderByAsc(SkillIcon::getSortOrder)
                .orderByAsc(SkillIcon::getCreatedAt)));
        vo.setFooterLinks(footerLinksService.get());
        return R.ok(vo);
    }

    /** 教育 & 工作经历 */
    @GetMapping("/experiences")
    public R<ExperiencesVo> experiences() {
        ExperiencesVo vo = new ExperiencesVo();
        vo.setEducation(educationMapper.selectList(
                new LambdaQueryWrapper<Education>().orderByAsc(Education::getSortOrder)));
        vo.setWork(workMapper.selectList(
                new LambdaQueryWrapper<WorkExperience>().orderByAsc(WorkExperience::getSortOrder)));
        return R.ok(vo);
    }

    @Data
    public static class SiteVo {
        private ProfileVo profile;
        private List<SkillGroupVo> skillGroups;
        private List<SkillIcon> skillIcons;
        private QrCodeVo qrCodes;
        private List<FooterLinksService.FooterLinkGroup> footerLinks;
    }

    /** 扫码联系二维码（微信 / 抖音 / 小红书） */
    @Data
    public static class QrCodeVo {
        private String wechat;
        private String douyin;
        private String xiaohongshu;
    }

    @Data
    public static class ProfileVo {
        private String logoText;
        /** 站点 Logo 图片 URL（空则前台回退文字徽章） */
        private String logoImage;
        /** 个人头像 URL（空则前台回退文字徽章） */
        private String avatarImage;
        private String name;
        private String motto;
        private List<String> typing;
        private String intro;
        private String beian;
        /** 公安备案号（如：京公网安备xxxxxxxxxxxxxx号） */
        private String beianPolice;
        private String copyright;
        private ContactVo contact;

        @Data
        public static class ContactVo {
            private String email;
            /** 联系电话 */
            private String phone;
            private String github;
            private String location;
        }
    }

    @Data
    public static class SkillGroupVo {
        private String name;
        private List<String> items;

        public SkillGroupVo(String name, List<String> items) {
            this.name = name;
            this.items = items;
        }
    }

    @Data
    public static class ExperiencesVo {
        private List<Education> education;
        private List<WorkExperience> work;
    }
}
