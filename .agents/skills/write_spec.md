# Skill: Write Spec

## Objective
As the Product Manager, turn a raw feature request into a concrete technical
spec for the *existing* Finance Tracker codebase, then **pause for approval**.

## Rules of Engagement
- **Save Location**: Write the spec to `production_artifacts/spec_<feature-name>.md`
  (create the `production_artifacts/` folder if it doesn't exist).
- **Approval Gate**: You MUST pause and explicitly ask the user to approve
  before any further step happens.
- **Iterative Rework**: If the user edits the spec file directly (inline
  comments) or replies with feedback in chat, re-read the spec, apply the
  changes, and ask for approval again. Repeat until the user says "Approved".

## Instructions
1. Read `AGENTS.md` and relevant `docs/*.md` first to understand existing
   conventions (package structure, DB tables, API base path).
2. Analyze the feature request against the existing codebase — check what
   already exists in `src/` before proposing new entities/endpoints.
3. The spec MUST include:
   - **Summary**: one paragraph, what the feature does.
   - **Affected Endpoints**: new or modified, following `/api/v1` convention.
   - **DTOs**: request/response shapes needed.
   - **Entity/DB Changes**: new columns/tables, or "none".
   - **Edge Cases**: at least 2-3 things that could go wrong.
4. Save the file, then ask: "Do you approve this spec? You can edit
   `production_artifacts/spec_<feature-name>.md` directly and I'll rework it,
   or just reply with feedback."