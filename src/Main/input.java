package Main;

import Board.Board;
import Pieces.Piece;

import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

public class input extends MouseAdapter {
    private final Board board;

    public input(Board board) {
        this.board = board;
    }

    @Override
    public void mousePressed(MouseEvent e) {
        if (board.promotionPending || !board.isHumanTurn() || board.aiThinking) {
            return;
        }

        int[] sq = board.pixelToSquare(e.getX(), e.getY());
        if (sq == null) {
            return;
        }
        int col = sq[0];
        int row = sq[1];

        // Eğer zaten bir taş seçiliyse ve geçerli bir hedef kareye tıklandıysa hamleyi yap
        if (board.selectPiece != null) {
            Move clickMove = new Move(board.selectPiece, col, row);
            if (board.isValidMove(clickMove)) {
                board.makeMove(clickMove);
                clearSelection();
                return;
            }
        }

        Piece pieceXY = board.getPiece(col, row);
        if (pieceXY != null && pieceXY.isWhite == board.whiteTurn) {
            board.selectPiece = pieceXY;
            board.selectedCol = col;
            board.selectedRow = row;

            // Geçerli hamleleri hesapla
            board.validMoves.clear();
            for (int c = 0; c < board.cols; c++) {
                for (int r = 0; r < board.rows; r++) {
                    Move testMove = new Move(pieceXY, c, r);
                    if (board.isValidMove(testMove)) {
                        board.validMoves.add(new int[]{c, r});
                    }
                }
            }
            board.repaint();
        } else {
            clearSelection();
        }
    }

    @Override
    public void mouseDragged(MouseEvent e) {
        if (board.selectPiece != null) {
            board.selectPiece.xPos = e.getX() - board.titleSize / 2;
            board.selectPiece.yPos = e.getY() - board.titleSize / 2;
            board.repaint();
        }
    }

    @Override
    public void mouseReleased(MouseEvent e) {
        if (board.selectPiece == null) {
            return;
        }

        int[] sq = board.pixelToSquare(e.getX(), e.getY());
        int col = (sq != null) ? sq[0] : -1;
        int row = (sq != null) ? sq[1] : -1;
        if (col == board.selectPiece.col && row == board.selectPiece.row) {
            board.selectPiece.xPos = board.gridToPixelX(board.selectPiece.col);
            board.selectPiece.yPos = board.gridToPixelY(board.selectPiece.row);
            board.repaint();
            return;
        }

        if (col >= 0 && col < board.cols && row >= 0 && row < board.rows) {
            Move move = new Move(board.selectPiece, col, row);
            if (board.isValidMove(move)) {
                board.makeMove(move);
            } else {
                board.animatePieceReturn(board.selectPiece);
            }
        } else {
            board.animatePieceReturn(board.selectPiece);
        }

        clearSelection();
    }

    private void clearSelection() {
        board.selectPiece = null;
        board.selectedCol = -1;
        board.selectedRow = -1;
        board.validMoves.clear();
        board.repaint();
    }
}
