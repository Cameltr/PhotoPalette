---
name: technical-review
description: Use when the user asks for a technical review, architecture review, implementation plan review, risk assessment, design critique, or compatibility and maintainability assessment.
---

# Technical Review

Use this skill when the user asks for a technical review, architecture review, implementation plan review, risk assessment, or design critique.

## Goal

Evaluate whether a requirement or proposed approach is correct, maintainable, testable, and compatible with the existing system.

## Process

1. Locate affected modules, screens, resources, APIs, state, storage, and data flows.
2. Read surrounding code before judging the design.
3. Check fit with existing architecture and conventions.
4. Identify correctness, compatibility, lifecycle, threading, performance, security, privacy, and migration risks.
5. Evaluate rollback and failure behavior when relevant.
6. Define required tests and useful manual verification.
7. Recommend only changes that materially reduce risk or complexity.

## Output Format

```md
## Technical Review

### Verdict
Approve / Approve with changes / Needs revision

### Key Risks
- ...

### Required Changes
- ...

### Suggested Improvements
- ...

### Test Expectations
- ...

### Open Questions
- ...
```

## Rules

- Be direct and evidence-based.
- Do not block on stylistic preferences.
- Cite files and lines when possible.
- Do not recommend abstractions unless they remove real complexity.
