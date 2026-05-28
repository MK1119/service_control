package com.sc.channel;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableAsync;

@SpringBootApplication
@MapperScan("com.sc.channel.mapper")
@EnableAsync
public class ScChannelServiceApplication {

    public static void main(String[] args) {
        SpringApplication.run(ScChannelServiceApplication.class, args);
    }
}
