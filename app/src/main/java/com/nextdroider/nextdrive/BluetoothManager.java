package com.nextdroider.nextdrive;

import android.bluetooth.BluetoothAdapter;
import android.bluetooth.BluetoothDevice;
import android.bluetooth.BluetoothSocket;
import android.content.Context;
import android.os.Build;

import java.io.IOException;
import java.io.OutputStream;
import java.util.UUID;

public class BluetoothManager {
    public interface Listener {
        void onConnected(String name);
        void onDisconnected(String reason);
        void onError(String message);
    }

    private static final UUID SPP_UUID =
            UUID.fromString("00001101-0000-1000-8000-00805F9B34FB");

    private final Context context;
    private final Listener listener;
    private BluetoothSocket socket;
    private OutputStream output;
    private Thread connectThread;

    public BluetoothManager(Context context, Listener listener) {
        this.context = context.getApplicationContext();
        this.listener = listener;
    }

    public BluetoothAdapter getAdapter() {
        return BluetoothAdapter.getDefaultAdapter();
    }

    public void connect(BluetoothDevice device) {
        disconnect("Reconnecting");
        connectThread = new Thread(() -> {
            BluetoothSocket candidate = null;
            try {
                candidate = device.createRfcommSocketToServiceRecord(SPP_UUID);
                candidate.connect();
                socket = candidate;
                output = socket.getOutputStream();
                listener.onConnected(device.getName() == null ? device.getAddress() : device.getName());
            } catch (IOException | SecurityException e) {
                closeQuietly(candidate);
                listener.onError("Connection failed: " + e.getMessage());
            }
        }, "NextDrive-Bluetooth-Connect");
        connectThread.start();
    }

    public synchronized void send(String command) {
        if (output == null || socket == null || !socket.isConnected()) return;
        try {
            output.write(command.getBytes("US-ASCII"));
            output.flush();
        } catch (IOException e) {
            disconnect("Send failed: " + e.getMessage());
        }
    }

    public synchronized boolean isConnected() {
        return socket != null && socket.isConnected() && output != null;
    }

    public synchronized void disconnect(String reason) {
        try { if (output != null) output.close(); } catch (IOException ignored) {}
        closeQuietly(socket);
        output = null;
        socket = null;
        if (listener != null && reason != null) listener.onDisconnected(reason);
    }

    private void closeQuietly(BluetoothSocket s) {
        if (s != null) try { s.close(); } catch (IOException ignored) {}
    }
}
