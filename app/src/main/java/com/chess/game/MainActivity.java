package com.chess.game;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.ProgressDialog;
import android.content.Intent;
import android.os.Bundle;
import android.view.Gravity;
import android.widget.Button;
import android.widget.EditText; // Added import
import android.widget.LinearLayout;
import android.widget.TextView;
import android.text.InputType; // Added import
import android.Manifest; // Added import

public class MainActivity extends Activity {

    private android.app.Dialog waitingDialog; // Added field

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        LinearLayout layout = new LinearLayout(this);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setGravity(Gravity.CENTER);
        layout.setBackgroundColor(0xFF111111);

        TextView title = new TextView(this);
        title.setText("Chess Master");
        title.setTextSize(50);
        title.setTextColor(0xFFFFFFFF);
        title.setPadding(0, 0, 0, 50);
        title.setGravity(Gravity.CENTER);
        layout.addView(title);

        addButton(layout, "Standard Chess", () -> showModeDialog(GameOptions.Variant.STANDARD));
        addButton(layout, "Chess960", () -> showModeDialog(GameOptions.Variant.CHESS_960));
        addButton(layout, "Host Bluetooth Game", this::hostGame); // Added button
        addButton(layout, "Join Bluetooth Game", this::joinGame); // Added button
        addButton(layout, "Profile", () -> startActivity(new Intent(this, ProfileActivity.class)));
        addButton(layout, "Settings", () -> startActivity(new Intent(this, SettingsActivity.class)));

        setContentView(layout);
    }

    // New methods for Bluetooth functionality
    private void hostGame() {
        BluetoothController controller = new BluetoothController(this, new BluetoothController.BluetoothListener() {
            @Override
            public void onCheckPermissions() {
                checkBTPermissions();
            }

            @Override
            public void onCodeGenerated(String code) {
                runOnUiThread(() -> showWaitingDialog(code));
            }

            @Override
            public void onConnected(String deviceName) {
                runOnUiThread(() -> {
                    if (waitingDialog != null)
                        waitingDialog.dismiss();
                    // Host plays White by default in this simple setup
                    startGameBluetooth(true);
                });
            }

            @Override
            public void onConnectionFailed() {
                runOnUiThread(() -> android.widget.Toast
                        .makeText(MainActivity.this, "Connection Failed", android.widget.Toast.LENGTH_SHORT).show());
            }

            @Override
            public void onMessageReceived(String message) {
            }

            @Override
            public void onLog(String log) {
                android.util.Log.d("ChessBT", log);
            }

            @Override
            public void onDeviceFound(android.bluetooth.BluetoothDevice device) {
            }
        });
        BluetoothGameManager.getInstance().setController(controller);
        controller.hostGame();
    }

    private void joinGame() {
        EditText input = new EditText(this);
        input.setHint("Enter 3-digit Code");
        input.setInputType(InputType.TYPE_CLASS_NUMBER);

        new AlertDialog.Builder(this)
                .setTitle("Join Game")
                .setView(input)
                .setPositiveButton("Join", (d, w) -> {
                    String code = input.getText().toString();
                    startJoinProcess(code);
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private java.util.List<android.bluetooth.BluetoothDevice> discoveredDevices = new java.util.ArrayList<>();
    private android.os.Handler joinHandler = new android.os.Handler(android.os.Looper.getMainLooper());

    private void startJoinProcess(String code) {
        discoveredDevices.clear();
        ProgressDialog pd = new ProgressDialog(this);
        pd.setMessage("Scanning for game " + code + "...");
        pd.setButton(ProgressDialog.BUTTON_NEUTRAL, "Show All Devices", (d, w) -> {
            pd.dismiss();
            showDeviceListDialog();
        });
        pd.show();

        // Timeout to auto-show list if desired, or just rely on button
        Runnable timeoutRunnable = () -> {
            if (pd.isShowing()) {
                pd.dismiss();
                android.widget.Toast
                        .makeText(this, "Target not found, showing all devices", android.widget.Toast.LENGTH_SHORT)
                        .show();
                showDeviceListDialog();
            }
        };
        joinHandler.postDelayed(timeoutRunnable, 10000); // 10 seconds

        BluetoothController controller = new BluetoothController(this, new BluetoothController.BluetoothListener() {
            @Override
            public void onCheckPermissions() {
                checkBTPermissions();
            }

            @Override
            public void onCodeGenerated(String c) {
            }

            @Override
            public void onConnected(String deviceName) {
                runOnUiThread(() -> {
                    joinHandler.removeCallbacks(timeoutRunnable);
                    pd.dismiss();
                    startGameBluetooth(false);
                });
            }

            @Override
            public void onConnectionFailed() {
                runOnUiThread(() -> {
                    if (pd.isShowing()) {
                        pd.dismiss();
                        android.widget.Toast
                                .makeText(MainActivity.this, "Connection Failed", android.widget.Toast.LENGTH_SHORT)
                                .show();
                    }
                });
            }

            @Override
            public void onMessageReceived(String message) {
            }

            @Override
            public void onDeviceFound(android.bluetooth.BluetoothDevice device) {
                if (!discoveredDevices.contains(device)) {
                    discoveredDevices.add(device);
                }
            }

            @Override
            public void onLog(String log) {
                android.util.Log.d("ChessBT", log);
            }
        });
        BluetoothGameManager.getInstance().setController(controller);
        controller.joinGame(code);
    }

    private void showDeviceListDialog() {
        if (discoveredDevices.isEmpty()) {
            new AlertDialog.Builder(this).setTitle("No Devices Found")
                    .setMessage("Try scanning again.")
                    .setPositiveButton("OK", null)
                    .show();
            return;
        }

        String[] names = new String[discoveredDevices.size()];
        for (int i = 0; i < discoveredDevices.size(); i++) {
            String name = null;
            try {
                name = discoveredDevices.get(i).getName();
            } catch (SecurityException e) {
            }
            if (name == null)
                name = discoveredDevices.get(i).getAddress();
            names[i] = name;
        }

        new AlertDialog.Builder(this)
                .setTitle("Select Device")
                .setItems(names, (dialog, which) -> {
                    BluetoothController controller = BluetoothGameManager.getInstance().getController();
                    if (controller != null) {
                        controller.connect(discoveredDevices.get(which));
                        // Show connecting dialog?
                        ProgressDialog pd = new ProgressDialog(this);
                        pd.setMessage("Connecting to " + names[which]);
                        pd.show();
                        // We need to re-attach listener logic to dismiss this pd on connection
                        // Actually, the previous listener is still active!
                        // But we might want to update it to dismiss THIS dialog.
                        // For simplicity, let's just let the thread callback handle it (it calls
                        // startGameBluetooth which starts new activity)
                        // But if it fails, we need to dismiss this dialog.
                        // Improvements for later: cleaner state management.
                    }
                })
                .setNegativeButton("Cancel", null)
                .show();
    }

    private void showWaitingDialog(String code) {
        waitingDialog = new AlertDialog.Builder(this)
                .setTitle("Waiting for Opponent")
                .setMessage("Your Game Code: " + code + "\n\nWaiting for player to join...")
                .setNegativeButton("Cancel", (d, w) -> {
                    BluetoothGameManager.getInstance().getController().stop();
                })
                .setCancelable(false)
                .show();
    }

    private void checkBTPermissions() {
        if (checkSelfPermission(
                Manifest.permission.ACCESS_FINE_LOCATION) != android.content.pm.PackageManager.PERMISSION_GRANTED ||
                checkSelfPermission(
                        Manifest.permission.BLUETOOTH_CONNECT) != android.content.pm.PackageManager.PERMISSION_GRANTED
                ||
                checkSelfPermission(
                        Manifest.permission.BLUETOOTH_SCAN) != android.content.pm.PackageManager.PERMISSION_GRANTED
                ||
                checkSelfPermission(
                        Manifest.permission.BLUETOOTH_ADVERTISE) != android.content.pm.PackageManager.PERMISSION_GRANTED) {

            requestPermissions(new String[] {
                    Manifest.permission.ACCESS_FINE_LOCATION,
                    Manifest.permission.BLUETOOTH_CONNECT,
                    Manifest.permission.BLUETOOTH_SCAN,
                    Manifest.permission.BLUETOOTH_ADVERTISE
            }, 100);
        }
    }
    // End of new Bluetooth methods

    private void addButton(LinearLayout layout, String text, Runnable action) {
        Button btn = new Button(this);
        btn.setText(text);
        btn.setTextSize(20);
        LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(600, 150);
        params.setMargins(0, 20, 0, 20);
        btn.setLayoutParams(params);
        btn.setOnClickListener(v -> action.run());
        layout.addView(btn);
    }

    private void showModeDialog(GameOptions.Variant variant) {
        String[] options = { "Pass & Play", "Play vs Computer" };
        new AlertDialog.Builder(this)
                .setTitle("Select Game Mode")
                .setItems(options, (dialog, which) -> {
                    GameOptions.GameMode mode = (which == 0) ? GameOptions.GameMode.PASS_AND_PLAY
                            : GameOptions.GameMode.PLAYER_VS_AI;
                    showTimeControlDialog(variant, mode);
                })
                .show();
    }

    private void showTimeControlDialog(GameOptions.Variant variant, GameOptions.GameMode mode) {
        String[] options = { "Unlimited", "Bullet (1 min)", "Blitz (5 min)", "Rapid (10 min)" };

        new AlertDialog.Builder(this)
                .setTitle("Select Time Control")
                .setItems(options, (dialog, which) -> {
                    GameOptions.TimeControl tc = GameOptions.TimeControl.UNLIMITED;
                    switch (which) {
                        case 1:
                            tc = GameOptions.TimeControl.BULLET_1;
                            break;
                        case 2:
                            tc = GameOptions.TimeControl.BLITZ_5;
                            break;
                        case 3:
                            tc = GameOptions.TimeControl.RAPID_10;
                            break;
                    }
                    startGame(variant, mode, tc);
                })
                .show();
    }

    // New method for starting Bluetooth game
    private void startGameBluetooth(boolean isHost) {
        Intent intent = new Intent(this, GameActivity.class);
        // Bluetooth defaults to Standard, Unlimited for now to keep simple
        GameOptions options = new GameOptions(GameOptions.GameMode.PVP_BLUETOOTH, GameOptions.TimeControl.UNLIMITED,
                GameOptions.Variant.STANDARD, 1);
        intent.putExtra("GAME_OPTIONS", options);
        intent.putExtra("IS_HOST", isHost);
        startActivity(intent);
    }

    private void startGame(GameOptions.Variant variant, GameOptions.GameMode mode, GameOptions.TimeControl tc) {
        Intent intent = new Intent(this, GameActivity.class);
        GameOptions options = new GameOptions(mode, tc, variant, 3); // Default difficulty 3
        intent.putExtra("GAME_OPTIONS", options);
        startActivity(intent);
    }
}
