package com.chess.game;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothServerSocket;
import android.bluetooth.BluetoothSocket;
import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.os.Handler;
import android.os.Looper;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.util.UUID;

public class BluetoothController {
    private static final String APP_NAME = "ChessGame";
    private static final UUID MY_UUID = UUID.fromString("fa87c0d0-afac-11de-8a39-0800200c9a66");

    private final BluetoothAdapter mAdapter;
    private final Handler mHandler;
    private AcceptThread mAcceptThread;
    private ConnectThread mConnectThread;
    private ConnectedThread mConnectedThread;
    private int mState;
    private String mTargetCode;

    // Constants that indicate the current connection state
    public static final int STATE_NONE = 0; // we're doing nothing
    public static final int STATE_LISTEN = 1; // now listening for incoming connections
    public static final int STATE_CONNECTING = 2; // now initiating an outgoing connection
    public static final int STATE_CONNECTED = 3; // now connected to a remote device

    public interface BluetoothListener {
        void onCheckPermissions();

        void onCodeGenerated(String code);

        void onConnected(String deviceName);

        void onConnectionFailed();

        void onMessageReceived(String message);

        void onDeviceFound(BluetoothDevice device);

        void onLog(String log);
    }

    private BluetoothListener mListener;
    private Context mContext;

    private final BroadcastReceiver mReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            String action = intent.getAction();
            if (BluetoothDevice.ACTION_FOUND.equals(action)) {
                BluetoothDevice device = intent.getParcelableExtra(BluetoothDevice.EXTRA_DEVICE);
                mListener.onDeviceFound(device); // Report all devices

                String name = null;
                try {
                    name = device.getName();
                } catch (SecurityException e) {
                }

                if (name != null && name.contains("Chess-")) {
                    mListener.onLog("Found: " + name);
                    if (mTargetCode != null && name.equals("Chess-" + mTargetCode)) {
                        mAdapter.cancelDiscovery();
                        connect(device);
                    }
                }
            }
        }
    };

    public BluetoothController(Context context, BluetoothListener listener) {
        mAdapter = BluetoothAdapter.getDefaultAdapter();
        mState = STATE_NONE;
        mListener = listener;
        mHandler = new Handler(Looper.getMainLooper());
        mContext = context;

        IntentFilter filter = new IntentFilter(BluetoothDevice.ACTION_FOUND);
        context.registerReceiver(mReceiver, filter);
    }

    public void setListener(BluetoothListener listener) {
        mListener = listener;
    }

    public void onDestroy() {
        stop();
        try {
            mContext.unregisterReceiver(mReceiver);
        } catch (Exception e) {
        }
    }

    public synchronized void hostGame() {
        mListener.onCheckPermissions();
        if (mAdapter == null)
            return;

        // Generate Code
        int code = (int) (Math.random() * 900) + 100;
        String codeStr = String.valueOf(code);
        mListener.onCodeGenerated(codeStr);

        // Set Name (Requires permission, might fail on newer androids without user
        // action,
        // but for this implementation we assume we can or user changed it manually)
        try {
            mAdapter.setName("Chess-" + codeStr);
        } catch (SecurityException e) {
            mListener.onLog("Could not set name: " + e.getMessage());
        }

        // Start Listening
        if (mAcceptThread == null) {
            mAcceptThread = new AcceptThread();
            mAcceptThread.start();
        }
        setState(STATE_LISTEN);
    }

    public void joinGame(String code) {
        mListener.onCheckPermissions();
        if (mAdapter == null)
            return;

        mTargetCode = code;
        try {
            if (mAdapter.isDiscovering())
                mAdapter.cancelDiscovery();
            mAdapter.startDiscovery();
            mListener.onLog("Scanning for Chess-" + code + "...");
        } catch (SecurityException e) {
            mListener.onLog("Scan failed: " + e.getMessage());
        }
    }

    private synchronized void setState(int state) {
        mState = state;
    }

    public synchronized void stop() {
        if (mConnectThread != null) {
            mConnectThread.cancel();
            mConnectThread = null;
        }
        if (mConnectedThread != null) {
            mConnectedThread.cancel();
            mConnectedThread = null;
        }
        if (mAcceptThread != null) {
            mAcceptThread.cancel();
            mAcceptThread = null;
        }
        setState(STATE_NONE);
    }

    public void write(byte[] out) {
        ConnectedThread r;
        synchronized (this) {
            if (mState != STATE_CONNECTED)
                return;
            r = mConnectedThread;
        }
        r.write(out);
    }

    public synchronized void connect(BluetoothDevice device) {
        if (mState == STATE_CONNECTING) {
            if (mConnectThread != null) {
                mConnectThread.cancel();
                mConnectThread = null;
            }
        }
        if (mConnectedThread != null) {
            mConnectedThread.cancel();
            mConnectedThread = null;
        }

        mConnectThread = new ConnectThread(device);
        mConnectThread.start();
        setState(STATE_CONNECTING);
    }

    public synchronized void connected(BluetoothSocket socket, BluetoothDevice device) {
        if (mConnectThread != null) {
            mConnectThread.cancel();
            mConnectThread = null;
        }
        if (mConnectedThread != null) {
            mConnectedThread.cancel();
            mConnectedThread = null;
        }
        if (mAcceptThread != null) {
            mAcceptThread.cancel();
            mAcceptThread = null;
        }

        mConnectedThread = new ConnectedThread(socket);
        mConnectedThread.start();

        mHandler.post(() -> {
            try {
                mListener.onConnected(device.getName());
            } catch (SecurityException e) {
                mListener.onConnected("Unknown");
            }
        });
        setState(STATE_CONNECTED);
    }

    private class AcceptThread extends Thread {
        private final BluetoothServerSocket mmServerSocket;

        public AcceptThread() {
            BluetoothServerSocket tmp = null;
            try {
                tmp = mAdapter.listenUsingRfcommWithServiceRecord(APP_NAME, MY_UUID);
            } catch (IOException e) {
                catchPermission(e);
            } catch (SecurityException e) {
                catchPermission(e);
            }
            mmServerSocket = tmp;
        }

        public void run() {
            BluetoothSocket socket = null;
            while (mState != STATE_CONNECTED) {
                try {
                    if (mmServerSocket != null)
                        socket = mmServerSocket.accept();
                } catch (IOException e) {
                    break;
                }

                if (socket != null) {
                    synchronized (BluetoothController.this) {
                        switch (mState) {
                            case STATE_LISTEN:
                            case STATE_CONNECTING:
                                connected(socket, socket.getRemoteDevice());
                                break;
                            case STATE_NONE:
                            case STATE_CONNECTED:
                                try {
                                    socket.close();
                                } catch (IOException e) {
                                }
                                break;
                        }
                    }
                }
            }
        }

        public void cancel() {
            try {
                if (mmServerSocket != null)
                    mmServerSocket.close();
            } catch (IOException e) {
            }
        }
    }

    private class ConnectThread extends Thread {
        private final BluetoothSocket mmSocket;
        private final BluetoothDevice mmDevice;

        public ConnectThread(BluetoothDevice device) {
            mmDevice = device;
            BluetoothSocket tmp = null;
            try {
                tmp = device.createRfcommSocketToServiceRecord(MY_UUID);
            } catch (IOException e) {
                catchPermission(e);
            } catch (SecurityException e) {
                catchPermission(e);
            }
            mmSocket = tmp;
        }

        public void run() {
            try {
                mAdapter.cancelDiscovery();
            } catch (SecurityException e) {
            }
            try {
                mmSocket.connect();
            } catch (IOException e) {
                try {
                    mmSocket.close();
                } catch (IOException e2) {
                }
                mHandler.post(() -> mListener.onConnectionFailed());
                return;
            }
            synchronized (BluetoothController.this) {
                mConnectThread = null;
            }
            connected(mmSocket, mmDevice);
        }

        public void cancel() {
            try {
                mmSocket.close();
            } catch (IOException e) {
            }
        }
    }

    private class ConnectedThread extends Thread {
        private final BluetoothSocket mmSocket;
        private final InputStream mmInStream;
        private final OutputStream mmOutStream;

        public ConnectedThread(BluetoothSocket socket) {
            mmSocket = socket;
            InputStream tmpIn = null;
            OutputStream tmpOut = null;
            try {
                tmpIn = socket.getInputStream();
                tmpOut = socket.getOutputStream();
            } catch (IOException e) {
            }
            mmInStream = tmpIn;
            mmOutStream = tmpOut;
        }

        public void run() {
            byte[] buffer = new byte[1024];
            int bytes;
            while (true) {
                try {
                    bytes = mmInStream.read(buffer);
                    String msg = new String(buffer, 0, bytes);
                    mHandler.post(() -> mListener.onMessageReceived(msg));
                } catch (IOException e) {
                    mHandler.post(() -> mListener.onConnectionFailed());
                    break;
                }
            }
        }

        public void write(byte[] buffer) {
            try {
                mmOutStream.write(buffer);
            } catch (IOException e) {
            }
        }

        public void cancel() {
            try {
                mmSocket.close();
            } catch (IOException e) {
            }
        }
    }

    private void catchPermission(Exception e) {
        mHandler.post(() -> mListener.onLog("Permission/Socket Error: " + e.getMessage()));
    }
}
