package com.yourjavaguy.beanbrawl;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class BeanBrawlApplication {

	public static void main(String[] args) {
		SpringApplication.run(BeanBrawlApplication.class, args);
	}
}
