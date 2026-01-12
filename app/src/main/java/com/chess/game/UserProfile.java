package com.chess.game;

import android.content.Context;
import android.content.SharedPreferences;

public class UserProfile {
    private static final String PREF_NAME = "chess_user_profile";
    private static final String KEY_WINS = "stats_wins";
    private static final String KEY_LOSSES = "stats_losses";
    private static final String KEY_DRAWS = "stats_draws";

    private SharedPreferences prefs;

    public UserProfile(Context context) {
        prefs = context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE);
    }

    public void addWin() {
        prefs.edit().putInt(KEY_WINS, getWins() + 1).apply();
    }

    public void addLoss() {
        prefs.edit().putInt(KEY_LOSSES, getLosses() + 1).apply();
    }

    public void addDraw() {
        prefs.edit().putInt(KEY_DRAWS, getDraws() + 1).apply();
    }

    public int getWins() {
        return prefs.getInt(KEY_WINS, 0);
    }

    public int getLosses() {
        return prefs.getInt(KEY_LOSSES, 0);
    }

    public int getDraws() {
        return prefs.getInt(KEY_DRAWS, 0);
    }

    public void resetStats() {
        prefs.edit().clear().apply();
    }
}
