package com.vuln;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class FastjsonApplication {

    public static void main(String[] args) {
        SpringApplication.run(FastjsonApplication.class, args);
        System.out.println("========================================");
        System.out.println("  FastJSON 靶场已启动");
        System.out.println("  访问地址: http://localhost:7070");
        System.out.println("  FastJSON 版本: "
            + com.alibaba.fastjson.JSON.VERSION);
        System.out.println("========================================");
    }
}
