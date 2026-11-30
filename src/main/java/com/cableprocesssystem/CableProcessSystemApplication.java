package com.cableprocesssystem;

import com.cableprocesssystem.config.ParamMappingConfig;
import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication
@EnableTransactionManagement
@MapperScan("com.cableprocesssystem.repository")
@EnableConfigurationProperties(ParamMappingConfig.class)
public class CableProcessSystemApplication {

    public static void main(String[] args) {
        SpringApplication.run(CableProcessSystemApplication.class, args);
    }

}
