package com.troubleshoot.playbook.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class PlaybookTrigger {

  private List<String> keywords = new ArrayList<>();
  private String entity;
}
