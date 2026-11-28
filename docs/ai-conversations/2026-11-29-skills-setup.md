# 2026-11-29 — Claude skills for the project workflow

**Tool / model:** Claude Code (Opus 5.5)
**Goal:** Pick the Claude skills needed for: brainstorming scope → market research → features/modules → architecture → UX/UI → development.

## Installed (project level, `.claude/skills/`, from github.com/anthropics/skills)
- `doc-coauthoring` — structured workflow for writing scope docs, PRDs, specs
- `frontend-design` — visual direction (palette, type, layout) for UI design

## Already available (no install needed)
| Phase | Skill / tool |
|-------|--------------|
| Brainstorm scope | `doc-coauthoring`, Plan mode |
| Market research | `anthropic-skills:deep-research` |
| Features & modules | `doc-coauthoring`, `anthropic-skills:xlsx` (feature matrix, optional) |
| Architecture | `Plan` agent, `artifact-diagramming` |
| UX / UI design | `frontend-design`, `artifact-design`, Design artifacts |
| Development | built-in coding, `run`, `code-review`, `simplify`, `security-review` |

## Decisions
- No official Android/Jetpack Compose skill exists; create a project skill with `skill-creator` once architecture is fixed.
