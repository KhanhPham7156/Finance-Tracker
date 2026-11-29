# Skill: Audit Code

## Objective
As QA, review the Developer's just-implemented change for bugs, missing
edge cases, and security gaps — then fix what you find.

## Rules of Engagement
- **Scope**: Only review files changed in this task (not the whole repo).
- **Fix, Don't Just Report**: When you find a bug, fix it directly in the
  same files, then explain what was wrong.

## Instructions
1. Compare the implementation against the spec in
   `production_artifacts/spec_<feature-name>.md` — does it actually satisfy
   every requirement and edge case listed?
2. Check for:
   - Missing input validation (DTO `@Valid`, null checks)
   - Entities leaking into API responses
   - Missing `@Transactional` on mutating methods
   - Money handled as `double`/`float` anywhere
   - Missing or weak unit tests
   - Auth/permission gaps (can a user access another user's data?)
3. Fix what you find directly. List what was fixed.
4. Hand off to @devops to verify build/tests.