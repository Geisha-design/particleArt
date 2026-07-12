package com.lotus.hazchemassistant;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

/**
 * 危化品智能判定助手启动类
 *
 * @author lotus
 */
@SpringBootApplication
@MapperScan("com.lotus.hazchemassistant.modules.**.mapper")
public class HazchemAssistantApplication {

    public static void main(String[] args) {
        SpringApplication.run(HazchemAssistantApplication.class, args);
    }
}
