package com.nextdroider.nextdrive

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothClass
import android.content.pm.PackageManager
import android.os.Build
import android.os.Bundle
import android.graphics.Color
import android.graphics.Typeface
import android.graphics.drawable.GradientDrawable
import android.graphics.drawable.StateListDrawable
import android.view.Gravity
import android.view.MotionEvent
import android.view.View
import android.widget.Button
import android.widget.LinearLayout
import android.widget.ImageView
import android.widget.ScrollView
import android.widget.TextView
import android.widget.Toast
import androidx.activity.ComponentActivity

class MainActivity : ComponentActivity(), BluetoothManager.Listener {
    private lateinit var bluetooth: BluetoothManager
    private lateinit var drive: DriveController
    private lateinit var status: TextView
    private lateinit var statusDot: View
    private lateinit var connectButton: Button
    private lateinit var permissionButton: TextView

    private val bg = Color.rgb(10, 10, 11)          // #0A0A0B
    private val surface = Color.rgb(18, 18, 21)      // #121215
    private val line = Color.rgb(38, 38, 42)
    private val primaryText = Color.rgb(235, 235, 238)
    private val muted = Color.rgb(113, 113, 122)     // #71717A
    private val accent = Color.rgb(184, 196, 151)    // restrained sage
    private val accentText = Color.rgb(16, 18, 14)

    private data class DeviceGuess(val title: String, val icon: String)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        bluetooth = BluetoothManager(this, this)
        drive = DriveController(bluetooth)
        buildUi()
        requestBluetoothPermissions()
    }

    private fun buildUi() {
        val scroll = ScrollView(this).apply {
            isFillViewport = true
            setBackgroundColor(bg)
        }
        val root = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(24), dp(28), dp(24), dp(28))
            setBackgroundColor(bg)
        }
        scroll.addView(root)

        // Brand/header
        val header = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val brand = TextView(this).apply {
            text = "NEXTDRIVE"
            textSize = 22f
            letterSpacing = -0.04f
            setTextColor(primaryText)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        }
        header.addView(brand, LinearLayout.LayoutParams(0, dp(36), 1f))
        val version = label("BT  /  CLASSIC", 10, muted).apply { letterSpacing = 0.08f }
        header.addView(version)
        root.addView(header)

        addSpace(root, 30)
        root.addView(label("REMOTE CONTROL", 11, muted).apply { letterSpacing = 0.12f })
        addSpace(root, 8)
        root.addView(TextView(this).apply {
            text = "Drive."
            textSize = 38f
            letterSpacing = -0.045f
            setTextColor(primaryText)
            typeface = Typeface.create("sans-serif", Typeface.BOLD)
        })
        addSpace(root, 20)

        // Connection block: no nested card, just a quiet surface and a clear CTA.
        val connection = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(18), dp(18), dp(18), dp(18))
            background = rounded(surface, 18, line, 1)
        }
        val stateRow = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        statusDot = View(this).apply { background = rounded(muted, 50) }
        stateRow.addView(statusDot, LinearLayout.LayoutParams(dp(7), dp(7)).apply { marginEnd = dp(10) })
        status = label("Not connected", 13, muted)
        stateRow.addView(status, LinearLayout.LayoutParams(0, -2, 1f))
        stateRow.addView(label("HC-06", 11, muted).apply { typeface = Typeface.MONOSPACE })
        connection.addView(stateRow)
        addSpace(connection, 16)
        connectButton = Button(this).apply {
            text = "Connect device"
            textSize = 14f
            isAllCaps = false
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            setTextColor(accentText)
            background = pressedRounded(accent, Color.rgb(145, 154, 118), 12)
            minHeight = dp(54)
            setPadding(dp(16), 0, dp(16), 0)
            setOnClickListener { showPairedDevices() }
        }
        connection.addView(connectButton, LinearLayout.LayoutParams(-1, dp(52)))
        root.addView(connection, LinearLayout.LayoutParams(-1, -2))

        addSpace(root, 32)
        sectionTitle(root, "SPEED", "Adjust output")
        addSpace(root, 12)
        val speedRow = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
        }
        val minus = secondaryButton("−")
        minus.setOnClickListener { drive.speedDown() }
        speedRow.addView(minus, LinearLayout.LayoutParams(dp(64), dp(52)))
        val speedText = label("SPEED  /  −   +", 11, muted).apply {
            gravity = Gravity.CENTER
            letterSpacing = 0.04f
        }
        speedRow.addView(speedText, LinearLayout.LayoutParams(0, dp(52), 1f))
        val plus = secondaryButton("+")
        plus.setOnClickListener { drive.speedUp() }
        speedRow.addView(plus, LinearLayout.LayoutParams(dp(64), dp(52)))
        root.addView(speedRow)

        addSpace(root, 32)
        sectionTitle(root, "DIRECTION", "Hold to move")
        addSpace(root, 14)

        val dpad = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
        }
        fun addDpadRow(vararg items: Pair<String, String>) {
            val row = LinearLayout(this@MainActivity).apply {
                gravity = Gravity.CENTER
                orientation = LinearLayout.HORIZONTAL
            }
            items.forEach { (caption, command) ->
                val button = controlButton(caption)
                if (command == "S") {
                    button.setOnClickListener { send("S") }
                } else if (command.isNotEmpty()) {
                    bindHold(button, command)
                }
                row.addView(button, LinearLayout.LayoutParams(dp(88), dp(78)).apply {
                    setMargins(dp(5), dp(5), dp(5), dp(5))
                })
            }
            dpad.addView(row)
        }
        addDpadRow("" to "", "↑" to "F", "" to "")
        addDpadRow("←" to "L", "STOP" to "S", "→" to "R")
        addDpadRow("" to "", "↓" to "B", "" to "")
        root.addView(dpad)

        addSpace(root, 28)
        root.addView(View(this).apply { background = solid(line) }, LinearLayout.LayoutParams(-1, dp(1)))
        addSpace(root, 14)
        root.addView(label("Controls send commands only while held.", 12, muted))
        permissionButton = label("Bluetooth permissions", 12, muted).apply {
            setPadding(0, dp(14), 0, dp(4))
            setOnClickListener { requestBluetoothPermissions() }
        }
        root.addView(permissionButton)
        setContentView(scroll)
    }

    private fun sectionTitle(parent: LinearLayout, title: String, detail: String) {
        val row = LinearLayout(this).apply { gravity = Gravity.CENTER_VERTICAL }
        row.addView(label(title, 11, primaryText).apply {
            letterSpacing = 0.10f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }, LinearLayout.LayoutParams(0, -2, 1f))
        row.addView(label(detail, 12, muted))
        parent.addView(row)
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
            toast("Turn Bluetooth on in Android settings")
            return
        }
        val devices = try { adapter.bondedDevices.toList().sortedBy { it.name ?: "" } } catch (_: SecurityException) { emptyList() }
        if (devices.isEmpty()) {
            toast("Pair HC-06 in Android Bluetooth settings first")
            return
        }

        val dialogRoot = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(dp(22), dp(8), dp(22), dp(10))
            setBackgroundColor(Color.rgb(17, 17, 19))
        }

        val header = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            setPadding(0, dp(8), 0, dp(18))
        }
        val eyebrow = label("BLUETOOTH  /  CLASSIC", 10, accent).apply {
            letterSpacing = 0.12f
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        }
        header.addView(eyebrow)
        addSpace(header, 8)
        header.addView(TextView(this).apply {
            text = "Choose a device"
            textSize = 24f
            letterSpacing = -0.03f
            setTextColor(primaryText)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        })
        addSpace(header, 5)
        header.addView(label("Select a paired device to connect.", 13, muted))
        dialogRoot.addView(header)

        val divider = View(this).apply { background = solid(line) }
        dialogRoot.addView(divider, LinearLayout.LayoutParams(-1, dp(1)))

        lateinit var dialog: android.app.AlertDialog
        val list = LinearLayout(this).apply { orientation = LinearLayout.VERTICAL }
        devices.forEachIndexed { index, device ->
            val name = try { device.name ?: "Unnamed device" } catch (_: SecurityException) { "Unnamed device" }
            val address = device.address ?: ""
            val deviceType = guessDeviceType(name, device.bluetoothClass)
            val isLikelyCar = deviceType.title == "Car controller"
            val row = LinearLayout(this).apply {
                orientation = LinearLayout.HORIZONTAL
                gravity = Gravity.CENTER_VERTICAL
                setPadding(dp(12), dp(12), dp(10), dp(12))
                background = rounded(surface, 14, line, 1)
                isClickable = true
                isFocusable = true
            }

            val iconBox = LinearLayout(this).apply {
                gravity = Gravity.CENTER
                background = rounded(Color.rgb(29, 31, 29), 11)
            }
            val iconResource = resources.getIdentifier("mi_${deviceType.icon}", "drawable", packageName)
                .takeIf { it != 0 } ?: resources.getIdentifier("mi_bluetooth", "drawable", packageName)
            iconBox.addView(ImageView(this).apply {
                setImageResource(iconResource)
                scaleType = ImageView.ScaleType.CENTER_INSIDE
                setPadding(dp(9), dp(9), dp(9), dp(9))
                imageTintList = android.content.res.ColorStateList.valueOf(primaryText)
            }, LinearLayout.LayoutParams(dp(42), dp(42)))
            row.addView(iconBox, LinearLayout.LayoutParams(dp(42), dp(42)))
            
            val info = LinearLayout(this).apply {
                orientation = LinearLayout.VERTICAL
                setPadding(dp(12), 0, dp(8), 0)
            }
            info.addView(TextView(this).apply {
                text = deviceType.title
                textSize = 14f
                setTextColor(primaryText)
                typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            })
            addSpace(info, 3)
            info.addView(TextView(this).apply {
                text = name
                textSize = 11f
                setTextColor(muted)
                maxLines = 1
                ellipsize = android.text.TextUtils.TruncateAt.END
            })
            addSpace(info, 5)
            info.addView(TextView(this).apply {
                text = address
                textSize = 10f
                setTextColor(muted)
                typeface = Typeface.MONOSPACE
                maxLines = 1
            })
            row.addView(info, LinearLayout.LayoutParams(0, -2, 1f))
            row.addView(TextView(this).apply {
                text = "›"
                textSize = 24f
                setTextColor(muted)
                gravity = Gravity.CENTER
            }, LinearLayout.LayoutParams(dp(20), dp(30)))
            row.setOnClickListener {
                dialog.dismiss()
                bluetooth.connect(device)
            }
            list.addView(row, LinearLayout.LayoutParams(-1, -2).apply {
                topMargin = dp(8)
            })
        }

        val scroll = ScrollView(this).apply {
            isFillViewport = false
            overScrollMode = View.OVER_SCROLL_IF_CONTENT_SCROLLS
            addView(list)
        }
        dialogRoot.addView(scroll, LinearLayout.LayoutParams(-1, 0, 1f))

        val footer = LinearLayout(this).apply {
            orientation = LinearLayout.HORIZONTAL
            gravity = Gravity.CENTER_VERTICAL
            setPadding(0, dp(14), 0, dp(2))
        }
        footer.addView(label("${devices.size} PAIRED DEVICES", 10, muted).apply {
            letterSpacing = 0.08f
        }, LinearLayout.LayoutParams(0, -2, 1f))
        val cancel = TextView(this).apply {
            text = "CANCEL"
            textSize = 12f
            letterSpacing = 0.06f
            setTextColor(accent)
            typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
            gravity = Gravity.CENTER
            setPadding(dp(14), dp(12), dp(8), dp(12))
        }
        footer.addView(cancel)
        dialogRoot.addView(footer)

        dialog = android.app.AlertDialog.Builder(this)
            .setView(dialogRoot)
            .create()
        cancel.setOnClickListener { dialog.dismiss() }
        dialog.setOnShowListener {
            dialog.window?.setBackgroundDrawable(rounded(Color.rgb(17, 17, 19), 22, line, 1))
            dialog.window?.setLayout(
                (resources.displayMetrics.widthPixels * 0.90f).toInt(),
                (resources.displayMetrics.heightPixels * 0.78f).toInt()
            )
        }
        dialog.show()
    }

    // Prefer the Bluetooth Class of Device (CoD) metadata when available.
    // Device names are only a fallback because names can be misleading.
    private fun guessDeviceType(name: String, bluetoothClass: BluetoothClass?): DeviceGuess {
        val n = name.lowercase()

        // Explicit controller/module names are useful exceptions: many HC-05/HC-06
        // modules advertise a generic Peripheral class rather than a car controller.
        if (listOf("hc-05", "hc-06", "hc06", "hc05", "arduino", "esp32", "esp8266",
                "rc car", "controller", "gamepad", "joystick").any { n.contains(it) }) {
            return DeviceGuess("Robot / car controller", "gamepad")
        }

        val major = try { bluetoothClass?.majorDeviceClass } catch (_: SecurityException) { null }
        when (major) {
            BluetoothClass.Device.Major.COMPUTER -> return DeviceGuess("Computer", "computer")
            BluetoothClass.Device.Major.PHONE -> return DeviceGuess("Phone", "phone_android")
            BluetoothClass.Device.Major.AUDIO_VIDEO -> return DeviceGuess("Audio / video", "bluetooth_audio")
            BluetoothClass.Device.Major.PERIPHERAL -> return DeviceGuess("Peripheral", "devices_other")
            BluetoothClass.Device.Major.IMAGING -> return DeviceGuess("Printer / imaging", "local_printshop")
            BluetoothClass.Device.Major.NETWORKING -> return DeviceGuess("Network device", "devices_other")
            BluetoothClass.Device.Major.WEARABLE -> return DeviceGuess("Wearable", "watch")
            BluetoothClass.Device.Major.TOY -> return DeviceGuess("Toy", "toys")
            BluetoothClass.Device.Major.HEALTH -> return DeviceGuess("Health device", "memory")
        }

        // Fall back to recognizable names only when CoD is unavailable/unclassified.
        return when {
            listOf("car audio", "car kit", "automotive").any { n.contains(it) } ->
                DeviceGuess("Car audio", "bluetooth_audio")
            listOf("buds", "earbud", "headphone", "headset", "airpods", "enco").any { n.contains(it) } ->
                DeviceGuess("Headphones", "headset")
            listOf("speaker", "soundbar", "sound bar", "jbl", "sony srs").any { n.contains(it) } ->
                DeviceGuess("Speaker / audio", "speaker")
            listOf("tv", "television", "bravia", "kd-", "lg sn").any { n.contains(it) } ->
                DeviceGuess("TV / home audio", "tv")
            listOf("desktop", "laptop", "pc", "windows", "macbook", "notebook").any { n.contains(it) } ->
                DeviceGuess("Computer", "computer")
            listOf("phone", "pixel", "iphone", "xperia", "oppo", "samsung", "redmi", "mi ").any { n.contains(it) } ->
                DeviceGuess("Phone", "phone_android")
            listOf("watch", "band", "fit", "wearable").any { n.contains(it) } ->
                DeviceGuess("Wearable", "watch")
            else -> DeviceGuess("Unknown device", "devices_other")
        }
    }

    private fun requestBluetoothPermissions() {
        val permissions = if (Build.VERSION.SDK_INT >= 31) {
            arrayOf(Manifest.permission.BLUETOOTH_CONNECT, Manifest.permission.BLUETOOTH_SCAN)
        } else arrayOf(Manifest.permission.ACCESS_FINE_LOCATION)
        val needed = permissions.filter { checkSelfPermission(it) != PackageManager.PERMISSION_GRANTED }
        if (needed.isNotEmpty()) requestPermissions(needed.toTypedArray(), 100)
    }

    private fun hasBluetoothPermissions() = if (Build.VERSION.SDK_INT >= 31) {
        checkSelfPermission(Manifest.permission.BLUETOOTH_CONNECT) == PackageManager.PERMISSION_GRANTED
    } else checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) == PackageManager.PERMISSION_GRANTED

    override fun onConnected(name: String) = runOnUiThread {
        status.text = "Connected · $name"
        status.setTextColor(accent)
        statusDot.background = rounded(accent, 50)
        connectButton.text = "Select another device"
        toast("Connected")
    }

    override fun onDisconnected(reason: String) = runOnUiThread {
        status.text = "Not connected"
        status.setTextColor(muted)
        statusDot.background = rounded(muted, 50)
        connectButton.text = "Connect device"
    }

    override fun onError(message: String) = runOnUiThread {
        status.text = "Connection error"
        status.setTextColor(primaryText)
        statusDot.background = rounded(muted, 50)
        toast(message)
    }

    override fun onDestroy() {
        try { drive.stop() } catch (_: Exception) {}
        bluetooth.disconnect(null)
        super.onDestroy()
    }

    private fun controlButton(caption: String) = Button(this).apply {
        text = caption
        textSize = if (caption == "STOP") 11f else 24f
        letterSpacing = if (caption == "STOP") 0.08f else 0f
        isAllCaps = false
        typeface = Typeface.create("sans-serif-medium", Typeface.NORMAL)
        setTextColor(if (caption == "STOP") primaryText else muted)
        background = pressedRounded(surface, Color.rgb(8, 8, 9), 14, line, 1)
        minHeight = 0
        minWidth = 0
        setPadding(0, 0, 0, 0)
    }

    private fun secondaryButton(caption: String) = Button(this).apply {
        text = caption
        textSize = 20f
        isAllCaps = false
        setTextColor(primaryText)
        background = pressedRounded(bg, Color.rgb(3, 3, 4), 12, line, 1)
        minHeight = 0
        minWidth = 0
        setPadding(0, 0, 0, 0)
    }

    private fun label(value: String, size: Int, color: Int) = TextView(this).apply {
        text = value
        textSize = size.toFloat()
        setTextColor(color)
        typeface = Typeface.create("sans-serif", Typeface.NORMAL)
    }

    private fun addSpace(parent: LinearLayout, height: Int) {
        parent.addView(View(this), LinearLayout.LayoutParams(1, dp(height)))
    }

    private fun rounded(color: Int, radius: Int, stroke: Int? = null, strokeWidth: Int = 0) =
        GradientDrawable().apply {
            setColor(color)
            cornerRadius = dp(radius).toFloat()
            if (stroke != null && strokeWidth > 0) setStroke(dp(strokeWidth), stroke)
        }

    private fun pressedRounded(
        normalColor: Int,
        pressedColor: Int,
        radius: Int,
        stroke: Int? = null,
        strokeWidth: Int = 0
    ) = StateListDrawable().apply {
        addState(
            intArrayOf(android.R.attr.state_pressed),
            rounded(pressedColor, radius, stroke, strokeWidth)
        )
        addState(
            intArrayOf(),
            rounded(normalColor, radius, stroke, strokeWidth)
        )
    }

    private fun solid(color: Int) = GradientDrawable().apply { setColor(color) }
    private fun dp(value: Int) = (value * resources.displayMetrics.density).toInt()
    private fun toast(message: String) = Toast.makeText(this, message, Toast.LENGTH_SHORT).show()
}
