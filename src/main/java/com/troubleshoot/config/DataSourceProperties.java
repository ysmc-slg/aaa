package com.troubleshoot.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;

import java.util.LinkedHashMap;
import java.util.Map;

@Data
@ConfigurationProperties(prefix = "troubleshoot.datasource")
public class DataSourceProperties {

    private String defaultSource = "order-db";
    private Map<String, DataSourceConfig> sources = new LinkedHashMap<>();

    @Data
    public static class DataSourceConfig {
        private String url;
        private String username;
        private String password;
        private String driverClassName = "com.mysql.cj.jdbc.Driver";
    }
}
