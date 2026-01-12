package com.chess.game;

public class BluetoothGameManager {
    private static BluetoothGameManager instance;
    private BluetoothController controller;

    private BluetoothGameManager() {
    }

    public static synchronized BluetoothGameManager getInstance() {
        if (instance == null) {
            instance = new BluetoothGameManager();
        }
        return instance;
    }

    public void setController(BluetoothController controller) {
        this.controller = controller;
    }

    public BluetoothController getController() {
        return controller;
    }
}
