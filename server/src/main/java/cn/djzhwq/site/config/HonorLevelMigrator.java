package cn.djzhwq.site.config;

import cn.djzhwq.site.entity.Honor;
import cn.djzhwq.site.mapper.HonorMapper;
import com.baomidou.mybatisplus.core.conditions.update.UpdateWrapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.boot.CommandLineRunner;
import org.springframework.core.annotation.Order;
import org.springframework.stereotype.Component;

/**
 * 荣誉类型升级：由「荣誉 / 成果」二分为「荣誉 / 证书」。
 * 历史数据中的「成果」统一归入「荣誉」，避免丢数据；空值也按「荣誉」处理。
 * 幂等，可重复执行。
 */
@Slf4j
@Order(70)
@Component
public class HonorLevelMigrator implements CommandLineRunner {

    private final HonorMapper honorMapper;

    public HonorLevelMigrator(HonorMapper honorMapper) {
        this.honorMapper = honorMapper;
    }

    @Override
    public void run(String... args) {
        try {
            // 仅处理历史值（空 / 成果 / 其他自定义值），已是「荣誉 / 证书」的不重复更新
            int changed = honorMapper.update(null, new UpdateWrapper<Honor>()
                    .set("level", "荣誉")
                    .and(w -> w.isNull("level")
                            .or().eq("level", "")
                            .or().notIn("level", "荣誉", "证书")));
            if (changed > 0) {
                log.info("[荣誉类型] 已将 {} 条非「证书」记录归入「荣誉」", changed);
            }
        } catch (Exception e) {
            log.warn("[荣誉类型] 迁移失败（不影响启动）：{}", e.getMessage());
        }
    }
}
