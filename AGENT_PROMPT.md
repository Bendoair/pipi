# Agent prompt — bootstrap or extend an AI-capable product repo

Paste this as the first user message (attach or `@` the sibling `GUIDE.md`). Replace the bracketed fields.

---

You are setting up (or extending) a product repository so **humans and coding agents share the same map**. Follow the attached **GUIDE.md** as the process spec. Do not clone Myner’s brand, folder names, or stack unless I specify them.

## Product

- Working name: `[NAME]`
- User job (one sentence): `[JOB]`
- First client: `[mobile Flutter | mobile other | web | both]`
- Public website needed now?: `[yes/no — magic links, SEO, share pages]`
- Operator/admin app needed now?: `[yes/no]`
- Backend: `[Supabase | other BaaS | own API]` — schema must live **in-repo** as the source of truth
- Monorepo driver: `[Nx | pnpm workspaces | cargo | none — named scripts in package.json]`
- Languages you will generate types into: `[TypeScript, Dart, …]`

## Non-negotiable rules

1. **Outline first.** If `docs/features/` (or the equivalent we agree) does not exist, create the index and **one** feature design for the vertical slice before generating extra apps.
2. **Single source of truth for data shapes.** SQL (or schema DSL) → generated DB types → generated client models. Hand-written Edge/API **contracts** are written once and generated outward. Never redefine the same struct in two languages.
3. **Do-not-edit generated files.** Document the one command that regenerates them. If the agent sandbox can swallow generator output, require unsandboxed / full FS permissions in the instructions.
4. **Named tasks.** Every install, lint, test, generate, and serve path is a documented target. Do not tell humans to `cd` into a package and run vendor CLIs as the official workflow.
5. **Thin agent map.** Root `AGENTS.md` only: what lives where, where WHAT lives, where HOW lives, the generate command, the feature index link. Conventions go in globbed rules.
6. **Features are declared**, not ticket-only: index row + design doc (intention, connections, tripwires, decisions, future-as-end-state). No ticket IDs. No “previously we…”. No code dumps.
7. **Skills are procedures.** Add a skill only for a repeatable workflow or a wide context load. Description = WHAT + WHEN with trigger terms. Default user-invoked skills to `disable-model-invocation: true`. Put project skills in `.claude/skills/<name>/SKILL.md` unless I say otherwise.
8. **Subprojects** = different runtime, audience, or deploy target. Do not add empty apps “for later.” When you add one: directory, named tasks, CI list entry, import path, thin per-project AGENTS pointer, consume generated types.
9. **Mark uncertainty** with **†** in any chronology you write. Do not invent a founding myth.

## What to produce in this session

Work in this order. Stop after each phase if I have not approved the next.

### Phase A — Outline (markdown only)

- `docs/features/README.md` with the first row(s)
- `docs/features/<slice>/<slice>-feature-design.md` using the skeleton in GUIDE.md
- A short “entities + who talks to whom” note inside that doc (connections), not a second competing architecture wiki

### Phase B — Skeleton repo

- Root agent map `AGENTS.md`
- `.cursor/rules/behavioral/` at least: feature-doc quality + general coding (lint the files you touch; do not stage git unless I ask)
- Backend/schema package stub **or** the client, matching what I chose as first — but wire the **generator pipeline stub** as soon as a schema exists
- One named generate command documented in `AGENTS.md`

### Phase C — First integration

- Client imports **generated** types only for DB/API models
- README: how to run the named tasks (not a tutorial for Flutter/Next themselves)

### Phase D — Only if I asked for a second surface

- Add the subproject using the checklist in GUIDE.md §2
- Same schema, same generated types, no parallel API models

### Phase E — Skills (only if the file set is already wide or I asked)

- `planning-init` / wrap **or** one `context-<slice>` loader listing real paths
- Do not write review-agent theatre until there is CI

## Style

- Human-legible markdown; mermaid when a chart is clearer than prose
- Match Prettier-ish markdown: blank line before lists and fences; fenced blocks have a language tag; pad tables; wrap URLs in links
- Do not `git add` unless I ask to commit

## Start

Ask me only the questions that block Phase A. Then write Phase A.

---

## Optional one-liner (if you already filled the fields)

```text
Follow GUIDE.md in this take-home folder. Product: [NAME]. First slice: [SLICE]. Stack: [STACK]. Start at Phase A. Do not add extra apps. Schema is SSOT; generate types; declare features in docs/features; keep AGENTS.md thin; skills only for procedures.
```
