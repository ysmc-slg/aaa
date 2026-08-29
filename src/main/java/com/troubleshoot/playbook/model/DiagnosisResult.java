package com.troubleshoot.playbook.model;

import lombok.Builder;
import lombok.Data;

import java.util.List;
import java.util.Map;

@Data
@Builder
public class DiagnosisResult {

  private String playbookId;
  private String playbookName;
  private boolean success;
  private String conclusion;
  private String earlyExitReason;
  private List<StepExecutionResult> steps;
  private Map<String, Object> parameters;
  private long durationMs;

  @Data
  @Builder
  public static class StepExecutionResult {
    private String stepId;
    private String stepName;
    private String datasource;
    private boolean executed;
    private String skipReason;
    private List<Map<String, Object>> rows;
    private int rowCount;
    private long durationMs;
    private String error;
  }
}
