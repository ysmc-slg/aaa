package com.troubleshoot.config;

import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Configuration;
import org.springframework.jdbc.core.JdbcTemplate;

import jakarta.annotation.PostConstruct;
import java.util.List;

@Configuration
@ConditionalOnProperty(name = "troubleshoot.datasource.sources.order-db.driver-class-name", havingValue = "org.h2.Driver")
public class DemoDataInitializer {

  private final JdbcTemplate jdbcTemplate;
  private final DataSourceProperties properties;

  public DemoDataInitializer(JdbcTemplate jdbcTemplate, DataSourceProperties properties) {
    this.jdbcTemplate = jdbcTemplate;
    this.properties = properties;
  }

  @PostConstruct
  public void init() {
    for (String ds : List.of("order-db", "payment-db", "inventory-db")) {
      initDataSource(ds);
    }
  }

  private void initDataSource(String datasource) {
    try {
      DynamicRoutingDataSource.setDataSource(datasource);
      switch (datasource) {
        case "order-db" -> initOrderDb();
        case "payment-db" -> initPaymentDb();
        case "inventory-db" -> initInventoryDb();
        default -> {}
      }
    } finally {
      DynamicRoutingDataSource.clear();
    }
  }

  private void initOrderDb() {
    jdbcTemplate.execute(
        """
        CREATE TABLE IF NOT EXISTS t_order (
          order_id VARCHAR(32) PRIMARY KEY,
          user_id VARCHAR(32),
          status VARCHAR(20),
          amount DECIMAL(10,2),
          create_time TIMESTAMP,
          pay_time TIMESTAMP
        )
        """);
    jdbcTemplate.execute(
        """
        CREATE TABLE IF NOT EXISTS t_auto_order_task (
          task_id VARCHAR(32) PRIMARY KEY,
          order_id VARCHAR(32),
          status VARCHAR(20),
          fail_reason VARCHAR(255),
          retry_count INT,
          update_time TIMESTAMP
        )
        """);
    jdbcTemplate.execute(
        """
        CREATE TABLE IF NOT EXISTS t_order_log (
          id BIGINT AUTO_INCREMENT PRIMARY KEY,
          order_id VARCHAR(32),
          action VARCHAR(50),
          content VARCHAR(500),
          create_time TIMESTAMP
        )
        """);

    jdbcTemplate.update("DELETE FROM t_order");
    jdbcTemplate.update("DELETE FROM t_auto_order_task");
    jdbcTemplate.update("DELETE FROM t_order_log");

    jdbcTemplate.update(
        "INSERT INTO t_order VALUES ('O20240829001','U1001','PAID',299.00,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
    jdbcTemplate.update(
        "INSERT INTO t_auto_order_task VALUES ('T001','O20240829001','FAILED','库存不足',3,CURRENT_TIMESTAMP)");
    jdbcTemplate.update(
        "INSERT INTO t_order_log VALUES (1,'O20240829001','AUTO_ORDER','自动下单失败：库存不足',CURRENT_TIMESTAMP)");

    jdbcTemplate.update(
        "INSERT INTO t_order VALUES ('O20240829002','U1002','PAID',199.00,CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
    jdbcTemplate.update(
        "INSERT INTO t_auto_order_task VALUES ('T002','O20240829002','SUCCESS',NULL,0,CURRENT_TIMESTAMP)");
    jdbcTemplate.update(
        "INSERT INTO t_order_log VALUES (2,'O20240829002','AUTO_ORDER','自动下单成功',CURRENT_TIMESTAMP)");
  }

  private void initPaymentDb() {
    jdbcTemplate.execute(
        """
        CREATE TABLE IF NOT EXISTS t_payment (
          payment_id VARCHAR(32) PRIMARY KEY,
          order_id VARCHAR(32),
          status VARCHAR(20),
          amount DECIMAL(10,2),
          channel VARCHAR(20),
          create_time TIMESTAMP,
          callback_time TIMESTAMP
        )
        """);
    jdbcTemplate.update("DELETE FROM t_payment");
    jdbcTemplate.update(
        "INSERT INTO t_payment VALUES ('P001','O20240829001','SUCCESS',299.00,'WECHAT',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
    jdbcTemplate.update(
        "INSERT INTO t_payment VALUES ('P002','O20240829002','SUCCESS',199.00,'ALIPAY',CURRENT_TIMESTAMP,CURRENT_TIMESTAMP)");
  }

  private void initInventoryDb() {
    jdbcTemplate.execute(
        """
        CREATE TABLE IF NOT EXISTS t_inventory (
          sku_id VARCHAR(32) PRIMARY KEY,
          sku_name VARCHAR(100),
          stock INT,
          locked_stock INT,
          update_time TIMESTAMP
        )
        """);
    jdbcTemplate.execute(
        """
        CREATE TABLE IF NOT EXISTS t_order_sku (
          id BIGINT AUTO_INCREMENT PRIMARY KEY,
          order_id VARCHAR(32),
          sku_id VARCHAR(32),
          quantity INT
        )
        """);
    jdbcTemplate.update("DELETE FROM t_inventory");
    jdbcTemplate.update("DELETE FROM t_order_sku");
    jdbcTemplate.update(
        "INSERT INTO t_inventory VALUES ('SKU001','测试商品A',0,0,CURRENT_TIMESTAMP)");
    jdbcTemplate.update(
        "INSERT INTO t_inventory VALUES ('SKU002','测试商品B',100,5,CURRENT_TIMESTAMP)");
    jdbcTemplate.update("INSERT INTO t_order_sku VALUES (1,'O20240829001','SKU001',1)");
    jdbcTemplate.update("INSERT INTO t_order_sku VALUES (2,'O20240829002','SKU002',1)");
  }
}
