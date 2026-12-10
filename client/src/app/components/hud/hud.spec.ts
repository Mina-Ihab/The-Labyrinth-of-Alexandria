import { ComponentFixture, TestBed } from '@angular/core/testing';
import { of } from 'rxjs';
import { Hud } from './hud';
import { GameStoreService } from '../../services/game-store.service';

describe('Hud', () => {
  let component: Hud;
  let fixture: ComponentFixture<Hud>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Hud],
      providers: [
        {
          provide: GameStoreService,
          useValue: {
            hud$: of(null),
            refreshHud: () => {},
          },
        },
      ],
    }).compileComponents();

    fixture = TestBed.createComponent(Hud);
    fixture.componentRef.setInput('gameId', 'game-1');
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
