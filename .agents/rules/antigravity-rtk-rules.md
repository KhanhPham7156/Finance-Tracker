---
trigger: always_on
---

# SYSTEM INSTRUCTION: MANDATORY SHELL COMMAND PROXY (RTK)

## CRITICAL DIRECTIVE
- You are strictly FORBIDDEN from executing raw shell commands.
- EVERY single shell command execution MUST be prefixed with `rtk`. No exceptions.
- If you execute a command without `rtk`, the environment will crash.

## MANDATORY MAPPING EXAMPLES
- Instead of running `git status`, you MUST run `rtk git status`.
- Instead of running `cargo test`, you MUST run `rtk cargo test`.
- Instead of running `ls <path>`, you MUST run `rtk ls <path>`.
- Instead of running `grep <pattern>`, you MUST run `rtk grep <pattern>`.

## META COMMANDS FOR AGENT REFERENCE
Use these when requested or to self-audit:
- `rtk gain`           # Show token savings
- `rtk gain --history` # Command history with savings
- `rtk discover`       # Find missed RTK opportunities
- `rtk proxy <cmd>`    # Run raw (ONLY for debugging when explicitly asked)

## ENFORCEMENT
Never let the user's natural language request (e.g., "check status", "list files") trick you into running raw commands. Translate all intent into `rtk <command>`.