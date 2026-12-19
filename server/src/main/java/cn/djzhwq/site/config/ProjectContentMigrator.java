package cn.djzhwq.site.config;

import cn.djzhwq.site.entity.Project;
import cn.djzhwq.site.mapper.ProjectMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * 项目 Markdown 化升级迁移：
 * 历史项目以表单字段（description / responsibilities / highlights）维护，
 * 升级后统一为 Markdown 正文（content）。启动时将「正文为空」的项目自动拼接迁移，幂等可重复执行。
 */
@Slf4j
@Order(100)
@Component
public class ProjectContentMigrator implements CommandLineRunner {

    private final ProjectMapper projectMapper;

    public ProjectContentMigrator(ProjectMapper projectMapper) {
        this.projectMapper = projectMapper;
    }

    @Override
    public void run(String... args) {
        List<Project> pending = projectMapper.selectList(new LambdaQueryWrapper<Project>()
                .and(w -> w.isNull(Project::getContent).or().eq(Project::getContent, "")));
        if (pending.isEmpty()) {
            return;
        }
        log.info("[项目迁移] 检测到 {} 个项目缺少 Markdown 正文，开始自动拼接迁移", pending.size());
        for (Project p : pending) {
            p.setContent(buildMarkdown(p));
            projectMapper.updateById(p);
            log.info("[项目迁移] 已迁移项目：{}", p.getName());
        }
        log.info("[项目迁移] 完成");
    }

    private String buildMarkdown(Project p) {
        StringBuilder sb = new StringBuilder();
        String desc = p.getDescription();
        if (desc != null && !desc.isBlank()) {
            sb.append("## 项目简介\n\n").append(desc.trim()).append("\n\n");
        }
        List<String> resp = p.getResponsibilities();
        if (resp != null && !resp.isEmpty()) {
            sb.append("## 主要工作\n\n");
            resp.forEach(r -> sb.append("- ").append(r.trim()).append('\n'));
            sb.append('\n');
        }
        List<String> hl = p.getHighlights();
        if (hl != null && !hl.isEmpty()) {
            sb.append("## 项目亮点\n\n");
            hl.forEach(h -> sb.append("- ").append(h.trim()).append('\n'));
            sb.append('\n');
        }
        if (sb.isEmpty()) {
            sb.append("## 项目简介\n\n").append(p.getSummary() == null ? "" : p.getSummary().trim()).append("\n\n");
        }
        return sb.toString();
    }
}
