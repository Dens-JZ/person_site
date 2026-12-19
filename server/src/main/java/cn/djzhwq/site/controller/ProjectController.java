package cn.djzhwq.site.controller;

import cn.djzhwq.site.common.BizException;
import cn.djzhwq.site.common.R;
import cn.djzhwq.site.entity.Project;
import cn.djzhwq.site.mapper.ProjectMapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 项目公开接口
 */
@RestController
@RequestMapping("/api/v1/projects")
public class ProjectController {

    private final ProjectMapper projectMapper;

    public ProjectController(ProjectMapper projectMapper) {
        this.projectMapper = projectMapper;
    }

    @GetMapping
    public R<List<Project>> list(@RequestParam(required = false) String category,
                                 @RequestParam(required = false) String keyword) {
        List<Project> all = projectMapper.selectList(null);
        return R.ok(all.stream()
                .filter(p -> category == null || category.isBlank() || "全部".equals(category) || category.equals(p.getCategory()))
                .filter(p -> {
                    if (keyword == null || keyword.isBlank()) {
                        return true;
                    }
                    String text = (nullSafe(p.getName()) + nullSafe(p.getSummary()) + nullSafe(p.getCompany())
                            + String.join(",", nullToEmpty(p.getTechStack()))).toLowerCase();
                    return text.contains(keyword.toLowerCase());
                })
                .toList());
    }

    @GetMapping("/{id}")
    public R<Project> detail(@PathVariable String id) {
        Project project = projectMapper.selectById(id);
        if (project == null) {
            throw new BizException("项目不存在");
        }
        return R.ok(project);
    }

    private String nullSafe(String s) {
        return s == null ? "" : s;
    }

    private List<String> nullToEmpty(List<String> l) {
        return l == null ? List.of() : l;
    }
}
