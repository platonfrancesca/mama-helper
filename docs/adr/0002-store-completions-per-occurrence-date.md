# 2. Store completions per occurrence date

Status: Accepted (2026-12-04)

## Context
Parents want to tick off a reminder ("Vitamin D given"). ADR 0001 keeps only the next occurrence
on a Reminder and rolls it forward after notifying, so a "done" flag on the Reminder would be lost
as soon as it moved to the next day.

## Decision
A separate `reminder_completions` table holds one row per reminder and occurrence date, with a
unique constraint on (reminder, date). The app marks and undoes a day with
`PUT` / `DELETE /api/reminders/{id}/completions/{date}`; both are idempotent and return 204.
A date is accepted only if the reminder occurs on it and it isn't in the future.
Reminder responses include `completedDates` from the last 7 days, loaded for the whole list in
one query.

## Alternatives considered
- A `done` flag or `lastCompletedDate` on Reminder: simpler, but loses history and can't tell
  yesterday's tick from today's.
- One row per occurrence generated in advance: already rejected in ADR 0001.

## Consequences
- Completions survive the reminder rolling forward and can be undone.
- Deleting a reminder or child deletes its completions first (foreign keys).
- Only 7 days of completions are sent; older ones stay in the database for later features (history).
