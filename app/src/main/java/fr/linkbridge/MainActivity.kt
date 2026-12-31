package fr.linkbridge

import android.app.Activity
import android.app.AlertDialog
import android.content.Context
import android.content.Intent
import android.content.res.Configuration
import android.net.nsd.NsdManager
import android.net.nsd.NsdServiceInfo
import android.os.Bundle
import android.view.Gravity
import android.view.ViewGroup
import android.widget.Button
import android.widget.LinearLayout
import android.widget.TextView
import org.json.JSONObject
import java.io.BufferedReader
import java.io.InputStreamReader
import java.net.ServerSocket
import java.net.URLDecoder
import java.net.HttpURLConnection
import java.net.InetAddress
import java.net.InetSocketAddress
import java.net.Socket
import java.net.URL
import java.nio.charset.StandardCharsets
import java.util.concurrent.Executors

class MainActivity : Activity() {
    private val serviceType = "_linkbridge._tcp."
    private var nsd: NsdManager? = null
    private var discovery: NsdManager.DiscoveryListener? = null
    private var server: ServerSocket? = null
    private val io = Executors.newCachedThreadPool()
    private lateinit var status: TextView
    private var isTv = false

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        isTv = (resources.configuration.uiMode and Configuration.UI_MODE_TYPE_MASK) == Configuration.UI_MODE_TYPE_TELEVISION
        nsd = getSystemService(Context.NSD_SERVICE) as NsdManager
        if (isTv) showTvUi() else showPhoneUi()
        if (isTv) startReceiver()
        handleShare(intent)
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleShare(intent)
    }

    private fun baseLayout(title: String, subtitle: String): LinearLayout {
        val layout = LinearLayout(this).apply {
            orientation = LinearLayout.VERTICAL
            gravity = Gravity.CENTER
            setPadding(32, 32, 32, 32)
        }
        layout.addView(TextView(this).apply { text = title; textSize = 26f; gravity = Gravity.CENTER })
        layout.addView(TextView(this).apply { text = subtitle; textSize = 16f; gravity = Gravity.CENTER; setPadding(0, 18, 0, 18) })
        return layout
    }

    private fun showTvUi() {
        val layout = baseLayout(getString(R.string.tv_title), getString(R.string.tv_subtitle))
        status = TextView(this).apply { text = getString(R.string.receiver_starting); textSize = 18f; gravity = Gravity.CENTER }
        layout.addView(status)
        setContentView(layout)
    }

    private fun showPhoneUi() {
        val layout = baseLayout(getString(R.string.phone_subtitle_title), getString(R.string.phone_subtitle))
        status = TextView(this).apply { text = getString(R.string.waiting_for_link); textSize = 16f; gravity = Gravity.CENTER }
        layout.addView(status)
        setContentView(layout)
    }

    private fun startReceiver() {
        io.execute {
            try {
                // Let the OS choose an available TCP port, then advertise that exact port via mDNS.
                val listeningSocket = ServerSocket()
                listeningSocket.reuseAddress = true
                listeningSocket.bind(InetSocketAddress(0))
                server = listeningSocket
                val listeningPort = listeningSocket.localPort
                runOnUiThread { status.text = getString(R.string.receiver_ready, listeningPort) }
                nsd?.registerService(NsdServiceInfo().apply {
                    serviceName = "LinkBridge TV"
                    serviceType = this@MainActivity.serviceType
                    setPort(listeningPort)
                }, NsdManager.PROTOCOL_DNS_SD, object : NsdManager.RegistrationListener {
                    override fun onServiceRegistered(info: NsdServiceInfo) {}
                    override fun onRegistrationFailed(info: NsdServiceInfo, errorCode: Int) {
                        runOnUiThread { status.text = getString(R.string.network_advertising_error, errorCode) }
                    }
                    override fun onServiceUnregistered(info: NsdServiceInfo) {}
                    override fun onUnregistrationFailed(info: NsdServiceInfo, errorCode: Int) {}
                })
                while (!listeningSocket.isClosed) {
                    val client = listeningSocket.accept()
                    io.execute { receive(client) }
                }
            } catch (e: Exception) {
                runOnUiThread {
                    if (::status.isInitialized) status.text = getString(R.string.receiver_unavailable, e.javaClass.simpleName, e.message ?: "")
                }
            }
        }
    }

    private fun receive(socket: Socket) {
        socket.use { s ->
            try {
                val reader = BufferedReader(InputStreamReader(s.getInputStream(), StandardCharsets.UTF_8))
                val requestLine = reader.readLine() ?: return
                var length = 0
                while (true) {
                    val line = reader.readLine() ?: break
                    if (line.isEmpty()) break
                    if (line.startsWith("Content-Length:", true)) length = line.substringAfter(":").trim().toIntOrNull() ?: 0
                }
                if (!requestLine.startsWith("POST /link ")) {
                    respond(s, 404, "Not found"); return
                }
                val chars = CharArray(length.coerceIn(0, 8192))
                var read = 0
                while (read < chars.size) {
                    val n = reader.read(chars, read, chars.size - read)
                    if (n <= 0) break
                    read += n
                }
                val link = JSONObject(String(chars, 0, read)).optString("url")
                val uri = android.net.Uri.parse(link)
                if (uri.scheme !in listOf("http", "https") || uri.host.isNullOrBlank()) {
                    respond(s, 400, "Invalid URL"); return
                }
                respond(s, 200, "Opening")
                runOnUiThread {
                    val view = Intent(Intent.ACTION_VIEW, uri).addCategory(Intent.CATEGORY_BROWSABLE)
                    try {
                        startActivity(Intent.createChooser(view, getString(R.string.open_link_with)))
                    } catch (_: Exception) {
                        status.text = getString(R.string.no_compatible_app)
                    }
                }
            } catch (_: Exception) {
                try { respond(s, 400, "Bad request") } catch (_: Exception) {}
            }
        }
    }

    private fun respond(socket: Socket, code: Int, body: String) {
        val bytes = body.toByteArray(StandardCharsets.UTF_8)
        val out = socket.getOutputStream()
        out.write(("HTTP/1.1 $code OK\r\nContent-Type: text/plain; charset=utf-8\r\nContent-Length: ${bytes.size}\r\nConnection: close\r\n\r\n").toByteArray())
        out.write(bytes); out.flush()
    }

    private fun handleShare(i: Intent?) {
        if (isTv || i?.action != Intent.ACTION_SEND) return
        val shared = i.getStringExtra(Intent.EXTRA_TEXT)?.trim().orEmpty()
        val candidate = Regex("https?://\\S+", RegexOption.IGNORE_CASE).find(shared)?.value?.trimEnd('.', ',', ')', ']') ?: shared
        val uri = android.net.Uri.parse(candidate)
        if (uri.scheme !in listOf("http", "https") || uri.host.isNullOrBlank()) {
            status.text = getString(R.string.shared_content_no_link)
            return
        }
        status.text = getString(R.string.searching_google_tv)
        discoverAndSend(candidate)
    }

    private fun discoverAndSend(link: String) {
        val found = mutableListOf<NsdServiceInfo>()
        val manager = nsd ?: return
        val listener = object : NsdManager.DiscoveryListener {
            override fun onDiscoveryStarted(type: String) {}
            override fun onServiceFound(info: NsdServiceInfo) {
                if (info.serviceType.trimEnd('.') == serviceType.trimEnd('.')) {
                    manager.resolveService(info, object : NsdManager.ResolveListener {
                        override fun onResolveFailed(service: NsdServiceInfo, errorCode: Int) {}
                        override fun onServiceResolved(service: NsdServiceInfo) {
                            synchronized(found) { found.add(service) }
                        }
                    })
                }
            }
            override fun onServiceLost(info: NsdServiceInfo) {}
            override fun onDiscoveryStopped(type: String) {}
            override fun onStartDiscoveryFailed(type: String, errorCode: Int) { finishDiscovery(manager, this, found, link) }
            override fun onStopDiscoveryFailed(type: String, errorCode: Int) {}
        }
        discovery = listener
        try {
            manager.discoverServices(serviceType, NsdManager.PROTOCOL_DNS_SD, listener)
            io.execute {
                Thread.sleep(1800)
                try { manager.stopServiceDiscovery(listener) } catch (_: Exception) {}
                val list = synchronized(found) { found.toList() }
                runOnUiThread {
                    if (list.isEmpty()) {
                        status.text = getString(R.string.google_tv_not_found)
                    } else if (list.size == 1) send(list[0], link) else {
                        AlertDialog.Builder(this).setTitle(getString(R.string.choose_tv))
                            .setItems(list.map { it.serviceName }.toTypedArray()) { _, which -> send(list[which], link) }
                            .setNegativeButton(getString(R.string.cancel), null).show()
                    }
                }
            }
        } catch (e: Exception) { status.text = getString(R.string.network_detection_failed, e.message ?: "") }
    }

    private fun finishDiscovery(m: NsdManager, l: NsdManager.DiscoveryListener, found: List<NsdServiceInfo>, link: String) {
        try { m.stopServiceDiscovery(l) } catch (_: Exception) {}
        runOnUiThread { status.text = getString(R.string.google_tv_search_failed) }
    }

    private fun send(device: NsdServiceInfo, link: String) {
        status.text = getString(R.string.sending_to_device, device.serviceName)
        io.execute {
            try {
                val address = device.host ?: throw Exception(getString(R.string.address_not_found))
                val conn = URL("http://${address.hostAddress}:${device.port}/link").openConnection() as HttpURLConnection
                conn.requestMethod = "POST"
                conn.connectTimeout = 4000; conn.readTimeout = 4000
                conn.doOutput = true
                conn.setRequestProperty("Content-Type", "application/json; charset=utf-8")
                conn.outputStream.use { it.write(JSONObject().put("url", link).toString().toByteArray(StandardCharsets.UTF_8)) }
                val code = conn.responseCode
                runOnUiThread { status.text = if (code == 200) getString(R.string.link_sent, device.serviceName) else getString(R.string.send_failed_code, code) }
                conn.disconnect()
            } catch (e: Exception) {
                runOnUiThread { status.text = getString(R.string.send_failed, e.message ?: "") }
            }
        }
    }

    override fun onDestroy() {
        try { server?.close() } catch (_: Exception) {}
        try { discovery?.let { nsd?.stopServiceDiscovery(it) } } catch (_: Exception) {}
        super.onDestroy()
    }
}
