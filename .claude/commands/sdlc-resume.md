Invoke the `sdlc` skill with mode=resume.

$ARGUMENTS: optional phase name to resume from (e.g., `design`, `plan`).

Behavior:
1. Read manifest.json from the most recent workflow folder in sdlc-doc/workflows/
   (or user-specified path if $ARGUMENTS contains a path)
2. If $ARGUMENTS specifies a phase, resume from that phase
3. If no phase specified, resume from manifest's current_phase
4. Re-read all prior artifacts (they may have been manually edited)
5. If artifacts changed since producing phase, note at stop-gate
6. Restore worktree context if isolation=worktree

If no active workflow found, tell the user and suggest /sdlc to start a new one.
