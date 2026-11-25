package com.tcm;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 中医理疗馆预约与疗程管理系统启动类。
 */
@SpringBootApplication
@MapperScan("com.tcm.mapper")
public class TcmApplication {

    public static void main(String[] args) {
        SpringApplication.run(TcmApplication.class, args);
    }
}
