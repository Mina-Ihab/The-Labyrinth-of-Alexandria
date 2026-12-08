import { CellType } from './cell-type.model';

export interface MazeDto {
  id: string;
  width: number;
  height: number;
  cells: CellType[][];   // cells[row][column]
}