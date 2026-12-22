package cn.djzhwq.site.controller;

import cn.djzhwq.site.common.BizException;
import cn.djzhwq.site.common.R;
import cn.djzhwq.site.entity.CareerMap;
import cn.djzhwq.site.mapper.CareerMapMapper;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import org.springframework.web.bind.annotation.*;

import java.util.Map;
import java.util.UUID;

/**
 * 职业规划脑图 · 站长专属管理接口（JWT 鉴权）
 * 前台站长模式与管理端共用同一套鉴权接口。
 */
@RestController
@RequestMapping("/api/admin/career/maps")
public class AdminCareerController {

    private final CareerMapMapper careerMapMapper;
    private final CareerController careerController;
    private final ObjectMapper objectMapper;

    public AdminCareerController(CareerMapMapper careerMapMapper,
                                 CareerController careerController,
                                 ObjectMapper objectMapper) {
        this.careerMapMapper = careerMapMapper;
        this.careerController = careerController;
        this.objectMapper = objectMapper;
    }

    @PostMapping
    public R<CareerController.CareerMapVo> create(@RequestBody CareerMapReq req) {
        if (req.getName() == null || req.getName().isBlank()) {
            throw new BizException("目标名称不能为空");
        }
        CareerMap entity = new CareerMap();
        entity.setId(req.getId() != null && !req.getId().isBlank()
                ? req.getId()
                : "map-" + UUID.randomUUID().toString().replace("-", "").substring(0, 12));
        entity.setName(req.getName().trim());
        entity.setIcon(req.getIcon() != null && !req.getIcon().isBlank() ? req.getIcon().trim() : "🎯");
        entity.setAccent(req.getAccent() != null && !req.getAccent().isBlank() ? req.getAccent().trim() : "#2563eb");
        entity.setSortOrder(req.getSortOrder() != null ? req.getSortOrder() : (int) (careerMapMapper.selectCount(null) + 1));
        entity.setGrandBadge(toJson(req.getGrandBadge()));
        entity.setRootJson(toJson(req.getRoot()));
        careerMapMapper.insert(entity);
        return R.ok(careerController.toVo(entity));
    }

    @PutMapping("/{id}")
    public R<CareerController.CareerMapVo> update(@PathVariable String id, @RequestBody CareerMapReq req) {
        CareerMap existing = careerMapMapper.selectById(id);
        if (existing == null) {
            throw new BizException("脑图目标不存在");
        }
        if (req.getName() != null && !req.getName().isBlank()) {
            existing.setName(req.getName().trim());
        }
        if (req.getIcon() != null) {
            existing.setIcon(req.getIcon().trim());
        }
        if (req.getAccent() != null && !req.getAccent().isBlank()) {
            existing.setAccent(req.getAccent().trim());
        }
        if (req.getSortOrder() != null) {
            existing.setSortOrder(req.getSortOrder());
        }
        if (req.getGrandBadge() != null) {
            existing.setGrandBadge(toJson(req.getGrandBadge()));
        }
        if (req.getRoot() != null) {
            existing.setRootJson(toJson(req.getRoot()));
        }
        careerMapMapper.updateById(existing);
        return R.ok(careerController.toVo(existing));
    }

    @DeleteMapping("/{id}")
    public R<Void> delete(@PathVariable String id) {
        careerMapMapper.deleteById(id);
        return R.ok(null);
    }

    private String toJson(Object obj) {
        if (obj == null) return "{}";
        try {
            return objectMapper.writeValueAsString(obj);
        } catch (Exception e) {
            throw new BizException("脑图数据序列化失败");
        }
    }

    @Data
    public static class CareerMapReq {
        private String id;
        private String name;
        private String icon;
        private String accent;
        private Integer sortOrder;
        private Map<String, Object> grandBadge;
        private Map<String, Object> root;
    }
}
