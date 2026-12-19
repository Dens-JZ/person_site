package cn.djzhwq.site.controller;

import cn.djzhwq.site.common.BizException;
import cn.djzhwq.site.common.R;
import cn.djzhwq.site.entity.Education;
import cn.djzhwq.site.entity.Honor;
import cn.djzhwq.site.entity.WorkExperience;
import cn.djzhwq.site.mapper.EducationMapper;
import cn.djzhwq.site.mapper.HonorMapper;
import cn.djzhwq.site.mapper.WorkExperienceMapper;
import cn.djzhwq.site.service.HonorSettingsService;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 管理端：荣誉 / 教育经历 / 工作经历（数据量小、结构相似的板块合并管理）
 */
@RestController
@RequestMapping("/api/admin")
public class AdminContentController {

    private final HonorMapper honorMapper;
    private final EducationMapper educationMapper;
    private final WorkExperienceMapper workMapper;
    private final HonorSettingsService honorSettingsService;

    public AdminContentController(HonorMapper honorMapper, EducationMapper educationMapper,
                                  WorkExperienceMapper workMapper, HonorSettingsService honorSettingsService) {
        this.honorMapper = honorMapper;
        this.educationMapper = educationMapper;
        this.workMapper = workMapper;
        this.honorSettingsService = honorSettingsService;
    }

    // ============ 荣誉 ============
    @GetMapping("/honors")
    public R<List<Honor>> listHonors() {
        return R.ok(honorMapper.selectList(null));
    }

    @PostMapping("/honors")
    public R<Void> createHonor(@RequestBody Honor honor) {
        if (honor.getTitle() == null || honor.getTitle().isBlank()) {
            throw new BizException("标题不能为空");
        }
        honorMapper.insert(honor);
        return R.ok();
    }

    @PutMapping("/honors/{id}")
    public R<Void> updateHonor(@PathVariable String id, @RequestBody Honor honor) {
        honor.setId(id);
        honorMapper.updateById(honor);
        return R.ok();
    }

    @DeleteMapping("/honors/{id}")
    public R<Void> deleteHonor(@PathVariable String id) {
        honorMapper.deleteById(id);
        return R.ok();
    }

    // ============ 荣誉页展示设置 ============
    @GetMapping("/honors/settings")
    public R<HonorSettingsService.HonorSettings> honorSettings() {
        return R.ok(honorSettingsService.get());
    }

    @PutMapping("/honors/settings")
    public R<HonorSettingsService.HonorSettings> saveHonorSettings(
            @RequestBody HonorSettingsService.HonorSettings settings) {
        return R.ok(honorSettingsService.save(settings));
    }

    // ============ 教育经历 ============
    @GetMapping("/educations")
    public R<List<Education>> listEducation() {
        return R.ok(educationMapper.selectList(null));
    }

    @PostMapping("/educations")
    public R<Void> createEducation(@RequestBody Education education) {
        if (education.getSchool() == null || education.getSchool().isBlank()) {
            throw new BizException("学校不能为空");
        }
        educationMapper.insert(education);
        return R.ok();
    }

    @PutMapping("/educations/{id}")
    public R<Void> updateEducation(@PathVariable String id, @RequestBody Education education) {
        education.setId(id);
        educationMapper.updateById(education);
        return R.ok();
    }

    @DeleteMapping("/educations/{id}")
    public R<Void> deleteEducation(@PathVariable String id) {
        educationMapper.deleteById(id);
        return R.ok();
    }

    // ============ 工作经历 ============
    @GetMapping("/works")
    public R<List<WorkExperience>> listWork() {
        return R.ok(workMapper.selectList(null));
    }

    @PostMapping("/works")
    public R<Void> createWork(@RequestBody WorkExperience work) {
        if (work.getCompany() == null || work.getCompany().isBlank()) {
            throw new BizException("公司不能为空");
        }
        workMapper.insert(work);
        return R.ok();
    }

    @PutMapping("/works/{id}")
    public R<Void> updateWork(@PathVariable String id, @RequestBody WorkExperience work) {
        work.setId(id);
        workMapper.updateById(work);
        return R.ok();
    }

    @DeleteMapping("/works/{id}")
    public R<Void> deleteWork(@PathVariable String id) {
        workMapper.deleteById(id);
        return R.ok();
    }
}
