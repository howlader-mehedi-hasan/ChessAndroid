package com.chess.game;

public class Move {
    private final int startRow;
    private final int startCol;
    private final int endRow;
    private final int endCol;
    private final Piece movedPiece;
    private final Piece capturedPiece; // Null if no capture
    private boolean isCastlingMove = false;
    private boolean isEnPassant = false;
    private boolean isPromotion = false;
    private PieceType promotionPieceType = null;

    public Move(int startRow, int startCol, int endRow, int endCol, Piece movedPiece, Piece capturedPiece) {
        this.startRow = startRow;
        this.startCol = startCol;
        this.endRow = endRow;
        this.endCol = endCol;
        this.movedPiece = movedPiece;
        this.capturedPiece = capturedPiece;
    }

    public int getStartRow() { return startRow; }
    public int getStartCol() { return startCol; }
    public int getEndRow() { return endRow; }
    public int getEndCol() { return endCol; }
    public Piece getMovedPiece() { return movedPiece; }
    public Piece getCapturedPiece() { return capturedPiece; }

    public boolean isCastlingMove() { return isCastlingMove; }
    public void setCastlingMove(boolean castlingMove) { isCastlingMove = castlingMove; }

    public boolean isEnPassant() { return isEnPassant; }
    public void setEnPassant(boolean enPassant) { isEnPassant = enPassant; }

    public boolean isPromotion() { return isPromotion; }
    public void setPromotion(boolean promotion) { isPromotion = promotion; }
    
    public PieceType getPromotionPieceType() { return promotionPieceType; }
    public void setPromotionPieceType(PieceType type) { this.promotionPieceType = type; }
}
