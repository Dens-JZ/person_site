package cn.djzhwq.site.controller;

import cn.djzhwq.site.common.BizException;
import cn.djzhwq.site.common.R;
import cn.djzhwq.site.entity.SkillIcon;
import cn.djzhwq.site.mapper.SkillIconMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.UUID;

/**
 * 管理端：技能图标管理（驱动前台「技术栈」图标滚动流）
 */
@RestController
@RequestMapping("/api/admin/skill-icons")
public class AdminSkillIconController {

    private final SkillIconMapper mapper;

    public AdminSkillIconController(SkillIconMapper mapper) {
        this.mapper = mapper;
    }

    @GetMapping
    public R<List<SkillIcon>> list() {
        return R.ok(mapper.selectList(
                new LambdaQueryWrapper<SkillIcon>().orderByAsc(SkillIcon::getSortOrder).orderByAsc(SkillIcon::getCreatedAt)));
    }

    @PostMapping
    public R<Void> create(@RequestBody SkillIcon icon) {
        validate(icon);
        if (icon.getId() == null || icon.getId().isBlank()) {
            icon.setId("sicon-" + UUID.randomUUID().toString().replace("-", "").substring(0, 16));
        }
        if (icon.getSortOrder() == null) {
            icon.setSortOrder(99);
        }
        if (icon.getEnabled() == null) {
            icon.setEnabled(true);
        }
        mapper.insert(icon);
        return R.ok();
    }

    @PutMapping("/{id}")
    public R<Void> update(@PathVariable String id, @RequestBody SkillIcon icon) {
        if (mapper.selectById(id) == null) {
            throw new BizException("图标不存在");
        }
        validate(icon);
        icon.setId(id);
        mapper.updateById(icon);
        return R.ok();
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable String id) {
        mapper.deleteById(id);
        return R.ok();
    }

    private void validate(SkillIcon icon) {
        if (icon.getName() == null || icon.getName().isBlank()) {
            throw new BizException("名称不能为空");
        }
        if (icon.getIcon() == null || icon.getIcon().isBlank()) {
            throw new BizException("请选择内置图标或上传自定义图标");
        }
    }
}
