package com.courseqa.config;

import lombok.Getter;
import lombok.Setter;
import org.springframework.boot.context.properties.ConfigurationProperties;

@Getter
@Setter
@ConfigurationProperties(prefix = "app")
public class AppProperties {

    private Jwt jwt = new Jwt();
    private Storage storage = new Storage();
    private Cors cors = new Cors();
    private Llm llm = new Llm();

    @Getter
    @Setter
    public static class Jwt {
        private String secret;
        private long expirationMinutes = 480;
    }

    @Getter
    @Setter
    public static class Storage {
        private String uploadDir = "uploads";
        private long maxUploadMb = 20;
        private int maxChunks = 20000;
    }

    @Getter
    @Setter
    public static class Cors {
        private String allowedOrigins = "http://localhost:5173";
    }

    @Getter
    @Setter
    public static class Llm {
        private boolean enabled = false;
        private String baseUrl = "";
        private String apiKey = "";
        private String model = "";
        private int timeoutSeconds = 10;
    }
}
