package com.troubleshoot.config;

import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import javax.sql.DataSource;
import java.util.HashMap;
import java.util.Map;

@Configuration
@EnableConfigurationProperties(DataSourceProperties.class)
public class DataSourceConfig {

  @Bean
  public DataSource routingDataSource(DataSourceProperties properties) {
    Map<Object, Object> targetDataSources = new HashMap<>();
    for (Map.Entry<String, DataSourceProperties.DataSourceConfig> entry :
        properties.getSources().entrySet()) {
      targetDataSources.put(entry.getKey(), createDataSource(entry.getValue()));
    }

    DynamicRoutingDataSource routingDataSource = new DynamicRoutingDataSource();
    routingDataSource.setTargetDataSources(targetDataSources);
    routingDataSource.setDefaultTargetDataSource(
        targetDataSources.get(properties.getDefaultSource()));
    return routingDataSource;
  }

  @Bean
  public JdbcTemplate jdbcTemplate(DataSource routingDataSource) {
    return new JdbcTemplate(routingDataSource);
  }

  private DataSource createDataSource(DataSourceProperties.DataSourceConfig config) {
    HikariDataSource dataSource = new HikariDataSource();
    dataSource.setJdbcUrl(config.getUrl());
    dataSource.setUsername(config.getUsername());
    dataSource.setPassword(config.getPassword());
    dataSource.setDriverClassName(config.getDriverClassName());
    dataSource.setReadOnly(true);
    dataSource.setMaximumPoolSize(5);
    dataSource.setMinimumIdle(1);
    return dataSource;
  }
}
