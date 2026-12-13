import { ComponentFixture, TestBed } from '@angular/core/testing';
import { BehaviorSubject, of, Subject } from 'rxjs';
import { vi } from 'vitest';
import { MazeBoard } from './maze-board';
import { GameApiService } from '../../services/game-api.service';
import { GameStoreService } from '../../services/game-store.service';
import { GameStateDto } from '../../models/game-state-dto.model';

describe('MazeBoard', () => {
  let component: MazeBoard;
  let fixture: ComponentFixture<MazeBoard>;
  let gameStateSubject: BehaviorSubject<GameStateDto | null>;
  let getGameSubject: Subject<GameStateDto>;
  let moveSpy: ReturnType<typeof vi.fn>;
  let restartSpy: ReturnType<typeof vi.fn>;
  let resetSpy: ReturnType<typeof vi.fn>;

  beforeEach(async () => {
    gameStateSubject = new BehaviorSubject<GameStateDto | null>(null);
    getGameSubject = new Subject<GameStateDto>();
    moveSpy = vi.fn();
    restartSpy = vi.fn();
    resetSpy = vi.fn();

    await TestBed.configureTestingModule({
      imports: [MazeBoard],
      providers: [
        {
          provide: GameApiService,
          useValue: {
            getMaze: () => of({ id: 'maze-1', width: 8, height: 8, cells: [] }),
            getGame: () => getGameSubject.asObservable(),
            makeMove: () => of({ gameState: { status: 'PLAYING' }, hud: null }),
          },
        },
        {
          provide: GameStoreService,
          useValue: {
            gameState$: gameStateSubject.asObservable(),
            hud$: of(null),
            error$: of(null),
            refreshHud: () => {},
            move: moveSpy,
            saveCurrentGame: () => {},
            restartGame: restartSpy,
            resetStore: resetSpy,
            clearError: () => {},
            reportError: () => {},
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(MazeBoard);
    fixture.componentRef.setInput('mazeId', 'maze-1');
    fixture.componentRef.setInput('gameId', 'game-1');
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });

  it('keeps newer gameState$ when initial getGame() responds late', async () => {
    const newerState: GameStateDto = {
      gameId: 'game-1',
      mazeId: 'maze-1',
      status: 'PLAYING',
      level: 'EASY',
      lives: 3,
      turn: 5,
      gems: 1,
      seed: 42,
      hero: { x: 4, y: 4 },
      enemies: [],
      gemsOnBoard: [],
      events: [],
      fogOfWar: false,
      revealedCells: [[true]],
    };
    const staleInitialState: GameStateDto = {
      ...newerState,
      turn: 0,
      hero: { x: 1, y: 1 },
    };

    // Newer state arrives from store before the initial getGame() HTTP call resolves.
    gameStateSubject.next(newerState);
    getGameSubject.next(staleInitialState);
    getGameSubject.complete();
    await fixture.whenStable();

    expect(component.game()?.turn).toBe(5);
    expect(component.game()?.hero).toEqual({ x: 4, y: 4 });
  });

  it('ignores keyboard shortcuts with modifier keys', () => {
    gameStateSubject.next({
      gameId: 'game-1',
      mazeId: 'maze-1',
      status: 'PLAYING',
      level: 'EASY',
      lives: 3,
      turn: 0,
      gems: 0,
      seed: 42,
      hero: { x: 1, y: 1 },
      enemies: [],
      gemsOnBoard: [],
      events: [],
      fogOfWar: false,
      revealedCells: [[true]],
    });

    const ctrlS = new KeyboardEvent('keydown', { key: 's', ctrlKey: true });
    component.handleKeyboardEvent(ctrlS);
    expect(moveSpy).not.toHaveBeenCalled();

    const metaA = new KeyboardEvent('keydown', { key: 'a', metaKey: true });
    component.handleKeyboardEvent(metaA);
    expect(moveSpy).not.toHaveBeenCalled();
  });

  it('delegates restart and exit actions to GameStoreService', () => {
    component.restartGame();
    expect(restartSpy).toHaveBeenCalledTimes(1);

    component.exitGame();
    expect(resetSpy).toHaveBeenCalledTimes(1);
  });

  it('uses the server visibility matrix to mask unknown terrain and occupants', () => {
    component.maze.set({
      id: 'maze-1',
      width: 2,
      height: 2,
      cells: [['FLOOR', 'WALL'], ['FLOOR', 'EXIT']],
    });
    component.game.set({
      gameId: 'game-1',
      mazeId: 'maze-1',
      status: 'PLAYING',
      level: 'EASY',
      lives: 3,
      turn: 0,
      gems: 0,
      seed: 42,
      hero: { x: 0, y: 0 },
      enemies: [{ x: 1, y: 0 }],
      gemsOnBoard: [{ x: 1, y: 1 }],
      events: [],
      fogOfWar: true,
      revealedCells: [[true, false], [false, false]],
    });

    fixture.detectChanges();

    const cells = fixture.nativeElement.querySelectorAll('.maze-cell');
    expect(cells[0].classList.contains('fogged')).toBe(false);
    expect(cells[1].classList.contains('fogged')).toBe(true);
    expect(cells[1].classList.contains('wall')).toBe(false);
    expect(cells[3].classList.contains('exit')).toBe(false);
    expect(cells[1].textContent).not.toContain('☠');
    expect(cells[3].textContent).not.toContain('◆');
  });
});
