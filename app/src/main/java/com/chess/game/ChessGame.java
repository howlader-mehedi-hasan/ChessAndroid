package com.chess.game;

import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;

import java.util.ArrayList;
import java.util.List;

public class ChessGame {
    private Board board;
    private PieceColor currentTurn;
    private List<Move> moveHistory;
    private boolean isGameOver;
    private String gameStatus;
    private GameOptions options;
    private List<String> pgnHistory;

    // Timers
    private long whiteTimeLeft;
    private long blackTimeLeft;
    private CountDownTimer timer;
    private boolean isTimerRunning;

    public interface GameListener {
        void onGameStateChanged();

        void onTimerUpdate(long whiteTime, long blackTime);

        void onMoveMade(String moveNotation, Move move);
    }

    private GameListener listener;

    public ChessGame() {
        // Default options
        this.options = new GameOptions(GameOptions.GameMode.PASS_AND_PLAY, GameOptions.TimeControl.UNLIMITED, 1);
        resetGame();
    }

    public void setOptions(GameOptions options) {
        this.options = options;
        resetGame();
    }

    public void setListener(GameListener listener) {
        this.listener = listener;
    }

    public GameOptions getOptions() {
        return options;
    }

    public void resetGame() {
        board = new Board();
        if (options.getVariant() == GameOptions.Variant.CHESS_960) {
            board.setupChess960();
        } else {
            board.setupStandard();
        }
        currentTurn = PieceColor.WHITE;
        moveHistory = new ArrayList<>();
        pgnHistory = new ArrayList<>();
        isGameOver = false;
        gameStatus = "White's Turn";

        // Reset Timers
        if (options.getTimeControl() != GameOptions.TimeControl.UNLIMITED) {
            whiteTimeLeft = options.getTimeControl().getDurationMs();
            blackTimeLeft = options.getTimeControl().getDurationMs();
        } else {
            whiteTimeLeft = -1;
            blackTimeLeft = -1;
        }

        startTurnTimer();
        notifyListener();
    }

    private void startTurnTimer() {
        if (options.getTimeControl() == GameOptions.TimeControl.UNLIMITED || isGameOver)
            return;

        if (timer != null)
            timer.cancel();

        long timeToUse = (currentTurn == PieceColor.WHITE) ? whiteTimeLeft : blackTimeLeft;

        timer = new CountDownTimer(timeToUse, 100) {
            @Override
            public void onTick(long millisUntilFinished) {
                if (currentTurn == PieceColor.WHITE)
                    whiteTimeLeft = millisUntilFinished;
                else
                    blackTimeLeft = millisUntilFinished;

                if (listener != null)
                    listener.onTimerUpdate(whiteTimeLeft, blackTimeLeft);
            }

            @Override
            public void onFinish() {
                isGameOver = true;
                gameStatus = (currentTurn == PieceColor.WHITE) ? "Black Wins (Time)" : "White Wins (Time)";
                if (listener != null) {
                    listener.onTimerUpdate(
                            currentTurn == PieceColor.WHITE ? 0 : whiteTimeLeft,
                            currentTurn == PieceColor.BLACK ? 0 : blackTimeLeft);
                    listener.onGameStateChanged();
                }
            }
        };
        timer.start();
        isTimerRunning = true;
    }

    private void stopTimer() {
        if (timer != null)
            timer.cancel();
        isTimerRunning = false;
    }

    public Board getBoard() {
        return board;
    }

    public PieceColor getCurrentTurn() {
        return currentTurn;
    }

    public String getGameStatus() {
        return gameStatus;
    }

    public boolean isGameOver() {
        return isGameOver;
    }

    public synchronized boolean makeMove(Move move) {
        if (isGameOver)
            return false;

        // Validation with MoveGenerator
        Move lastMove = moveHistory.isEmpty() ? null : moveHistory.get(moveHistory.size() - 1);
        List<Move> legalMoves = MoveGenerator.getLegalMoves(board, currentTurn, lastMove);

        boolean isLegal = false;
        Move actualMove = null;
        for (Move m : legalMoves) {
            // FIX: Check BOTH start and end to avoid ambiguity
            if (m.getStartRow() == move.getStartRow() && m.getStartCol() == move.getStartCol() &&
                    m.getEndRow() == move.getEndRow() && m.getEndCol() == move.getEndCol()) {
                isLegal = true;
                actualMove = m;
                break;
            }
        }

        if (!isLegal)
            return false;

        // Generate PGN string BEFORE execution (while board state is pre-move)
        String notation = ChessNotation.getMoveNotation(board, actualMove);

        // Execute logic
        executeMove(board, actualMove);
        moveHistory.add(actualMove);

        // Add Check/Mate symbol AFTER execution
        notation = ChessNotation.addCheckOrMateSymbol(notation, board,
                currentTurn == PieceColor.WHITE ? PieceColor.BLACK : PieceColor.WHITE);
        pgnHistory.add(notation);

        // Promotion
        if (actualMove.isPromotion()) {
            Piece queen = new Piece(PieceType.QUEEN, currentTurn);
            queen.setHasMoved(true);
            board.setPiece(actualMove.getEndRow(), actualMove.getEndCol(), queen);
        }

        // Switch turn
        currentTurn = (currentTurn == PieceColor.WHITE) ? PieceColor.BLACK : PieceColor.WHITE;

        // Switch Timer - reset only if using PER_MOVE, but we are using per GAME.
        // So just switch active timer.
        startTurnTimer();

        // Check game state
        updateGameState();

        if (listener != null) {
            listener.onMoveMade(notation, actualMove);
            listener.onGameStateChanged();
        }

        // Trigger AI if needed
        if (!isGameOver && options.getMode() == GameOptions.GameMode.PLAYER_VS_AI && currentTurn == PieceColor.BLACK) {
            triggerAIMove();
        }

        return true;
    }

    public synchronized void undo() {
        if (moveHistory.isEmpty())
            return;

        // Remove last move
        moveHistory.remove(moveHistory.size() - 1);

        // If vs AI, remove another move (player's move) so it's player's turn again
        if (options.getMode() == GameOptions.GameMode.PLAYER_VS_AI && !moveHistory.isEmpty()) {
            moveHistory.remove(moveHistory.size() - 1);
        }

        // Rebuild state
        board = new Board();
        if (options.getVariant() == GameOptions.Variant.CHESS_960) {
            board.setupChess960();
        } else {
            board.setupStandard();
        }

        currentTurn = PieceColor.WHITE;
        isGameOver = false;
        gameStatus = "White's Turn";
        pgnHistory.clear();

        // Replay
        for (Move m : moveHistory) {
            // Generate PGN
            String notation = ChessNotation.getMoveNotation(board, m);

            executeMove(board, m);

            // Promotion check during replay
            if (m.isPromotion()) {
                Piece queen = new Piece(PieceType.QUEEN, currentTurn);
                queen.setHasMoved(true);
                board.setPiece(m.getEndRow(), m.getEndCol(), queen);
            }

            // Check notation
            notation = ChessNotation.addCheckOrMateSymbol(notation, board,
                    currentTurn == PieceColor.WHITE ? PieceColor.BLACK : PieceColor.WHITE);
            pgnHistory.add(notation);

            currentTurn = (currentTurn == PieceColor.WHITE) ? PieceColor.BLACK : PieceColor.WHITE;
        }

        startTurnTimer();
        updateGameState();

        // Notify listener of full state reset (maybe we need interface update for full
        // history,
        // but for now onGameStateChanged should trigger UI refresh if UI pulls history
        // from game)
        if (listener != null)
            listener.onGameStateChanged();
    }

    public List<String> getPgnHistory() {
        return pgnHistory;
    }

    private void triggerAIMove() {
        new Thread(() -> {
            // Small delay for realism
            try {
                Thread.sleep(500);
            } catch (InterruptedException e) {
            }

            Move bestMove = ChessAI.getBestMove(board, PieceColor.BLACK);
            if (bestMove != null) {
                new Handler(Looper.getMainLooper()).post(() -> makeMove(bestMove));
            } else {
                // AI has no moves? Should be handled by updateGameState (checkmate/stalemate)
            }
        }).start();
    }

    private void executeMove(Board board, Move move) {
        Piece piece = board.getPiece(move.getStartRow(), move.getStartCol());
        piece.setHasMoved(true);

        // Standard move
        board.movePiece(move.getStartRow(), move.getStartCol(), move.getEndRow(), move.getEndCol());

        // Castling
        if (move.isCastlingMove()) {
            if (move.getEndCol() > move.getStartCol()) { // Kingside
                Piece rook = board.getPiece(move.getStartRow(), 7);
                board.movePiece(move.getStartRow(), 7, move.getStartRow(), 5);
                rook.setHasMoved(true);
            } else { // Queenside
                Piece rook = board.getPiece(move.getStartRow(), 0);
                board.movePiece(move.getStartRow(), 0, move.getStartRow(), 3);
                rook.setHasMoved(true);
            }
        }

        // En Passant
        if (move.isEnPassant()) {
            int captureRow = (piece.getColor() == PieceColor.WHITE) ? move.getEndRow() + 1 : move.getEndRow() - 1;
            board.setPiece(captureRow, move.getEndCol(), null);
        }
    }

    // Helper just for Legal Moves highlighting in UI
    public List<Move> getLegalMoves(int row, int col) {
        if (isGameOver)
            return new ArrayList<>();
        // Current turn check done in UI or here? UI calls this to highlight.
        // We should only return moves for the piece if it's that piece's color AND turn
        Piece p = board.getPiece(row, col);
        if (p == null || p.getColor() != currentTurn)
            return new ArrayList<>();

        // But for UI "Show me where I can go", we need the move list.
        // We use full generator but filter for start pos
        Move lastMove = moveHistory.isEmpty() ? null : moveHistory.get(moveHistory.size() - 1);
        List<Move> allMoves = MoveGenerator.getLegalMoves(board, currentTurn, lastMove);
        List<Move> filtered = new ArrayList<>();
        for (Move m : allMoves) {
            if (m.getStartRow() == row && m.getStartCol() == col) {
                filtered.add(m);
            }
        }
        return filtered;
    }

    private void updateGameState() {
        Move lastMove = moveHistory.isEmpty() ? null : moveHistory.get(moveHistory.size() - 1);
        boolean inCheck = MoveGenerator.isKingInCheck(board, currentTurn);

        List<Move> legalMoves = MoveGenerator.getLegalMoves(board, currentTurn, lastMove);
        boolean hasLegalMoves = !legalMoves.isEmpty();

        if (!hasLegalMoves) {
            stopTimer();
            isGameOver = true;
            if (inCheck)
                gameStatus = (currentTurn == PieceColor.WHITE) ? "Black Wins!" : "White Wins!";
            else
                gameStatus = "Stalemate";
        } else {
            gameStatus = (currentTurn == PieceColor.WHITE) ? "White's Turn" : "Black's Turn";
            if (inCheck)
                gameStatus += " (Check)";
        }
    }

    private void notifyListener() {
        if (listener != null)
            listener.onGameStateChanged();
    }
}
