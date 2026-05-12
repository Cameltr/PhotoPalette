---
name: product-requirement
description: Use when the user gives a vague feature idea, bug report, product request, workflow change, or asks Codex to design product requirements with scope, acceptance criteria, edge cases, and non-goals.
---

# Product Requirement

Use this skill when the user gives a vague feature idea, bug report, product request, workflow change, or asks Codex to design requirements.

## Goal

Turn ambiguous input into an implementable requirement with clear scope, user flow, acceptance criteria, non-goals, and edge cases.

## Process

1. Restate the user goal in concrete terms.
2. Identify target users and the primary workflow.
3. Inspect existing docs and code when available.
4. Separate required behavior from optional behavior.
5. Define functional requirements.
6. Define non-goals.
7. Identify edge cases, failure states, permissions, data, and privacy concerns.
8. Write acceptance criteria that can be verified.
9. Ask only blocking questions.

## Output Format

```md
## Requirement Brief

### Goal
...

### User Flow
...

### Functional Requirements
- ...

### Non-Goals
- ...

### Edge Cases
- ...

### Acceptance Criteria
- ...

### Open Questions
- ...
```

## Rules

- Keep the requirement incremental.
- Do not invent a large new system unless the request requires it.
- Make assumptions explicit.
- Align with existing product behavior when code or docs exist.
