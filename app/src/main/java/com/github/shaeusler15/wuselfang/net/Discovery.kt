package com.github.shaeusler15.wuselfang.net

import android.content.Context
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.net.wifi.WifiManager
import android.os.Build
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.github.shaeusler15.wuselfang.core.ModifierSettings

/**
 * Offene Spiele im WLAN finden bzw. das eigene Spiel ankündigen
 * (mDNS/NSD, Diensttyp _wuselfang._tcp). Alles sauber abmelden und
 * den MulticastLock wieder freigeben – sonst saugt es Akku.
 */

data class FoundGame(
    val serviceName: String,
    val hostName: String,
    val ip: String,
    val port: Int,
    /** Vom Host angekündigte Extras (alter Host: keine). */
    val modifiers: ModifierSettings = ModifierSettings.NONE
)

internal fun acquireMulticastLock(context: Context): WifiManager.MulticastLock? {
    return try {
        val wifi = context.applicationContext
            .getSystemService(Context.WIFI_SERVICE) as? WifiManager
        wifi?.createMulticastLock("wuselfang")?.apply {
            setReferenceCounted(false)
            acquire()
        }
    } catch (e: Exception) {
        null
    }
}

internal fun releaseMulticastLock(lock: WifiManager.MulticastLock?) {
    try {
        if (lock?.isHeld == true) lock.release()
    } catch (e: Exception) {
        // egal
    }
}

/** Kündigt das eigene Spiel im WLAN an (Host-Seite). */
class GameAdvertiser(context: Context) {
    private val appContext = context.applicationContext
    private val nsdManager =
        appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private var listener: NsdManager.RegistrationListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    // NSD kann Attribute nicht ändern: Bei neuer Modifier-Auswahl
    // wird ab- und neu angemeldet. Die neue Anmeldung wartet auf
    // die Abmelde-Bestätigung, damit der Dienstname nicht doppelt
    // vergeben wird (sonst hängt Android ein „(2)“ dran).
    private val lock = Any()
    private var pendingInfo: NsdServiceInfo? = null
    private var unregistering = false

    fun start(
        hostName: String,
        modifiers: ModifierSettings = ModifierSettings.NONE,
        port: Int = Protocol.PORT
    ) {
        val manager = nsdManager ?: return
        if (multicastLock == null) {
            multicastLock = acquireMulticastLock(appContext)
        }
        val info = NsdServiceInfo().apply {
            serviceName = "Wuselfang von ${hostName.ifBlank { "Wusel" }.take(24)}"
            serviceType = Protocol.SERVICE_TYPE
            this.port = port
            setAttribute("host", hostName.ifBlank { "Wusel" })
            // Extras als Maske, damit Beitretende sie vorher sehen.
            setAttribute("mod", modifiers.toMask().toString())
        }
        synchronized(lock) {
            pendingInfo = info
            val old = listener
            if (old != null) {
                listener = null
                unregistering = true
                try {
                    manager.unregisterService(old)
                } catch (e: Exception) {
                    unregistering = false
                    registerLocked(manager)
                }
            } else if (!unregistering) {
                registerLocked(manager)
            }
            // Sonst läuft eine Abmeldung: Deren Callback meldet
            // die wartende neue Info danach an.
        }
    }

    /** Wartende Info anmelden; [lock] muss gehalten sein. */
    private fun registerLocked(manager: NsdManager) {
        val info = pendingInfo ?: return
        pendingInfo = null
        val registrationListener = object : NsdManager.RegistrationListener {
            override fun onServiceRegistered(serviceInfo: NsdServiceInfo) = Unit
            override fun onRegistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                synchronized(lock) {
                    if (listener === this) listener = null
                }
            }
            override fun onServiceUnregistered(serviceInfo: NsdServiceInfo) {
                synchronized(lock) {
                    unregistering = false
                    if (pendingInfo != null) registerLocked(manager)
                }
            }
            override fun onUnregistrationFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                synchronized(lock) {
                    unregistering = false
                    if (pendingInfo != null) registerLocked(manager)
                }
            }
        }
        listener = registrationListener
        try {
            manager.registerService(
                info, NsdManager.PROTOCOL_DNS_SD, registrationListener
            )
        } catch (e: Exception) {
            // Discovery ist Komfort – IP/Raumcode gehen immer.
            listener = null
        }
    }

    fun stop() {
        synchronized(lock) {
            pendingInfo = null
            val current = listener
            listener = null
            if (current != null) {
                unregistering = true
                try {
                    nsdManager?.unregisterService(current)
                } catch (e: Exception) {
                    unregistering = false
                }
            }
        }
        releaseMulticastLock(multicastLock)
        multicastLock = null
    }
}

/** Sucht offene Spiele im WLAN (Client-Seite). */
class GameBrowser(context: Context) {
    private val appContext = context.applicationContext
    private val nsdManager =
        appContext.getSystemService(Context.NSD_SERVICE) as? NsdManager
    private var discoveryListener: NsdManager.DiscoveryListener? = null
    private var multicastLock: WifiManager.MulticastLock? = null

    var games: List<FoundGame> by mutableStateOf(emptyList())
        private set

    var searching: Boolean by mutableStateOf(false)
        private set

    // NSD kann (vor Android 14) nur einen Dienst gleichzeitig auflösen,
    // deshalb eine kleine Warteschlange.
    private val resolveQueue = java.util.ArrayDeque<NsdServiceInfo>()
    private var resolving = false
    private val queueLock = Any()

    fun start() {
        stop()
        val manager = nsdManager ?: return
        multicastLock = acquireMulticastLock(appContext)
        searching = true
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(serviceType: String) = Unit

            override fun onServiceFound(serviceInfo: NsdServiceInfo) {
                if (!serviceInfo.serviceType.contains("wuselfang")) return
                synchronized(queueLock) {
                    resolveQueue.addLast(serviceInfo)
                }
                resolveNext()
            }

            override fun onServiceLost(serviceInfo: NsdServiceInfo) {
                games = games.filter { it.serviceName != serviceInfo.serviceName }
            }

            override fun onDiscoveryStopped(serviceType: String) = Unit

            override fun onStartDiscoveryFailed(serviceType: String, errorCode: Int) {
                searching = false
            }

            override fun onStopDiscoveryFailed(serviceType: String, errorCode: Int) = Unit
        }
        discoveryListener = listener
        try {
            manager.discoverServices(
                Protocol.SERVICE_TYPE, NsdManager.PROTOCOL_DNS_SD, listener
            )
        } catch (e: Exception) {
            searching = false
        }
    }

    fun stop() {
        val current = discoveryListener
        discoveryListener = null
        searching = false
        synchronized(queueLock) {
            resolveQueue.clear()
            resolving = false
        }
        if (current != null) {
            try {
                nsdManager?.stopServiceDiscovery(current)
            } catch (e: Exception) {
                // war schon gestoppt
            }
        }
        releaseMulticastLock(multicastLock)
        multicastLock = null
    }

    private fun resolveNext() {
        val manager = nsdManager ?: return
        val next: NsdServiceInfo
        synchronized(queueLock) {
            if (resolving) return
            next = resolveQueue.pollFirst() ?: return
            resolving = true
        }
        val resolveListener = object : NsdManager.ResolveListener {
            override fun onResolveFailed(serviceInfo: NsdServiceInfo, errorCode: Int) {
                synchronized(queueLock) { resolving = false }
                resolveNext()
            }

            override fun onServiceResolved(serviceInfo: NsdServiceInfo) {
                synchronized(queueLock) { resolving = false }
                val ip = extractIp(serviceInfo)
                if (ip != null) {
                    val hostName = try {
                        val raw = serviceInfo.attributes["host"]
                        if (raw != null) String(raw, Charsets.UTF_8) else null
                    } catch (e: Exception) {
                        null
                    } ?: serviceInfo.serviceName
                        .removePrefix("Wuselfang von ")
                        .ifBlank { "Wusel" }
                    // Extras des Hosts (alter Host: kein Attribut).
                    val modifiers = try {
                        serviceInfo.attributes["mod"]?.let { raw ->
                            String(raw, Charsets.UTF_8).toIntOrNull()
                        }
                    } catch (e: Exception) {
                        null
                    }
                    val game = FoundGame(
                        serviceName = serviceInfo.serviceName,
                        hostName = hostName,
                        ip = ip,
                        port = serviceInfo.port,
                        modifiers = ModifierSettings.fromMask(modifiers)
                    )
                    games = (games.filter { it.serviceName != game.serviceName } + game)
                        .sortedBy { it.hostName.lowercase() }
                }
                resolveNext()
            }
        }
        try {
            @Suppress("DEPRECATION")
            manager.resolveService(next, resolveListener)
        } catch (e: Exception) {
            synchronized(queueLock) { resolving = false }
            resolveNext()
        }
    }

    private fun extractIp(serviceInfo: NsdServiceInfo): String? {
        if (Build.VERSION.SDK_INT >= 34) {
            val addresses = serviceInfo.hostAddresses
            val ipv4 = addresses.firstOrNull { it.hostAddress?.contains('.') == true }
            if (ipv4 != null) return ipv4.hostAddress
        }
        @Suppress("DEPRECATION")
        return serviceInfo.host?.hostAddress
    }
}
