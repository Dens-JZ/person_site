package cn.djzhwq.site.controller;

import cn.djzhwq.site.common.R;
import cn.djzhwq.site.entity.CareerMap;
import cn.djzhwq.site.mapper.CareerMapMapper;
import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.Data;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 职业规划脑图 · 公开只读接口（游客模式）
 */
@RestController
public class CareerController {

    private final CareerMapMapper careerMapMapper;
    private final ObjectMapper objectMapper;

    public CareerController(CareerMapMapper careerMapMapper, ObjectMapper objectMapper) {
        this.careerMapMapper = careerMapMapper;
        this.objectMapper = objectMapper;
    }

    @GetMapping("/api/career/maps")
    public R<List<CareerMapVo>> list() {
        List<CareerMap> rows = careerMapMapper.selectList(
                new LambdaQueryWrapper<CareerMap>()
                        .orderByAsc(CareerMap::getSortOrder)
                        .orderByAsc(CareerMap::getCreatedAt)
        );
        return R.ok(rows.stream().map(this::toVo).toList());
    }

    public CareerMapVo toVo(CareerMap entity) {
        CareerMapVo vo = new CareerMapVo();
        vo.setId(entity.getId());
        vo.setName(entity.getName());
        vo.setIcon(entity.getIcon());
        vo.setAccent(entity.getAccent() != null ? entity.getAccent() : "#2563eb");
        vo.setSortOrder(entity.getSortOrder() != null ? entity.getSortOrder() : 0);
        vo.setGrandBadge(parseMap(entity.getGrandBadge()));
        vo.setRoot(parseMap(entity.getRootJson()));
        return vo;
    }

    private Map<String, Object> parseMap(String json) {
        if (json == null || json.isBlank()) return Map.of();
        try {
            return objectMapper.readValue(json, new TypeReference<>() {});
        } catch (Exception e) {
            return Map.of();
        }
    }

    @Data
    public static class CareerMapVo {
        private String id;
        private String name;
        private String icon;
        private String accent;
        private Integer sortOrder;
        private Map<String, Object> grandBadge;
        private Map<String, Object> root;
    }
}
