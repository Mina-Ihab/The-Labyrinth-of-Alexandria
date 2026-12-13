package com.alexu.cse223.labyrinth.api.service;

import java.util.List;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import com.alexu.cse223.labyrinth.api.dto.GameSummaryDTO;
import com.alexu.cse223.labyrinth.api.dto.GameStateDTO;
import com.alexu.cse223.labyrinth.api.dto.HudDTO;
import com.alexu.cse223.labyrinth.api.dto.MazeDTO;
import com.alexu.cse223.labyrinth.api.dto.MazeInfoDTO;
import com.alexu.cse223.labyrinth.api.dto.MoveRequest;
import com.alexu.cse223.labyrinth.api.dto.MoveResponseDTO;
import com.alexu.cse223.labyrinth.api.dto.StartGameRequest;
import com.alexu.cse223.labyrinth.domain.model.enums.GameStatus;
import com.alexu.cse223.labyrinth.domain.model.enums.Level;

@RestController 
@RequestMapping ("/api")
public class GameController {
    private final GameFacade facade;

    /** Receives the facade that coordinates the API's game operations. */
    public GameController(GameFacade facade) {
        this.facade = facade;
    }

    /**
     * Returns the available mazes as summaries so the client can show the
     * catalog without loading every maze grid.
     *
     * @return maze IDs and dimensions
     */
    @GetMapping("/mazes")
    public List<MazeInfoDTO> listMazes() {
        return facade.listMazes();
    }

    /**
     * Returns the full grid for one maze selected by its registry ID.
     *
     * @param mazeId ID of the maze in the URL
     * @return the maze dimensions and cells
     */
    @GetMapping("/mazes/{mazeId}")
    public MazeDTO getMaze(@PathVariable("mazeId") String mazeId) {
        return facade.getMaze(mazeId);
    }

    /** Returns the difficulty choices the client can offer before starting a game. */
    @GetMapping("/levels")
    public List<Level> getLevels() {
        return facade.listLevels();
    }

    /**
     * Validates the requested game settings and delegates session creation.
     *
     * @param request validated player, maze, level, and optional seed
     * @return the new game's initial state
     */
    @PostMapping("/games")
    @ResponseStatus(HttpStatus.CREATED)
    public GameStateDTO startGame(@Valid @RequestBody StartGameRequest request) {
        return facade.startGame(request);
    }

    /**
     * Lists saved games, optionally limiting the results to one status.
     *
     * @param status optional status filter; omitted means all games
     * @return matching game summaries
     */
    @GetMapping("/games")
    public List<GameSummaryDTO> listGames(
            @RequestParam(name = "status", required = false) GameStatus status) {
        return facade.listGames(status);
    }

    /**
     * Returns the current state of one saved game.
     *
     * @param gameId ID from the request path
     * @return the current game state
     */
    @GetMapping("/games/{id}")
    public GameStateDTO getGame(@PathVariable("id") String gameId) {
        return facade.getGame(gameId);
    }

    /**
     * Binds the game ID from the URL and move direction from the JSON body,
     * then returns the updated state and HUD.
     *
     * @param gameId ID from the request path
     * @param request validated move command from the request body
     * @return the state and HUD after the move
     */
    @PostMapping ("/games/{id}/moves")
    public MoveResponseDTO makeMove(
            @PathVariable("id") String gameId,
            @Valid @RequestBody MoveRequest request) {
        return facade.moveGame(gameId, request);
    }

    /**
     * Returns the latest HUD projection for one saved game.
     *
     * @param gameId ID from the request path
     * @return current HUD values
     */
    @GetMapping("/games/{id}/hud")
    public HudDTO getHud(@PathVariable("id") String gameId) {
        return facade.getHud(gameId);
    }

    /**
     * Restarts the saved game with its original configuration.
     *
     * @param gameId ID from the request path
     * @return the reset game state
     */
    @PostMapping("/games/{id}/restart")
    public GameStateDTO restartGame(@PathVariable("id") String gameId) {
        return facade.restartGame(gameId);
    }

    /**
     * Explicitly persists a saved game snapshot to disk.
     *
     * @param gameId ID of the game to save
     * @return the current game state
     */
    @PostMapping("/games/{id}/save")
    public GameStateDTO saveGame(@PathVariable("id") String gameId) {
        return facade.saveGame(gameId);
    }

    /**
     * Deletes a saved game and returns no response body.
     *
     * @param gameId ID from the request path
     */
    @DeleteMapping("/games/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteGame(@PathVariable("id") String gameId) {
        facade.deleteGame(gameId);
    }
}
