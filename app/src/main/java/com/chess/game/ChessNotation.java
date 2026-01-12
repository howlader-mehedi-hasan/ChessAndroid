package com.chess.game;

import java.util.List;

public class ChessNotation {

    public static String getMoveNotation(Board board, Move move) {
        if (move.isCastlingMove()) {
            return (move.getEndCol() > move.getStartCol()) ? "O-O" : "O-O-O";
        }

        Piece piece = board.getPiece(move.getStartRow(), move.getStartCol());
        StringBuilder sb = new StringBuilder();

        // Piece type (except Pawn)
        if (piece.getType() != PieceType.PAWN) {
            sb.append(getPieceChar(piece.getType()));

            // Disambiguation
            if (isAmbiguous(board, move, piece)) {
                sb.append(getDisambiguation(board, move, piece));
            }
        }

        // Capture
        if (board.getPiece(move.getEndRow(), move.getEndCol()) != null || move.isEnPassant()) {
            if (piece.getType() == PieceType.PAWN) {
                sb.append(getFileChar(move.getStartCol()));
            }
            sb.append("x");
        }

        // Destination
        sb.append(getFileChar(move.getEndCol()));
        sb.append(getRankChar(move.getEndRow()));

        // Promotion
        if (move.isPromotion()) {
            sb.append("=Q"); // Auto-queen for now
        }

        return sb.toString();
    }

    // Call this AFTER the move is executed to check for check/mate
    public static String addCheckOrMateSymbol(String notation, Board board, PieceColor turn) {
        boolean inCheck = MoveGenerator.isKingInCheck(board, turn);
        if (inCheck) {
            List<Move> legalMoves = MoveGenerator.getLegalMoves(board, turn, null); // Last move null is rough here but
                                                                                    // okay for checkmate detection
                                                                                    // usually
            if (legalMoves.isEmpty()) {
                return notation + "#";
            } else {
                return notation + "+";
            }
        }
        return notation;
    }

    private static char getPieceChar(PieceType type) {
        switch (type) {
            case KING:
                return 'K';
            case QUEEN:
                return 'Q';
            case ROOK:
                return 'R';
            case BISHOP:
                return 'B';
            case KNIGHT:
                return 'N';
            default:
                return ' ';
        }
    }

    private static char getFileChar(int col) {
        return (char) ('a' + col);
    }

    private static char getRankChar(int row) {
        return (char) ('0' + (8 - row)); // 0 -> 8, 7 -> 1
    }

    private static boolean isAmbiguous(Board board, Move move, Piece piece) {
        // Find other pieces of same type and color that can move to same destination
        List<Move> allMoves = MoveGenerator.getLegalMoves(board, piece.getColor(), null);
        for (Move m : allMoves) {
            if (m.getStartRow() == move.getStartRow() && m.getStartCol() == move.getStartCol())
                continue; // Same piece

            if (m.getEndRow() == move.getEndRow() && m.getEndCol() == move.getEndCol()) {
                Piece other = board.getPiece(m.getStartRow(), m.getStartCol());
                if (other != null && other.getType() == piece.getType()) {
                    return true;
                }
            }
        }
        return false;
    }

    private static String getDisambiguation(Board board, Move move, Piece piece) {
        // Try file first
        boolean fileUnique = true;
        boolean rankUnique = true;

        List<Move> allMoves = MoveGenerator.getLegalMoves(board, piece.getColor(), null);
        for (Move m : allMoves) {
            if (m.getStartRow() == move.getStartRow() && m.getStartCol() == move.getStartCol())
                continue;

            if (m.getEndRow() == move.getEndRow() && m.getEndCol() == move.getEndCol()) {
                Piece other = board.getPiece(m.getStartRow(), m.getStartCol());
                if (other != null && other.getType() == piece.getType()) {
                    if (m.getStartCol() == move.getStartCol())
                        fileUnique = false;
                    if (m.getStartRow() == move.getStartRow())
                        rankUnique = false;
                }
            }
        }

        if (fileUnique)
            return String.valueOf(getFileChar(move.getStartCol()));
        if (rankUnique)
            return String.valueOf(getRankChar(move.getStartRow()));
        return getFileChar(move.getStartCol()) + "" + getRankChar(move.getStartRow());
    }
}
