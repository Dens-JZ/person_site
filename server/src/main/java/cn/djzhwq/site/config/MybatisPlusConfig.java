package cn.djzhwq.site.config;

import com.baomidou.mybatisplus.annotation.DbType;
import com.baomidou.mybatisplus.extension.plugins.MybatisPlusInterceptor;
import com.baomidou.mybatisplus.extension.plugins.inner.PaginationInnerInterceptor;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Profile;

@Configuration
public class MybatisPlusConfig {

    @Bean
    @Profile("dev")
    public MybatisPlusInterceptor devInterceptor() {
        return buildInterceptor(DbType.H2);
    }

    @Bean
    @Profile("prod")
    public MybatisPlusInterceptor prodInterceptor() {
        return buildInterceptor(DbType.MYSQL);
    }

    private MybatisPlusInterceptor buildInterceptor(DbType dbType) {
        MybatisPlusInterceptor interceptor = new MybatisPlusInterceptor();
        interceptor.addInnerInterceptor(new PaginationInnerInterceptor(dbType));
        return interceptor;
    }
}
