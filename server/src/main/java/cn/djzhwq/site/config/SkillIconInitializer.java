package cn.djzhwq.site.config;

import cn.djzhwq.site.entity.SkillIcon;
import cn.djzhwq.site.mapper.SkillIconMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.UUID;

/**
 * 技能图标数据自愈：
 * skill_icon 表是后加的功能，老库（生产 MySQL）没有该表，且 DataInitializer 只在空库时执行，
 * 导致后台「技能图标」页查询报错/空白。这里做两件事：
 * 1) 幂等建表（MySQL / H2 通用 DDL）；
 * 2) 表为空时用 seed.json 中的内置图标回填。
 * 已存在数据时不做任何修改，可安全重复执行。
 */
@Slf4j
@Order(60)
@Component
public class SkillIconInitializer implements CommandLineRunner {

    private static final String CREATE_TABLE = """
            CREATE TABLE IF NOT EXISTS skill_icon (
                id         VARCHAR(64) PRIMARY KEY,
                name       VARCHAR(100) NOT NULL,
                icon       VARCHAR(500) NOT NULL,
                sort_order INT DEFAULT 0,
                enabled    INT DEFAULT 1,
                created_at TIMESTAMP
            )
            """;

    private final JdbcTemplate jdbcTemplate;
    private final SkillIconMapper skillIconMapper;
    private final ObjectMapper objectMapper;

    public SkillIconInitializer(JdbcTemplate jdbcTemplate, SkillIconMapper skillIconMapper, ObjectMapper objectMapper) {
        this.jdbcTemplate = jdbcTemplate;
        this.skillIconMapper = skillIconMapper;
        this.objectMapper = objectMapper;
    }

    @Override
    public void run(String... args) {
        try {
            jdbcTemplate.execute(CREATE_TABLE);
        } catch (Exception e) {
            log.warn("[技能图标] 建表失败（后续查询可能不可用）：{}", e.getMessage());
            return;
        }

        if (skillIconMapper.selectCount(null) > 0) {
            return;
        }

        try {
            DataInitializer.SeedData seed = objectMapper.readValue(
                    new ClassPathResource("seed/seed.json").getInputStream(), DataInitializer.SeedData.class);
            if (seed.skillIcons == null || seed.skillIcons.isEmpty()) {
                return;
            }
            for (DataInitializer.SkillIconSeed s : seed.skillIcons) {
                SkillIcon icon = new SkillIcon();
                icon.setId("sicon-" + (s.icon == null || s.icon.isBlank()
                        ? UUID.randomUUID().toString().replace("-", "").substring(0, 16)
                        : s.icon));
                icon.setName(s.name);
                icon.setIcon(s.icon);
                icon.setSortOrder(s.sortOrder == null ? 99 : s.sortOrder);
                icon.setEnabled(true);
                skillIconMapper.insert(icon);
            }
            log.info("[技能图标] 检测到空表，已回填 {} 个内置图标", seed.skillIcons.size());
        } catch (Exception e) {
            log.warn("[技能图标] 回填失败：{}", e.getMessage());
        }
    }
}
