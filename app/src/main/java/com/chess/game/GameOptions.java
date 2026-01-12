package com.chess.game;

import java.io.Serializable;

public class GameOptions implements Serializable {
    public enum GameMode {
        PASS_AND_PLAY,
        PLAYER_VS_AI,
        PVP_BLUETOOTH
    }

    public enum TimeControl {
        BULLET_1(1 * 60 * 1000),
        BLITZ_5(5 * 60 * 1000),
        RAPID_10(10 * 60 * 1000),
        RAPID_30(30 * 60 * 1000),
        UNLIMITED(-1);

        private final long durationMs;

        TimeControl(long durationMs) {
            this.durationMs = durationMs;
        }

        public long getDurationMs() {
            return durationMs;
        }
    }

    public enum Variant {
        STANDARD,
        CHESS_960
    }

    private GameMode mode;
    private TimeControl timeControl;
    private Variant variant;
    private int aiDifficulty; // 1-10

    public GameOptions(GameMode mode, TimeControl timeControl, Variant variant, int aiDifficulty) {
        this.mode = mode;
        this.timeControl = timeControl;
        this.variant = variant;
        this.aiDifficulty = aiDifficulty;
    }

    // Constructor overload for backward compatibility
    public GameOptions(GameMode mode, TimeControl timeControl, int aiDifficulty) {
        this(mode, timeControl, Variant.STANDARD, aiDifficulty);
    }

    public GameMode getMode() {
        return mode;
    }

    public TimeControl getTimeControl() {
        return timeControl;
    }

    public Variant getVariant() {
        return variant;
    }

    public int getAiDifficulty() {
        return aiDifficulty;
    }
}
