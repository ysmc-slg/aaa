package com.troubleshoot.playbook.model;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

@Data
public class Playbook {

  private String id;
  private String name;
  private String description;
  private PlaybookTrigger trigger = new PlaybookTrigger();
  private List<PlaybookParameter> parameters = new ArrayList<>();
  private List<PlaybookStep> steps = new ArrayList<>();
  private String conclusionTemplate;
}
