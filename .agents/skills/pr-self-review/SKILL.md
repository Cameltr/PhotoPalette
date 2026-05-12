---
name: pr-self-review
description: Use when reviewing local changes, a diff, a PR, a commit, or preparing code for submission, with focus on bugs, regressions, compatibility, missing tests, and handoff summary.
---

# PR Self Review

Use this skill when reviewing local changes, a diff, a PR, a commit, or preparing code for submission.

## Goal

Review the change like a senior engineer focused on bugs, regressions, compatibility, and missing tests, then package the work for handoff.

## Review Process

1. Inspect git status and the relevant diff.
2. Separate intentional changes from unrelated local changes.
3. Identify changed behavior.
4. Check correctness, state, lifecycle, async behavior, error handling, and edge cases.
5. Check API compatibility, resource compatibility, and data contracts.
6. Check whether tests cover the changed behavior.
7. Report only actionable findings.

## Severity

- P0: Production outage, data loss, or security issue.
- P1: Likely bug or serious regression.
- P2: Edge-case bug, missing important test, or maintainability issue with real risk.
- P3: Minor cleanup or optional improvement.

## Review Output

```md
## Findings

### P1: Short title
File: path/to/file.ext:line
Problem:
Impact:
Suggested fix:

## Open Questions
- ...

## Summary
...
```

If there are no actionable findings, say that directly and mention remaining test gaps or residual risk.

## Submission Output

```md
## Summary
- ...

## Changes
- ...

## Tests
- ...

## Risks
- ...
```

## Commit Message

Prefer Conventional Commits when appropriate:

```text
type(scope): concise summary
```

Examples:

```text
feat(palette): add color extraction history
fix(upload): preserve image orientation metadata
test(editor): cover invalid palette payloads
```

## Rules

- Findings come before summaries.
- Do not praise code before findings.
- Do not claim tests passed unless they were run.
- Do not include unrelated changes in a commit or PR summary.
