package com.andre.ezycollect;

import com.andre.ezycollect.config.WebhookProperties;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
@EnableConfigurationProperties(WebhookProperties.class)
public class EzycollectApplication {

  public static void main(String[] args) {
    SpringApplication.run(EzycollectApplication.class, args);
  }

}
