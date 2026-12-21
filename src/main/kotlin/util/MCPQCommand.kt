package com.github.mcpq.main.util

import com.github.mcpq.main.MCPQPlugin
import org.bukkit.command.Command
import org.bukkit.command.CommandSender
import org.bukkit.command.TabExecutor

/**
 * /mcpq debug [true|false]: show or switch the debug output while the server is running.
 * The value at startup comes from "debug" in config.yml; the command does not change the file.
 */
class MCPQCommand(val plugin: MCPQPlugin) : TabExecutor {

    override fun onCommand(sender: CommandSender, command: Command, label: String, args: Array<out String>): Boolean {
        if (args.isEmpty() || args[0].lowercase() != "debug" || args.size > 2) {
            return false // Bukkit shows the usage from plugin.yml
        }
        if (args.size == 2) {
            plugin.debug_mode_enabled = args[1].lowercase().toBooleanStrictOrNull() ?: return false
        }
        sender.sendMessage("MCPQ debug output: ${plugin.debug_mode_enabled}")
        return true
    }

    override fun onTabComplete(sender: CommandSender, command: Command, label: String, args: Array<out String>): List<String> {
        val options = when (args.size) {
            1 -> listOf("debug")
            2 -> if (args[0].lowercase() == "debug") listOf("true", "false") else emptyList()
            else -> emptyList()
        }
        return options.filter { it.startsWith(args.last().lowercase()) }
    }
}
