package com.airpodsx

import android.annotation.SuppressLint
import android.bluetooth.BluetoothAdapter
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context

@SuppressLint("MissingPermission")
class AirPodsLink(private val ctx: Context) {
    private var socket: BluetoothSocket? = null
    var deviceName: String = ""
    val connected get() = socket?.isConnected == true

    private fun pkt(vararg b: Int) = byteArrayOf(0x04, 0x00, 0x04, 0x00, 0x09, 0x00, *b.map { it.toByte() }.toByteArray(), 0, 0, 0)

    fun connect(): String {
        val ad: BluetoothAdapter = (ctx.getSystemService(Context.BLUETOOTH_SERVICE) as BluetoothManager).adapter
        val dev = ad.bondedDevices.firstOrNull { it.name?.contains("AirPods", true) == true }
            ?: return "Aucun AirPods jumelé. Jumelez-les d'abord dans les réglages Bluetooth."
        return try {
            val s = dev.createInsecureL2capChannel(0x1001)
            s.connect()
            socket = s
            deviceName = dev.name
            val o = s.outputStream
            o.write(byteArrayOf(0,0,4,0,1,0,2,0,0,0,0,0,0,0,0,0))
            o.write(byteArrayOf(4,0,4,0,0x4D,0,0xFF.toByte(),0,0,0,0,0,0,0))
            o.write(byteArrayOf(4,0,4,0,0x0F,0,0xFF.toByte(),0xFF.toByte(),0xFF.toByte(),0xFF.toByte()))
            o.flush()
            startReader(s)
            "Connecté à ${dev.name}"
        } catch (e: Exception) {
            "Connexion impossible (${e.message}). Certains téléphones exigent root ou un correctif Bluetooth."
        }
    }

    private fun startReader(s: BluetoothSocket) = Thread {
        val buf = ByteArray(512)
        try {
            while (true) {
                val n = s.inputStream.read(buf); if (n < 0) break
                if (n > 8 && buf[4].toInt() == 4 && buf[6].toInt() == 5) {
                    val c = buf[7].toInt()
                    for (i in 0 until c) {
                        val o = 8 + i * 5; if (o + 3 >= n) break
                        val lvl = buf[o + 2].toInt(); val chg = buf[o + 3].toInt() == 1
                        when (buf[o].toInt()) {
                            4 -> { AirPodsState.left = lvl; AirPodsState.leftChg = chg }
                            2 -> { AirPodsState.right = lvl; AirPodsState.rightChg = chg }
                            8 -> { AirPodsState.case = lvl; AirPodsState.caseChg = chg }
                        }
                    }
                }
            }
        } catch (_: Exception) {}
    }.start()

    private fun send(b: ByteArray) { try { socket?.outputStream?.write(b); socket?.outputStream?.flush() } catch (_: Exception) {} }
    private fun bool(code: Int, on: Boolean) = send(pkt(code, if (on) 1 else 2))

    fun setListeningMode(mode: Int) = send(pkt(0x0D, mode))
    fun setConversationAwareness(on: Boolean) = bool(0x28, on)
    fun setEarDetection(on: Boolean) = bool(0x0A, on)
    fun setAdaptiveVolume(on: Boolean) = bool(0x26, on)
    fun setLoudSoundReduction(on: Boolean) = bool(0x25, on)
    fun setOneAirPodANC(on: Boolean) = bool(0x1B, on)
    fun setAdaptiveLevel(percent: Int) = send(pkt(0x2E, percent.coerceIn(0, 100)))
    fun setMic(mode: Int) = send(pkt(0x01, mode))
    fun close() { try { socket?.close() } catch (_: Exception) {}; socket = null }
}
