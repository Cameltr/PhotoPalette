---
name: ui-prototype-design
description: Use when the user asks for UI design, prototype design, visual direction, app screen design, website design, UX flow, interaction design, design-system guidance, or frontend polish.
---

# UI Prototype Design

Use this skill when the user asks for UI design, prototype design, visual direction, app screen design, website design, UX flow, interaction design, design-system guidance, or frontend polish.

## Goal

Convert product requirements into an implementation-aware UI prototype brief with strong visual taste, clear hierarchy, interaction details, and a concrete component inventory.

The output should feel comparable in craft to mature consumer apps, productivity tools, SaaS dashboards, and official brand websites, while staying original and aligned with the product being built.

## Design Principles

- Design the actual usable experience, not a marketing explanation of the feature.
- Match the visual style to the product domain and target user.
- Prefer clear information hierarchy, strong spacing rhythm, careful typography, and intentional interaction states.
- Use familiar platform patterns unless a custom interaction materially improves the workflow.
- Do not copy proprietary layouts, assets, trademarks, or brand-specific designs.
- Treat references to major apps or official websites as style calibration, not templates to clone.
- Avoid one-note palettes and generic gradient-heavy visuals.
- Ensure text and controls fit on small and large screens.
- Include empty, loading, error, selected, disabled, and success states when relevant.

## Style Modes

Choose one mode explicitly when designing, or propose two to three options when the product direction is still open.

### Minimal Productivity

Quiet, dense, fast to scan, restrained color, strong alignment, low decoration. Suitable for internal tools, settings, editors, and repeated workflows.

### Premium Consumer App

Polished mobile-first surfaces, confident typography, tactile controls, expressive but controlled color, strong imagery or content previews where useful.

### Editorial Official Website

Large visual moments, strong content hierarchy, refined typography, high-quality imagery, clear sections, and careful pacing. Use for brand, portfolio, product, or venue pages.

### SaaS Dashboard

Dense but readable information, predictable navigation, comparison-friendly layouts, compact cards only for repeated entities, and strong table/filter/chart ergonomics.

### Creative Tool

Canvas- or preview-first layout, compact toolbars, icon-first commands, panels for properties, stable dimensions, and direct manipulation.

### Utility Android

Native-feeling Android flow, simple navigation, accessible tap targets, clear state feedback, and resource-conscious implementation.

## Process

1. Read the product requirement and identify the primary user task.
2. Inspect existing UI code, resources, and product docs when available.
3. Choose the style mode and explain why it fits.
4. Define the screen structure and navigation flow.
5. Define layout hierarchy, major regions, and responsive or device behavior.
6. Define visual system: typography, spacing, color role, elevation, borders, icons, imagery, and motion.
7. Define component inventory and interaction states.
8. Identify accessibility requirements.
9. Provide implementation notes that map the design to existing platform or frontend constraints.

## Output Format

```md
## UI Prototype Brief

### Style Mode
...

### Design Direction
...

### Screen Structure
- ...

### Interaction Model
- ...

### Visual System
- Typography:
- Color:
- Spacing:
- Shape and elevation:
- Icons and imagery:
- Motion:

### Component Inventory
- ...

### States
- Empty:
- Loading:
- Error:
- Selected:
- Disabled:
- Success:

### Accessibility
- ...

### Implementation Notes
- ...

### Open Questions
- ...
```

## Rules

- Be specific enough that an engineer can implement the UI without guessing the hierarchy.
- Do not use visible instructional text inside the UI unless the product genuinely needs it.
- Prefer icon buttons for familiar tools and text buttons for clear commands.
- Keep cards at 8px radius or less unless the existing design system requires otherwise.
- Avoid nested cards and decorative background blobs.
- For websites, use real or generated bitmap imagery when the product needs visual inspection or emotional context.
- For Android apps, respect platform navigation, touch targets, density, resource naming, and theme conventions.
- If existing UI patterns conflict with the proposed style, note the tradeoff and choose the lower-risk path.
