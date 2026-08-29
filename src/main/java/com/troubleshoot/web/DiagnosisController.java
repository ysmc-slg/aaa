package com.troubleshoot.web;

import com.troubleshoot.playbook.model.DiagnosisResult;
import com.troubleshoot.service.DiagnosisService;
import com.troubleshoot.web.dto.DiagnosisRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Map;

@RestController
@RequestMapping("/api/diagnosis")
public class DiagnosisController {

  private final DiagnosisService diagnosisService;

  public DiagnosisController(DiagnosisService diagnosisService) {
    this.diagnosisService = diagnosisService;
  }

  @PostMapping
  public DiagnosisResult diagnose(@Valid @RequestBody DiagnosisRequest request) {
    return diagnosisService.diagnose(
        request.getPlaybookId(),
        request.getParameters() != null ? request.getParameters() : Map.of());
  }

  @ExceptionHandler(IllegalArgumentException.class)
  public ResponseEntity<Map<String, String>> handleBadRequest(IllegalArgumentException ex) {
    return ResponseEntity.badRequest().body(Map.of("error", ex.getMessage()));
  }
}
