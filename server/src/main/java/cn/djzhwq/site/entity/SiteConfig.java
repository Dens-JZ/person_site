package cn.djzhwq.site.entity;

import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 站点配置（key-value）
 */
@Data
@TableName("site_config")
public class SiteConfig {
    @TableId(value = "config_key")
    private String configKey;
    private String configValue;
    private LocalDateTime updatedAt;
}
