package cn.djzhwq.site.service;

import cn.djzhwq.site.common.BizException;
import cn.djzhwq.site.entity.SiteConfig;
import cn.djzhwq.site.mapper.SiteConfigMapper;
import lombok.Data;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Set;

/**
 * 荣誉页展示设置：展示类型（时间轴 / 荣誉墙 / 环形）与环形转速。
 * 存储在 site_config KV 表，前台通过公开接口读取。
 */
@Service
public class HonorSettingsService {

    public static final String DISPLAY_TYPE_KEY = "honor_display_type";
    public static final String RING_PERIOD_KEY = "honor_ring_period";
    public static final String DEFAULT_DISPLAY_TYPE = "timeline";
    public static final int DEFAULT_RING_PERIOD = 60;
    public static final int MIN_RING_PERIOD = 20;
    public static final int MAX_RING_PERIOD = 180;

    private static final Set<String> DISPLAY_TYPES = Set.of("timeline", "grid", "ring");

    private final SiteConfigMapper configMapper;

    public HonorSettingsService(SiteConfigMapper configMapper) {
        this.configMapper = configMapper;
    }

    /** 公开读取：非法/缺失值回退默认，保证前台永不报错 */
    public HonorSettings get() {
        return new HonorSettings(
                normalizeType(read(DISPLAY_TYPE_KEY)),
                normalizePeriod(read(RING_PERIOD_KEY)));
    }

    /** 后台保存：严格校验，避免脏配置写入 */
    @Transactional
    public HonorSettings save(HonorSettings req) {
        if (req == null || req.getDisplayType() == null || !DISPLAY_TYPES.contains(req.getDisplayType())) {
            throw new BizException("展示类型不合法，只能是 timeline / grid / ring");
        }
        int period = req.getRingPeriod() == null ? DEFAULT_RING_PERIOD : req.getRingPeriod();
        if (period < MIN_RING_PERIOD || period > MAX_RING_PERIOD) {
            throw new BizException("环形转速需在 " + MIN_RING_PERIOD + " ~ " + MAX_RING_PERIOD + " 秒/圈之间");
        }
        upsert(DISPLAY_TYPE_KEY, req.getDisplayType());
        upsert(RING_PERIOD_KEY, String.valueOf(period));
        return new HonorSettings(req.getDisplayType(), period);
    }

    private String read(String key) {
        SiteConfig config = configMapper.selectById(key);
        return config == null ? null : config.getConfigValue();
    }

    private String normalizeType(String raw) {
        return raw != null && DISPLAY_TYPES.contains(raw) ? raw : DEFAULT_DISPLAY_TYPE;
    }

    private int normalizePeriod(String raw) {
        try {
            int value = Integer.parseInt(raw);
            return value >= MIN_RING_PERIOD && value <= MAX_RING_PERIOD ? value : DEFAULT_RING_PERIOD;
        } catch (Exception e) {
            return DEFAULT_RING_PERIOD;
        }
    }

    private void upsert(String key, String value) {
        SiteConfig existing = configMapper.selectById(key);
        SiteConfig config = new SiteConfig();
        config.setConfigKey(key);
        config.setConfigValue(value);
        if (existing == null) {
            configMapper.insert(config);
        } else {
            configMapper.updateById(config);
        }
    }

    @Data
    public static class HonorSettings {
        /** timeline / grid / ring */
        private String displayType;
        /** 环形旋转一圈的秒数 */
        private Integer ringPeriod;

        public HonorSettings() {
        }

        public HonorSettings(String displayType, Integer ringPeriod) {
            this.displayType = displayType;
            this.ringPeriod = ringPeriod;
        }
    }
}
