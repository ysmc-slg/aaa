package com.troubleshoot.playbook.model;

import lombok.Data;

@Data
public class PlaybookStep {

  private String id;
  private String name;
  private String datasource;
  private String sql;
  private String when;
  private String onEmpty;
  private boolean stopOnEmpty;
}
