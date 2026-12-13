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
| `POST /api/games` | `{playerName, mazeId, level, seed?, fogOfWar?}` | `GameStateDTO` | Start a new game (`201 Created`) |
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
- **Map Visibility:** The player chooses **Normal map** or **Fog of war** in the new-game form. This choice belongs to the individual game session; normal mode reveals every cell. Fog mode reveals the hero's cell, cells up to two steps away in each cardinal direction, and the four diagonal neighbours. Revealed cells remain remembered for three accepted turns after they leave the hero's view. Walls do not block this geometric view.
- **Compass:** The HUD points toward the exit with the smallest Euclidean distance using a straight-line bearing.

---

## 6. Documentation & Deliverables

- **Pattern Plan:** [docs/pattern-plan.md](docs/pattern-plan.md)
- **Git Workflow & Rules:** [docs/git-rules.md](docs/git-rules.md)
- **UML Diagrams:** [Class diagram](docs/uml/Domain_Class_Diagram.drawio), [use case diagram](docs/uml/Use%20Case.drawio), and Draw.io sequence diagrams:
  - [Start a game](docs/uml/Start_Game_Sequence.drawio)
  - [Move and collect a gem](docs/uml/Move_Collect_Gem_Sequence.drawio)
  - [Move, lose a life, and update the HUD](docs/uml/Move_Life_Loss_Sequence.drawio)
  - [Retrieve the HUD snapshot](docs/uml/Get_HUD_Sequence.drawio)
- **Javadoc HTML:** `docs/javadoc/` *(generated via `./mvnw javadoc:javadoc`)*
- **JaCoCo Coverage Report:** `docs/coverage/` *(minimum 80% line coverage)*
- **Project Report:** `docs/report.pdf`
- **Presentation Video:** [*(link to be added before submission)*](https://drive.google.com/file/d/14WElR4aQ9R1uHUL15Aqd6b49XnT6V-fj/view?usp=sharing)
