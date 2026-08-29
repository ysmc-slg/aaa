package com.troubleshoot.playbook.model;

import lombok.Data;

@Data
public class PlaybookParameter {

  private String name;
  private String label;
  private String type = "text";
  private boolean required = true;
  private String placeholder;
}
