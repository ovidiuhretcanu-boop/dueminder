# Dueminder design

## Data model

All synced records have a UUID `id`, an `updatedAt` timestamp (epoch millis) and a `deleted` tombstone flag.

**Asset**: `name`, `type` (CAR, HOUSE, APARTMENT, OTHER), `odometerKm` (cars), `notes`.

**Item**: one recurring obligation of an asset.

| Field | Meaning |
|---|---|
| `title`, `category` | e.g. "RCA insurance", INSURANCE |
| `intervalCount` + `intervalUnit` | every N DAYS / WEEKS / MONTHS / YEARS |
| `intervalKm` | optional, cars only: every N km |
| `anchor` | FIXED_SCHEDULE (renewals keep their date) or FROM_COMPLETION (clock restarts when done) |
| `nextDue`, `nextDueKm` | the open occurrence |
| `leadDays` | heads-up this many days before |
| `overdueRepeatDays` | repeat the overdue reminder every N days |
| `estimatedCostMinor`, `currency` | expected cost in minor units (bani), default RON |
| `paused` | keep the item but stop reminders |

**Completion**: history of an item: `doneOn`, `forDue` (the due date it closed), `odometerKm`, `costMinor`, `notes`.

**ReminderState** (device-local, not synced): which reminder stage was last shown for an item's current occurrence.

## Due-date rules (`domain/Recurrence.kt`)

- Mark done with FIXED_SCHEDULE: next due = the first date on the original schedule after the completion date. Insurance due 15 March, paid 2 April, is next due 15 March next year. Month ends don't drift (always stepped from the original date).
- Mark done with FROM_COMPLETION: next due = completion date + interval.
- Km: next due km = odometer at completion + `intervalKm` (or previous due km + interval if no reading).
- Status is the worse of date and km: OVERDUE (past), DUE (today / km reached), UPCOMING (within `leadDays` or 1,000 km), OK.

## Reminders (`notify/`)

A WorkManager job runs once a day near the chosen hour (default 09:00) and again whenever the app opens. For each item, `ReminderPolicy` posts:

- UPCOMING once per occurrence, on the "Coming up" channel,
- DUE once, on the "Due and overdue" channel,
- OVERDUE once, then every `overdueRepeatDays` until marked done.

No exact-alarm permission is needed; a reminder can arrive a little after the chosen hour when the phone is dozing.

## Sync (`sync/`)

- The local Room database is the source of truth; the app works offline.
- Drive holds one file, `dueminder.json`, in the hidden `appDataFolder`, with scope `drive.appdata` only.
- Sync = download, merge, write locally, upload if Drive is behind. Merge is per record, newest `updatedAt` wins; deletes are tombstones so they propagate.
- Sync runs about 10 seconds after each edit, when the app opens, and once a day.
- Auth uses Google Identity Services' AuthorizationClient: the user picks the account at runtime, so nothing is tied to a specific Google account. The connected account's email comes from Drive's `about` endpoint.

## Not in v1 (ideas)

Receipt / policy photos in Drive, export to Google Calendar, a "Mark done" button on the notification, per-asset cost totals per year, home-screen widget.
