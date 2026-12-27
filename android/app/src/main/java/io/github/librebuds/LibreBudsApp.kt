// LibreBuds - Copyright (C) 2026 LibreBuds contributors - SPDX-License-Identifier: GPL-3.0-or-later
package io.github.librebuds

import android.app.Application
import android.bluetooth.BluetoothManager
import android.content.Context
import android.os.StrictMode
import android.provider.Settings
import io.github.librebuds.automation.AutomationBroadcaster
import io.github.librebuds.beacon.BeaconScanner
import io.github.librebuds.bt.AudioProfiles
import io.github.librebuds.bt.LinkFactory
import io.github.librebuds.bt.RfcommLinkFactory
import io.github.librebuds.bt.isAudioConnected
import io.github.librebuds.diag.EventLog
import io.github.librebuds.diag.FrameLog
import io.github.librebuds.profile.ProfileAssets
import io.github.librebuds.protocol.profile.Profile
import io.github.librebuds.protocol.profile.ProfileRegistry
import io.github.librebuds.session.BudsController
import io.github.librebuds.service.BudsService
import io.github.librebuds.state.AppPreferences
import io.github.librebuds.state.BudsRepository
import io.github.librebuds.state.BudsState
import io.github.librebuds.state.DemoBudsRepository
import io.github.librebuds.state.LinkState
import io.github.librebuds.state.PairHistory
import io.github.librebuds.state.PersistedState
import io.github.librebuds.state.StateStore
import io.github.librebuds.widget.WidgetUpdater
import kotlinx.coroutines.FlowPreview
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.flow.debounce
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.drop
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import java.io.IOException

class LibreBudsApp : Application() {
    /** What screens, tile and widgets show: the controller, or demo data in debug builds when enabled. */
    lateinit var repository: BudsRepository
        private set

    /** The Bluetooth session; the connection service drives it. */
    lateinit var controller: BudsController
        private set

    /** Device profiles bundled as assets; loaded once for the controller and the pair detection. */
    lateinit var registry: ProfileRegistry
        private set

    /** The bundled profile with [id], or the generic one when no profile has it. */
    fun profile(id: String): Profile = registry.profiles.firstOrNull { it.id == id } ?: ProfileRegistry.GENERIC

    /** Recent raw frames for the diagnostics export. */
    lateinit var frameLog: FrameLog
        private set

    /** Recent connection events for the diagnostics export; ready before onCreate, so receivers can always record. */
    val eventLog = EventLog()

    /**
     * Lives as long as the process and is confined to the main thread; hosts the controller, the
     * widget updater and connect attempts, which must outlive the service that started them.
     */
    val appScope = MainScope()

    override fun onCreate() {
        super.onCreate()
        if (BuildConfig.DEBUG) watchMainThread()
        frameLog = FrameLog()
        registry = ProfileAssets.load(this)
        val adapter = getSystemService(BluetoothManager::class.java)?.adapter
        val stateStore = StateStore(this)
        val pairHistory = PairHistory(this)
        val bootCount = readBootCount()
        controller = BudsController(
            linkFactory = adapter?.let(::RfcommLinkFactory) ?: LinkFactory { throw IOException("No Bluetooth adapter") },
            registry = registry,
            scope = appScope,
            isAudioConnected = ::isAudioConnected,
            frameLog = frameLog,
            eventLog = eventLog,
            // Whether audio to the earbuds is up is not known yet: the profile proxies answer later.
            // A stored take-over is kept for now and settled in keepAudioConnectionsFresh().
            // A take-over saved in an earlier boot is dropped right here (bootCount differs).
            initial = stateStore.load()?.toBudsState(audioUp = { true }, currentBootCount = bootCount) ?: BudsState(),
            knownVariant = { address -> pairHistory.variants()[address.uppercase()] },
        )
        persistState(stateStore, bootCount)
        rememberVariants(pairHistory)
        val preferences = AppPreferences(this)
        repository = if (BuildConfig.DEBUG && preferences.demoMode) DemoBudsRepository() else controller
        WidgetUpdater(this, repository, appScope).start()
        AutomationBroadcaster(this, repository, appScope).start()
        keepAudioConnectionsFresh()
        // A no-op when already registered in this boot; false without BLUETOOTH_SCAN or with Bluetooth off.
        BeaconScanner.ensureStarted(this)
        BeaconScanner.watchBluetooth(this)
    }

    /**
     * Saves the controller's state (never the demo data) once it has been stable for a second,
     * so the next process starts from the last known values and a take-over outlives a restart.
     * Identical stored values are skipped; most updates still count because they refresh the timestamp.
     */
    @OptIn(FlowPreview::class)
    private fun persistState(store: StateStore, bootCount: Int?) {
        appScope.launch {
            controller.state.drop(1)
                .map { PersistedState.from(it, bootCount) }
                .distinctUntilChanged()
                .debounce(SAVE_DEBOUNCE_MILLIS)
                .collect(store::save)
        }
    }

    /** Keeps each pair's colour variant, for when the controller talks to another pair or to none. */
    private fun rememberVariants(history: PairHistory) {
        appScope.launch {
            controller.state.map { it.address to it.subModelId }.distinctUntilChanged().collect { (address, variant) ->
                if (address != null && variant != null) history.recordVariant(address, variant)
            }
        }
    }

    /** The phone's boot count, or null when the system does not report it. */
    private fun readBootCount(): Int? = try {
        Settings.Global.getInt(contentResolver, Settings.Global.BOOT_COUNT, -1).takeIf { it >= 0 }
    } catch (e: SecurityException) {
        null
    }

    /**
     * Binds the audio profile proxies once for the process and refreshes
     * [io.github.librebuds.bt.AudioConnections] at start and whenever the earbuds connect, so a later
     * link drop can tell a takeover from a disconnect even before any ACL broadcast arrived.
     * Once both audio profiles answered at start, a restored take-over without audio to those
     * earbuds (for example after a reboot) is cleared, so they connect again on their own.
     */
    private fun keepAudioConnectionsFresh() {
        AudioProfiles.acquire(this)
        AudioProfiles.whenComplete { controller.clearTakeOver(keepWhile = ::isAudioConnected) }
        // The service runs only while FreeBuds are connected. In a fresh process (app opened, boot) no
        // ACL broadcast says they already are; the first profile read does, and starts it.
        AudioProfiles.addListener { BudsService.startIfConnected(this) }
        appScope.launch {
            controller.state.map { it.link }.distinctUntilChanged().collect { link ->
                if (link == LinkState.CONNECTED) AudioProfiles.refresh(this@LibreBudsApp)
            }
        }
    }

    /**
     * Debug builds log disk access, slow calls and leaked closeables on the main thread (tag
     * StrictMode), so work that makes the popup stutter shows up in logcat.
     */
    private fun watchMainThread() {
        StrictMode.setThreadPolicy(
            StrictMode.ThreadPolicy.Builder().detectDiskReads().detectDiskWrites().detectNetwork().detectCustomSlowCalls()
                .detectResourceMismatches().detectUnbufferedIo().penaltyLog().build(),
        )
        StrictMode.setVmPolicy(StrictMode.VmPolicy.Builder().detectLeakedClosableObjects().detectLeakedRegistrationObjects().penaltyLog().build())
    }

    companion object {
        private const val SAVE_DEBOUNCE_MILLIS = 1000L

        fun from(context: Context): LibreBudsApp = context.applicationContext as LibreBudsApp
    }
}
