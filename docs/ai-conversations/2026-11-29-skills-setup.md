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

## Added later the same day: Google Stitch design skills
Installed at project level in `.claude/skills/`, copied from github.com/google-labs-code/stitch-skills (commit `93bfff7`, Apache-2.0):
- `generate-design` — generate and edit screens in Stitch from prompts or images
- `manage-design-system` — create and apply a design system in Stitch
- `upload-to-stitch` — upload local images, HTML or design docs to a Stitch project
- `enhance-prompt` — turn a rough UI idea into a Stitch-ready prompt
- `design-md` — write a `DESIGN.md` design system from a Stitch project
- `taste-design` — a stricter `DESIGN.md` that avoids generic-looking UI

Notes:
- The three skills from the `stitch-design` plugin had names prefixed `stitch::`; the prefix was removed locally so each name matches its folder.
- Not installed, because they target web code rather than an Android app: `code-to-design`, `extract-static-html`, `extract-design-md`, `stitch-loop`, `site-md`, and the whole `stitch-build` plugin (React, shadcn, Remotion).
- These skills call the Stitch MCP server, which is not yet connected. Setup: https://stitch.withgoogle.com/docs/mcp/setup/
