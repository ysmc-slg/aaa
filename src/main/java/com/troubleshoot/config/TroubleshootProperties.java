package com.troubleshoot.config;

import lombok.Data;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

@Data
@Component
@ConfigurationProperties(prefix = "troubleshoot")
public class TroubleshootProperties {

  private Playbooks playbooks = new Playbooks();
  private Llm llm = new Llm();

  @Data
  public static class Playbooks {
    private String location = "classpath:playbooks/";
  }

  @Data
  public static class Llm {
    private boolean enabled;
    private String apiUrl;
    private String apiKey;
    private String model = "deepseek-chat";
  }
}
