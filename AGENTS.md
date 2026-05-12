# Codex Repository Instructions

This repository uses a staged product-engineering workflow for Codex.

## Default Operating Model

For non-trivial work, Codex should move through these gates:

1. Product requirement
2. UI prototype design
3. Technical review
4. Implementation plan
5. Implementation
6. PR self-review
7. Submission summary

Skip a gate only when the request is trivial or the user explicitly asks for a narrower task.

## Engineering Rules

- Read existing code, docs, and tests before proposing architecture or editing code.
- Prefer existing project patterns, naming, Gradle modules, Android APIs, resource conventions, and test structure.
- Keep changes scoped to the requested behavior.
- Do not refactor unrelated code unless it is required for correctness.
- Do not revert user changes unless the user explicitly asks.
- State assumptions when proceeding without clarification.
- Ask questions only when the answer blocks safe progress.
- Run the narrowest meaningful verification first, then broader checks when risk is higher.
- Do not claim tests passed unless they were actually run.

## Review Standards

When reviewing requirements, plans, diffs, or code, prioritize:

- Correctness bugs
- Behavioral regressions
- Data loss or privacy risks
- Security issues
- Lifecycle, async, state, or threading issues
- API and compatibility breaks
- Missing tests for changed behavior
- Maintainability issues with concrete future risk

## Documentation Locations

- Product notes: `docs/product/`
- Architecture notes: `docs/architecture/`
- Architecture decision records: `docs/decisions/`

## Skill Map

- Product requirements: `.agents/skills/product-requirement/SKILL.md`
- UI prototype design: `.agents/skills/ui-prototype-design/SKILL.md`
- Technical review: `.agents/skills/technical-review/SKILL.md`
- Implementation planning: `.agents/skills/implementation-plan/SKILL.md`
- PR self-review: `.agents/skills/pr-self-review/SKILL.md`
