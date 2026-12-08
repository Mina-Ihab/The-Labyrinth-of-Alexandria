export interface ErrorDto {
  status: number;
  error: 'BAD_REQUEST' | 'ILLEGAL_MOVE' | 'GAME_FINISHED' | 'NOT_FOUND' | 'INTERNAL_SERVER_ERROR';
  message: string;
}