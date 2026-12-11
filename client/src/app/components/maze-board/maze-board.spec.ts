import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { MazeBoard } from './maze-board';
import { GameApiService } from '../../services/game-api.service';
import { GameStoreService } from '../../services/game-store.service';

describe('MazeBoard', () => {
  let component: MazeBoard;
  let fixture: ComponentFixture<MazeBoard>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MazeBoard],
      providers: [
        {
          provide: GameApiService,
          useValue: {
            getMaze: () => of({ id: 'maze-1', width: 8, height: 8, cells: [] }),
            getGame: () => of({ gameId: 'game-1', status: 'PLAYING', hero: { x: 1, y: 1 }, enemies: [], gemsOnBoard: [] }),
            makeMove: () => of({ gameState: { status: 'PLAYING' }, hud: null }),
          },
        },
        {
          provide: GameStoreService,
          useValue: {
            gameState$: of(null),
            hud$: of(null),
            error$: of(null),
            refreshHud: () => {},
            move: () => {},
            clearError: () => {},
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
});
