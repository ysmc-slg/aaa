package com.troubleshoot.playbook;

import com.troubleshoot.playbook.model.DiagnosisResult;
import org.springframework.stereotype.Component;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ExpressionEvaluator {

  private static final Pattern FIELD_PATTERN =
      Pattern.compile("\\$\\{([a-zA-Z0-9_]+)\\.([a-zA-Z0-9_]+)\\}");
  private static final Pattern PARAM_PATTERN =
      Pattern.compile("\\$\\{([a-zA-Z0-9_]+)\\}");

  public boolean evaluateCondition(
      String expression,
      Map<String, DiagnosisResult.StepExecutionResult> stepResults,
      Map<String, Object> params) {
    if (expression == null || expression.isBlank()) {
      return true;
    }
    String resolved = resolveExpression(expression, stepResults, params);
    return evaluateBoolean(resolved);
  }

  public String resolveTemplate(
      String template,
      Map<String, DiagnosisResult.StepExecutionResult> stepResults,
      Map<String, Object> params) {
    if (template == null) {
      return "";
    }
    return resolveExpression(template, stepResults, params);
  }

  private String resolveExpression(
      String expression,
      Map<String, DiagnosisResult.StepExecutionResult> stepResults,
      Map<String, Object> params) {
    String result = resolveStepFields(expression, stepResults, params);
    return resolveParams(result, params);
  }

  private String resolveStepFields(
      String expression,
      Map<String, DiagnosisResult.StepExecutionResult> stepResults,
      Map<String, Object> params) {
    Matcher matcher = FIELD_PATTERN.matcher(expression);
    StringBuffer buffer = new StringBuffer();
    while (matcher.find()) {
      String stepId = matcher.group(1);
      String field = matcher.group(2);
      String value = lookupStepValue(stepId, field, stepResults);
      matcher.appendReplacement(buffer, Matcher.quoteReplacement(value));
    }
    matcher.appendTail(buffer);
    return buffer.toString();
  }

  private String resolveParams(String expression, Map<String, Object> params) {
    if (params == null) {
      return expression;
    }
    Matcher matcher = PARAM_PATTERN.matcher(expression);
    StringBuffer buffer = new StringBuffer();
    while (matcher.find()) {
      String paramName = matcher.group(1);
      Object value = params.get(paramName);
      matcher.appendReplacement(
          buffer, Matcher.quoteReplacement(value == null ? "" : String.valueOf(value)));
    }
    matcher.appendTail(buffer);
    return buffer.toString();
  }

  private String lookupStepValue(
      String stepId,
      String field,
      Map<String, DiagnosisResult.StepExecutionResult> stepResults) {
    DiagnosisResult.StepExecutionResult stepResult = stepResults.get(stepId);
    if (stepResult == null || stepResult.getRows() == null || stepResult.getRows().isEmpty()) {
      return "";
    }
    Map<String, Object> firstRow = stepResult.getRows().get(0);
    Object value = firstRow.get(field);
    return value == null ? "" : String.valueOf(value);
  }

  private boolean evaluateBoolean(String expression) {
    String trimmed = expression.trim();
    if (trimmed.equalsIgnoreCase("true")) {
      return true;
    }
    if (trimmed.equalsIgnoreCase("false")) {
      return false;
    }

    if (trimmed.contains("==")) {
      String[] parts = trimmed.split("==", 2);
      return normalize(parts[0]).equals(normalize(parts[1]));
    }
    if (trimmed.contains("!=")) {
      String[] parts = trimmed.split("!=", 2);
      return !normalize(parts[0]).equals(normalize(parts[1]));
    }
    if (trimmed.contains("&&")) {
      String[] parts = trimmed.split("&&");
      for (String part : parts) {
        if (!evaluateBoolean(part)) {
          return false;
        }
      }
      return true;
    }
    if (trimmed.contains("||")) {
      String[] parts = trimmed.split("\\|\\|");
      for (String part : parts) {
        if (evaluateBoolean(part)) {
          return true;
        }
      }
      return false;
    }
    return !trimmed.isBlank() && !"null".equalsIgnoreCase(trimmed);
  }

  private String normalize(String value) {
    String trimmed = value.trim();
    if ((trimmed.startsWith("'") && trimmed.endsWith("'"))
        || (trimmed.startsWith("\"") && trimmed.endsWith("\""))) {
      return trimmed.substring(1, trimmed.length() - 1);
    }
    return trimmed;
  }

  public Map<String, Object> buildContext(
      Map<String, DiagnosisResult.StepExecutionResult> stepResults, Map<String, Object> params) {
    Map<String, Object> context = new HashMap<>();
    if (params != null) {
      context.putAll(params);
    }
    for (Map.Entry<String, DiagnosisResult.StepExecutionResult> entry : stepResults.entrySet()) {
      List<Map<String, Object>> rows = entry.getValue().getRows();
      if (rows != null && !rows.isEmpty()) {
        context.put(entry.getKey(), rows.get(0));
      }
    }
    return context;
  }
}
