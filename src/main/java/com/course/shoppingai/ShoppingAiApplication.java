package com.course.shoppingai;

import org.mybatis.spring.annotation.MapperScan;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

import org.springframework.transaction.annotation.EnableTransactionManagement;

@SpringBootApplication
@MapperScan("com.course.shoppingai.mapper")
@EnableTransactionManagement
public class ShoppingAiApplication {
    public static void main(String[] args) {
        SpringApplication.run(ShoppingAiApplication.class, args);
    }
}
