# Git Workflow & Team Rules

To keep a four-person team working in parallel without breaking `main` or losing a clean TDD commit history (graded in Section 5 of the project spec), everyone follows these rules.

---

## 1. Branching Strategy

- **`main`**: Always compilable and passing tests. **Never push directly to `main`** for feature work; merge via Pull Request (PR).
- **Feature branches**: Create one branch per member or per task from the latest `main`:
  - Format: `<member>/<short-topic>` (e.g., `justin/week1-collisions-spawner`, `abdelwahab/turn-engine`, `mina-milad/maze-loader`).
- **Keep branches small and short-lived**: Merge each completed chunk via PR rather than holding a branch open for a full week.

---

## 2. Pull Request (PR) Rules

1. **Pull latest `main` before opening a PR:**
   ```bash
   git fetch origin
   git rebase origin/main   # or: git merge origin/main
   ```
2. **Pre-PR Checklist:**
   - `./mvnw test` passes with **0 failures** and **0 compilation errors**.
   - Every new `public` method has complete Javadoc (`@param`, `@return`, `@throws`).
   - No `Math.random()` anywhere in the codebase (use injected `Random`).
   - Domain classes do **not** import anything from `org.springframework.web`.
3. **Review:** At least **1 teammate** reviews and approves the PR before merging.

---

## 3. Commit Conventions (TDD-Shaped History)

- Write tests alongside (or before) implementation — avoid one giant commit the night before the deadline.
- Use clear, scoped commit messages:
  - `feat(<scope>): ...` — new feature (e.g., `feat(engine): add GemSpawner with seeded Random`)
  - `test(<scope>): ...` — unit or integration tests (e.g., `test(engine): add CollisionResolverTest`)
  - `fix(<scope>): ...` — bug fix
  - `docs(<scope>): ...` — README, UML, Javadoc, or pattern plan updates
  - `refactor(<scope>): ...` — code cleanup without behavior change

---

## 4. Resolving Merge Conflicts Safely

1. Never delete a teammate's code during a conflict without checking with them first.
2. If two people need the same file (e.g., `pom.xml` or `TurnEngine.java`), coordinate in chat before editing and merge one PR first so the second person rebases cleanly.
3. Always re-run `./mvnw test` **after** resolving any merge conflict.
