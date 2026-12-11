# The Labyrinth of Alexandria

> **CSE 223: Programming II — Team Project**  
> A turn-based maze-escape game built with **Spring Boot** (REST API), **Angular** (SPA), and **JUnit 5**.

---

## 1. Team & Work Split

| Member | Focus Areas |
| :--- | :--- |
| **Mina Ihab** | Domain model, mazes, Observer/events, `HudProjector`, Angular board & API service |
| **Mina Milad** | Maze loader (BFS validation), JaCoCo, Facade, REST controllers, DTOs, Angular HUD |
| **Abdelwahab** | Turn engine, seeded randomness, Movement Strategies (Easy/Medium/Hard), Start/End screens |
| **Justin** | Enemy/Gem spawner & collisions, Pattern plan, README, Git rules, Engine/MockMvc tests, CORS |

---

## 2. Architecture Overview

The application is split across a strict **three-layered server** and an **Angular MVC client**:

```text
Angular SPA (client/)
   │  HTTP / JSON (REST API)
   ▼
Presentation Layer (com.alexu.cse223.labyrinth.api)
   │  @RestController, @ControllerAdvice, DTOs
   ▼
Service / Facade Layer (com.alexu.cse223.labyrinth.api.service)
   │  GameFacade (single entry point)
   ▼
Domain Layer (com.alexu.cse223.labyrinth.domain)
   │  model, engine, strategy, events, creation
   └─ Zero dependency on org.springframework.web
```

---

## 3. Quick Start

1. **Run the Spring Boot server (Java 25 required):**
   ```bash
   cd server && ./mvnw spring-boot:run
   ```
2. **Install dependencies and run the Angular client** (requires Node.js and npm):
   ```bash
   cd client
   npm install
   npm start
   ```
   Open `http://localhost:4200/` in your browser. Keep the client and server running in separate terminals; stop either with `Ctrl+C`.
3. **Run the server test suite & coverage report:**
   ```bash
   cd server && ./mvnw clean verify
   ```

---

## 4. REST API Summary

| Method & Path | Request Body | Response | Description |
| :--- | :--- | :--- | :--- |
| `GET /api/mazes` | — | `List<MazeInfoDTO>` | List available mazes (`id`, `width`, `height`) |
| `GET /api/mazes/{mazeId}` | — | `MazeDTO` | Get full maze grid and dimensions |
| `GET /api/levels` | — | `List<Level>` | List supported difficulty levels |
| `POST /api/games` | `{playerName, mazeId, level, seed?}` | `GameStateDTO` | Start a new game (`201 Created`) |
| `GET /api/games` | — *(optional `?status=`)* | `List<GameSummaryDTO>` | List saved games, optionally filtered by status |
| `GET /api/games/{gameId}` | — | `GameStateDTO` | Get current game state |
| `POST /api/games/{gameId}/moves` | `{direction}` | `MoveResponseDTO` | Play one turn (`UP`, `DOWN`, `LEFT`, `RIGHT`) |
| `GET /api/games/{gameId}/hud` | — | `HudDTO` | Get HUD snapshot (lives, position, turn, bearing, gems, level) |
| `POST /api/games/{gameId}/restart` | — | `GameStateDTO` | Restart the current game |
| `DELETE /api/games/{gameId}` | — | `204 No Content` | Delete a game session |

Error responses use structured `ErrorDTO` JSON with `400 Bad Request` (illegal move / invalid body), `404 Not Found` (unknown resource or endpoint), `405 Method Not Allowed`, `409 Conflict` (move on a finished game), and `415 Unsupported Media Type`.

---

## 5. Design Decisions & Assumptions

- **Grid & Coordinates:** Top-left cell is `(0, 0)` where `x` is the column (`0 <= x < width`) and `y` is the row (`0 <= y < height`).
- **Gem Spawning:** Default spawn probability `p = 0.15` per turn, capped at `G = 3` active gems on the board at once. Gems only spawn on free `FLOOR` cells not occupied by the hero, enemies, or existing gems.
- **Determinism:** All randomness uses an injected `java.util.Random` initialized from the game's `seed` (never `Math.random()`).
- **Visibility & Compass:** *(To be confirmed by team: full-map vs. fog-of-war; straight-line vs. BFS shortest-path compass bearing.)*

---

## 6. Documentation & Deliverables

- **Pattern Plan:** [docs/pattern-plan.md](docs/pattern-plan.md)
- **Git Workflow & Rules:** [docs/git-rules.md](docs/git-rules.md)
- **UML Diagrams:** `docs/uml/`
- **Javadoc HTML:** `docs/javadoc/` *(generated via `./mvnw javadoc:javadoc`)*
- **JaCoCo Coverage Report:** `docs/coverage/` *(minimum 80% line coverage)*
- **Project Report:** `docs/report.pdf`
- **Presentation Video:** *(link to be added before submission)*
