package com.hotel.chain;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class HotelChainApplication {

    public static void main(String[] args) {
        SpringApplication.run(HotelChainApplication.class, args);
    }
}
