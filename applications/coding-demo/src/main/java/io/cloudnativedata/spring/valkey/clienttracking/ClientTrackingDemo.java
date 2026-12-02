package io.cloudnativedata.spring.valkey.clienttracking;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.WebApplicationType;
import org.springframework.context.annotation.ComponentScan;
import org.springframework.context.annotation.Configuration;

/**
 * Valkey client tracking with Lettuce + RESP3.
 * <p>
 * Deliberately NOT a {@code @SpringBootApplication}: this module's main app needs Oracle/Spring AI,
 * and this demo only needs Valkey. It lives in its own package (outside the main app's component scan)
 * and runs with {@code ./gradlew :applications:coding-demo:runClientTracking}.
 */
@Configuration
@ComponentScan
public class ClientTrackingDemo {

    public static void main(String[] args) {
        SpringApplication app = new SpringApplication(ClientTrackingDemo.class);
        app.setWebApplicationType(WebApplicationType.NONE); // web starter is on the classpath for the main app
        app.run(args);
    }
}
