# Design Pattern Plan — The Labyrinth of Alexandria

This document maps every **mandatory** (and optional) design pattern to its exact location in the codebase, explains **what varies**, and answers the key Q&A question: *"What change does this pattern make cheap?"*

---

## 1. Mandatory Design Patterns

| # | Pattern | Planned / Current Classes & Package | What Varies | What Change Does It Make Cheap? |
| :--- | :--- | :--- | :--- | :--- |
| **1** | **Factory Method / Abstract Factory** *(Creational)* | `com.alexu.cse223.labyrinth.domain.creation` — `GameEntityFactory` (and level-specific factories or factory methods) | How enemies, gems, and initial entities are instantiated for a given level/maze | Adding a new enemy type (e.g., *Mummy*, *Scorpion*) or a new gem variant without hunting down `new Enemy()` / `new Gem()` across the engine |
| **2** | **Builder** *(Creational)* | `com.alexu.cse223.labyrinth.domain.creation` — `GameSessionBuilder` (or `MazeBuilder`) | Optional configuration parameters when starting a game (`seed`, `gemRate`, `maxGems`, `enemyCount`, `level`, `playerName`) | Adding new optional game settings without creating telescoping constructors or breaking existing callers and tests |
| **3** | **Singleton** *(Creational)* | `com.alexu.cse223.labyrinth.repository` — `GameRegistry` (private constructor, thread-safe `getInstance()`) | Single shared in-memory catalog of mazes and active game sessions | Guarantees one authoritative registry instance across the application with controlled, thread-safe initialization |
| **4** | **Facade** *(Structural)* | `com.alexu.cse223.labyrinth.facade` — `GameFacade` (`startGame`, `move`, `getHud`, `restart`, `deleteGame`) | Internal orchestration of `TurnEngine`, `Maze`, `EnemyMovementStrategy`, `GemSpawner`, `CollisionResolver`, and event bus | Changing internal domain wiring or turn steps without modifying any `@RestController` or DTO mapping |
| **5** | **Observer** *(Behavioral)* | `com.alexu.cse223.labyrinth.domain.events` — `GameEventPublisher` (Subject), `GameEventListener` (Observer), `HudProjector`, `EventLogListener` | Which components react to domain events (`HeroMoved`, `LifeLost`, `GemCollected`, `TeleportedThroughLoophole`, `GameEnded`) | Adding a minimap, sound cue, achievement tracker, or event log without editing or recompiling `TurnEngine` |
| **6** | **Strategy** *(Behavioral)* | `com.alexu.cse223.labyrinth.domain.strategy` — `EnemyMovementStrategy`, `RandomWalkStrategy` (Easy), `GreedyChaseStrategy` (Medium), `ShortestPathChaseStrategy` (Hard) | Enemy pathfinding / decision-making algorithm per difficulty level | Adding a 4th difficulty level requires **zero changes** to `Enemy` or `TurnEngine` — just one new strategy class and its registration |
| **7** | **Adapter** *(Structural)* | `com.alexu.cse223.labyrinth.adapter` — `TextMazeAdapter` / `JsonMazeAdapter` (`MazeSource`), and `HudDtoAdapter` | External maze file formats (`.txt`, `.json`) and internal domain state/events vs. the REST `HudDto` contract | Supporting a new level-editor JSON format or changing internal event shapes without rewriting the maze validator or REST API |

---

## 2. Q&A Preparation Notes

### Singleton vs. Spring Bean Scope
- **Spring's `@Service` / `@Component` default scope (`singleton`)** creates one instance *per Spring `ApplicationContext`* managed by Spring's IoC container.
- **The GoF Singleton pattern** enforces a single instance *at the Java class level* using a `private` constructor, a `private static` instance, and a thread-safe `public static getInstance()` accessor (e.g., initialization-on-demand holder idiom or `enum` / double-checked locking with `volatile`).
- In this project, `GameRegistry` implements the GoF Singleton so it works identically even when unit-testing the domain **without Spring running**, while Spring can still expose it via a `@Bean` factory method (`GameRegistry.getInstance()`).

### Why `CollisionResolver` and `GemSpawner` Live in `domain.engine`
- Separating `CollisionResolver` and `GemSpawner` from `TurnEngine` keeps `TurnEngine` focused on orchestrating the turn sequence (Hero move → Hero cell effects → Enemy moves → Recheck collisions → Spawn gem → Notify observers) and makes each rule independently unit-testable with seeded randomness.
