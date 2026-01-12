package com.chess.game;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

public class Board {
    private Piece[][] grid;
    public static final int SIZE = 8; // Public constant for board size

    public Board() {
        grid = new Piece[SIZE][SIZE];
        setupBoard();
    }

    // Copy constructor
    public Board(Board other) {
        grid = new Piece[SIZE][SIZE];
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                if (other.grid[i][j] != null) {
                    this.grid[i][j] = other.grid[i][j].copy();
                }
            }
        }
    }

    public void setupBoard() {
        setupStandard();
    }

    public void setupStandard() {
        clear();
        // Pawns
        for (int i = 0; i < SIZE; i++) {
            grid[1][i] = new Piece(PieceType.PAWN, PieceColor.BLACK);
            grid[6][i] = new Piece(PieceType.PAWN, PieceColor.WHITE);
        }

        // Rooks
        grid[0][0] = new Piece(PieceType.ROOK, PieceColor.BLACK);
        grid[0][7] = new Piece(PieceType.ROOK, PieceColor.BLACK);
        grid[7][0] = new Piece(PieceType.ROOK, PieceColor.WHITE);
        grid[7][7] = new Piece(PieceType.ROOK, PieceColor.WHITE);

        // Knights
        grid[0][1] = new Piece(PieceType.KNIGHT, PieceColor.BLACK);
        grid[0][6] = new Piece(PieceType.KNIGHT, PieceColor.BLACK);
        grid[7][1] = new Piece(PieceType.KNIGHT, PieceColor.WHITE);
        grid[7][6] = new Piece(PieceType.KNIGHT, PieceColor.WHITE);

        // Bishops
        grid[0][2] = new Piece(PieceType.BISHOP, PieceColor.BLACK);
        grid[0][5] = new Piece(PieceType.BISHOP, PieceColor.BLACK);
        grid[7][2] = new Piece(PieceType.BISHOP, PieceColor.WHITE);
        grid[7][5] = new Piece(PieceType.BISHOP, PieceColor.WHITE);

        // Queens
        grid[0][3] = new Piece(PieceType.QUEEN, PieceColor.BLACK);
        grid[7][3] = new Piece(PieceType.QUEEN, PieceColor.WHITE);

        // Kings
        grid[0][4] = new Piece(PieceType.KING, PieceColor.BLACK);
        grid[7][4] = new Piece(PieceType.KING, PieceColor.WHITE);
    }

    public void setupChess960() {
        clear();
        // Pawns
        for (int i = 0; i < SIZE; i++) {
            grid[1][i] = new Piece(PieceType.PAWN, PieceColor.BLACK);
            grid[6][i] = new Piece(PieceType.PAWN, PieceColor.WHITE);
        }

        // Generate random back rank
        PieceType[] backRank = generate960Row();

        for (int i = 0; i < SIZE; i++) {
            grid[0][i] = new Piece(backRank[i], PieceColor.BLACK);
            grid[7][i] = new Piece(backRank[i], PieceColor.WHITE);
        }
    }

    private void clear() {
        for (int i = 0; i < SIZE; i++) {
            for (int j = 0; j < SIZE; j++) {
                grid[i][j] = null;
            }
        }
    }

    private PieceType[] generate960Row() {
        PieceType[] row = new PieceType[8];
        List<Integer> empty = new ArrayList<>();
        for (int i = 0; i < 8; i++)
            empty.add(i);

        Random rand = new Random();

        // 1. Bishops on opposite colors
        int b1 = rand.nextInt(4) * 2; // 0, 2, 4, 6
        int b2 = rand.nextInt(4) * 2 + 1; // 1, 3, 5, 7
        row[b1] = PieceType.BISHOP;
        row[b2] = PieceType.BISHOP;
        empty.remove(Integer.valueOf(b1));
        empty.remove(Integer.valueOf(b2));

        // 2. Queen
        int q = empty.remove(rand.nextInt(empty.size()));
        row[q] = PieceType.QUEEN;

        // 3. Knights
        int n1 = empty.remove(rand.nextInt(empty.size()));
        row[n1] = PieceType.KNIGHT;
        int n2 = empty.remove(rand.nextInt(empty.size()));
        row[n2] = PieceType.KNIGHT;

        // 4. Rooks and King (King between Rooks)
        // Remaining 3 sorted indices
        Collections.sort(empty);
        row[empty.get(0)] = PieceType.ROOK;
        row[empty.get(1)] = PieceType.KING;
        row[empty.get(2)] = PieceType.ROOK;

        return row;
    }

    public Piece getPiece(int row, int col) {
        if (!isValidCoordinate(row, col))
            return null;
        return grid[row][col];
    }

    public void setPiece(int row, int col, Piece piece) {
        if (isValidCoordinate(row, col)) {
            grid[row][col] = piece;
        }
    }

    public boolean isValidCoordinate(int row, int col) {
        return row >= 0 && row < SIZE && col >= 0 && col < SIZE;
    }

    public void movePiece(int startRow, int startCol, int endRow, int endCol) {
        Piece piece = getPiece(startRow, startCol);
        grid[endRow][endCol] = piece;
        grid[startRow][startCol] = null;
    }
}
