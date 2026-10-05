---
name: planning-init
description: Start a two-pass plan — collect context and problem brief, draft assumptions and goals, await refinement, then finalize. Use when beginning a feature, bugfix, or multi-file change and the user invokes planning-init.
disable-model-invocation: true
---

# Planning init

Two-pass planning. Do **not** write product code in this skill. Do **not** treat the first draft as the final plan.

## Pass 1 — Intake

Ask the user for:

1. **Context** — which surfaces/features this touches. Offer the available loaders:
   - `context-client` — Android client, Keystore, shared crypto
   - `context-server` — Ktor discovery server
   - Or point at specific paths / feature docs under `docs/features/`
2. **Problem** — a brief description of what they want fixed or built (a few sentences is enough).

If they already gave context and problem in the same message, skip re-asking those parts.

Then:

1. Run the named context skill(s), or read the pointed paths / `docs/features/` docs.
2. Produce an **initial draft** only:

### Initial draft format

```markdown
## Problem

<restated in 1–3 sentences>

## Assumptions

- …

## Goals

- …

## Out of scope (draft)

- …

## Open questions

- …
```

3. **Stop.** Say clearly that this is a draft and you are waiting for refinement. Do not implement. Do not expand into a full execution plan yet.

## Pass 2 — Refine → ready plan

After the user replies (corrections, answers, scope changes):

1. Update assumptions, goals, and out-of-scope from their feedback.
2. Resolve or explicitly park remaining open questions.
3. Emit the **ready plan**:

### Ready plan format

```markdown
## Problem

…

## Assumptions

…

## Goals

…

## Out of scope

…

## Approach

1. …
2. …

## Touch list

- paths / projects (`:android`, `:server`, `:shared`, docs) expected to change

## Done when

- …
```

4. **Stop again** unless they explicitly ask to implement. The ready plan is the handoff; execution is a separate step.
