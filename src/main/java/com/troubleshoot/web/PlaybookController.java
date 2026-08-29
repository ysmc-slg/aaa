package com.troubleshoot.web;

import com.troubleshoot.playbook.PlaybookLoader;
import com.troubleshoot.playbook.model.Playbook;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collection;

@RestController
@RequestMapping("/api/playbooks")
public class PlaybookController {

  private final PlaybookLoader playbookLoader;

  public PlaybookController(PlaybookLoader playbookLoader) {
    this.playbookLoader = playbookLoader;
  }

  @GetMapping
  public Collection<Playbook> list() {
    return playbookLoader.listAll();
  }

  @GetMapping("/{id}")
  public Playbook get(@PathVariable String id) {
    return playbookLoader
        .findById(id)
        .orElseThrow(() -> new IllegalArgumentException("未找到排查剧本: " + id));
  }
}
