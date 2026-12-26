package com.awfs.backend;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.boot.context.properties.ConfigurationPropertiesScan;

@SpringBootApplication
@ConfigurationPropertiesScan
public class AwfsBackendApplication {

	public static void main(String[] args) {
		SpringApplication.run(AwfsBackendApplication.class, args);
	}
}
