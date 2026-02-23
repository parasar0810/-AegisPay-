package com.example.payment;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;
import org.springframework.kafka.test.context.EmbeddedKafka;

@SpringBootApplication
@EnableScheduling
@EmbeddedKafka(partitions = 10, brokerProperties = { 
    "listeners=PLAINTEXT://127.0.0.1:9092", 
    "port=9092",
    "advertised.listeners=PLAINTEXT://127.0.0.1:9092"
})
public class PaymentApplication {

    public static void main(String[] args) {
        SpringApplication.run(PaymentApplication.class, args);
    }
}
