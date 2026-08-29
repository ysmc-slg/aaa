package com.troubleshoot.service;

import com.troubleshoot.config.TroubleshootProperties;
import com.troubleshoot.playbook.ExpressionEvaluator;
import com.troubleshoot.playbook.model.DiagnosisResult;
import com.troubleshoot.playbook.model.Playbook;
import org.springframework.http.HttpEntity;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Service;
import org.springframework.web.client.RestTemplate;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
public class ConclusionService {

  private final ExpressionEvaluator expressionEvaluator;
  private final TroubleshootProperties properties;
  private final RestTemplate restTemplate = new RestTemplate();

  public ConclusionService(
      ExpressionEvaluator expressionEvaluator, TroubleshootProperties properties) {
    this.expressionEvaluator = expressionEvaluator;
    this.properties = properties;
  }

  public String buildConclusion(
      Playbook playbook,
      Map<String, DiagnosisResult.StepExecutionResult> stepResults,
      Map<String, Object> params,
      String earlyExitReason) {
    if (earlyExitReason != null) {
      return earlyExitReason;
    }

    if (playbook.getConclusionTemplate() != null && !playbook.getConclusionTemplate().isBlank()) {
      String templateResult =
          expressionEvaluator.resolveTemplate(playbook.getConclusionTemplate(), stepResults, params);
      if (properties.getLlm().isEnabled()) {
        return enhanceWithLlm(playbook, stepResults, params, templateResult);
      }
      return templateResult;
    }

  return buildDefaultConclusion(playbook, stepResults, params);
  }

  private String buildDefaultConclusion(
      Playbook playbook,
      Map<String, DiagnosisResult.StepExecutionResult> stepResults,
      Map<String, Object> params) {
    StringBuilder builder = new StringBuilder();
    builder.append("【").append(playbook.getName()).append("】排查完成\n\n");
    for (DiagnosisResult.StepExecutionResult step : stepResults.values()) {
      builder.append("▸ ").append(step.getStepName());
      if (!step.isExecuted()) {
        builder.append("（已跳过）\n");
        continue;
      }
      if (step.getError() != null) {
        builder.append("：执行失败 - ").append(step.getError()).append("\n");
        continue;
      }
      builder.append("：查到 ").append(step.getRowCount()).append(" 条记录\n");
    }
    if (properties.getLlm().isEnabled()) {
      return enhanceWithLlm(playbook, stepResults, params, builder.toString());
    }
    return builder.toString();
  }

  private String enhanceWithLlm(
      Playbook playbook,
      Map<String, DiagnosisResult.StepExecutionResult> stepResults,
      Map<String, Object> params,
      String baseConclusion) {
    try {
      String prompt =
          """
          你是一名资深运维工程师，请根据以下排查数据给出简洁的中文结论和建议。

          问题类型：%s
          输入参数：%s
          各步骤查询结果：%s
          初步结论：%s

          请输出：
          1. 问题原因分析
          2. 处理建议
          3. 是否需要人工介入
          """
              .formatted(playbook.getName(), params, stepResults, baseConclusion);

      Map<String, Object> request = new HashMap<>();
      request.put("model", properties.getLlm().getModel());
      request.put(
          "messages",
          List.of(Map.of("role", "user", "content", prompt)));

      HttpHeaders headers = new HttpHeaders();
      headers.setContentType(MediaType.APPLICATION_JSON);
      headers.setBearerAuth(properties.getLlm().getApiKey());

      @SuppressWarnings("unchecked")
      Map<String, Object> response =
          restTemplate.postForObject(
              properties.getLlm().getApiUrl(),
              new HttpEntity<>(request, headers),
              Map.class);

      if (response != null && response.containsKey("choices")) {
        @SuppressWarnings("unchecked")
        List<Map<String, Object>> choices = (List<Map<String, Object>>) response.get("choices");
        if (!choices.isEmpty()) {
          @SuppressWarnings("unchecked")
          Map<String, Object> message = (Map<String, Object>) choices.get(0).get("message");
          return String.valueOf(message.get("content"));
        }
      }
    } catch (Exception ignored) {
      // LLM 不可用时回退到模板结论
    }
    return baseConclusion;
  }
}
