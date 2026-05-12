---
name: implementation-plan
description: Use before editing code for a non-trivial feature, bug fix, refactor, or behavior change to create a scoped, codebase-aware implementation and verification plan.
---

# Implementation Plan

Use this skill before editing code for a non-trivial feature, bug fix, refactor, or behavior change.

## Goal

Create a scoped, codebase-aware implementation plan and then guide implementation through verification.

## Process

1. Search for existing implementations, entry points, resources, tests, and docs.
2. Identify files to inspect and files likely to change.
3. Choose the smallest coherent approach that fits existing patterns.
4. Identify tests or manual checks before editing.
5. Implement the change with focused edits.
6. Add or update tests when they materially reduce risk.
7. Run verification and summarize results.

## Output Format

```md
## Implementation Plan

### Files To Inspect
- ...

### Files To Change
- ...

### Approach
- ...

### Verification
- ...

### Risks
- ...
```

## Rules

- Keep unrelated cleanup out of scope.
- Avoid new dependencies unless clearly justified.
- Do not overwrite unrelated user changes.
- Prefer repository-native build, test, and formatting commands.
