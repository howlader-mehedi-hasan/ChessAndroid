package com.chess.game;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.AttributeSet;
import android.view.MotionEvent;
import android.view.View;
import java.util.List;

public class ChessBoardView extends View {
    private ChessGame game;
    private final Paint lightSquarePaint = new Paint();
    private final Paint darkSquarePaint = new Paint();
    private final Paint highlightPaint = new Paint();
    private final Paint textPaint = new Paint();
    private int tileSize;
    private int selectedRow = -1;
    private int selectedCol = -1;
    private List<Move> possibleMoves = null;

    // Customization
    private int lightColor = Color.parseColor("#EEEED2");
    private int darkColor = Color.parseColor("#769656");
    private int highlightColor = Color.parseColor("#BB3333");

    public ChessBoardView(Context context) {
        super(context);
        init();
    }

    public ChessBoardView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        textPaint.setColor(Color.BLACK);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setAntiAlias(true);
        updateColors();
    }

    public void updateColors() {
        lightColor = GameSettings.getInstance().getLightSquareColor();
        darkColor = GameSettings.getInstance().getDarkSquareColor();
        lightSquarePaint.setColor(lightColor);
        darkSquarePaint.setColor(darkColor);
        highlightPaint.setColor(highlightColor);
        highlightPaint.setAlpha(128);
        invalidate();
    }

    public void setGame(ChessGame game) {
        this.game = game;
        invalidate();
    }

    public void setBoardColors(int light, int dark) {
        this.lightColor = light;
        this.darkColor = dark;
        lightSquarePaint.setColor(light);
        darkSquarePaint.setColor(dark);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        super.onMeasure(widthMeasureSpec, widthMeasureSpec); // Make it square
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (game == null)
            return;

        tileSize = getWidth() / 8;
        textPaint.setTextSize(tileSize * 0.8f);

        drawBoard(canvas);
        drawHighlights(canvas);
        drawPieces(canvas);
        if (GameSettings.getInstance().isShowCoordinates()) {
            drawCoordinates(canvas);
        }
    }

    private void drawBoard(Canvas canvas) {
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                int x = col * tileSize;
                int y = row * tileSize;
                if ((row + col) % 2 == 0) {
                    canvas.drawRect(x, y, x + tileSize, y + tileSize, lightSquarePaint);
                } else {
                    canvas.drawRect(x, y, x + tileSize, y + tileSize, darkSquarePaint);
                }
            }
        }
    }

    private boolean isFlipped = false;

    public void setFlipped(boolean flipped) {
        this.isFlipped = flipped;
        invalidate();
    }

    @Override
    public boolean onTouchEvent(MotionEvent event) {
        if (!interactable)
            return true; // Consume event but do nothing
        if (event.getAction() == MotionEvent.ACTION_DOWN) {
            int visualCol = (int) (event.getX() / tileSize);
            int visualRow = (int) (event.getY() / tileSize);

            // Transform to logical coordinates
            int col = isFlipped ? 7 - visualCol : visualCol;
            int row = isFlipped ? 7 - visualRow : visualRow;

            if (selectedRow == -1) {
                // Select piece
                if (row >= 0 && row < 8 && col >= 0 && col < 8) {
                    Piece p = game.getBoard().getPiece(row, col);
                    if (p != null && p.getColor() == game.getCurrentTurn()) {
                        selectedRow = row;
                        selectedCol = col;
                        possibleMoves = game.getLegalMoves(row, col);
                        invalidate();
                    }
                }
            } else {
                // Try to move
                Move move = new Move(selectedRow, selectedCol, row, col, null, null);
                if (game.makeMove(move)) {
                    selectedRow = -1;
                    selectedCol = -1;
                    possibleMoves = null;
                    if (GameSettings.getInstance().isHapticsEnabled()) {
                        performHapticFeedback(android.view.HapticFeedbackConstants.VIRTUAL_KEY);
                    }
                } else {
                    // Reselect if clicking another own piece
                    Piece p = game.getBoard().getPiece(row, col);
                    if (p != null && p.getColor() == game.getCurrentTurn()) {
                        selectedRow = row;
                        selectedCol = col;
                        possibleMoves = game.getLegalMoves(row, col);
                    } else {
                        selectedRow = -1;
                        selectedCol = -1;
                        possibleMoves = null;
                    }
                }
                invalidate();
            }
            return true;
        }
        return super.onTouchEvent(event);
    }

    private void drawHighlights(Canvas canvas) {
        if (selectedRow != -1 && selectedCol != -1) {
            // Highlight selected square
            int visualCol = isFlipped ? 7 - selectedCol : selectedCol;
            int visualRow = isFlipped ? 7 - selectedRow : selectedRow;

            int x = visualCol * tileSize;
            int y = visualRow * tileSize;
            canvas.drawRect(x, y, x + tileSize, y + tileSize, highlightPaint);

            // Highlight moves
            if (possibleMoves != null) {
                Paint movePaint = new Paint();
                movePaint.setColor(Color.parseColor("#00FF00"));
                movePaint.setAlpha(128);
                for (Move m : possibleMoves) {
                    int mc = isFlipped ? 7 - m.getEndCol() : m.getEndCol();
                    int mr = isFlipped ? 7 - m.getEndRow() : m.getEndRow();

                    int mx = mc * tileSize;
                    int my = mr * tileSize;
                    canvas.drawCircle(mx + tileSize / 2f, my + tileSize / 2f, tileSize / 6f, movePaint);
                }
            }
        }
    }

    private void drawPieces(Canvas canvas) {
        if (GameSettings.getInstance().isBlindfoldMode())
            return;

        Board board = game.getBoard();
        for (int row = 0; row < 8; row++) {
            for (int col = 0; col < 8; col++) {
                Piece piece = board.getPiece(row, col);
                if (piece != null) {
                    String symbol = getPieceSymbol(piece);
                    if (piece.getColor() == PieceColor.WHITE) {
                        textPaint.setColor(Color.WHITE);
                        // Add stroke for better visibility
                        textPaint.setShadowLayer(4, 0, 0, Color.BLACK);
                    } else {
                        textPaint.setColor(Color.BLACK);
                        textPaint.setShadowLayer(0, 0, 0, 0);
                    }

                    int visualCol = isFlipped ? 7 - col : col;
                    int visualRow = isFlipped ? 7 - row : row;

                    // Centering text vertically is tricky, using ascent/descent
                    float x = visualCol * tileSize + tileSize / 2f;
                    float y = visualRow * tileSize + tileSize / 2f - (textPaint.descent() + textPaint.ascent()) / 2f;
                    canvas.drawText(symbol, x, y, textPaint);
                }
            }
        }
    }

    private void drawCoordinates(Canvas canvas) {
        Paint coordPaint = new Paint();
        coordPaint.setTextSize(tileSize * 0.25f);
        coordPaint.setAntiAlias(true);

        // Draw Files (a-h) at the bottom
        for (int col = 0; col < 8; col++) {
            char fileChar = (char) ('a' + col);
            if (isFlipped) {
                fileChar = (char) ('h' - col);
            }
            String val = String.valueOf(fileChar);
            float x = col * tileSize + tileSize - (coordPaint.measureText(val) + 5);
            float y = 8 * tileSize - 5;

            // Determines background color at this position to pick contrast text color
            // Visual Row 7 (Bottom). Visual Col `col`.
            // Parity: (7 + col) % 2
            boolean isLightSquare = (7 + col) % 2 == 0;

            coordPaint.setColor(isLightSquare ? darkColor : lightColor);
            canvas.drawText(val, x, y, coordPaint);
        }

        // Draw Ranks (1-8) at the left
        for (int row = 0; row < 8; row++) {
            String val = String.valueOf(isFlipped ? row + 1 : 8 - row);
            float x = 5;
            float y = row * tileSize + (coordPaint.getTextSize());

            // Visual Col 0 (Left). Visual Row `row`.
            // Parity: (row + 0) % 2
            boolean isLightSquare = row % 2 == 0;

            coordPaint.setColor(isLightSquare ? darkColor : lightColor);
            canvas.drawText(val, x, y, coordPaint);
        }
    }

    private String getPieceSymbol(Piece piece) {
        String style = GameSettings.getInstance().getPieceStyle();
        if ("Letters".equals(style)) {
            switch (piece.getType()) {
                case KING:
                    return "K";
                case QUEEN:
                    return "Q";
                case ROOK:
                    return "R";
                case BISHOP:
                    return "B";
                case KNIGHT:
                    return "N";
                case PAWN:
                    return "P";
                default:
                    return "?";
            }
        }

        switch (piece.getType()) {
            case KING:
                return "♚";
            case QUEEN:
                return "♛";
            case ROOK:
                return "♜";
            case BISHOP:
                return "♝";
            case KNIGHT:
                return "♞";
            case PAWN:
                return "♟";
            default:
                return "?";
        }
    }

    private boolean interactable = true;

    public void setInteractable(boolean interactable) {
        this.interactable = interactable;
    }
}
