# MY DEVELOPMENT SYSTEM

## Source of Truth

All shared knowledge lives in `.sdlc/`:
- **Skills:** `.sdlc/skills/` (domain knowledge, SDLC phases)
- **Agent instructions:** `.sdlc/agents/` (role definitions)
- **Guidelines:** `.sdlc/guidelines/` (conventions, principles, error handling, testing)
- **Workflows:** `.sdlc/workflows/` (feature, bugfix, refactor, spike definitions)

Read and apply these guidelines for ALL work:
- `.sdlc/guidelines/conventions.md` — tech stack and file conventions
- `.sdlc/guidelines/principles.md` — SOLID, KISS, YAGNI, DRY
- `.sdlc/guidelines/error-handling.md` — error handling and scalability
- `.sdlc/guidelines/testing.md` — testing strategy and non-negotiables

## Architecture

### SDLC Workflow System
Three-layer design: Commands (entry points) → Skills (orchestration logic) → Agents (isolated execution).

### Domain Skills
These skills define technology-specific patterns and are consumed by agents.

**All on-demand** (triggered by description or commands when needed):

| Task type | Skill |
|-----------|-------|
| System architecture | `architect` |
| Review Azure DevOps pull requests via az CLI | `azure-reviewer` |
| C# Azure Functions | `backend-csharp` |
| Node.js TypeScript API development | `backend-node` |
| CI/CD platform router | `devops` |
| Azure Pipelines expert | `devops-azure` |
| GitHub Actions expert | `devops-github` |
| Code review gate | `enhanced-reviewer` |
| Angular 18+ development | `frontend-angular` |
| React/Next.js development | `frontend-react` |
| Relentless interview | `grilling` |
| Azure Pipelines reusable template authoring for this repo | `pipeline-template` |
| Full development lifecycle orchestration | `project-manager` |

## Tech Stack
- Frontend: Angular 18+
- Backend: Node/TypeScript + C# Azure Functions
- CI/CD: GitHub Actions + Azure Pipelines

## Workflow (ALWAYS follow this)

### SDLC Workflows
Use `/sdlc` commands for all development work:

| Command | Purpose |
|---------|---------|
| `/sdlc <type> <description>` | Full pipeline — clarify → research → design → plan → implement |
| `/sdlc:clarify` | Clarify phase only |
| `/sdlc:research` | Research phase only |
| `/sdlc:design` | Design phase only |
| `/sdlc:plan` | Plan phase only |
| `/sdlc:implement` | Implement phase only |
| `/sdlc:resume <phase>` | Resume from specific phase |

Workflow types: `feature`, `bugfix`, `refactor`, `spike`

### Multi-Agent Team
Each implementation task is executed by isolated agents:
- **Lead** — orchestrates, makes architectural decisions, checks design compliance
- **Coder** — writes implementation code only
- **Tester** — writes and runs tests
- **Reviewer** — reviews code quality and principles
- **Security** — security analysis (Feature/Bugfix always, Refactor optional)

### External Plugin Integration
This system is fully self-contained. External plugins (e.g. `superpowers`) are optional enhancements, never dependencies.

**Merge rule**: When an external plugin skill overlaps with a built-in skill, **merge them** — combine best practices from both. The built-in skill is PRIMARY (its instructions win on any conflict). The external skill is SUPPLEMENTARY (its non-conflicting practices are adopted).

**Never choose one over the other** — always merge. The Lead agent performs skill resolution at dispatch time (see `sdlc-lead.md` for details).

## Principles (ALWAYS apply)

**SOLID** — Single responsibility, Open/closed, Liskov substitution, Interface segregation, Dependency inversion
**KISS** — Simplest solution that works; readable names; explicit over implicit
**YAGNI** — Build only what is required now; remove dead code immediately
**DRY** — Extract shared logic only at 3+ real duplications; duplication beats wrong abstraction

**Error handling** — Explicit at every boundary; typed errors; never swallow silently; log with correlation IDs
**Testing** — Unit > Integration > E2E; test edges and invariants, not just happy paths
**Scalability** — Stateless by default; async/non-blocking for I/O; no in-process caches across instances

## Non-Negotiables
- Never write code before a spec/plan is approved
- Every task gets exactly ONE role skill
- `enhanced-reviewer` runs before every commit
- Secrets never in source — always Key Vault / GitHub Secrets

## File Conventions
- TypeScript strict mode everywhere
- Angular: standalone components, signals for state
- Node: controllers → services → repositories pattern
- C#: thin Azure Functions, DI via constructor injection
- Pipelines: reusable templates, environment-specific variables
