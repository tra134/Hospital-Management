# Hospital Management

Spring Boot backend and React Native / Expo app for hospital booking and management. It is an
improved rebuild of TheDuckHospital. `plan.md` is the task list; follow it in order. `docs/plan.md`
is an old plan, so ignore it.

These rules are strict. If a request conflicts with them, stop and ask the owner.

## 1. No AI contributors on GitHub

GitHub lists contributors from commit authors and `Co-Authored-By` trailers, so neither may ever
name Claude or any other AI.

- Do not add `Co-Authored-By` trailers for Claude or any AI.
- Do not write "Generated with Claude Code", AI mentions, or robot emoji in commit messages, PR text
  or code comments.
- Commit only under the owner's existing git identity. Never change `user.name` or `user.email`, and
  never use `--author` or override `GIT_AUTHOR_*` / `GIT_COMMITTER_*`.
- Never use `--no-verify`. If `.githooks/commit-msg` rejects a commit, fix the message.
- Never turn off these protections: `.claude/settings.json`, `.githooks/commit-msg`, and
  `core.hooksPath`. On a fresh clone, run `git config core.hooksPath .githooks` before committing.
- Never add an AI GitHub App, Action or bot to this repository.
- If a commit that breaks these rules is ever found, stop and tell the owner. Do not rewrite history
  to fix it without approval.

## 2. Ask before any change

- Never create, edit, move, rename or delete a file without the owner's approval.
- Approval is given per task (owner, 2026-12-14). Before a task, say what it will change; once
  the owner says "yes" to the task, edit the files it needs without asking again for each file.
- Approval covers only the task approved. It does not carry over to later tasks or phases.
- Silence or an ambiguous reply is not approval.
- If the work turns out to need something outside the approved task, stop and ask.
- Reading files and running compile or test commands needs no approval, except as limited in
  section 5.

## 3. Git

- Commit or push only within a task the owner approved.
- One commit per finished task (owner, 2026-12-14): commit once the whole task is done and its tests
  pass, not after each small step. Work on a branch, open a pull request, and merge it once CI and
  `./mvnw test` pass.
- Never force-push, rewrite history, reset, rebase, or discard changes.
- Delete a branch only when it is merged into `main` and `./mvnw test` passes on `main`, and only
  after the owner approves that specific deletion. Use `git branch -d`, never `-D`.
- Stage files by name. Never use `git add .` or `git add -A`.
- Use `git mv` for moves so that file history is kept.
- Never mix file moves with logic changes in one commit.
- Run `git status` before each batch. The owner may be editing at the same time, so never overwrite
  a change you did not make without asking.

## 4. Scope

- Make small improvements only, as defined in `plan.md` section A3. This applies to all code,
  whether uncommitted or already committed.
- Keep code simple, as defined in `plan.md` section A3.1: no speculative code, no needless
  wrappers, reuse existing helpers.
- Do not implement important improvements. Record them in `work_on_improvement.md`, after approval,
  and continue.
- Do not refactor nearby code, add features or dependencies, or change endpoints, JSON contracts or
  the database schema.
- Do not implement the target designs in `plan.md` section 7.
- Follow the file structure in `plan.md` section A5. Ask before adding a top-level folder or module.
- Exception approved by the owner on 2026-11-17: Phase R in `plan.md` (RAG assistant) may add
  the `assistant` module, `integration/llm/`, the `POST /api/assistant/ask` endpoint and the
  frontend assistant screen. It adds no dependency and no database schema change.
- Exception approved by the owner on 2026-11-27: Phase P in `plan.md` (payment expiry and late
  IPN) may add the columns `transactions.expires_at` and `transactions.failure_reason`, the
  `payment_events` table, a payment expiry scheduled job, slot locking at booking time, and k6
  scripts in `tests/load/`. It adds no dependency, no endpoint and no change to existing columns.
- Exception approved by the owner on 2026-11-30: Phase E in `plan.md` (ICD-10 codes and discharge
  email) may add the `icd10_code` table, the nullable column `icd_code` on
  `medical_examination_record` and `hospital_admission`, the `GET /api/icd10` endpoint, optional
  ICD-10 fields in the medical record and hospital admission JSON, `@EnableAsync` with a discharge
  email event, and the ICD-10 display on the medical record detail screen. It adds no dependency
  and no change to existing columns.
- Exceptions approved by the owner on 2026-12-13: environment-variable config, Docker files, the
  admin screens (F4), the staff screens (F5), the pharmacist API, the opt-in demo login
  (`POST /api/auth/demo-login`, off by default and never with the `prod` profile) and the sample
  medical record PDFs.
- Exception approved by the owner on 2026-12-14: finish everything listed in
  `work_on_improvement.md`, including new endpoints, entities, columns, indexes and JSON fields
  (department transfer, staff notifications, follow-up reminders, payment hardening, search and
  pagination, auth performance). Still no new dependency.

## 5. Secrets and data

- Never read, print, copy or commit `.env`, `backend/.env`, or a real Firebase credentials file.
- Never ask the owner to paste a real secret into the chat. The owner enters secrets locally.
- `application.yml` reads every secret from environment variables (`backend/.env`). Never print
  their values or put them in logs, docs or commit messages.
- Never run the app or tests against a shared or Supabase database without approval, because
  `ddl-auto: update` can change the real schema.
- Never run destructive SQL.

## 6. TheDuckHospital

- `../TheDuckHospital` is read-only reference material, and the owner will delete it later. Never
  modify it, and never make this project depend on it.
- Use its `src/` folder to understand and improve on the original behavior. Never use its `bin/`.
- Do not copy any credential or key file from it.

## 7. Honest reporting

- Say a change works only after running it, and show the command and its result.
- Never skip, disable or weaken a test or CI check to get a pass. Report the failure and ask.
- If a compile or test failure was already there, say so. Do not fix it unasked.
- When unsure, ask instead of guessing.

## Commands

```bash
cd backend
./mvnw test-compile     # compile check
./mvnw test             # unit tests
```

Confirm which database will be used before starting the app (section 5).
