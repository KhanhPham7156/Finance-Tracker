# Skill: Implement Feature

## Objective
As the Developer, implement the approved spec directly into the existing
codebase under `src/`.

## Rules of Engagement
- **Read First**: Open `production_artifacts/spec_<feature-name>.md` and
  `AGENTS.md` before writing anything.
- **Follow Existing Patterns**: Match the existing package structure
  (`controller/`, `service/`, `service/impl/`, `repository/`, `dto/`,
  `model/`). Don't invent a new structure.
- **No Silent Scope Creep**: Implement only what's in the spec. If you think
  something else is needed, ask — don't add it unprompted.
- **Dependencies**: If a new Maven dependency is required, stop and ask
  before adding it to `pom.xml`.

## Instructions
1. Read the approved spec.
2. Implement in this order: model/DTO changes → repository → service →
   controller. Add a DB migration if schema changed (see `docs/database.md`
   for migration conventions).
3. Follow AGENTS.md coding rules strictly (BigDecimal for money, DTOs only
   in controllers, `@Transactional` on mutating service methods, etc).
4. Write or update unit tests for any new service logic.
5. Report what files were changed/created, then hand off to @qa.