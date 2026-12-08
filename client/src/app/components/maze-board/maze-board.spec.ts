import { ComponentFixture, TestBed } from '@angular/core/testing';
import { MazeBoard } from './maze-board';

describe('MazeBoard', () => {
  let component: MazeBoard;
  let fixture: ComponentFixture<MazeBoard>;

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [MazeBoard],
    }).compileComponents();

    fixture = TestBed.createComponent(MazeBoard);
    component = fixture.componentInstance;
    await fixture.whenStable();
  });

  it('should create', () => {
    expect(component).toBeTruthy();
  });
});
