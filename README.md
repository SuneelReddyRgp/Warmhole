# Warmhole

Spring Boot migration accelerator for converting Pega rule XML into Java and workflow artifacts, with an Activiti-first backend workflow target.

## Features
- `POST /api/migrations/flow`: flow-only migration to BPMN.
- `POST /api/migrations/rule`: generic rule migration with automatic rule-type detection.
- `POST /api/migrations/activiti/application`: bulk migration of multiple Pega rule XMLs into Activiti-oriented artifacts.
- Deterministic transformers for:
  - Case Type
  - Flow
  - Flow Action
  - Activity
  - Data Transform
  - Service REST
  - Declare Trigger
  - Decision Table / Decision Tree / When Rule
  - Declare Expression
- Additional fallback scaffolding for correspondence, section, report definition and unknown rules.

## Build and run
Prerequisites:
- JDK 21
- `JAVA_HOME` set to your JDK path

Commands:
```bash
./gradlew test
./gradlew bootRun
```
On Windows:
```powershell
.\gradlew.bat test
.\gradlew.bat bootRun
```

## API examples
### 1) Rule migration
```bash
curl -X POST http://localhost:8080/api/migrations/rule \
  -H "Content-Type: application/json" \
  -d '{
    "pegaRuleXml": "<Flow class=\"Rule-Obj-Flow\" name=\"LoanApprovalFlow\"><shape id=\"start\" name=\"Start\" type=\"Start\"/><shape id=\"end\" name=\"End\" type=\"End\"/><connector from=\"start\" to=\"end\"/></Flow>",
    "targetEngine": "activiti",
    "packageName": "com.acme.generated"
  }'
```

### 2) Flow migration
```bash
curl -X POST http://localhost:8080/api/migrations/flow \
  -H "Content-Type: application/json" \
  -d '{
    "pegaFlowXml": "<Flow name=\"SimpleFlow\"><shape id=\"start\" name=\"Start\" type=\"Start\"/><shape id=\"end\" name=\"End\" type=\"End\"/><connector from=\"start\" to=\"end\"/></Flow>",
    "targetEngine": "activiti"
  }'
```

### 3) Activiti application migration (case type + flow + business rules)
```bash
curl -X POST http://localhost:8080/api/migrations/activiti/application \
  -H "Content-Type: application/json" \
  -d '{
    "pegaRuleXmls": [
      "<CaseType class=\"Work-Cover-\" name=\"LoanCase\"><stage name=\"Intake\"/><stage name=\"Approval\"/></CaseType>",
      "<Flow class=\"Rule-Obj-Flow\" name=\"LoanFlow\"><shape id=\"start\" name=\"Start\" type=\"Start\"/><shape id=\"review\" name=\"Review\" type=\"Assignment\"/><shape id=\"end\" name=\"End\" type=\"End\"/><connector from=\"start\" to=\"review\"/><connector from=\"review\" to=\"end\"/></Flow>",
      "<Activity class=\"Rule-Obj-Activity\" name=\"SyncData\"><step number=\"1\" method=\"Property-Set\"/></Activity>"
    ],
    "packageName": "com.acme.generated"
  }'
```

## Sample Pega XML pack
See `src/main/resources/samples/pega/README.md` for all included sample rules.

## Architecture docs
- ADR: `docs/adr/0001-activiti-first-deterministic-transformer-architecture.md`
- C4 diagram: `docs/architecture/c4-container.puml`
