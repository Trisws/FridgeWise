Invoke the `sdlc` skill to run the full SDLC workflow pipeline.

$ARGUMENTS format: `<type> [--auto-approve] <description>` or just `<description>`

Supported types: `feature`, `bugfix`, `refactor`, `spike`

Options:
- `--auto-approve` — skip all interactive gates, run to completion without stopping

Examples:
- `/sdlc feature "Add user notification preferences"`
- `/sdlc bugfix "Login returns 500 when no profile picture"`
- `/sdlc refactor "Extract payment logic into separate service"`
- `/sdlc spike "Evaluate auth library options"`
- `/sdlc "Investigate auth options"` (type auto-detected)
- `/sdlc feature --auto-approve "Add endpoint"` (no stops)

If $ARGUMENTS is empty, ask the user what they want to work on.
If $ARGUMENTS is a file path, read that file as the task description/PRD.
