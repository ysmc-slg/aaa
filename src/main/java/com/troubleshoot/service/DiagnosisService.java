package com.troubleshoot.service;

import com.troubleshoot.playbook.PlaybookExecutor;
import com.troubleshoot.playbook.PlaybookLoader;
import com.troubleshoot.playbook.model.DiagnosisResult;
import com.troubleshoot.playbook.model.Playbook;
import com.troubleshoot.playbook.model.PlaybookParameter;
import org.springframework.stereotype.Service;

import java.util.Map;

@Service
public class DiagnosisService {

  private final PlaybookLoader playbookLoader;
  private final PlaybookExecutor playbookExecutor;

  public DiagnosisService(PlaybookLoader playbookLoader, PlaybookExecutor playbookExecutor) {
    this.playbookLoader = playbookLoader;
    this.playbookExecutor = playbookExecutor;
  }

  public DiagnosisResult diagnose(String playbookId, Map<String, Object> params) {
    Playbook playbook =
        playbookLoader
            .findById(playbookId)
            .orElseThrow(() -> new IllegalArgumentException("未找到排查剧本: " + playbookId));

    validateParams(playbook, params);
    return playbookExecutor.execute(playbook, params);
  }

  private void validateParams(Playbook playbook, Map<String, Object> params) {
    for (PlaybookParameter parameter : playbook.getParameters()) {
      if (parameter.isRequired()) {
        Object value = params.get(parameter.getName());
        if (value == null || String.valueOf(value).isBlank()) {
          throw new IllegalArgumentException("缺少必填参数: " + parameter.getLabel());
        }
      }
    }
  }
}
