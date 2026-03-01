package com.warmhole.migration.api;

import org.hamcrest.Matchers;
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
class RuleMigrationControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Test
    void migratesCaseTypeRule() throws Exception {
        String xml = """
            <CaseType class=\"Work-Cover-\" name=\"LoanCase\">
              <stage name=\"Intake\"/>
              <stage name=\"Approval\"/>
            </CaseType>
            """;

        String payload = """
            {
              "pegaRuleXml": %s,
              "targetEngine": "camunda",
              "packageName": "com.test.generated"
            }
            """.formatted(toJsonString(xml));

        mockMvc.perform(post("/api/migrations/rule")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ruleType").value("CASE_TYPE"))
            .andExpect(jsonPath("$.artifacts.length()").value(2))
            .andExpect(jsonPath("$.artifacts[0].fileName", Matchers.containsString("_case.bpmn")));
    }

    @Test
    void migratesCaseTypeRuleToActivitiBpmn() throws Exception {
        String xml = """
            <CaseType class="Work-Cover-" name="LoanCase">
              <stage name="Intake"/>
              <stage name="Approval"/>
            </CaseType>
            """;

        String payload = """
            {
              "pegaRuleXml": %s,
              "targetEngine": "activiti",
              "packageName": "com.test.generated"
            }
            """.formatted(toJsonString(xml));

        mockMvc.perform(post("/api/migrations/rule")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.targetEngine").value("activiti"))
            .andExpect(jsonPath("$.ruleType").value("CASE_TYPE"))
            .andExpect(jsonPath("$.artifacts[0].content", Matchers.containsString("xmlns:activiti=\"http://activiti.org/bpmn\"")))
            .andExpect(jsonPath("$.artifacts[0].content", Matchers.containsString("activiti:candidateGroups=\"case-workers\"")))
            .andExpect(jsonPath("$.artifacts[1].fileName", Matchers.endsWith("Case.java")));
    }

    @Test
    void migratesDecisionTableRule() throws Exception {
        String xml = """
            <DecisionTable class=\"Rule-Declare-DecisionTable\" name=\"EligibilityDecision\">
              <row when=\"Amount &gt; 50000\" result=\"MANAGER_REVIEW\"/>
              <row when=\"Amount &lt;= 50000\" result=\"AUTO_APPROVE\"/>
            </DecisionTable>
            """;

        String payload = """
            {
              "pegaRuleXml": %s,
              "targetEngine": "activiti"
            }
            """.formatted(toJsonString(xml));

        mockMvc.perform(post("/api/migrations/rule")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ruleType").value("DECISION_TABLE"))
            .andExpect(jsonPath("$.artifacts[0].fileName", Matchers.containsString("_decision.dmn")));
    }

    @Test
    void fallsBackForUnknownRuleType() throws Exception {
        String xml = """
            <SomeCustomRule name=\"CustomRule\" purpose=\"Legacy\"/>
            """;

        String payload = """
            {
              "pegaRuleXml": %s
            }
            """.formatted(toJsonString(xml));

        mockMvc.perform(post("/api/migrations/rule")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.ruleType").value("UNKNOWN"))
            .andExpect(jsonPath("$.warnings[0].code").value("UNSUPPORTED_RULE_AUTOMATION"));
    }

    @Test
    void migratesPegaApplicationBundleToActiviti() throws Exception {
        String caseXml = """
            <CaseType class="Work-Cover-" name="LoanCase">
              <stage name="Intake"/>
              <stage name="Approval"/>
            </CaseType>
            """;

        String flowXml = """
            <Flow class="Rule-Obj-Flow" name="LoanFlow">
              <shape id="start1" name="Start" type="Start"/>
              <shape id="review1" name="Review Application" type="Assignment"/>
              <shape id="service1" name="Call Credit Bureau" type="Service"/>
              <shape id="end1" name="End" type="End"/>
              <connector from="start1" to="review1"/>
              <connector from="review1" to="service1"/>
              <connector from="service1" to="end1"/>
            </Flow>
            """;

        String activityXml = """
            <Activity class="Rule-Obj-Activity" name="SyncLoanData">
              <step number="1" method="Property-Set" target=".Status" value="Pending"/>
            </Activity>
            """;

        String payload = """
            {
              "pegaRuleXmls": [%s, %s, %s],
              "packageName": "com.test.generated"
            }
            """.formatted(toJsonString(caseXml), toJsonString(flowXml), toJsonString(activityXml));

        mockMvc.perform(post("/api/migrations/activiti/application")
                .contentType(MediaType.APPLICATION_JSON)
                .content(payload))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.targetEngine").value("activiti"))
            .andExpect(jsonPath("$.totalRules").value(3))
            .andExpect(jsonPath("$.artifacts[*].fileName", Matchers.hasItem(Matchers.containsString(".bpmn"))))
            .andExpect(jsonPath("$.artifacts[*].fileName", Matchers.hasItem(Matchers.containsString(".java"))))
            .andExpect(jsonPath("$.artifacts[*].content", Matchers.hasItem(Matchers.containsString("xmlns:activiti=\"http://activiti.org/bpmn\""))));
    }

    private String toJsonString(String value) {
        return "\"" + value
            .replace("\\", "\\\\")
            .replace("\"", "\\\"")
            .replace("\n", "\\n") + "\"";
    }
}
