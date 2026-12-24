# old/ — legacy reference (read-only)

Selected files from the PHP/MySQL web game, kept **only** as the specification and test oracle for the v2 rewrite
(economy formulas, game flow, schema, seed data). Nothing here is deployed or imported by v2 code.
The complete legacy project is on the `master` branch.

| Folder | Contents | Used by |
|---|---|---|
| `*.php` (root of old/) | Movie wizard, shooting, `shootout.php` (verdicts, crew re-pricing, box-office tiers, theatre allocation), release/add-centres, run playback, force-out, earn, stats, theatre explorer | Phase 1 extractor, Phase 2 parity tests |
| `poster/poster-v2.php` | Poster layout rules | Poster composer (Unity) |
| `db/` | `createTables.sql`, `add_indexes.sql`, `Data.sql` (crew + theatres seed; **user/password rows removed**) | Phase 1 content extraction |
| `docs/` | Original design documents (superseded by `v2-app/Android Final Design.md`) and legacy README | Background |

Removed on purpose: credentials/config (`config.php`, `connect.php`, env files), SMTP/email/backup/cron ops code, the FTP deploy workflow, `vendor/`, admin template assets, poster fonts/actor images, and unrelated pages. Recover any of them from `master` if needed.
