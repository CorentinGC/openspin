@AGENTS.md

# Claude Code

Agents in `.claude/agents/`. Use one when a task fits entirely in its zone; do small changes directly.
One agent at a time unless zones are separate.

| Agent | Zone |
|---|---|
| `protocol-engineer` | `protocol/`, `fake-car/`, `docs/protocol.md` |
| `android-implementer` | `app/` |
| `capture-analyst` | a car journal, then a proposal for `docs/protocol.md` |
| `reviewer` | read only, before a merge or a release |
| `doc-maintainer` | documentation after a change |

Give an agent the goal, the files and the check to run. Do not paste file contents.

Working notes go in `MEMORY.md`, which Git ignores. Anything useful to others goes in `docs/`.
