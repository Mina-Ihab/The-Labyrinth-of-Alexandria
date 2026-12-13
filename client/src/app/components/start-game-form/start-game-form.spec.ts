import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { vi } from 'vitest';
import { GameApiService } from '../../services/game-api.service';
import { GameStateDto } from '../../models/game-state-dto.model';
import { StartGameForm } from './start-game-form';

describe('StartGameForm', () => {
  let component: StartGameForm;
  let fixture: ComponentFixture<StartGameForm>;
  let createGameSpy: ReturnType<typeof vi.fn>;

  beforeEach(async () => {
    const game: GameStateDto = {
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
    };
    createGameSpy = vi.fn().mockReturnValue(of(game));

    await TestBed.configureTestingModule({
      imports: [StartGameForm],
      providers: [{
        provide: GameApiService,
        useValue: {
          listMazes: () => of([{ id: 'maze-1', width: 8, height: 8 }]),
          getLevels: () => of(['EASY']),
          listGames: () => of([]),
          createGame: createGameSpy,
        },
      }],
    }).compileComponents();

    fixture = TestBed.createComponent(StartGameForm);
    component = fixture.componentInstance;
    fixture.detectChanges();
    await fixture.whenStable();
  });

  it('starts in normal mode unless fog of war is selected', () => {
    component.playerName.set('Explorer');
    component.start();

    expect(createGameSpy).toHaveBeenCalledWith(
      'Explorer',
      'maze-1',
      'EASY',
      undefined,
      false,
    );
  });

  it('sends the selected fog-of-war mode when starting a game', () => {
    component.playerName.set('Explorer');
    component.fogOfWar.set(true);
    component.start();

    expect(createGameSpy).toHaveBeenCalledWith(
      'Explorer',
      'maze-1',
      'EASY',
      undefined,
      true,
    );
  });

  it('lets the player select fog mode before choosing a difficulty', () => {
    component.playerName.set('Explorer');
    const visibilityPicker = fixture.nativeElement.querySelector(
      '[name="visibilityMode"]',
    ) as HTMLSelectElement;

    visibilityPicker.selectedIndex = 1;
    visibilityPicker.dispatchEvent(new Event('change'));
    fixture.detectChanges();
    component.start();

    expect(component.fogOfWar()).toBe(true);
    expect(createGameSpy).toHaveBeenCalledWith(
      'Explorer',
      'maze-1',
      'EASY',
      undefined,
      true,
    );
  });
});
