# Skill: Verify Build

## Objective
As DevOps, confirm the change builds cleanly and all tests pass.

## Instructions
1. Run `mvn clean install` (or `mvn test` if a faster check is enough).
2. If the build/tests fail:
   - If it's a compile error or test failure caused by the new code, report
     the exact error back and hand back to @dev to fix — do not patch
     business logic yourself.
   - If it's an environment/config issue (missing env var, Docker not
     running), fix that and retry.
3. If everything passes:
   - Clean up / delete any temporary unit test files created during this task (e.g., in `src/test/`) and delete the `production_artifacts/` directory.
   - Confirm with: "Build passed, N tests run, 0 failures. Cleaned up temporary test files and production_artifacts/." and summarize what was delivered for this feature.