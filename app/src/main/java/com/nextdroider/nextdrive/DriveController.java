package com.nextdroider.nextdrive;

public class DriveController {
    private final BluetoothManager bluetooth;

    public DriveController(BluetoothManager bluetooth) {
        this.bluetooth = bluetooth;
    }

    public void forward() { bluetooth.send("F"); }
    public void backward() { bluetooth.send("B"); }
    public void left() { bluetooth.send("L"); }
    public void right() { bluetooth.send("R"); }
    public void stop() { bluetooth.send("S"); }
    public void speedUp() { bluetooth.send("+"); }
    public void speedDown() { bluetooth.send("-"); }
}
