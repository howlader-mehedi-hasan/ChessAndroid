package com.chess.game;

import java.util.HashMap;
import java.util.Map;

public class GameSettings {
    private static GameSettings instance;
    private String theme = "Green"; // Green, Blue, Brown
    private String pieceStyle = "Standard"; // Standard, Letters
    private boolean blindfoldMode = false;
    private boolean showCoordinates = false;
    private boolean hapticsEnabled = false;

    private GameSettings() {
    }

    public static synchronized GameSettings getInstance() {
        if (instance == null) {
            instance = new GameSettings();
        }
        return instance;
    }

    public void setTheme(String theme) {
        this.theme = theme;
    }

    public String getTheme() {
        return theme;
    }

    public void setPieceStyle(String style) {
        this.pieceStyle = style;
    }

    public String getPieceStyle() {
        return pieceStyle;
    }

    public void setBlindfoldMode(boolean enabled) {
        this.blindfoldMode = enabled;
    }

    public boolean isBlindfoldMode() {
        return blindfoldMode;
    }

    public void setShowCoordinates(boolean enabled) {
        this.showCoordinates = enabled;
    }

    public boolean isShowCoordinates() {
        return showCoordinates;
    }

    public void setHapticsEnabled(boolean enabled) {
        this.hapticsEnabled = enabled;
    }

    public boolean isHapticsEnabled() {
        return hapticsEnabled;
    }

    public int getLightSquareColor() {
        switch (theme) {
            case "Blue":
                return 0xFFDEE3E6;
            case "Brown":
                return 0xFFF0D9B5;
            default:
                return 0xFFEEEED2; // Green/Classic
        }
    }

    public int getDarkSquareColor() {
        switch (theme) {
            case "Blue":
                return 0xFF8CA2AD;
            case "Brown":
                return 0xFFB58863;
            default:
                return 0xFF769656; // Green/Classic
        }
    }
}
