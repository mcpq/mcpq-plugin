package com.github.mcpq.main

import io.grpc.Server
import io.grpc.netty.shaded.io.grpc.netty.NettyServerBuilder
import org.bukkit.Bukkit
import org.bukkit.event.Listener
import org.bukkit.plugin.java.JavaPlugin
import com.github.mcpq.main.util.DebugServerInterceptor
import com.github.mcpq.main.util.ExceptionInterceptor
import com.github.mcpq.main.util.MCPQCommand
import java.net.InetSocketAddress
import java.util.concurrent.TimeUnit
import java.util.logging.Logger


class MCPQPlugin : JavaPlugin(), Listener {
    val service: CommandService = CommandService(this)
    var server: Server? = null
    var debug_mode_enabled = false

    companion object {
        // everything in here is static
        val logger : Logger = Bukkit.getLogger()
    }

    fun debug(message: () -> String) = debug_info(message)
    fun debug_info(message: () -> String) {
        if (debug_mode_enabled) {
            logger.info("[DEBUG] " + message())
        }
    }
    fun debug_warn(message: () -> String) {
        if (debug_mode_enabled) {
            logger.warning("[DEBUG] " + message())
        }
    }
    fun info(message: () -> String) {
        logger.info(message())
    }
    fun warn(message: () -> String) {
        logger.warning(message())
    }
    fun error(message: () -> String) {
        logger.severe(message())
    }

    override fun onEnable() {
        super.onEnable()
        info { "Plugin is starting..." }
        saveDefaultConfig() // save a copy of the default config.yml if one does not exist

        debug_mode_enabled = config.getBoolean("debug")
        val port = config.getInt("port")
        val host = config.getString("host")

        debug_warn { "Plugin in DEBUG mode!" }

        info { "Try binding to $host:$port" }
        val address = InetSocketAddress(host, port)
        val serverBuilder = NettyServerBuilder
            .forAddress(address)
            .addService(service)

        // always attached: it only logs while debug output is on (switchable with /mcpq debug)
        serverBuilder.intercept(DebugServerInterceptor(this))
        serverBuilder.intercept(ExceptionInterceptor(this))
        getCommand("mcpq")?.setExecutor(MCPQCommand(this))
        server = serverBuilder.build()
        server!!.start()
        info { "Plugin ready: gRPC server waiting on $host:$port" }
    }

    override fun onDisable() {
        super.onDisable()
        info { "Plugin is shutting down..." }
        server?.let {
            it.shutdown()
            // event streams may still be open: give them a moment, then cancel them
            if (!it.awaitTermination(2, TimeUnit.SECONDS)) {
                it.shutdownNow()
                it.awaitTermination(2, TimeUnit.SECONDS)
            }
        }
        server = null
        info { "Plugin stopped" }
    }
}
