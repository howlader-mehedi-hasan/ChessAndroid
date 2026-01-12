package com.chess.game;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.LinearLayout;
import android.widget.TextView;

public class ProfileActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        UserProfile profile = new UserProfile(this);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setBackgroundColor(0xFF222222);

        TextView title = new TextView(this);
        title.setText("Player Profile");
        title.setTextSize(40);
        title.setTextColor(0xFFFFFFFF);
        title.setPadding(0, 0, 0, 50);
        layout.addView(title);

        TextView stats = new TextView(this);
        stats.setTextSize(25);
        stats.setTextColor(0xFFCCCCCC);
        stats.setGravity(Gravity.CENTER);

        String statsText = String.format("Wins: %d\nLosses: %d\nDraws: %d\n\nWin Rate: %.1f%%",
                profile.getWins(),
                profile.getLosses(),
                profile.getDraws(),
                calculateWinRate(profile));

        stats.setText(statsText);
        layout.addView(stats);

        setContentView(layout);
    }

    private float calculateWinRate(UserProfile profile) {
        int total = profile.getWins() + profile.getLosses() + profile.getDraws();
        if (total == 0)
            return 0f;
        return (float) profile.getWins() / total * 100f;
    }
}
