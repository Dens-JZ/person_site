package cn.djzhwq.site.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

/**
 * 站点配置项映射
 */
@Data
@Component
@ConfigurationProperties(prefix = "site")
public class SiteProperties {
    private String jwtSecret;
    private long jwtExpiredHours;
    private String uploadDir;
}
