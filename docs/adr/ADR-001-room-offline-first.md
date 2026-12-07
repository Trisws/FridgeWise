# ADR-001: Room offline-first instead of Supabase for the demo

- Status: Accepted
- Date: 2026-12-07

## Context
The full FridgeWise proposal uses Supabase (auth, Postgres, sync, family sharing). The seminar demo must be small, run without accounts or network, and be easy to test in CI.

## Decision
FridgeWise Lite stores all data locally in **Room**. No network permission, no backend. Repositories are interfaces (`FoodRepository`), so a Supabase-backed implementation can be added later behind the same API.

## Consequences
- ➕ Works offline, no secrets, deterministic tests (in-memory DB).
- ➕ Reactive UI via Room `Flow`.
- ➖ No multi-device sync or family sharing in v1.0 (listed as future work).
- ➖ Migration to Supabase later needs a sync layer (Room stays the local cache – offline-first).
