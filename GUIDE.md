# How to grow a repo agents can work in

This is a **process** guide. Stack choices (Flutter, Next.js, Supabase, Nx) are **examples**. A large app still needs a database, a client, and a way to keep types and intent from forking — that part is not optional.

**†** marks a guess. Unmarked dates below are from Myner's git log (first commits / first path appearances).

---

## 1. What to outline first

Do **not** start by generating five apps. Outline a **thin vertical slice** and the **contract** between layers.

### Product outline (write this before code, or in the first week)

Answer these in a short doc (later this becomes `docs/features/`):

1. **Who the user is** and the one job the first client must do.
2. **What is persisted** (entities, not tables yet).
3. **Who talks to whom** — client ↔ backend ↔ any public web surface.
4. **What must stay a single source of truth** (schema, API contracts, copy/intent).
5. **What agents are allowed to invent** vs what they must look up.

Myner did **not** have this AI surface on day one. The first commit was a Flutter stub. The outline that *did* exist was product screens (login, onboarding, home, receipts, surveys) mocked in the app. Feature-design markdown and agent rules arrived months later. That lag is the expensive part: agents (and humans) reverse-engineered intent from UI.

**Recommended order for a new repo (prescriptive, not Myner's chronology):**

```text
1. Product slice + entity list          (intent)
2. Schema as source of truth            (SQL or equivalent)
3. One client that consumes generated types
4. Task runner so every command is named
5. Feature index + one design doc
6. Agent map (AGENTS.md) + a few rules
7. Skills only for workflows that repeat
```

### What Myner actually started with (git)

```mermaid
flowchart TD
  A["2025-09-24 Flutter app stub"] --> B["2025-09-25 Nx workspace"]
  B --> C["2025-09-30 Nx Flutter app + login/onboarding mocks"]
  C --> D["2025-10-03 Firebase auth + hosting experiment"]
  D --> E["2025-10-06 Website + AWS infra"]
  E --> F["2025-10-10 Auth switched to Supabase"]
  F --> G["2025-11 schema package + Dart generation"]
```

| When       | What landed                                                         | Why it matters for a clone                                              |
| ---------- | ------------------------------------------------------------------- | ----------------------------------------------------------------------- |
| 2025-09-24 | Flutter front-end stub                                              | First *product* surface, not the backend                                |
| 2025-09-25 | Nx monorepo setup                                                   | Task graph; optional. A Makefile or just-named scripts can play this role |
| 2025-09-30 | Generated Flutter app, login/onboarding/home/receipt/survey mocks   | UI-first exploration before a real data model                           |
| 2025-10-03 | Firebase in the app (auth + hosting test)                           | Fast auth; later replaced                                               |
| 2025-10-06 | Public website (Nx Next.js), AWS, hosting moved off Firebase        | Magic-link / public surface needs a web app †                           |
| 2025-10-07 | Localization framework                                              | Copy as data, not hardcoded strings                                     |
| 2025-10-08 | Working magic-link login                                            | First real auth loop across app + web                                   |
| 2025-10-10 | Firebase Auth → Supabase Auth (Firebase kept for app distribution)  | Auth provider is not the same as “the database”                         |

**†** The website was added the same week as AWS and magic-link work; treating it as “the email click lands here” is consistent with later auth design, not proven as the original written brief.

---

## 2. How subprojects get added

A **subproject** here means a **deployable or shared system** with its own build, not a feature folder. Examples: mobile app, website, admin tool, database package, review agent.

### Rule

Add a subproject when it has a **different runtime, audience, or deploy target** — not when you want a new folder for the same app.

| Add this                         | When                                                                 |
| -------------------------------- | -------------------------------------------------------------------- |
| Consumer app                     | Users do the job here                                                |
| Public website                   | Unauthenticated or SEO / magic-link / share links                    |
| Internal admin                   | Operators need CRUD, support, content tools                          |
| Database / BaaS package          | Schema, RLS, functions, storage live in-repo                         |
| Shared libraries                 | Two runtimes need the same logging, auth helper, or generated client |
| Infra                            | Cloud that is not “click ops in a console”                           |
| Review / workshop CLI            | You want a **gate** after humans, not only IDE chat                  |

### How Myner added them (git)

```mermaid
flowchart LR
  subgraph clients [Clients]
    App["myner-app Flutter"]
    Web["myner-website Next.js"]
    Forge["myner-forge admin"]
  end
  subgraph backend [Backend]
    Sb["myner-supabase SQL + Edge + gen"]
  end
  subgraph extras [Later extras]
    Log["myner-logging"]
    Sim["activity ranking simulator"]
    Werni["werkmeister-werni"]
  end
  App --> Sb
  Web --> Sb
  Forge --> Sb
  App --> Log
  Sim --> Log
  Sim --> Sb
```

| When       | Subproject                         | First evidence in git                                      |
| ---------- | ---------------------------------- | ---------------------------------------------------------- |
| 2025-09-24 | Consumer app                       | Flutter stub, later `apps/myner-app` (folder rename 2025-10-06) |
| 2025-10-06 | Public website                     | “Myner website boilerplate nx generation”                  |
| 2025-10-06 | Infrastructure                     | `aws-common`                                               |
| 2025-11-14 | Database package                   | `supabase-db` boilerplate; renamed `myner-supabase` 2025-12-09 |
| 2025-12-11 | Ranking simulator                  | Internal tool that **reuses** ranking + logging            |
| 2025-12-12 | Shared logging                     | Split out so sim + app share one logger                    |
| 2026-03-03 | Forge (internal tooling)           | New Next.js app                                            |
| 2026-04-29 | Werkmeister Werni                  | Review agent (docs draft commit on that date)              |

Firebase was **not** a long-lived subproject; it was a shortcut, then auth moved to Supabase and hosting to AWS.

### Checklist when you add a subproject (Nx is an example)

If you use a monorepo tool, do all of these in the **same change**. If you do not use Nx, still do the equivalents: a named task, CI entry, and a README pointer.

1. **Own directory** under `apps/` or `packages/` (or your convention).
2. **Named tasks** — every common command is `tool run <project>:<target>`, never “cd in and run the vendor CLI” as the documented path.
3. **CI registration** — one list of packages/apps the pipeline knows about (Myner: `.github/ci-config.yaml`).
4. **Import path** — TS path alias / Dart `pubspec` path / package name. No copy-paste of types.
5. **Thin AGENTS.md in that project** — points at the feature index and the 2–4 rules for *this* surface.
6. **Do not** duplicate schema or API types in the new app.

Myner package naming (example only): unscoped names, `project.json` `name`, Dart `foo_dart`, TS `foo-typescript` for dual-language packages. See that repo's `package-naming` rule if you copy the layout.

---

## 3. How those subprojects get integrated

Integration is **contracts**, not “they sit in the same git repo.”

### The type-generation rule (non-negotiable if you have a DB + typed clients)

**Never hand-write the same model in SQL, TypeScript, and Dart (or Kotlin, Swift, …).**

Myner's pipeline (2025-11-25 first Dart gen; 2025-12-11 TS `database.types.ts` as the shared type root; 2026-03-03 extra TS generator for consumers):

```mermaid
flowchart TD
  SQL["SQL in schemas/ — source of truth"] --> MIG["Migrations"]
  MIG --> GEN["supabase gen types → database.types.ts"]
  GEN --> EDGE["Edge functions import generated DB types"]
  GEN --> DART["generate-dart-models.ts → Dart models"]
  CONTRACT["Hand-written Edge request/response types in _shared/types/"] --> DART2["Same generator → Dart edge_function types"]
  DART --> APP["Flutter app imports generated package"]
  DART2 --> APP
```

**Rules that keep this from rotting:**

| Rule | Why |
| ---- | --- |
| Schema lives in **source SQL**, not “whatever Studio clicked” | Diffable, reviewable |
| `database.types.ts` and generated Dart are **do-not-edit** | Agents will otherwise “fix” them |
| Edge **HTTP contracts** are written once (snake_case to match DB) and generated outward | App and functions cannot drift |
| After schema or contract change: **one named command** (Myner: `npx nx run myner-supabase:gen:all`) | Humans and agents have one ritual |
| Generators that write files need **full filesystem access** in sandboxed agent shells | Myner's `gen:dart-models` fails silently in a sandbox |
| Consumers **import** generated types; they do not redefine `interface User { id, email }` | Duplicate types are the most common agent failure |

If you are not on Supabase: same idea. OpenAPI / Prisma / protobuf / GraphQL codegen — pick one pipeline and **forbid** parallel models.

### Runtime integration (how clients actually talk)

```mermaid
flowchart TB
  subgraph userSpace [User-facing]
    App[Consumer app]
    Site[Public website]
  end
  subgraph opsSpace [Operators]
    Admin[Admin app]
  end
  subgraph baas [Backend]
    Auth[Auth]
    DB[(Postgres)]
    FN[Edge / serverless functions]
    ST[Object storage]
  end
  App --> Auth
  App --> FN
  Site --> Auth
  Admin --> FN
  FN --> DB
  FN --> ST
  App -.->|generated Dart types| FN
```

Typical wiring order that matches Myner:

1. **Auth in the backend** first (Myner: switch to Supabase Auth, then grow tables).
2. **Schema + RLS** next; app uses generated models as soon as they exist.
3. **Functions** for anything that is not a dumb table CRUD (ranking, completion, payouts).
4. **Shared packages** when a second app needs the same logger or client (logging split: 2025-12-12).
5. **Admin app last** among clients — it consumes the same schema; it should not invent a second API style.

### Docs integration

A feature that spans app + DB is **one** design doc (or a small folder), listed once in a **canonical index**. Implementations are a column, not three competing READMEs.

Myner moved feature designs under `docs/features/` on 2026-04-09 (they lived closer to the Flutter tree before †). The index `docs/features/README.md` is the only feature *list* agents are told to trust.

### Agent integration (late, on purpose)

| When       | What                         | Role |
| ---------- | ---------------------------- | ---- |
| 2025-12-09 | First feature-design markdown (earning, then stash/activity) | WHAT |
| 2026-03-20 | `docs/features/` as a tree   | Indexable WHAT |
| 2026-04-21 | Root `AGENTS.md`             | Thin map: Nx, surfaces, links |
| 2026-05-04 | `.cursor/rules/`             | HOW, globbed so the agent does not load everything |
| 2026-07-14 | Skills under `.claude/skills/` | Same files for Cursor and Claude Code |

**†** Putting skills in `.claude/skills/` rather than only `.cursor/skills/` was a compatibility move (commit message: “compatible both with cursor and claude code”), not the original design.

Keep `AGENTS.md` **thin**. Dumping every convention there blows the context window. Split:

- **WHAT** → `docs/features/`
- **HOW** → rules with globs (`behavioral/`, `stack/`, `repo/<project>/`)
- **Procedures** → skills (plan, review, release, context loaders)

---

## 4. How to declare a new feature

A feature is **declared** when an agent can find the intent without spelunking tickets.

### Do this

1. **Create** `docs/features/<area>/<area>-feature-design.md` (name pattern can vary; be consistent).
2. **Index it** in `docs/features/README.md` — table row: name, one-line description, which apps implement it.
3. **Write WHAT, not HOW:**
   - Intention (user/product goal)
   - Connections (other features, backend, contracts)
   - Tripwires (ordering, constraints, gotchas)
   - Decisions + rationale
   - Future = **target end state**, not a migration story
4. **No ticket IDs** in the feature doc. Tickets die; the doc must still explain the rule.
5. **No history voice** (“previously we…”) in the feature doc.
6. **Litmus test:** if an agent would learn it by reading the code, cut it — unless it is a decision, connection, or tripwire.
7. If the area is hot and wide, add a **context skill** (next section) that lists the files to read in order.
8. If the area has repeating HOW (file layout, theming, edge-function shape), add a **rule** with globs — not another essay in `AGENTS.md`.

### Do not do this

- A second feature list in the app README, Linear, and Notion that disagree.
- Pasting widget trees and SQL into the design doc.
- Declaring the feature only as a ticket.

### Minimal skeleton

```markdown
# <Feature> — feature design

## Intention

What the user/operator gets, and why it exists.

## Connections

- Persisted as …
- Called from … (app / admin / cron)
- Shares types with … (generated from …)

## Tripwires

- Ordering: A must happen before B because …
- Do not persist X as Y.

## Decisions

- Chose … because …

## Future

Target behavior once built — not the transition plan.
```

Then implement. After ship, the doc describes **today + future**, never the old world.

---

## 5. How to create a new skill

Skills are **procedures**. Feature docs are **intent**. Rules are **constraints**. Mixing them is how you get unread 2,000-line skills.

### When you need a skill

| Kind | Example | `disable-model-invocation` |
| ---- | ------- | -------------------------- |
| User-invoked workflow | planning-init, issue-fix, release | `true` (only when named) |
| Context loader | `context-receipt` — ordered file list | usually omitted so description can match |
| Reviewer | feature review, PR review | depends; description must list triggers |

Skip a skill if a globbed rule plus the feature doc is enough. Skills cost tokens every time they are considered.

### Where to put it

Project skills (shared with the team):

```text
.claude/skills/<skill-name>/SKILL.md
```

That layout is what Myner uses so Cursor and Claude Code both see them. Personal skills stay in `~/.cursor/skills/` — not in the repo.

Optional: `reference.md`, `examples.md`, `scripts/`.

### `SKILL.md` shape

```markdown
---
name: context-billing
description: Load billing feature context — invoices, webhooks, ledger. Use when working on invoices, Stripe webhooks, or billing ledger wiring.
---

# Billing context loader

Read every file below in order without summarizing yet, then output the summary format at the end.

## Step 1 — Feature design

- `docs/features/billing/billing-feature-design.md`

## Step 2 — Schema

- `packages/<db>/schemas/...`

## Step 3 — Functions / app

- …
```

**Description** (this is how the agent *finds* the skill):

- Third person
- WHAT + WHEN
- Concrete trigger words (`receipt`, `OCR`, `stash ledger`)

**Body:**

- Assume the model is smart; list **paths and order**, not lectures
- Context loaders: read files, then a **fixed summary format** at the end
- Workflow skills: numbered steps, stop conditions, “do not write code yet”

Myner context skills are the pattern to copy for any wide feature: design docs → SQL → shared modules → HTTP handlers → client code.

### After adding a skill

1. If it is a **context-*** skill, `planning-init` (or your equivalent) should list it when asking “which features does this touch?”
2. If it is a **review** skill, the bench-review orchestrator should call it by surface.
3. Do not also paste the same file list into `AGENTS.md`.

---

## 6. Recommended growth path for a *new* product

Use this if you are not replaying 2025–2026.

```mermaid
flowchart TD
  O["Outline: user, entities, SSOT"] --> S["Schema package + generator stub"]
  S --> C["One client using generated types"]
  C --> T["Named tasks + CI list"]
  T --> F["docs/features/README + first design doc"]
  F --> A["Thin AGENTS.md + behavioral rules"]
  A --> P2["Second client or admin only when audience differs"]
  P2 --> SK["Skills for plan / review / context"]
  SK --> G["Gate: CI + optional review agent"]
```

**Week-one anti-patterns**

- Five empty Next apps “for later”
- Hand-written types on both sides of the API
- Agent instructions that restate the framework docs
- Feature docs that are tickets with extra adjectives

---

## 7. Copy-this file map (example layout)

Nx is optional. The **roles** are not.

```text
AGENTS.md                          # thin map for agents
docs/features/README.md            # canonical feature index
docs/features/<area>/*-feature-design.md
.cursor/rules/behavioral/          # always-on: coding, feature-doc quality
.cursor/rules/stack/               # Flutter / Next / SQL / CI
.cursor/rules/repo/<project>/      # globbed HOW
.claude/skills/context-<area>/     # load this feature
.claude/skills/planning-init/
apps/<consumer>/                   # user client
apps/<website>/                    # public
apps/<admin>/                      # operators
packages/<backend>/                # schema, functions, generators
packages/<shared-lib>/
```

Every new **app/package**: named tasks, CI entry, generated types only, index + design if it is user-visible behavior.

Every new **feature**: index row + design doc; context skill if the file set is large; rules if HOW repeats.

Every new **skill**: one job, trigger-rich description, paths not essays.
