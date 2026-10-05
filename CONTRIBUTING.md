# Contributing to RideMesh

Thank you for your interest in contributing to RideMesh! Please follow these guidelines to ensure a smooth contribution process.

## Development Setup

1. Fork and clone the repository.
2. Ensure Java 21, Maven, Docker, and Docker Compose are installed.
3. Start local infrastructure: `docker compose up -d`
4. Build and test: `./mvnw clean test`

## Testing Tiers

- **Unit Tests**: Fast component and service isolation tests (`./mvnw test`).
- **Integration Tests**: Database and Redis interaction tests.
- **Load Tests**: k6 performance scripts (`./scripts/run_load_test.sh`).

## Commit Convention & Code Review

- Use conventional commits (e.g., `feat: ...`, `fix: ...`, `refactor: ...`).
- Ensure all tests and CI checks pass before submitting a Pull Request.
- Look for issues tagged `good first issue` to get started.
