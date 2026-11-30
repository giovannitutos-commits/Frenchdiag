package br.com.frenchdiag.data

import android.annotation.SuppressLint
import android.bluetooth.BluetoothManager
import android.bluetooth.BluetoothSocket
import android.content.Context
import kotlinx.coroutines.*
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import java.io.Closeable
import java.io.InputStream
import java.io.OutputStream
import java.net.InetSocketAddress
import java.net.Socket
import java.util.UUID

class ElmClient(private val context: Context, private val onExchange:(ExchangeResult)->Unit = {},private val trace: (String) -> Unit) : Closeable {
    @Volatile private var transport: Closeable? = null
    private var input: InputStream? = null
    private var output: OutputStream? = null
    private val lock = Mutex()
    private var networkCallback:android.net.ConnectivityManager.NetworkCallback?=null
    private var boundNetwork:android.net.Network?=null
    fun noteTpms(message:String){trace("TPMS "+message)}
    internal fun noteOptimization(message:String){trace("CAN: "+message)}
    var supportedPids: Set<String> = emptySet()
        private set
    var canProtocol: Boolean = true
        private set
    @SuppressLint("MissingPermission")
    suspend fun connectBluetooth(address: String) = withContext(Dispatchers.IO) {
        val adapter = context.getSystemService(BluetoothManager::class.java)?.adapter
            ?: error("Este aparelho não possui Bluetooth.")
        check(adapter.isEnabled) { "Ative o Bluetooth nas configurações do Android." }
        val device=adapter.getRemoteDevice(address)
        // Discovery in progress slows or breaks RFCOMM connect; needs BLUETOOTH_ADMIN (API<=30) or BLUETOOTH_SCAN (API>=31); best effort if not granted.
        try{if(adapter.isDiscovering)adapter.cancelDiscovery()}catch(_:Exception){}
        val uuid=UUID.fromString("00001101-0000-1000-8000-00805F9B34FB")
        var failure:Exception?=null
        for(mode in 0..2) {
            currentCoroutineContext().ensureActive()
            val socket=try{when(mode){0->device.createRfcommSocketToServiceRecord(uuid);1->device.createInsecureRfcommSocketToServiceRecord(uuid)
                    // Some ELM327 clones only accept the legacy channel-1 socket.
                    else->device.javaClass.getMethod("createRfcommSocket",Int::class.javaPrimitiveType).invoke(device,1) as BluetoothSocket}}
                catch(e:Exception){failure=e;continue}
            transport=socket
            try {
                trace("Bluetooth SPP: ${listOf("secure","insecure","canal 1")[mode]}")
                coroutineScope {
                    val watchdog=launch{delay(6000);try{socket.close()}catch(_:Exception){}}
                    try{withContext(Dispatchers.IO){socket.connect()}}finally{watchdog.cancel()}
                }
                currentCoroutineContext().ensureActive()
                input=socket.inputStream;output=socket.outputStream
                return@withContext
            }catch(e:CancellationException){socket.close();throw e}
            catch(e:Exception){failure=e;try{socket.close()}catch(_:Exception){};transport=null}
        }
        throw java.io.IOException("Não foi possível conectar por Bluetooth SPP. Confira o pareamento e se outro aplicativo está usando o adaptador.",failure)
    }
    suspend fun connectWifi(host:String,port:Int)=withContext(Dispatchers.IO) {
        val socket=Socket();transport=socket
        try {
            val manager=context.getSystemService(android.net.ConnectivityManager::class.java)
            val address=java.net.InetAddress.getByName(host)
            // Loopback is used by local transports/tests and never leaves this device.
            if(!address.isLoopbackAddress) {
                val wifi=manager?.allNetworks?.filter{manager.getNetworkCapabilities(it)?.hasTransport(android.net.NetworkCapabilities.TRANSPORT_WIFI)==true}.orEmpty()
                val network=wifi.firstOrNull{n->manager!!.getLinkProperties(n)?.routes?.any{it.matches(address) && !it.isDefaultRoute}==true}
                    ?: wifi.singleOrNull()
                    ?: error("Conecte o celular à rede Wi-Fi do adaptador e confira o endereço nas configurações.")
                val originalLinks=manager!!.getLinkProperties(network)?.linkAddresses?.toSet().orEmpty()
                val direct=manager.getLinkProperties(network)?.routes?.any{it.matches(address) && !it.isDefaultRoute}==true
                network.bindSocket(socket)
                boundNetwork=network
                val callback=object:android.net.ConnectivityManager.NetworkCallback(){
                    override fun onLost(lost:android.net.Network){if(lost==boundNetwork)close()}
                    override fun onLinkPropertiesChanged(changed:android.net.Network,properties:android.net.LinkProperties){
                        if(changed==boundNetwork && (direct && properties.routes.none{it.matches(address) && !it.isDefaultRoute} || originalLinks.isNotEmpty() && properties.linkAddresses.toSet()!=originalLinks))close()
                    }
                }
                networkCallback=callback
                manager!!.registerNetworkCallback(android.net.NetworkRequest.Builder().addTransportType(android.net.NetworkCapabilities.TRANSPORT_WIFI).build(),callback)
                trace("Wi-Fi: socket vinculado à rede do adaptador")
            }
            socket.connect(InetSocketAddress(address,port),8000)
            currentCoroutineContext().ensureActive();socket.tcpNoDelay=true
            input=socket.getInputStream();output=socket.getOutputStream()
        }catch(e:Exception){close();throw e}
    }
    suspend fun command(command: String, timeout: Long = 3500, recoverTimeout:Boolean=false): String = withContext(Dispatchers.IO) {
        var started=android.os.SystemClock.elapsedRealtime()
        try { lock.withLock {
            currentCoroutineContext().ensureActive()
            val stream = input ?: error("Adaptador desconectado.")
            // Remove residual bytes from the previous response before the next command.
            while (stream.available() > 0) stream.read()
            started=android.os.SystemClock.elapsedRealtime()
            trace("> $command")
            output!!.write("$command\r".toByteArray(Charsets.US_ASCII)); output!!.flush()
            val result = StringBuilder()
            val deadline = android.os.SystemClock.elapsedRealtime() + timeout
            outer@ while (android.os.SystemClock.elapsedRealtime() < deadline) {
                currentCoroutineContext().ensureActive()
                val ready = stream.available()
                if (ready > 0) {
                  // Bulk read: one syscall per burst instead of one per byte.
                  val chunk = ByteArray(minOf(ready, 1024))
                  val count = stream.read(chunk, 0, chunk.size)
                  if (count < 0) error("Conexão encerrada pelo adaptador.")
                  for (index in 0 until count) {
                    val value = chunk[index].toInt() and 0xFF
                    if (value == '>'.code) {
                        val raw = result.toString()
                        trace("< ${raw.trim()}")
                        val messages=Obd.messages(raw)
                        if(raw.contains(":") && messages.isEmpty())trace("Quadros rejeitados: sequência, comprimento ou total inválido. Comando: $command")
                        // UDS response pending does not finish the exchange; wait for the final result.
                        if(messages.lastOrNull()?.let{it.startsWith("7F") && it.endsWith("78")}==true) {
                            result.append('\n')
                            continue
                        }
                        val at=android.os.SystemClock.elapsedRealtime()
                        val bad=raw.isBlank() || listOf("NO DATA","ERROR","UNABLE TO CONNECT","STOPPED","BUS ERROR","CAN ERROR","BUFFER FULL","?").any{raw.uppercase().contains(it)} || (messages.lastOrNull()?.startsWith("7F")==true)
                        onExchange(ExchangeResult(at,at-started,!bad))
                        return@withLock raw
                    }
                    result.append(value.toChar())
                    if(recoverTimeout && result.length>=8192)break@outer
                    check(result.length < 32768) { "Resposta do adaptador muito longa." }
                  }
                } else delay(3)
            }
            // Only an optional read may be interrupted. A fresh prompt is mandatory before reusing the link.
            if(recoverTimeout) {
                output!!.write(' '.code);output!!.flush()
                val recoveryDeadline=android.os.SystemClock.elapsedRealtime()+1000
                var prompt=false
                val discarded=StringBuilder()
                while(android.os.SystemClock.elapsedRealtime()<recoveryDeadline && !prompt) {
                    currentCoroutineContext().ensureActive()
                    if(stream.available()>0){val next=stream.read();if(next<0)break;if(next=='>'.code)prompt=true else if(discarded.length<1024)discarded.append(next.toChar())}else delay(10)
                }
                if(prompt){
                    trace("< consulta opcional interrompida; prompt recuperado")
                    val at=android.os.SystemClock.elapsedRealtime();onExchange(ExchangeResult(at,at-started,false,true))
                    return@withLock result.toString()+discarded.toString()+"\rSTOPPED"
                }
            }
            // Without synchronization, a stale reply must never be accepted as a different PID.
            close()
            error("O adaptador não respondeu a $command. Verifique a conexão e tente novamente.")
        }}catch(e:CancellationException){throw e}catch(e:Exception){val at=android.os.SystemClock.elapsedRealtime();onExchange(ExchangeResult(at,at-started,false,e.message?.contains("não respondeu")==true));throw e}
    }
    /** Passive ELM monitor, serialized with every normal command; interrupt and recover prompt. */
    suspend fun monitorCan(duration:Long=3000):String=withContext(Dispatchers.IO){lock.withLock{
        val stream=input ?: error("Adaptador desconectado.");val out=output ?: error("Adaptador desconectado.")
        while(stream.available()>0)stream.read()
        out.write("ATMA\r".toByteArray(Charsets.US_ASCII));out.flush();val result=StringBuilder();var prompt=false
        try{val until=android.os.SystemClock.elapsedRealtime()+duration.coerceIn(500,5000)
            while(android.os.SystemClock.elapsedRealtime()<until && !prompt && result.length<30000){currentCoroutineContext().ensureActive();if(stream.available()>0){val c=stream.read();if(c<0)error("Conexão encerrada.");if(c=='>'.code)prompt=true else result.append(c.toChar())}else delay(10)}
        }finally{withContext(NonCancellable){if(!prompt){out.write(' '.code);out.flush();val until=android.os.SystemClock.elapsedRealtime()+1500
            while(android.os.SystemClock.elapsedRealtime()<until && !prompt){if(stream.available()>0){val c=stream.read();if(c<0)break;if(c=='>'.code)prompt=true}else delay(10)}};if(!prompt)close()}}
        check(prompt){"Monitor sem prompt final; conexão encerrada para evitar misturar respostas."};trace("< CAN monitor: ${result.length} caracteres");result.toString()
    }}
    suspend fun initialize() {
        val reset = command("ATZ", 5000)
        check(reset.isNotBlank()) { "O adaptador não se identificou." }
        for (cmd in listOf("ATE0", "ATL0", "ATS0", "ATH0", "ATSP0")) {
            val response = command(cmd)
            check(response.contains("OK", ignoreCase = true)) { "O adaptador rejeitou $cmd: ${response.trim()}" }
        }
        // Trigger OBD automatic protocol search; this is a read request.
        val response = command("0100", 15000)
        check(Obd.bytes(response, "4100") != null) { "ELM conectado, mas a ECU não respondeu ao OBD-II. Ligue a ignição e verifique a compatibilidade." }
        val first=Obd.supported(response,0) ?: error("A ECU retornou uma tabela OBD-II incompleta.")
        val supported=first.toMutableSet()
        if("20" in supported) {
            Obd.supported(command("0120",6000),0x20)?.let { supported.addAll(it) }
            if("40" in supported) Obd.supported(command("0140",6000),0x40)?.let { supported.addAll(it) }
        }
        supportedPids=supported
        val protocol = command("ATDPN").trim().uppercase().removePrefix("A")
        check(protocol.length == 1 && protocol[0] in "123456789ABC") { "O ELM não informou um protocolo válido: $protocol" }
        canProtocol = protocol[0] in "6789ABC"
    }
    override fun close() {
        val callback=networkCallback;networkCallback=null;boundNetwork=null
        if(callback!=null)try{context.getSystemService(android.net.ConnectivityManager::class.java)?.unregisterNetworkCallback(callback)}catch(_:Exception){}
        try { transport?.close() } catch (_: Exception) { }
        transport = null; input = null; output = null
    }
}
