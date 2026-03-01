package com.warmhole.migration.api;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class MigrationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void migrateFlowReturnsBpmnAndIr() throws Exception {
        String xml = """
            <Flow name=\"LoanApproval\">
              <shapes>
                <shape id=\"start1\" name=\"Start\" type=\"Start\"/>
                <shape id=\"assign1\" name=\"Manager Approval\" type=\"Assignment\"/>
                <shape id=\"end1\" name=\"End\" type=\"End\"/>
              </shapes>
              <connectors>
                <connector id=\"c1\" from=\"start1\" to=\"assign1\"/>
                <connector id=\"c2\" from=\"assign1\" to=\"end1\"/>
              </connectors>
            </Flow>
            """;

        String payload = """
            {
              "pegaFlowXml": %s,
              "targetEngine": "camunda"
            }
            """.formatted(toJsonString(xml));

        mockMvc.perform(post("/api/migrations/flow")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.processKey").value("loanapproval"))
            .andExpect(jsonPath("$.processIr.nodes.length()").value(3))
            .andExpect(jsonPath("$.bpmnXml").value(org.hamcrest.Matchers.containsString("bpmn:process")));
    }

    @Test
    void migrateFlowRejectsInvalidXml() throws Exception {
        String payload = """
            {
              "pegaFlowXml": "<Flow><broken></Flow>",
              "targetEngine": "activiti"
            }
            """;

        mockMvc.perform(post("/api/migrations/flow")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isBadRequest())
            .andExpect(jsonPath("$.error").value("bad_request"));
    }

    @Test
    void migrateFlowGeneratesActivitiSpecificBpmn() throws Exception {
        String xml = """
            <Flow name="LoanApprovalActiviti">
              <shape id="start1" name="Start" type="Start"/>
              <shape id="review1" name="Review Application" type="Assignment"/>
              <shape id="service1" name="Push To Core Banking" type="Service"/>
              <shape id="end1" name="End" type="End"/>
              <connector id="c1" from="start1" to="review1"/>
              <connector id="c2" from="review1" to="service1"/>
              <connector id="c3" from="service1" to="end1"/>
            </Flow>
            """;

        String payload = """
            {
              "pegaFlowXml": %s,
              "targetEngine": "activiti"
            }
            """.formatted(toJsonString(xml));

        mockMvc.perform(post("/api/migrations/flow")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.targetEngine").value("activiti"))
            .andExpect(jsonPath("$.bpmnXml").value(org.hamcrest.Matchers.containsString("xmlns:activiti=\"http://activiti.org/bpmn\"")))
            .andExpect(jsonPath("$.bpmnXml").value(org.hamcrest.Matchers.containsString("activiti:candidateGroups=\"case-workers\"")))
            .andExpect(jsonPath("$.bpmnXml").value(org.hamcrest.Matchers.containsString("activiti:class=\"com.warmhole.generated.PushToCoreBankingDelegate\"")));
    }

    private String toJsonString(String value) {
        return "\"" + value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n") + "\"";
    }
}
