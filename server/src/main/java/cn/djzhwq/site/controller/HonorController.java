package cn.djzhwq.site.controller;

import cn.djzhwq.site.common.R;
import cn.djzhwq.site.entity.Honor;
import cn.djzhwq.site.mapper.HonorMapper;
import cn.djzhwq.site.service.HonorSettingsService;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 荣誉公开接口
 */
@RestController
@RequestMapping("/api/v1/honors")
public class HonorController {

    private final HonorMapper honorMapper;
    private final HonorSettingsService settingsService;

    public HonorController(HonorMapper honorMapper, HonorSettingsService settingsService) {
        this.honorMapper = honorMapper;
        this.settingsService = settingsService;
    }

    @GetMapping
    public R<List<Honor>> list() {
        return R.ok(honorMapper.selectList(
                new LambdaQueryWrapper<Honor>().orderByAsc(Honor::getSortOrder)));
    }

    /** 前台荣誉页展示设置（展示类型 / 环形转速） */
    @GetMapping("/settings")
    public R<HonorSettingsService.HonorSettings> settings() {
        return R.ok(settingsService.get());
    }
}
