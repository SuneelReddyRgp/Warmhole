# ADR-0001: Activiti-First Deterministic Transformer Architecture

- Status: Accepted
- Date: 2026-03-01

## Context
The project migrates Pega application rule XML into Java artifacts and executable workflow definitions.
The migration output must be predictable, testable, and explainable because business rules affect case processing and compliance.

Inputs include Pega rules such as Case Type, Flow, Flow Action, Activity, Data Transform, Service REST, Declare Trigger, Decision rules, and other supporting rule types.

## Decision
1. Use a deterministic transformer architecture (parser + rule-type transformers), not LLM-only code generation.
2. Use Activiti as the default workflow backend engine.
3. Generate Activiti-compatible BPMN (including Activiti extensions where applicable) plus Java scaffolding artifacts.
4. Keep rule conversion extensible through `RuleTransformer` strategy components keyed by `RuleType`.
5. Provide both single-rule migration and bulk application migration APIs:
   - `POST /api/migrations/rule`
   - `POST /api/migrations/flow`
   - `POST /api/migrations/activiti/application`
6. Return warnings for unsupported/ambiguous rule behavior and generate manual-review scaffolds instead of failing hard.

## Rationale
- Deterministic transforms are easier to validate and regression-test than unconstrained generative output.
- Activiti-first output aligns migration artifacts to one runtime target and reduces engine drift.
- Rule-type strategy classes keep additions isolated and lower risk when expanding coverage.
- Warning-first behavior allows incremental migration progress while surfacing manual work clearly.

## Consequences
### Positive
- Predictable output suitable for CI test assertions.
- Clear migration traceability by rule type.
- Easier onboarding for new rule mappings through dedicated transformer classes.
- Bulk endpoint supports practical application-level migration workflows.

### Negative
- Some advanced Pega semantics still require manual implementation.
- Rule coverage grows incrementally; unsupported constructs need fallback handling.
- Activiti-specific output may need adaptation if multi-engine parity is required later.

## Alternatives Considered
1. LLM-only translation pipeline.
- Rejected because output determinism and auditability were insufficient for core workflow logic.

2. Camunda-first model with later conversion to Activiti.
- Rejected to avoid translation loss and duplicated mapping complexity.

3. Single monolithic transformer service.
- Rejected due to maintainability and regression risk as rule support expands.

## Follow-up
1. Add BPMN/DMN schema validation and optional deploy-time Activiti validation.
2. Add versioned mapping specifications per Pega rule class.
3. Add export packaging (ZIP) for generated artifacts.
