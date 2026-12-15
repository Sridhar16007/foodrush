# Contributing to FoodRush

This page is how we work. Follow it for every change.

## Prerequisites

- JDK 21, Git, Docker Desktop, Node 20+
- No need to install Maven: use the wrapper (`./mvnw`)
- On Windows, use Git Bash and run `export MSYS_NO_PATHCONV=1` before `docker exec` commands that use Linux paths

## Branches

- Never commit directly to `main`. It is protected.
- Always branch from a fresh `main`: `git checkout main`, `git pull`, then `git checkout -b <name>`
- Naming: `<type>/<short-description>`, for example `feat/identity-register-api`
- Types: `feat`, `fix`, `docs`, `chore`, `test`, `refactor`
- One ticket per branch. Merge within a day or two.
- Delete the branch after merging.

## Commit messages

Format: `type: short description` (Conventional Commits)

- Good: `feat: add user registration endpoint`
- Good: `fix: reject expired refresh tokens`
- Bad: `changes`, `updated stuff`, `final fix 2`

## Pull requests

- One ticket per PR. Keep it small enough to review in one sitting.
- Fill in the PR description: what, why, how it was tested.
- The `backend` CI check must be green. GitHub blocks the merge otherwise.
- Do not merge until the reviewer has approved.
- Never commit secrets or `.env` files.

## Definition of done

A ticket is done only when all of these are true:

- Code is reviewed and merged through a PR
- Unit tests and integration tests (Testcontainers) pass
- New or changed endpoints are documented in OpenAPI (Swagger)
- The service starts and works with the Docker Compose stack
- An ADR is added or updated if an architectural decision changed

## Running the project locally

Infrastructure runs in Docker. Services run from the IDE.

First-time setup:

- Copy `infra/.env.example` to `infra/.env` and set the passwords. Use letters, digits and underscores only. Never commit `.env`.

Start, stop and reset (run from the `infra` folder):

- Start: `docker compose --profile core up -d`
- Check status: `docker compose ps` (wait until all show `healthy`)
- Stop, keeping data: `docker compose --profile core stop`
- Reset everything: `docker compose --profile core down -v`. This deletes all data and re-runs the database init script on the next start.

Ports on your machine:

- PostgreSQL: `5433` (not 5432, because a Windows-installed Postgres may already use it)
- Redis: `6379`
- Kafka: `9092`

## Rules we never break

- No direct pushes to `main`
- No secrets in Git: passwords, tokens, `.env`
- Shell scripts use LF line endings, enforced by `.gitattributes`
- `mvnw` keeps its executable bit: `git add --chmod=+x mvnw`
- Each service uses only its own database and its own database user
- Redis keys must have an expiry (TTL), because Redis is configured to evict only keys that have one
