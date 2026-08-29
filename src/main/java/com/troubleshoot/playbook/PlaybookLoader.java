package com.troubleshoot.playbook;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.PropertyNamingStrategies;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import com.troubleshoot.config.TroubleshootProperties;
import com.troubleshoot.playbook.model.Playbook;
import jakarta.annotation.PostConstruct;
import org.springframework.core.io.Resource;
import org.springframework.core.io.support.PathMatchingResourcePatternResolver;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.io.InputStream;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

@Component
public class PlaybookLoader {

  private final TroubleshootProperties properties;
  private final Map<String, Playbook> playbooks = new LinkedHashMap<>();
  private final ObjectMapper yamlMapper =
      new ObjectMapper(new YAMLFactory())
          .setPropertyNamingStrategy(PropertyNamingStrategies.SNAKE_CASE);

  public PlaybookLoader(TroubleshootProperties properties) {
    this.properties = properties;
  }

  @PostConstruct
  public void load() throws IOException {
    String location = properties.getPlaybooks().getLocation();
    if (!location.endsWith("/")) {
      location = location + "/";
    }
    String pattern = location + "*.yml";
    Resource[] resources = new PathMatchingResourcePatternResolver().getResources(pattern);
    for (Resource resource : resources) {
      String filename = resource.getFilename();
      if (filename != null && filename.startsWith("_")) {
        continue;
      }
      try (InputStream input = resource.getInputStream()) {
        Playbook playbook = yamlMapper.readValue(input, Playbook.class);
        if (playbook.getId() == null || playbook.getId().isBlank()) {
          if (filename != null) {
            playbook.setId(filename.replace(".yml", ""));
          }
        }
        playbooks.put(playbook.getId(), playbook);
      }
    }
  }

  public Collection<Playbook> listAll() {
    return playbooks.values();
  }

  public Optional<Playbook> findById(String id) {
    return Optional.ofNullable(playbooks.get(id));
  }
}
