package com.example.prism

import com.example.model.PrismDiscoveredHost
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.async
import kotlinx.coroutines.awaitAll
import kotlinx.coroutines.coroutineScope
import kotlinx.coroutines.sync.Semaphore
import kotlinx.coroutines.sync.withPermit
import kotlinx.coroutines.withContext
import java.net.Inet4Address
import java.net.InetSocketAddress
import java.net.NetworkInterface
import java.net.Socket

object PrismLanScanner {

    fun getLocalIpv4Address(): String? {
        return runCatching {
            NetworkInterface.getNetworkInterfaces()?.toList().orEmpty()
                .filter { it.isUp && !it.isLoopback }
                .flatMap { it.inetAddresses.toList() }
                .filterIsInstance<Inet4Address>()
                .firstOrNull { !it.isLoopbackAddress && it.isSiteLocalAddress }
                ?.hostAddress
        }.getOrNull()
    }

    suspend fun scanForPrismHosts(port: Int = 4455): List<PrismDiscoveredHost> = withContext(Dispatchers.IO) {
        val localIp = getLocalIpv4Address() ?: return@withContext emptyList()
        val prefix = localIp.substringBeforeLast(".", missingDelimiterValue = "")
        if (prefix.isBlank()) return@withContext emptyList()

        val semaphore = Semaphore(36)
        coroutineScope {
            (1..254).map { octet ->
                val targetIp = "$prefix.$octet"
                async {
                    if (targetIp == localIp) return@async null
                    semaphore.withPermit {
                        val start = System.currentTimeMillis()
                        val reachable = runCatching {
                            Socket().use { socket ->
                                socket.connect(InetSocketAddress(targetIp, port), 240)
                                true
                            }
                        }.getOrDefault(false)
                        if (reachable) {
                            PrismDiscoveredHost(
                                host = targetIp,
                                port = port,
                                latencyMs = (System.currentTimeMillis() - start).coerceAtLeast(1L)
                            )
                        } else null
                    }
                }
            }.awaitAll().filterNotNull().sortedBy { it.latencyMs }
        }
    }
}
