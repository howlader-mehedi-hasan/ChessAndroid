package com.chess.game;

import java.util.Collections;
import java.util.List;
import java.util.Random;

public class ChessAI {

    private static final int MAX_DEPTH = 3;

    public static Move getBestMove(Board board, PieceColor myColor) {
        // AI Logic
        List<Move> legalMoves = MoveGenerator.getLegalMoves(board, myColor, null);
        Collections.shuffle(legalMoves); // Add randomness

        if (legalMoves.isEmpty())
            return null;

        Move bestMove = null;
        int bestValue = Integer.MIN_VALUE;
        int alpha = Integer.MIN_VALUE;
        int beta = Integer.MAX_VALUE;

        for (Move move : legalMoves) {
            Board tempBoard = new Board(board);
            executeMove(tempBoard, move);
            int value = minimax(tempBoard, MAX_DEPTH - 1, alpha, beta, false, myColor);

            if (value > bestValue) {
                bestValue = value;
                bestMove = move;
            }
            alpha = Math.max(alpha, bestValue);
        }

        return bestMove;
    }

    private static int minimax(Board board, int depth, int alpha, int beta, boolean isMaximizingPlayer,
            PieceColor myColor) {
        if (depth == 0) {
            return evaluateBoard(board, myColor);
        }

        PieceColor currentPlayer = isMaximizingPlayer ? myColor
                : (myColor == PieceColor.WHITE ? PieceColor.BLACK : PieceColor.WHITE);
        List<Move> legalMoves = MoveGenerator.getLegalMoves(board, currentPlayer, null);

        if (legalMoves.isEmpty()) {
            return evaluateBoard(board, myColor);
        }

        if (isMaximizingPlayer) {
            int maxEval = Integer.MIN_VALUE;
            for (Move move : legalMoves) {
                Board tempBoard = new Board(board);
                executeMove(tempBoard, move);
                int eval = minimax(tempBoard, depth - 1, alpha, beta, false, myColor);
                maxEval = Math.max(maxEval, eval);
                alpha = Math.max(alpha, eval);
                if (beta <= alpha)
                    break;
            }
            return maxEval;
        } else {
            int minEval = Integer.MAX_VALUE;
            for (Move move : legalMoves) {
                Board tempBoard = new Board(board);
                executeMove(tempBoard, move);
                int eval = minimax(tempBoard, depth - 1, alpha, beta, true, myColor);
                minEval = Math.min(minEval, eval);
                beta = Math.min(beta, eval);
                if (beta <= alpha)
                    break;
            }
            return minEval;
        }
    }

    private static int evaluateBoard(Board board, PieceColor myColor) {
        int score = 0;
        for (int i = 0; i < 8; i++) {
            for (int j = 0; j < 8; j++) {
                Piece p = board.getPiece(i, j);
                if (p != null) {
                    int value = getPieceValue(p.getType());
                    if (p.getColor() == myColor)
                        score += value;
                    else
                        score -= value;
                }
            }
        }
        return score;
    }

    private static int getPieceValue(PieceType type) {
        switch (type) {
            case PAWN:
                return 10;
            case KNIGHT:
                return 30;
            case BISHOP:
                return 30;
            case ROOK:
                return 50;
            case QUEEN:
                return 90;
            case KING:
                return 900;
            default:
                return 0;
        }
    }

    public static void executeMove(Board board, Move move) {
        Piece piece = board.getPiece(move.getStartRow(), move.getStartCol());
        if (piece == null)
            return;

        board.movePiece(move.getStartRow(), move.getStartCol(), move.getEndRow(), move.getEndCol());

        if (move.isPromotion()) {
            board.setPiece(move.getEndRow(), move.getEndCol(), new Piece(PieceType.QUEEN, piece.getColor()));
        }
    }
}
