## REST API

Base URL: `http://localhost:8080/api`. All bodies are JSON.
The server owns all game rules. The client only sends choices and displays results.

### Status code rules (used by every endpoint)

| Situation | Status |
|---|---|
| The game or maze **named in the URL** does not exist | **404** |
| A **value in the body or query** is missing, invalid or unknown (level, direction, mazeId, status, bad JSON) | **400** |
| The request is valid, but the **current state forbids it** (game already finished) | **409** |
| General purpose error (internal server bug) | **500**
|

### Endpoints

| # | Method & path | Description | Body / params | Success | Errors |
|---|---|---|---|---|---|
| 1 | `GET /mazes` | Lists available mazes with their dimensions. | none | 200 `MazeInfoDto[]` | none |
| 2 | `GET /mazes/{mazeId}` | Gets one maze, including its full cell grid. | none | 200 `MazeDto` | 404 unknown maze |
| 3 | `GET /levels` | Lists the difficulty levels available when starting a game. | none | 200 `string[]`, e.g. `["EASY","MEDIUM","HARD"]` | none |
| 4 | `POST /games` | Starts a new game on the selected maze, level, and visibility mode. | `{playerName, mazeId, level, seed?, fogOfWar?}` | 201 `GameStateDto` | 400 missing field, unknown `mazeId`, unknown `level` |
| 5 | `GET /games` | Lists saved games, optionally filtered by status. | optional `?status=PLAYING\|WON\|LOST` | 200 `GameSummaryDto[]` (empty list if none) | 400 invalid `status` |
| 6 | `GET /games/{id}` | Gets the current state of one game. | none | 200 `GameStateDto` | 404 unknown game |
| 7 | `POST /games/{id}/moves` | Moves the hero one turn and returns the updated state, events, and HUD. | `{direction}` | 200 `MoveResponseDto` | 404 unknown game; 400 missing or invalid direction, illegal move; 409 game finished |
| 8 | `GET /games/{id}/hud` | Gets the latest HUD values for one game. | none | 200 `HudDto` | 404 unknown game |
| 9 | `POST /games/{id}/restart` | Restarts a game with its original maze, level, seed, and player. | none | 200 `GameStateDto` (turn 0) | 404 unknown game |
| 10 | `DELETE /games/{id}` | Deletes a saved game. | none | 204 no content | 404 unknown game |

### Rules behind the codes
- An illegal move (into a wall or off the grid) returns **400**, and the turn is **not** consumed.
- A move on a game whose status is `WON` or `LOST` returns **409**.
- Restart is allowed in any status. It keeps the maze, level, seed and player name, and resets everything else.
- `fogOfWar` is optional and defaults to `false`. Restart preserves the selected visibility mode but starts discovery again from the entrance.
- Fog memory is measured in accepted turns, not wall-clock time. An illegal move does not age remembered cells.
- An unknown `mazeId` in the body of `POST /games` is **400**. An unknown `mazeId` in the URL of `GET /mazes/{mazeId}` is **404**.
- Games live in memory. They disappear when the server stops.
- The same `seed` gives an identical game (all randomness is injected).
- `seed` is optional. If it is missing, the server picks one and returns it in the state.

### Error body (every error, never a stack trace)

```json
{ "status": 404, "error": "NOT_FOUND", "message": "Game 7 does not exist" }
```


### Data types

Enums are sent as upper-case text.
- `Direction`: `UP`, `DOWN`, `LEFT`, `RIGHT`
- `Level`: values from `GET /levels`
- `GameStatus`: `PLAYING`, `WON`, `LOST`
- `CellType`: `WALL`, `FLOOR`, `ENTRANCE`, `EXIT`, `WELL`, `LOOPHOLE`

`Position` uses `x` for the column and `y` for the row: `{ "x": 1, "y": 1 }`.

**Requests**

`StartGameRequest`
```json
{ "playerName": "Mina", "mazeId": "maze1", "level": "EASY", "seed": 42, "fogOfWar": true }
```

`MoveRequest`
```json
{ "direction": "UP" }
```

**Responses**

`MazeInfoDto`
```json
{ "id": "maze1", "width": 8, "height": 8 }
```

`MazeDto`
```json
{ "id": "maze1", "width": 8, "height": 8,
  "cells": [["WALL","WALL"], ["WALL","ENTRANCE"]] }
```
`cells[row][column]`. The full grid is shown shortened here. It never changes during a game, so the client keeps it.

`GameSummaryDto` (one row of the saved-games list)
```json
{ "gameId": "7", "playerName": "Mina", "mazeId": "maze1", "level": "HARD",
  "status": "PLAYING", "turn": 12, "lives": 2, "gems": 1 }
```

`GameStateDto`
```json
{ "gameId": "7", "mazeId": "maze1", "status": "PLAYING", "level": "EASY",
  "lives": 3, "turn": 5, "gems": 0, "elapsedSeconds": 14, "score": 247, "seed": 42,
  "hero": { "x": 1, "y": 2 },
  "enemies": [ { "x": 4, "y": 4 } ],
  "gemsOnBoard": [ { "x": 3, "y": 1 } ],
  "events": ["HeroMoved", "LifeLost"],
  "fogOfWar": true,
  "revealedCells": [[true, true], [false, true]] }
```
`events` lists what happened in the last turn. It is empty for GET and restart. `revealedCells` is a row-major boolean matrix (`revealedCells[y][x]`); it is all `true` in normal mode. In fog mode, it marks cells currently visible or remembered. The shortened matrix above is illustrative; the real matrix matches the maze dimensions.

Fog mode reveals the hero's cell, up to two cells along each cardinal direction, and the four diagonally adjacent cells. Each cell remains revealed for three accepted turns after it was last in view, then becomes fogged again.

`MoveResponseDto` is returned by a successful move so Angular gets both updates
from the same response, without making a second HUD request:
```json
{
  "gameState": {
    "gameId": "7", "mazeId": "maze1", "status": "PLAYING", "level": "EASY",
    "lives": 3, "turn": 6, "gems": 0, "elapsedSeconds": 16, "score": 238, "seed": 42,
    "hero": { "x": 1, "y": 2 },
    "enemies": [ { "x": 4, "y": 4 } ],
    "gemsOnBoard": [ { "x": 3, "y": 1 } ],
    "events": ["HeroMoved"],
    "fogOfWar": false,
    "revealedCells": [[true, true], [true, true]]
  },
  "hud": {
    "lives": 3, "position": { "x": 1, "y": 2 }, "turn": 6,
    "bearing": 135.0, "gems": 0, "level": "EASY"
  }
}
```

`HudDto`
```json
{ "lives": 3, "position": { "x": 1, "y": 2 }, "turn": 5,
  "bearing": 135.0, "gems": 0, "level": "EASY" }
```
`bearing` is the compass angle in degrees from the hero to the nearest exit.

### Event names
`HeroMoved`, `LifeLost`, `GemCollected`, `TeleportedThroughLoophole`, `GameEnded`

### Example session

```
GET  /api/levels                              -> ["EASY","MEDIUM","HARD"]
POST /api/games   {"mazeId":"nope", ...}      -> 400 {"message":"Unknown maze: nope"}
POST /api/games   {"mazeId":"maze1", ...}     -> 201, gameId 7
POST /api/games/7/moves {"direction":"UP"}    -> 200, updated state and HUD
POST /api/games/7/moves {"direction":"UP"}    -> 400 {"message":"Cannot move into a wall"}
POST /api/games/7/moves {"direction":"UPP"}   -> 400 {"message":"Invalid direction: UPP"}
GET  /api/games                               -> list with game 7
POST /api/games/7/restart                     -> 200, turn 0
DELETE /api/games/7                           -> 204
GET  /api/games/7                             -> 404 {"message":"Game 7 does not exist"}
```