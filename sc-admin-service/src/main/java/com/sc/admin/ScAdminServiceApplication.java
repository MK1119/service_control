package com.sc.admin;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@SpringBootApplication
@MapperScan("com.sc.admin.mapper")
public class ScAdminServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ScAdminServiceApplication.class, args);
    }
}
