package com.nextdroider.nextdrive

import android.Manifest
import android.bluetooth.BluetoothDevice
import android.bluetooth.BluetoothAdapter
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import androidx.activity.ComponentActivity

class MainActivity : ComponentActivity(), BluetoothManager.Listener {
    private lateinit var bluetooth: BluetoothManager
    private lateinit var drive: DriveController
    private lateinit var status: TextView
    private lateinit var connectButton: Button
    private lateinit var permissionButton: Button

    private val bg = Color.rgb(14, 20, 28)
    private val panel = Color.rgb(27, 39, 51)
    private val blue = Color.rgb(36, 150, 237)
    private val muted = Color.rgb(150, 170, 188)
    private val red = Color.rgb(225, 65, 65)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bluetooth = BluetoothManager(this, this)
        drive = DriveController(bluetooth)
        buildUi()
        requestBluetoothPermissions()
    }

    private fun buildUi() {
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER_HORIZONTAL
            setPadding(dp(20), dp(24), dp(20), dp(20))
            setBackgroundColor(bg)
        }
        val title = TextView(this).apply {
            text = "NEXTDRIVE"
            textSize = 28f
            setTextColor(Color.WHITE)
            typeface = Typeface.DEFAULT_BOLD
            gravity = Gravity.CENTER
        }
        root.addView(title, matchWrap())
        val subtitle = TextView(this).apply {
            text = "BLUETOOTH RC CONTROLLER"
            textSize = 12f
            setTextColor(muted)
            gravity = Gravity.CENTER
        }
        root.addView(subtitle, matchWrap())
        status = TextView(this).apply {
            text = "Not connected"
            textSize = 15f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(0, dp(20), 0, dp(8))
        }
        root.addView(status, matchWrap())

        connectButton = makeButton("CONNECT HC-06", blue)
        connectButton.setOnClickListener { showPairedDevices() }
        root.addView(connectButton, matchWrap())

        permissionButton = makeButton("Bluetooth permissions", panel)
        permissionButton.setOnClickListener { requestBluetoothPermissions() }
        root.addView(permissionButton, matchWrap())

        val speedRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER
        }
        val minus = makeButton("−  SPEED", panel)
        minus.setOnClickListener { drive.speedDown() }
        val plus = makeButton("+  SPEED", panel)
        plus.setOnClickListener { drive.speedUp() }
        speedRow.addView(minus, LinearLayout.LayoutParams(0, dp(54), 1f).apply { marginEnd = dp(8) })
        speedRow.addView(plus, LinearLayout.LayoutParams(0, dp(54), 1f).apply { marginStart = dp(8) })
        root.addView(speedRow, LinearLayout.LayoutParams(-1, dp(64)).apply { topMargin = dp(16) })

        val grid = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        fun row(vararg specs: Pair<String, String>) {
            val line = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER
            }
            specs.forEach { (label, command) ->
                val b = makeButton(label, if (command == "S") red else panel)
                if (command.isNotEmpty()) bindHold(b, command)
                line.addView(b, LinearLayout.LayoutParams(dp(94), dp(76)).apply {
                    setMargins(dp(5), dp(5), dp(5), dp(5))
                })
            }
            grid.addView(line)
        }
        row("" to "", "▲\nF" to "F", "" to "")
        row("◀\nL" to "L", "STOP" to "S", "▶\nR" to "R")
        row("" to "", "▼\nB" to "B", "" to "")
        root.addView(grid, LinearLayout.LayoutParams(-1, -2).apply { topMargin = dp(12) })

        val note = TextView(this).apply {
            text = "Commands: +  −  F  B  L  R  S"
            textSize = 12f
            setTextColor(muted)
            gravity = Gravity.CENTER
            setPadding(0, dp(18), 0, 0)
        }
        root.addView(note, matchWrap())
        setContentView(root)
    }

    private fun bindHold(button: Button, command: String) {
        button.setOnTouchListener { v, event ->
            when (event.action) {
                MotionEvent.ACTION_DOWN -> {
                    send(command)
                    v.isPressed = true
                    true
                }
                MotionEvent.ACTION_UP, MotionEvent.ACTION_CANCEL -> {
                    send("S")
                    v.isPressed = false
                    true
                }
                else -> true
            }
        }
    }

    private fun send(command: String) {
        when (command) {
            "F" -> drive.forward()
            "B" -> drive.backward()
            "L" -> drive.left()
            "R" -> drive.right()
            "S" -> drive.stop()
        }
    }

    private fun showPairedDevices() {
        if (!hasBluetoothPermissions()) {
            requestBluetoothPermissions()
            return
        }
        val adapter = bluetooth.adapter
        if (adapter == null) {
            toast("Bluetooth not supported")
            return
        }
        if (!adapter.isEnabled) {
            toast("Please turn Bluetooth on in Android settings")
            return
        }
        val devices = try { adapter.bondedDevices.toList() } catch (e: SecurityException) { emptyList() }
        if (devices.isEmpty()) {
            toast("Pair HC-06 in Android Bluetooth settings first")
            return
        }
        val names = devices.map { (it.name ?: "Unknown device") + "\n" + it.address }.toTypedArray()
        android.app.AlertDialog.Builder(this)
            .setTitle("Paired devices")
            .setItems(names) { _, which -> bluetooth.connect(devices[which]) }
            .setNegativeButton("Cancel", null)
            .show()
    }

    private fun requestBluetoothPermissions() {
        val permissions = if (Build.VERSION.SDK_INT >= 31) {
            arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
        } else {
            arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        }
        val needed = permissions.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (needed.isNotEmpty()) requestPermissions(needed.toTypedArray(), 100)
    }

    private fun hasBluetoothPermissions(): Boolean {
        return if (Build.VERSION.SDK_INT >= 31) {
            checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
        } else checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED
    }

    override fun onConnected(name: String) = runOnUiThread {
        status.text = "Connected: $name"
        status.setTextColor(Color.rgb(70, 210, 130))
        connectButton.text = "SELECT DEVICE"
        toast("Connected")
    }

    override fun onDisconnected(reason: String) = runOnUiThread {
        status.text = "Disconnected"
        status.setTextColor(muted)
    }

    override fun onError(message: String) = runOnUiThread {
        status.text = message
        status.setTextColor(red)
        toast(message)
    }

    override fun onDestroy() {
        try { drive.stop() } catch (_: Exception) {}
        bluetooth.disconnect(null)
        super.onDestroy()
    }

    private fun makeButton(text: String, color: Int): Button = Button(this).apply {
        this.text = text
        textSize = 14f
        setTextColor(Color.WHITE)
        isAllCaps = false
        background = rounded(color, dp(14))
    }

    private fun rounded(color: Int, radius: Int) = GradientDrawable().apply {
        setColor(color)
        cornerRadius = radius.toFloat()
    }

    private fun matchWrap() = LinearLayout.LayoutParams(-1, -2)
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
