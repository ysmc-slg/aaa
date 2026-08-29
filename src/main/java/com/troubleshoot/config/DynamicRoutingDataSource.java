package com.troubleshoot.config;

import org.springframework.jdbc.datasource.lookup.AbstractRoutingDataSource;

public class DynamicRoutingDataSource extends AbstractRoutingDataSource {

  private static final ThreadLocal<String> CONTEXT = new ThreadLocal<>();

  public static void setDataSource(String dataSource) {
    CONTEXT.set(dataSource);
  }

  public static void clear() {
    CONTEXT.remove();
  }

  @Override
  protected Object determineCurrentLookupKey() {
    return CONTEXT.get();
  }
}
