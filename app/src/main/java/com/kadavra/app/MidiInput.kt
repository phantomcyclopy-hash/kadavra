package com.kadavra.app

import android.content.Context
import android.content.pm.PackageManager
import android.media.midi.MidiDevice
import android.media.midi.MidiDeviceInfo
import android.media.midi.MidiManager
import android.media.midi.MidiOutputPort
import android.media.midi.MidiReceiver
import com.kadavra.cindy.MidiParser
import com.kadavra.diag.CrashLog
import kotlinx.coroutines.flow.update

/**
 * MIDI notes in (F5.6), through `android.media.midi` (USB and Bluetooth MIDI devices the system knows; API 23+): every
 * device with an output port is opened, and its notes go to CINDY (the selected instrument track, see
 * [CindyController.midiNote]). Devices plugged in later are picked up; the panel shows their names.
 */
class MidiInput(private val h: SessionHost) {
    private var manager: MidiManager? = null
    private val open = HashMap<Int, Pair<MidiDevice, MidiOutputPort>>()
    private val names = HashMap<Int, String>()
    private var callback: MidiManager.DeviceCallback? = null

    @Suppress("DEPRECATION")
    fun start(context: Context) {
        try {
            if (!context.packageManager.hasSystemFeature(PackageManager.FEATURE_MIDI)) { publish("no MIDI on this device"); return }
            val m = context.getSystemService(Context.MIDI_SERVICE) as? MidiManager ?: run { publish("no MIDI on this device"); return }
            manager = m
            for (info in m.getDevices()) openDevice(m, info)
            val cb = object : MidiManager.DeviceCallback() {
                override fun onDeviceAdded(device: MidiDeviceInfo) { openDevice(m, device) }
                override fun onDeviceRemoved(device: MidiDeviceInfo) { closeDevice(device.getId()) }
            }
            callback = cb
            m.registerDeviceCallback(cb, null)
            publish(null)
        } catch (e: Exception) {
            CrashLog.crumb("midi start failed: ${e.javaClass.simpleName}")
            publish("MIDI unavailable")
        }
    }

    private fun openDevice(m: MidiManager, info: MidiDeviceInfo) {
        if (info.getOutputPortCount() < 1 || open.containsKey(info.getId())) return
        val name = info.getProperties().getString(MidiDeviceInfo.PROPERTY_NAME) ?: "MIDI ${info.getId()}"
        m.openDevice(info, MidiManager.OnDeviceOpenedListener { dev ->
            if (dev == null) return@OnDeviceOpenedListener
            val port = dev.openOutputPort(0) ?: run { try { dev.close() } catch (_: Exception) {}; return@OnDeviceOpenedListener }
            // 1.9.2: through MPE (per-note bend and pressure; plain pitch bend and aftertouch too)
            val parser = MidiParser(-1, com.kadavra.cindy.MpeRouter(object : com.kadavra.cindy.MpeRouter.Out {
                override fun noteOn(note: Int, velocity: Float) = h.cindy.midiNote(true, note, velocity)
                override fun noteOff(note: Int) = h.cindy.midiNote(false, note, 0f)
                override fun allOff() = h.cindy.midiAllOff()
                override fun noteBend(note: Int, semis: Float) = h.cindy.midiBend(note, semis)
                override fun noteGain(note: Int, gain: Float) = h.cindy.midiGain(note, gain)
                override fun bendAll(semis: Float) = h.cindy.midiBendAll(semis)
                override fun notePressure(note: Int, value: Float) = h.cindy.midiPressure(note, value)
                override fun noteTimbre(note: Int, value: Float) = h.cindy.midiTimbre(note, value)
            }))
            port.connect(object : MidiReceiver() {
                override fun onSend(msg: ByteArray, offset: Int, count: Int, timestamp: Long) = parser.feed(msg, offset, count)
            })
            synchronized(this) { open[info.getId()] = dev to port; names[info.getId()] = name }
            CrashLog.crumb("midi open $name")
            publish(null)
        }, null)
    }

    private fun closeDevice(id: Int) {
        val d = synchronized(this) { names.remove(id); open.remove(id) } ?: return
        try { d.second.close() } catch (_: Exception) {}
        try { d.first.close() } catch (_: Exception) {}
        publish(null)
    }

    fun stop() {
        callback?.let { cb -> try { manager?.unregisterDeviceCallback(cb) } catch (_: Exception) {} }
        for (id in synchronized(this) { open.keys.toList() }) closeDevice(id)
    }

    private fun publish(problem: String?) {
        val text = problem ?: synchronized(this) { if (names.isEmpty()) "no MIDI device" else names.values.joinToString(", ") }
        h._ui.update { it.copy(cindy = it.cindy.copy(midi = text)) }
    }
}
