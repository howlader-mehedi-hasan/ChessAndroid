package com.chess.game;

import java.util.ArrayList;
import java.util.List;

public class MoveGenerator {

    public static List<Move> getLegalMoves(Board board, PieceColor turn, Move lastMove) {
        List<Move> validMoves = new ArrayList<>();

        // Find all pieces of current turn
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = board.getPiece(row, col);
                if (piece != null && piece.getColor() == turn) {
                    List<Move> candidates = getPseudoLegalMoves(board, row, col, piece, true, lastMove);

                    for (Move move : candidates) {
                        Board tempBoard = new Board(board);
                        executeMoveOnBoard(tempBoard, move);
                        if (!isKingInCheck(tempBoard, turn)) {
                            validMoves.add(move);
                        }
                    }
                }
            }
        }
        return validMoves;
    }

    private static void executeMoveOnBoard(Board board, Move move) {
        board.movePiece(move.getStartRow(), move.getStartCol(), move.getEndRow(), move.getEndCol());
    }

    public static List<Move> getPseudoLegalMoves(Board board, int row, int col, Piece piece, boolean includeCastling,
            Move lastMove) {
        List<Move> moves = new ArrayList<>();
        switch (piece.getType()) {
            case PAWN:
                getPawnMoves(board, row, col, piece, moves, lastMove);
                break;
            case ROOK:
                getSlidingMoves(board, row, col, piece, moves,
                        new int[][] { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } });
                break;
            case BISHOP:
                getSlidingMoves(board, row, col, piece, moves,
                        new int[][] { { 1, 1 }, { 1, -1 }, { -1, 1 }, { -1, -1 } });
                break;
            case QUEEN:
                getSlidingMoves(board, row, col, piece, moves,
                        new int[][] { { 1, 0 }, { -1, 0 }, { 0, 1 }, { 0, -1 } });
                getSlidingMoves(board, row, col, piece, moves,
                        new int[][] { { 1, 1 }, { 1, -1 }, { -1, 1 }, { -1, -1 } });
                break;
            case KNIGHT:
                getKnightMoves(board, row, col, piece, moves);
                break;
            case KING:
                getKingMoves(board, row, col, piece, moves, includeCastling);
                break;
        }
        return moves;
    }

    private static void getPawnMoves(Board board, int row, int col, Piece piece, List<Move> moves, Move lastMove) {
        int direction = (piece.getColor() == PieceColor.WHITE) ? -1 : 1;
        int nextRow = row + direction;

        if (board.isValidCoordinate(nextRow, col) && board.getPiece(nextRow, col) == null) {
            addPawnMove(row, col, nextRow, col, piece, null, moves);
            int nextRow2 = row + (direction * 2);
            if (!piece.hasMoved() && board.isValidCoordinate(nextRow2, col) && board.getPiece(nextRow2, col) == null) {
                addPawnMove(row, col, nextRow2, col, piece, null, moves);
            }
        }
        int[] captureCols = { col - 1, col + 1 };
        for (int c : captureCols) {
            if (board.isValidCoordinate(nextRow, c)) {
                Piece target = board.getPiece(nextRow, c);
                if (target != null && target.getColor() != piece.getColor()) {
                    addPawnMove(row, col, nextRow, c, piece, target, moves);
                }

                // En Passant
                if (target == null && lastMove != null) {
                    if (lastMove.getMovedPiece().getType() == PieceType.PAWN &&
                            Math.abs(lastMove.getStartRow() - lastMove.getEndRow()) == 2 &&
                            lastMove.getEndRow() == row && lastMove.getEndCol() == c) {

                        Move enPassant = new Move(row, col, nextRow, c, piece, lastMove.getMovedPiece());
                        enPassant.setEnPassant(true);
                        moves.add(enPassant);
                    }
                }
            }
        }
    }

    private static void addPawnMove(int r1, int c1, int r2, int c2, Piece p, Piece cap, List<Move> moves) {
        Move m = new Move(r1, c1, r2, c2, p, cap);
        if ((p.getColor() == PieceColor.WHITE && r2 == 0) || (p.getColor() == PieceColor.BLACK && r2 == 7)) {
            m.setPromotion(true);
        }
        moves.add(m);
    }

    private static void getKnightMoves(Board board, int row, int col, Piece piece, List<Move> moves) {
        int[][] offsets = { { -2, -1 }, { -2, 1 }, { -1, -2 }, { -1, 2 }, { 1, -2 }, { 1, 2 }, { 2, -1 }, { 2, 1 } };
        for (int[] o : offsets) {
            int r = row + o[0];
            int c = col + o[1];
            if (board.isValidCoordinate(r, c)) {
                Piece target = board.getPiece(r, c);
                if (target == null || target.getColor() != piece.getColor()) {
                    moves.add(new Move(row, col, r, c, piece, target));
                }
            }
        }
    }

    private static void getKingMoves(Board board, int row, int col, Piece piece, List<Move> moves,
            boolean includeCastling) {
        for (int i = -1; i <= 1; i++) {
            for (int j = -1; j <= 1; j++) {
                if (i == 0 && j == 0)
                    continue;
                int r = row + i;
                int c = col + j;
                if (board.isValidCoordinate(r, c)) {
                    Piece target = board.getPiece(r, c);
                    if (target == null || target.getColor() != piece.getColor()) {
                        moves.add(new Move(row, col, r, c, piece, target));
                    }
                }
            }
        }
        // Castling logic
        if (includeCastling && !piece.hasMoved() && !isKingInCheck(board, piece.getColor())) {
            if (canCastle(board, row, col, 7)) {
                Move castle = new Move(row, col, row, col + 2, piece, null);
                castle.setCastlingMove(true);
                moves.add(castle);
            }
            if (canCastle(board, row, col, 0)) {
                Move castle = new Move(row, col, row, col - 2, piece, null);
                castle.setCastlingMove(true);
                moves.add(castle);
            }
        }
    }

    private static boolean canCastle(Board b, int kRow, int kCol, int rCol) {
        Piece rook = b.getPiece(kRow, rCol);
        if (rook == null || rook.getType() != PieceType.ROOK || rook.hasMoved())
            return false;
        int direction = (rCol > kCol) ? 1 : -1;
        for (int c = kCol + direction; c != rCol; c += direction) {
            if (b.getPiece(kRow, c) != null)
                return false;
        }
        return true;
    }

    private static void getSlidingMoves(Board board, int row, int col, Piece piece, List<Move> moves, int[][] dirs) {
        for (int[] d : dirs) {
            for (int i = 1; i < 8; i++) {
                int r = row + d[0] * i;
                int c = col + d[1] * i;
                if (!board.isValidCoordinate(r, c))
                    break;
                Piece target = board.getPiece(r, c);
                if (target == null) {
                    moves.add(new Move(row, col, r, c, piece, null));
                } else {
                    if (target.getColor() != piece.getColor()) {
                        moves.add(new Move(row, col, r, c, piece, target));
                    }
                    break;
                }
            }
        }
    }

    public static boolean isKingInCheck(Board board, PieceColor color) {
        int kRow = -1, kCol = -1;
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                Piece p = board.getPiece(i, j);
                if (p != null && p.getType() == PieceType.KING && p.getColor() == color) {
                    kRow = i;
                    kCol = j;
                    break;
                }
            }
        }
        if (kRow == -1)
            return false;

        PieceColor opponent = (color == PieceColor.WHITE) ? PieceColor.BLACK : PieceColor.WHITE;
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                Piece p = board.getPiece(i, j);
                if (p != null && p.getColor() == opponent) {
                    List<Move> pseudo = getPseudoLegalMoves(board, i, j, p, false, null);
                    for (Move m : pseudo) {
                        if (m.getEndRow() == kRow && m.getEndCol() == kCol)
                            return true;
                    }
                }
            }
        }
        return false;
    }
}
