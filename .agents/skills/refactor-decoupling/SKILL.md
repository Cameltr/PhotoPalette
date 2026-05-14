---
name: refactor-decoupling
description: Use when the user asks how to refactor, decouple, modularize, split responsibilities, reduce coupling, improve architecture, or clean up tangled code without changing behavior.
---

# Refactor Decoupling

Use this skill when the user asks for refactoring or decoupling guidance, or when implementing a behavior-preserving cleanup that needs architectural judgment.

## Goal

Improve code structure by concentrating reasons for change, clarifying dependency direction, isolating side effects, and preserving existing behavior.

## Core Principles

- Refactor around concrete change reasons, not file size or aesthetics.
- Read existing code, tests, docs, and local conventions before proposing structure.
- Keep dependency direction clear: high-level policy should not depend on low-level details.
- Move side effects to boundaries; keep core business rules testable and framework-light.
- Prefer small, behavior-preserving steps over broad rewrites.
- Add abstraction only when it removes real complexity, duplication, or external coupling.

## Design Options

Choose the smallest option that fits the codebase:

- **Responsibility split**: Separate UI, state orchestration, business rules, data access, and platform adapters.
- **Dependency inversion**: Depend on interfaces for replaceable or hard-to-test details such as storage, network, clocks, system APIs, and SDKs.
- **Composition**: Prefer injected collaborators over inheritance-heavy base classes.
- **Use case / service extraction**: Move business workflows out of UI/controller classes when they coordinate multiple steps.
- **Repository / data source**: Hide data origin decisions behind a stable API.
- **Adapter / facade**: Contain third-party SDKs, platform APIs, or complex subsystems behind local interfaces.
- **Strategy / rule object**: Isolate branching decision logic that varies independently.
- **Mapper**: Convert between DTOs, database entities, domain models, and UI models at boundaries.
- **State ownership**: Give mutable state a clear owner and expose controlled update paths.

## Process

1. Identify the user-visible behavior that must remain unchanged.
2. Locate the tangled code, callers, tests, data models, state flows, and side effects.
3. Name the coupling problem precisely: mixed responsibilities, unstable dependency, global state, duplicated rule, platform leak, lifecycle issue, or data model leakage.
4. Pick one primary refactoring move and keep the first change narrow.
5. Add or identify verification before moving code when behavior risk is non-trivial.
6. Extract pure logic first when possible, then introduce boundaries around side effects.
7. Update callers incrementally and delete old paths only after verification.
8. Run the narrowest meaningful tests, then broader checks if shared contracts changed.

## Output Format

```md
## Refactor / Decoupling Plan

### Current Coupling
- ...

### Proposed Boundary
- ...

### Refactoring Steps
- ...

### Verification
- ...

### Risks
- ...
```

## Review Checklist

- Does each changed class have a clear responsibility?
- Can core logic be tested without UI, framework lifecycle, network, database, or filesystem dependencies?
- Can a business rule change avoid touching unrelated UI/data/platform code?
- Can an SDK, storage backend, or API model change be isolated to an adapter or mapper?
- Is mutable state owned by one component with explicit update paths?
- Did the refactor avoid unrelated renames, formatting churn, and behavior changes?
- Are new abstractions justified by multiple callers, volatility, testability, or meaningful complexity reduction?

## Avoid

- Creating interfaces for every class by default.
- Adding layers that only forward calls.
- Turning `Manager`, `Helper`, or `Util` classes into larger god objects.
- Mixing refactor, feature work, and large renames in one change.
- Letting database entities, network DTOs, or SDK objects leak through all layers.
- Replacing understandable code with patterns that make the feature harder to trace.
