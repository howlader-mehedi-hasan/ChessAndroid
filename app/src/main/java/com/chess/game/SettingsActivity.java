package com.chess.game;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class SettingsActivity extends Activity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setBackgroundColor(0xFF222222);

        TextView title = new TextView(this);
        title.setText("Board Theme");
        title.setTextSize(30);
        title.setTextColor(0xFFFFFFFF);
        title.setPadding(0, 0, 0, 50);
        layout.addView(title);

        layout.addView(createThemeButton("Green (Classic)"));
        layout.addView(createThemeButton("Blue (Ice)"));
        layout.addView(createThemeButton("Brown (Wood)"));

        TextView pieceTitle = new TextView(this);
        pieceTitle.setText("Piece Style");
        pieceTitle.setTextSize(30);
        pieceTitle.setTextColor(0xFFFFFFFF);
        pieceTitle.setPadding(0, 50, 0, 50);
        layout.addView(pieceTitle);

        layout.addView(createStyleButton("Standard (Icons)"));
        layout.addView(createStyleButton("Letters (Text)"));
        
        TextView gameplayTitle = new TextView(this);
        gameplayTitle.setText("Gameplay");
        gameplayTitle.setTextSize(30);
        gameplayTitle.setTextColor(0xFFFFFFFF);
        gameplayTitle.setPadding(0, 50, 0, 50);
        layout.addView(gameplayTitle);

        layout.addView(createToggleButton("Blindfold Mode", 
            GameSettings.getInstance().isBlindfoldMode(), 
            val -> GameSettings.getInstance().setBlindfoldMode(val)));

        layout.addView(createToggleButton("Show Coordinates", 
            GameSettings.getInstance().isShowCoordinates(), 
            val -> GameSettings.getInstance().setShowCoordinates(val)));

        layout.addView(createToggleButton("Haptics", 
            GameSettings.getInstance().isHapticsEnabled(), 
            val -> GameSettings.getInstance().setHapticsEnabled(val)));

        setContentView(layout);
    }
    
    private Button createToggleButton(String text, boolean initialValue, BooleanConsumer setter) {
        Button btn = new Button(this);
        btn.setText(text + ": " + (initialValue ? "ON" : "OFF"));
        btn.setTextSize(18);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(600, 150);
        params.setMargins(0, 20, 0, 20);
        btn.setLayoutParams(params);
        
        btn.setOnClickListener(v -> {
            boolean currentState = btn.getText().toString().endsWith("ON");
            boolean newState = !currentState;
            setter.accept(newState);
            btn.setText(text + ": " + (newState ? "ON" : "OFF"));
        });
        
        return btn;
    }

    interface BooleanConsumer {
        void accept(boolean value);
    }

    private Button createStyleButton(String text) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextSize(18);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(500, 150);
        params.setMargins(0, 20, 0, 20);
        btn.setLayoutParams(params);
        
        btn.setOnClickListener(v -> {
            String style = text.split(" ")[0];
            GameSettings.getInstance().setPieceStyle(style);
            Toast.makeText(this, "Piece style set to " + style, Toast.LENGTH_SHORT).show();
        });
        
        return btn;
    }

    private Button createThemeButton(String text) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextSize(18);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(500, 150);
        params.setMargins(0, 20, 0, 20);
        btn.setLayoutParams(params);
        
        btn.setOnClickListener(v -> {
            String theme = text.split(" ")[0];
            GameSettings.getInstance().setTheme(theme);
            Toast.makeText(this, "Theme set to " + theme, Toast.LENGTH_SHORT).show();
        });
        
        return btn;
    }
}
