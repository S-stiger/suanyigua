package com.suanyigua;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 算一卦后端服务启动类。
 */
@SpringBootApplication
@MapperScan("com.suanyigua")
public class SuanyiguaApplication {

    public static void main(String[] args) {
        SpringApplication.run(SuanyiguaApplication.class, args);
    }
}
