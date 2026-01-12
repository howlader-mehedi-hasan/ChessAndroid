package com.chess.game;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

public class GameActivity extends Activity implements ChessGame.GameListener {

    private ChessGame game;
    private ChessBoardView boardView;
    private TextView statusText;
    private TextView whiteTimerText;
    private TextView blackTimerText;
    private TextView historyText;
    private boolean statsSaved = false;
    private boolean isMultiplayer = false;
    private boolean isMyTurn = true;
    private PieceColor myColor = PieceColor.WHITE;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setBackgroundColor(0xFF222222);

        // Status
        statusText = new TextView(this);
        statusText.setTextSize(20);
        statusText.setTextColor(0xFFFFFFFF);
        statusText.setPadding(0, 20, 0, 20);
        statusText.setText("Initializing...");
        layout.addView(statusText);

        // Black Timer
        blackTimerText = new TextView(this);
        blackTimerText.setTextSize(18);
        blackTimerText.setTextColor(0xFFCCCCCC);
        blackTimerText.setPadding(0, 10, 0, 10);
        layout.addView(blackTimerText);

        // Board
        boardView = new ChessBoardView(this);
        boardView.setLayoutParams(new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        layout.addView(boardView);

        // White Timer
        whiteTimerText = new TextView(this);
        whiteTimerText.setTextSize(18);
        whiteTimerText.setTextColor(0xFFCCCCCC);
        whiteTimerText.setPadding(0, 10, 0, 10);
        layout.addView(whiteTimerText);

        // History View (Scrollable)
        android.widget.ScrollView scrollView = new android.widget.ScrollView(this);
        LinearLayout.LayoutParams scrollParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.MATCH_PARENT,
                300); // Fixed height for history
        scrollView.setLayoutParams(scrollParams);

        historyText = new TextView(this);
        historyText.setTextSize(16);
        historyText.setTextColor(0xFFAAAAAA);
        historyText.setPadding(20, 10, 20, 10);
        scrollView.addView(historyText);
        layout.addView(scrollView);

        Button undoButton = new Button(this);
        undoButton.setText("Undo");
        undoButton.setTextSize(18);
        LinearLayout.LayoutParams btnParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT,
                LinearLayout.LayoutParams.WRAP_CONTENT);
        btnParams.setMargins(0, 20, 0, 0);
        undoButton.setLayoutParams(btnParams);
        undoButton.setOnClickListener(v -> {
            if (!isMultiplayer) {
                game.undo();
                boardView.invalidate();
            } else {
                Toast.makeText(this, "Undo not supported in Multiplayer yet", Toast.LENGTH_SHORT).show();
            }
        });
        layout.addView(undoButton);

        setContentView(layout);

        game = new ChessGame();

        // Load options
        GameOptions options = (GameOptions) getIntent().getSerializableExtra("GAME_OPTIONS");
        boolean isHost = getIntent().getBooleanExtra("IS_HOST", true);

        if (options != null) {
            game.setOptions(options);
            if (options.getMode() == GameOptions.GameMode.PVP_BLUETOOTH) {
                isMultiplayer = true;
                myColor = isHost ? PieceColor.WHITE : PieceColor.BLACK;
                setupBluetooth();
            }
        }

        game.setListener(this);
        boardView.setGame(game);

        updateStatus();
    }

    private void setupBluetooth() {
        BluetoothController controller = BluetoothGameManager.getInstance().getController();
        if (controller != null) {
            controller.setListener(new BluetoothController.BluetoothListener() {
                @Override
                public void onMessageReceived(String message) {
                    runOnUiThread(() -> {
                        try {
                            String[] parts = message.split(",");
                            if (parts.length == 4) {
                                int r1 = Integer.parseInt(parts[0]);
                                int c1 = Integer.parseInt(parts[1]);
                                int r2 = Integer.parseInt(parts[2]);
                                int c2 = Integer.parseInt(parts[3]);

                                Move m = new Move(r1, c1, r2, c2, game.getBoard().getPiece(r1, c1),
                                        game.getBoard().getPiece(r2, c2));
                                // Make move on board
                                game.makeMove(m);
                                boardView.invalidate();
                                Toast.makeText(GameActivity.this, "Opponent moved", Toast.LENGTH_SHORT).show();
                            }
                        } catch (Exception e) {
                            Toast.makeText(GameActivity.this, "Error processing move", Toast.LENGTH_SHORT).show();
                        }
                    });
                }

                @Override
                public void onCheckPermissions() {
                }

                @Override
                public void onCodeGenerated(String c) {
                }

                @Override
                public void onConnected(String d) {
                }

                @Override
                public void onConnectionFailed() {
                    runOnUiThread(() -> {
                        Toast.makeText(GameActivity.this, "Connection Lost", Toast.LENGTH_SHORT).show();
                        finish();
                    });
                }

                @Override
                public void onLog(String l) {
                }

                @Override
                public void onDeviceFound(android.bluetooth.BluetoothDevice d) {
                }
            });
            Toast.makeText(this, "Bluetooth game started as " + myColor, Toast.LENGTH_SHORT).show();

            // Initial interaction state
            if (myColor == PieceColor.BLACK) {
                isMyTurn = false;
                boardView.setInteractable(false);
                boardView.setFlipped(true); // Flip board for Black
            }
        } else {
            Toast.makeText(this, "Bluetooth controller not found!", Toast.LENGTH_LONG).show();
            finish();
        }
    }

    @Override
    public void onGameStateChanged() {
        runOnUiThread(() -> {
            updateStatus();
            if (isMultiplayer) {
                // Toggle turn for multiplayer
                isMyTurn = (game.getCurrentTurn() == myColor);
                boardView.setInteractable(isMyTurn && !game.isGameOver());
                // Optional: Toasts for turn change can be annoying if frequent
            } else {
                // For single player, always interactable unless game is over
                boardView.setInteractable(!game.isGameOver());
            }

            if (game.isGameOver() && !statsSaved && game.getOptions().getMode() == GameOptions.GameMode.PLAYER_VS_AI) {
                statsSaved = true;
                UserProfile profile = new UserProfile(this);
                String status = game.getGameStatus();
                if (status.contains("White Wins")) {
                    profile.addWin();
                } else if (status.contains("Black Wins")) {
                    profile.addLoss();
                } else if (status.contains("Stalemate")) {
                    profile.addDraw();
                }
            }
        });
    }

    @Override
    public void onTimerUpdate(long whiteTime, long blackTime) {
        runOnUiThread(() -> {
            if (game.getOptions().getTimeControl() != GameOptions.TimeControl.UNLIMITED) {
                whiteTimerText.setText("White: " + formatTime(whiteTime));
                blackTimerText.setText("Black: " + formatTime(blackTime));
            } else {
                whiteTimerText.setText("");
                blackTimerText.setText("");
            }
        });
    }

    @Override
    public void onMoveMade(String moveNotation, Move move) {
        // Send move if multiplayer and it was MY move
        // makeMove switches turn. So if myColor is now NOT currentTurn, then I just
        // moved.
        if (isMultiplayer && game.getCurrentTurn() != myColor) {
            String msg = move.getStartRow() + "," + move.getStartCol() + "," + move.getEndRow() + ","
                    + move.getEndCol();
            BluetoothController controller = BluetoothGameManager.getInstance().getController();
            if (controller != null) {
                controller.write(msg.getBytes());
            }
        }
    }

    private void updateStatus() {
        statusText.setText(game.getGameStatus());

        // Build History String
        StringBuilder sb = new StringBuilder();
        java.util.List<String> pgn = game.getPgnHistory();
        for (int i = 0; i < pgn.size(); i++) {
            if (i % 2 == 0) {
                sb.append((i / 2 + 1) + ". ");
            }
            sb.append(pgn.get(i)).append(" ");
        }
        historyText.setText(sb.toString());

        // Auto-scroll to bottom
        final android.widget.ScrollView scrollView = (android.widget.ScrollView) historyText.getParent();
        scrollView.post(() -> scrollView.fullScroll(android.view.View.FOCUS_DOWN));

        boardView.invalidate();
    }

    private String formatTime(long millis) {
        long seconds = millis / 1000;
        long minutes = seconds / 60;
        long remSeconds = seconds % 60;
        return String.format("%02d:%02d", minutes, remSeconds);
    }
}
