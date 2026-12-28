package com.example.scrollstop

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Intent
import android.content.pm.ServiceInfo
import android.net.VpnService
import android.os.Build
import android.os.ParcelFileDescriptor
import android.util.Log
import androidx.core.app.NotificationCompat
import java.io.FileInputStream
import java.io.FileOutputStream
import java.net.DatagramPacket
import java.net.DatagramSocket
import java.net.InetAddress
import java.util.concurrent.Executors

class ScrollStopVpnService : VpnService() {

    companion object {
        const val ACTION_START = "com.example.scrollstop.START_VPN"
        const val ACTION_STOP = "com.example.scrollstop.STOP_VPN"
        private const val CHANNEL_VPN = "scrollstop_vpn"
        private const val CHANNEL_BLOCKED = "scrollstop_blocked"
        private const val NOTIF_VPN_ID = 2001
        private const val NOTIF_BLOCKED_ID = 2002
        private const val VPN_ADDRESS = "10.111.222.1"
        private const val VPN_DNS = "10.111.222.2"
        private const val UPSTREAM_PRIMARY = "1.1.1.1"
        private const val UPSTREAM_FALLBACK = "8.8.8.8"
        private const val TAG = "ScrollStopVPN"
    }

    private var vpnInterface: ParcelFileDescriptor? = null
    @Volatile private var running = false
    private var tunThread: Thread? = null
    private val forwardPool = Executors.newFixedThreadPool(8)
    private var lastBlockNotifTime = 0L

    override fun onCreate() {
        super.onCreate()
        BlockRuleStore.load(this)
        createNotificationChannels()
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        if (intent?.action == ACTION_STOP) {
            stopVpn()
            stopSelf()
            return START_NOT_STICKY
        }
        startAsForeground()
        if (!running) {
            startVpn()
        }
        return START_STICKY
    }

    override fun onRevoke() {
        stopVpn()
        super.onRevoke()
    }

    override fun onDestroy() {
        stopVpn()
        forwardPool.shutdownNow()
        super.onDestroy()
    }

    private fun startAsForeground() {
        val notif = buildVpnNotification("로컬 DNS 필터가 SNS 접속을 보호 중입니다.")
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.UPSIDE_DOWN_CAKE) {
            startForeground(
                NOTIF_VPN_ID,
                notif,
                ServiceInfo.FOREGROUND_SERVICE_TYPE_SPECIAL_USE
            )
        } else {
            startForeground(NOTIF_VPN_ID, notif)
        }
    }

    private fun startVpn() {
        try {
            val builder = Builder()
                .setSession("ScrollStop DNS Filter")
                .addAddress(VPN_ADDRESS, 32)
                .addDnsServer(VPN_DNS)
                .addRoute(VPN_DNS, 32)
                .setMtu(1500)

            try {
                // Exclude ScrollStop itself so upstream DNS requests never loop
                builder.addDisallowedApplication(packageName)
            } catch (_: Exception) {}

            vpnInterface = builder.establish() ?: run {
                BlockRuleStore.setVpnRunning(false)
                stopSelf()
                return
            }

            running = true
            BlockRuleStore.setVpnRunning(true)

            val pfd = vpnInterface!!
            tunThread = Thread({
                val input = FileInputStream(pfd.fileDescriptor)
                val output = FileOutputStream(pfd.fileDescriptor)
                val writeLock = Any()
                val packet = ByteArray(32767)

                while (running) {
                    val len = try {
                        input.read(packet)
                    } catch (_: Exception) {
                        break
                    }
                    if (len <= 0) continue

                    val parsed = DnsPacketCodec.parseIpv4UdpDnsQuery(packet, len) ?: continue
                    val matchedRule = BlockRuleStore.matchBlockedRule(parsed.queryDomain)

                    if (matchedRule != null) {
                        val nxDns = DnsPacketCodec.buildNxDomainDnsResponse(parsed)
                        val respPacket = DnsPacketCodec.wrapDnsResponseInIpv4Udp(parsed, nxDns)
                        synchronized(writeLock) {
                            try {
                                output.write(respPacket)
                            } catch (_: Exception) {}
                        }
                        BlockRuleStore.recordDnsEvent(
                            applicationContext,
                            DnsLogEntry(
                                domain = parsed.queryDomain,
                                queryType = parsed.queryTypeName,
                                blocked = true,
                                matchedRule = matchedRule.name,
                                timestampMs = System.currentTimeMillis()
                            )
                        )
                        maybeNotifyBlocked(matchedRule.name, parsed.queryDomain)
                    } else {
                        forwardPool.execute {
                            val upstreamResp = forwardDnsQuery(parsed.dnsPayload)
                            if (upstreamResp != null) {
                                val respPacket = DnsPacketCodec.wrapDnsResponseInIpv4Udp(parsed, upstreamResp)
                                synchronized(writeLock) {
                                    try {
                                        output.write(respPacket)
                                    } catch (_: Exception) {}
                                }
                            }
                            BlockRuleStore.recordDnsEvent(
                                applicationContext,
                                DnsLogEntry(
                                    domain = parsed.queryDomain,
                                    queryType = parsed.queryTypeName,
                                    blocked = false,
                                    matchedRule = null,
                                    timestampMs = System.currentTimeMillis()
                                )
                            )
                        }
                    }
                }
            }, "ScrollStopTunReader")
            tunThread?.start()
        } catch (e: Exception) {
            Log.e(TAG, "Failed to start ScrollStop VPN", e)
            stopVpn()
            stopSelf()
        }
    }

    private fun forwardDnsQuery(query: ByteArray): ByteArray? {
        for (server in listOf(UPSTREAM_PRIMARY, UPSTREAM_FALLBACK)) {
            var socket: DatagramSocket? = null
            try {
                socket = DatagramSocket()
                protect(socket)
                socket.soTimeout = 2500
                val addr = InetAddress.getByName(server)
                socket.send(DatagramPacket(query, query.size, addr, 53))
                val recvBuf = ByteArray(4096)
                val recvPacket = DatagramPacket(recvBuf, recvBuf.size)
                socket.receive(recvPacket)
                return recvBuf.copyOf(recvPacket.length)
            } catch (_: Exception) {
                // try fallback resolver
            } finally {
                try { socket?.close() } catch (_: Exception) {}
            }
        }
        return null
    }

    private fun stopVpn() {
        running = false
        try { vpnInterface?.close() } catch (_: Exception) {}
        vpnInterface = null
        try { tunThread?.join(500) } catch (_: Exception) {}
        tunThread = null
        BlockRuleStore.setVpnRunning(false)
    }

    private fun createNotificationChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_VPN, getString(R.string.notif_channel_vpn), NotificationManager.IMPORTANCE_LOW)
            )
            nm.createNotificationChannel(
                NotificationChannel(CHANNEL_BLOCKED, getString(R.string.notif_channel_blocked), NotificationManager.IMPORTANCE_HIGH)
            )
        }
    }

    private fun buildVpnNotification(text: String): Notification {
        val openIntent = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val stopIntent = PendingIntent.getService(
            this, 1,
            Intent(this, ScrollStopVpnService::class.java).apply { action = ACTION_STOP },
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_VPN)
            .setSmallIcon(R.drawable.ic_app_logo)
            .setContentTitle("ScrollStop 보호 실행 중")
            .setContentText(text)
            .setOngoing(true)
            .setContentIntent(openIntent)
            .addAction(0, "보호 중지", stopIntent)
            .build()
    }

    private fun maybeNotifyBlocked(ruleName: String, domain: String) {
        val now = System.currentTimeMillis()
        if (now - lastBlockNotifTime < 4000L) return
        lastBlockNotifTime = now

        val openIntent = PendingIntent.getActivity(
            this, 2, Intent(this, MainActivity::class.java), PendingIntent.FLAG_IMMUTABLE
        )
        val notif = NotificationCompat.Builder(this, CHANNEL_BLOCKED)
            .setSmallIcon(R.drawable.ic_app_logo)
            .setContentTitle("$ruleName 접속 차단됨")
            .setContentText("$domain 요청을 ScrollStop DNS 필터가 막았습니다.")
            .setPriority(NotificationCompat.PRIORITY_HIGH)
            .setAutoCancel(true)
            .setContentIntent(openIntent)
            .build()
        getSystemService(NotificationManager::class.java).notify(NOTIF_BLOCKED_ID, notif)
    }
}
