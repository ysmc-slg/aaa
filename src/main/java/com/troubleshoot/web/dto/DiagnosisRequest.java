package com.troubleshoot.web.dto;

import jakarta.validation.constraints.NotBlank;
import lombok.Data;

import java.util.Map;

@Data
public class DiagnosisRequest {

  @NotBlank(message = "请选择排查类型")
  private String playbookId;

  private Map<String, Object> parameters;
}
