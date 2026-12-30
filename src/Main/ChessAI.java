package Main;

import Board.Board;
import Pieces.*;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

public class ChessAI {
    private static final int EMPTY = 0;
    private static final int PAWN = 1;
    private static final int KNIGHT = 2;
    private static final int BISHOP = 3;
    private static final int ROOK = 4;
    private static final int QUEEN = 5;
    private static final int KING = 6;

    private static final int[] PIECE_VALUES = {0, 100, 320, 330, 500, 900, 20000};

    // Merkez kontrolü ve taş gelişimi için basit konum bonusu (Beyaz perspektifi, satır 0..7)
    private static final int[][] CENTER_BONUS = {
            {0, 0, 0, 0, 0, 0, 0, 0},
            {5, 10, 10, 10, 10, 10, 10, 5},
            {5, 10, 20, 25, 25, 20, 10, 5},
            {5, 10, 25, 35, 35, 25, 10, 5},
            {5, 10, 25, 35, 35, 25, 10, 5},
            {5, 10, 20, 25, 25, 20, 10, 5},
            {5, 10, 10, 10, 10, 10, 10, 5},
            {0, 0, 0, 0, 0, 0, 0, 0}
    };

    private static final Random RANDOM = new Random();

    public static int[][] snapshotBoard(Board board) {
        int[][] grid = new int[8][8];
        for (int c = 0; c < 8; c++) {
            for (int r = 0; r < 8; r++) {
                Piece p = board.getPiece(c, r);
                if (p != null) {
                    int code = pieceCode(p);
                    grid[c][r] = p.isWhite ? code : -code;
                }
            }
        }
        return grid;
    }

    private static int pieceCode(Piece p) {
        if (p instanceof Pawn) return PAWN;
        if (p instanceof Knight) return KNIGHT;
        if (p instanceof Bishop) return BISHOP;
        if (p instanceof Rook) return ROOK;
        if (p instanceof Queen) return QUEEN;
        if (p instanceof King) return KING;
        return EMPTY;
    }

    /**
     * Kök aday hamleler (fromCol, fromRow, toCol, toRow) içinden en iyi hamleyi Alpha-Beta Minimax ile seçer.
     */
    public static int[] chooseBestMove(int[][] grid, List<int[]> rootMoves, boolean aiIsWhite, int depth) {
        if (rootMoves == null || rootMoves.isEmpty()) return null;

        int bestScore = aiIsWhite ? Integer.MIN_VALUE : Integer.MAX_VALUE;
        List<int[]> bestMoves = new ArrayList<>();

        for (int[] move : rootMoves) {
            int fc = move[0], fr = move[1], tc = move[2], tr = move[3];
            int captured = grid[tc][tr];
            int moving = grid[fc][fr];

            grid[tc][tr] = moving;
            grid[fc][fr] = EMPTY;

            // Basit piyon terfisi simülasyonu
            if (Math.abs(moving) == PAWN && (tr == 0 || tr == 7)) {
                grid[tc][tr] = moving > 0 ? QUEEN : -QUEEN;
            }

            int score = minimax(grid, depth - 1, Integer.MIN_VALUE + 1, Integer.MAX_VALUE - 1, !aiIsWhite);

            // Geri al
            grid[fc][fr] = moving;
            grid[tc][tr] = captured;

            if (aiIsWhite) {
                if (score > bestScore) {
                    bestScore = score;
                    bestMoves.clear();
                    bestMoves.add(move);
                } else if (score == bestScore) {
                    bestMoves.add(move);
                }
            } else {
                if (score < bestScore) {
                    bestScore = score;
                    bestMoves.clear();
                    bestMoves.add(move);
                } else if (score == bestScore) {
                    bestMoves.add(move);
                }
            }
        }

        return bestMoves.get(RANDOM.nextInt(bestMoves.size()));
    }

    private static int minimax(int[][] grid, int depth, int alpha, int beta, boolean whiteTurn) {
        if (depth == 0) {
            return quiescence(grid, alpha, beta, whiteTurn, 2);
        }

        List<int[]> moves = generatePseudoMoves(grid, whiteTurn);
        if (moves.isEmpty()) {
            return evaluate(grid);
        }

        // Taş alma hamlelerini öne al (Alpha-Beta budamasını hızlandırır)
        moves.sort((a, b) -> Integer.compare(Math.abs(grid[b[2]][b[3]]), Math.abs(grid[a[2]][a[3]])));

        if (whiteTurn) {
            int maxEval = Integer.MIN_VALUE + 1;
            for (int[] m : moves) {
                int fc = m[0], fr = m[1], tc = m[2], tr = m[3];
                int captured = grid[tc][tr];
                int moving = grid[fc][fr];

                if (Math.abs(captured) == KING) {
                    return 100000 + depth;
                }

                grid[tc][tr] = (Math.abs(moving) == PAWN && tr == 0) ? QUEEN : moving;
                grid[fc][fr] = EMPTY;

                int eval = minimax(grid, depth - 1, alpha, beta, false);

                grid[fc][fr] = moving;
                grid[tc][tr] = captured;

                if (eval > maxEval) maxEval = eval;
                if (eval > alpha) alpha = eval;
                if (beta <= alpha) break;
            }
            return maxEval;
        } else {
            int minEval = Integer.MAX_VALUE - 1;
            for (int[] m : moves) {
                int fc = m[0], fr = m[1], tc = m[2], tr = m[3];
                int captured = grid[tc][tr];
                int moving = grid[fc][fr];

                if (Math.abs(captured) == KING) {
                    return -100000 - depth;
                }

                grid[tc][tr] = (Math.abs(moving) == PAWN && tr == 7) ? -QUEEN : moving;
                grid[fc][fr] = EMPTY;

                int eval = minimax(grid, depth - 1, alpha, beta, true);

                grid[fc][fr] = moving;
                grid[tc][tr] = captured;

                if (eval < minEval) minEval = eval;
                if (eval < beta) beta = eval;
                if (beta <= alpha) break;
            }
            return minEval;
        }
    }

    private static int quiescence(int[][] grid, int alpha, int beta, boolean whiteTurn, int qDepth) {
        int standPat = evaluate(grid);
        if (qDepth == 0) return standPat;

        if (whiteTurn) {
            if (standPat >= beta) return beta;
            if (alpha < standPat) alpha = standPat;
            List<int[]> moves = generatePseudoMoves(grid, true);
            for (int[] m : moves) {
                if (grid[m[2]][m[3]] == EMPTY) continue;
                int fc = m[0], fr = m[1], tc = m[2], tr = m[3];
                int captured = grid[tc][tr];
                int moving = grid[fc][fr];
                if (Math.abs(captured) == KING) return 100000;
                grid[tc][tr] = (Math.abs(moving) == PAWN && tr == 0) ? QUEEN : moving;
                grid[fc][fr] = EMPTY;
                int score = quiescence(grid, alpha, beta, false, qDepth - 1);
                grid[fc][fr] = moving;
                grid[tc][tr] = captured;
                if (score >= beta) return beta;
                if (score > alpha) alpha = score;
            }
            return alpha;
        } else {
            if (standPat <= alpha) return alpha;
            if (beta > standPat) beta = standPat;
            List<int[]> moves = generatePseudoMoves(grid, false);
            for (int[] m : moves) {
                if (grid[m[2]][m[3]] == EMPTY) continue;
                int fc = m[0], fr = m[1], tc = m[2], tr = m[3];
                int captured = grid[tc][tr];
                int moving = grid[fc][fr];
                if (Math.abs(captured) == KING) return -100000;
                grid[tc][tr] = (Math.abs(moving) == PAWN && tr == 7) ? -QUEEN : moving;
                grid[fc][fr] = EMPTY;
                int score = quiescence(grid, alpha, beta, true, qDepth - 1);
                grid[fc][fr] = moving;
                grid[tc][tr] = captured;
                if (score <= alpha) return alpha;
                if (score < beta) beta = score;
            }
            return beta;
        }
    }

    private static int evaluate(int[][] grid) {
        int score = 0;
        for (int c = 0; c < 8; c++) {
            for (int r = 0; r < 8; r++) {
                int p = grid[c][r];
                if (p == EMPTY) continue;
                int type = Math.abs(p);
                int val = PIECE_VALUES[type] + CENTER_BONUS[r][c];
                if (type == PAWN) {
                    val += (p > 0) ? (6 - r) * 8 : (r - 1) * 8;
                }
                score += (p > 0) ? val : -val;
            }
        }
        return score;
    }

    private static List<int[]> generatePseudoMoves(int[][] grid, boolean whiteTurn) {
        List<int[]> moves = new ArrayList<>();
        for (int c = 0; c < 8; c++) {
            for (int r = 0; r < 8; r++) {
                int p = grid[c][r];
                if (p == EMPTY || (p > 0) != whiteTurn) continue;
                int type = Math.abs(p);

                switch (type) {
                    case PAWN:
                        addPawnMoves(grid, c, r, whiteTurn, moves);
                        break;
                    case KNIGHT:
                        int[][] kOff = {{-2, -1}, {-2, 1}, {-1, -2}, {-1, 2}, {1, -2}, {1, 2}, {2, -1}, {2, 1}};
                        for (int[] o : kOff) {
                            addStepMove(grid, c, r, c + o[0], r + o[1], whiteTurn, moves);
                        }
                        break;
                    case BISHOP:
                        addSlidingMoves(grid, c, r, whiteTurn, new int[][]{{1, 1}, {1, -1}, {-1, 1}, {-1, -1}}, moves);
                        break;
                    case ROOK:
                        addSlidingMoves(grid, c, r, whiteTurn, new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}, moves);
                        break;
                    case QUEEN:
                        addSlidingMoves(grid, c, r, whiteTurn,
                                new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}, {1, 1}, {1, -1}, {-1, 1}, {-1, -1}}, moves);
                        break;
                    case KING:
                        for (int dc = -1; dc <= 1; dc++) {
                            for (int dr = -1; dr <= 1; dr++) {
                                if (dc != 0 || dr != 0) {
                                    addStepMove(grid, c, r, c + dc, r + dr, whiteTurn, moves);
                                }
                            }
                        }
                        break;
                }
            }
        }
        return moves;
    }

    private static void addPawnMoves(int[][] grid, int c, int r, boolean isWhite, List<int[]> moves) {
        int dir = isWhite ? -1 : 1;
        int nr = r + dir;
        if (nr >= 0 && nr < 8) {
            if (grid[c][nr] == EMPTY) {
                moves.add(new int[]{c, r, c, nr});
                int startRow = isWhite ? 6 : 1;
                int nr2 = r + 2 * dir;
                if (r == startRow && grid[c][nr2] == EMPTY) {
                    moves.add(new int[]{c, r, c, nr2});
                }
            }
            for (int dc : new int[]{-1, 1}) {
                int nc = c + dc;
                if (nc >= 0 && nc < 8 && grid[nc][nr] != EMPTY && (grid[nc][nr] > 0) != isWhite) {
                    moves.add(new int[]{c, r, nc, nr});
                }
            }
        }
    }

    private static void addStepMove(int[][] grid, int fc, int fr, int tc, int tr, boolean isWhite, List<int[]> moves) {
        if (tc < 0 || tc >= 8 || tr < 0 || tr >= 8) return;
        int target = grid[tc][tr];
        if (target == EMPTY || (target > 0) != isWhite) {
            moves.add(new int[]{fc, fr, tc, tr});
        }
    }

    private static void addSlidingMoves(int[][] grid, int fc, int fr, boolean isWhite, int[][] dirs, List<int[]> moves) {
        for (int[] d : dirs) {
            int tc = fc + d[0];
            int tr = fr + d[1];
            while (tc >= 0 && tc < 8 && tr >= 0 && tr < 8) {
                int target = grid[tc][tr];
                if (target == EMPTY) {
                    moves.add(new int[]{fc, fr, tc, tr});
                } else {
                    if ((target > 0) != isWhite) {
                        moves.add(new int[]{fc, fr, tc, tr});
                    }
                    break;
                }
                tc += d[0];
                tr += d[1];
            }
        }
    }
}
