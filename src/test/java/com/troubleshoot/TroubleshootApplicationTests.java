package com.troubleshoot;

import com.troubleshoot.playbook.PlaybookLoader;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class TroubleshootApplicationTests {

  @Autowired private MockMvc mockMvc;

  @Autowired private PlaybookLoader playbookLoader;

  @Test
  void contextLoads() {
    assertThat(playbookLoader.listAll()).isNotEmpty();
  }

  @Test
  void listPlaybooks() throws Exception {
    mockMvc.perform(get("/api/playbooks")).andExpect(status().isOk());
  }

  @Test
  void diagnoseOrderNotAutoPlaced() throws Exception {
    mockMvc
        .perform(
            post("/api/diagnosis")
                .contentType(MediaType.APPLICATION_JSON)
                .content(
                    """
                    {
                      "playbookId": "order-not-auto-placed",
                      "parameters": { "orderId": "O20240829001" }
                    }
                    """))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.playbookId").value("order-not-auto-placed"))
        .andExpect(jsonPath("$.conclusion").isNotEmpty())
        .andExpect(jsonPath("$.steps").isArray());
  }
}
