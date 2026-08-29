package com.troubleshoot.playbook;

import com.troubleshoot.config.DataSourceProperties;
import com.troubleshoot.playbook.model.DiagnosisResult;
import com.troubleshoot.playbook.model.Playbook;
import com.troubleshoot.playbook.model.PlaybookStep;
import com.troubleshoot.service.ConclusionService;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class PlaybookExecutor {

  private final ReadOnlyQueryExecutor queryExecutor;
  private final ExpressionEvaluator expressionEvaluator;
  private final ConclusionService conclusionService;
  private final DataSourceProperties dataSourceProperties;

  public PlaybookExecutor(
      ReadOnlyQueryExecutor queryExecutor,
      ExpressionEvaluator expressionEvaluator,
      ConclusionService conclusionService,
      DataSourceProperties dataSourceProperties) {
    this.queryExecutor = queryExecutor;
    this.expressionEvaluator = expressionEvaluator;
    this.conclusionService = conclusionService;
    this.dataSourceProperties = dataSourceProperties;
  }

  public DiagnosisResult execute(Playbook playbook, Map<String, Object> params) {
    long start = System.currentTimeMillis();
    Map<String, DiagnosisResult.StepExecutionResult> stepResults = new LinkedHashMap<>();
    String earlyExitReason = null;

    for (PlaybookStep step : playbook.getSteps()) {
      if (!expressionEvaluator.evaluateCondition(step.getWhen(), stepResults, params)) {
        stepResults.put(
            step.getId(),
            DiagnosisResult.StepExecutionResult.builder()
                .stepId(step.getId())
                .stepName(step.getName())
                .executed(false)
                .skipReason("条件不满足，跳过此步骤")
                .build());
        continue;
      }

      long stepStart = System.currentTimeMillis();
      String datasource =
          step.getDatasource() != null ? step.getDatasource() : dataSourceProperties.getDefaultSource();

      try {
        List<Map<String, Object>> rows =
            queryExecutor.execute(datasource, step.getSql(), params, stepResults);
        DiagnosisResult.StepExecutionResult result =
            DiagnosisResult.StepExecutionResult.builder()
                .stepId(step.getId())
                .stepName(step.getName())
                .datasource(datasource)
                .executed(true)
                .rows(rows)
                .rowCount(rows.size())
                .durationMs(System.currentTimeMillis() - stepStart)
                .build();
        stepResults.put(step.getId(), result);

        if (rows.isEmpty() && step.getOnEmpty() != null) {
          earlyExitReason = expressionEvaluator.resolveTemplate(step.getOnEmpty(), stepResults, params);
          if (step.isStopOnEmpty()) {
            break;
          }
        }
      } catch (Exception ex) {
        stepResults.put(
            step.getId(),
            DiagnosisResult.StepExecutionResult.builder()
                .stepId(step.getId())
                .stepName(step.getName())
                .datasource(datasource)
                .executed(true)
                .error(ex.getMessage())
                .durationMs(System.currentTimeMillis() - stepStart)
                .build());
        earlyExitReason = "步骤 [" + step.getName() + "] 执行失败: " + ex.getMessage();
        break;
      }
    }

    String conclusion =
        conclusionService.buildConclusion(playbook, stepResults, params, earlyExitReason);

    return DiagnosisResult.builder()
        .playbookId(playbook.getId())
        .playbookName(playbook.getName())
        .success(earlyExitReason == null)
        .conclusion(conclusion)
        .earlyExitReason(earlyExitReason)
        .steps(new ArrayList<>(stepResults.values()))
        .parameters(params)
        .durationMs(System.currentTimeMillis() - start)
        .build();
  }
}
