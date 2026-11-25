package com.gym.fit;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/** 健身私教课程与体测档案系统启动类 */
@SpringBootApplication
@MapperScan("com.gym.fit.mapper")
public class GymFitApplication {
    public static void main(String[] args) {
        SpringApplication.run(GymFitApplication.class, args);
    }
}
