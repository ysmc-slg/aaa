package com.troubleshoot.playbook;

import com.troubleshoot.config.DynamicRoutingDataSource;
import com.troubleshoot.playbook.model.DiagnosisResult;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.core.namedparam.MapSqlParameterSource;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Component;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Component
public class ReadOnlyQueryExecutor {

  private static final Pattern PARAM_PATTERN = Pattern.compile("#\\{([a-zA-Z0-9_]+)\\}");
  private static final Pattern STEP_FIELD_PATTERN =
      Pattern.compile("\\$\\{([a-zA-Z0-9_]+)\\.([a-zA-Z0-9_]+)\\}");

  private final JdbcTemplate jdbcTemplate;
  private final ExpressionEvaluator expressionEvaluator;

  public ReadOnlyQueryExecutor(JdbcTemplate jdbcTemplate, ExpressionEvaluator expressionEvaluator) {
    this.jdbcTemplate = jdbcTemplate;
    this.expressionEvaluator = expressionEvaluator;
  }

  public List<Map<String, Object>> execute(
      String datasource,
      String sql,
      Map<String, Object> params,
      Map<String, DiagnosisResult.StepExecutionResult> stepResults) {
  validateReadOnly(sql);
    try {
      DynamicRoutingDataSource.setDataSource(datasource);
      NamedParameterJdbcTemplate namedTemplate = new NamedParameterJdbcTemplate(jdbcTemplate);
      MapSqlParameterSource parameterSource = buildParameterSource(sql, params, stepResults);
      String parameterizedSql = convertToNamedParameters(sql);
      List<Map<String, Object>> rows = namedTemplate.queryForList(parameterizedSql, parameterSource);
      return normalizeRows(rows);
    } finally {
      DynamicRoutingDataSource.clear();
    }
  }

  private void validateReadOnly(String sql) {
    String normalized = sql.trim().toLowerCase();
    if (!normalized.startsWith("select")) {
      throw new IllegalArgumentException("Only SELECT queries are allowed");
    }
    String[] forbidden =
        new String[] {"insert ", "update ", "delete ", "drop ", "alter ", "truncate ", "create "};
    for (String keyword : forbidden) {
      if (normalized.contains(keyword)) {
        throw new IllegalArgumentException("Forbidden SQL keyword detected: " + keyword.trim());
      }
    }
  }

  private String convertToNamedParameters(String sql) {
    Matcher matcher = PARAM_PATTERN.matcher(sql);
    StringBuffer buffer = new StringBuffer();
    while (matcher.find()) {
      matcher.appendReplacement(buffer, ":" + matcher.group(1));
    }
    matcher.appendTail(buffer);
    return buffer.toString();
  }

  private MapSqlParameterSource buildParameterSource(
      String sql,
      Map<String, Object> params,
      Map<String, DiagnosisResult.StepExecutionResult> stepResults) {
    MapSqlParameterSource source = new MapSqlParameterSource();
    Matcher matcher = PARAM_PATTERN.matcher(sql);
    while (matcher.find()) {
      String paramName = matcher.group(1);
      if (params.containsKey(paramName)) {
        source.addValue(paramName, params.get(paramName));
      }
    }

    Matcher stepMatcher = STEP_FIELD_PATTERN.matcher(sql);
    while (stepMatcher.find()) {
      String stepId = stepMatcher.group(1);
      String field = stepMatcher.group(2);
      DiagnosisResult.StepExecutionResult stepResult = stepResults.get(stepId);
      if (stepResult != null && stepResult.getRows() != null && !stepResult.getRows().isEmpty()) {
        source.addValue(field, stepResult.getRows().get(0).get(field));
      }
    }
    return source;
  }

  private List<Map<String, Object>> normalizeRows(List<Map<String, Object>> rows) {
    List<Map<String, Object>> normalized = new ArrayList<>();
    for (Map<String, Object> row : rows) {
      Map<String, Object> normalizedRow = new LinkedHashMap<>();
      for (Map.Entry<String, Object> entry : row.entrySet()) {
        normalizedRow.put(entry.getKey().toLowerCase(), entry.getValue());
      }
      normalized.add(normalizedRow);
    }
    return normalized;
  }
}
