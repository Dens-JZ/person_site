package cn.djzhwq.site.controller;

import cn.djzhwq.site.common.BizException;
import cn.djzhwq.site.common.R;
import cn.djzhwq.site.entity.Project;
import cn.djzhwq.site.mapper.ProjectMapper;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 管理端：项目管理
 */
@RestController
@RequestMapping("/api/admin/projects")
public class AdminProjectController {

    private final ProjectMapper projectMapper;

    public AdminProjectController(ProjectMapper projectMapper) {
        this.projectMapper = projectMapper;
    }

    @GetMapping
    public R<java.util.List<Project>> list() {
        return R.ok(projectMapper.selectList(null));
    }

    @PostMapping
    public R<Void> create(@RequestBody Project project) {
        if (project.getName() == null || project.getName().isBlank()) {
            throw new BizException("项目名称不能为空");
        }
        project.setIsDeleted(0);
        projectMapper.insert(project);
        return R.ok();
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable String id, @RequestBody Project project) {
        if (projectMapper.selectById(id) == null) {
            throw new BizException("项目不存在");
        }
        project.setId(id);
        projectMapper.updateById(project);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable String id) {
        projectMapper.deleteById(id);
        return R.ok();
    }
}
