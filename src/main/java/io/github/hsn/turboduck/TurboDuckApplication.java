package io.github.hsn.turboduck;

import cn.hutool.extra.spring.SpringUtil;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.context.annotation.Import;
import org.springframework.integration.config.EnableIntegration;

@EnableIntegration
@SpringBootApplication
@Import(SpringUtil.class)
@MapperScan("io.github.hsn.turboduck.flow.persistence.mapper")
public class TurboDuckApplication {

    public static void main(String[] args) {
        SpringApplication.run(TurboDuckApplication.class, args);
    }

}
