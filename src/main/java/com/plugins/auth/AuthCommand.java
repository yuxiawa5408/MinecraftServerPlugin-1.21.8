package com.plugins.auth;

import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.entity.Player;

import java.util.Collections;
import java.util.List;
import java.util.Locale;

public final class AuthCommand implements CommandExecutor, TabCompleter {
    private final AuthManager auth;

    public AuthCommand(AuthManager auth) {
        this.auth = auth;
    }

    @Override
    public boolean onCommand(
            CommandSender sender,
            Command command,
            String label,
            String[] args
    ) {
        if (!(sender instanceof Player player)) {
            sender.sendMessage("§c该命令只能由玩家使用");
            return true;
        }

        String name = command.getName().toLowerCase(Locale.ROOT);

        switch (name) {
            case "login" -> {
                if (auth.isLoggedIn(player)) {
                    player.sendMessage("§c你已经登录了");
                    return true;
                }

                if (args.length != 1) {
                    player.sendMessage("§e用法：/login 密码");
                    return true;
                }

                auth.login(player, args[0], player::sendMessage);
            }

            case "register" -> {
                if (args.length != 2) {
                    player.sendMessage("§e用法：/register 密码 确认密码");
                    return true;
                }

                auth.register(player, args[0], args[1], player::sendMessage);
            }

            case "resetpwd" -> {
                if (args.length != 3) {
                    player.sendMessage("§e用法：/resetpwd 玩家ID 原密码 新密码");
                    return true;
                }

                auth.resetPassword(
                        player,
                        args[0],
                        args[1],
                        args[2],
                        player::sendMessage
                );
            }

            default -> {
                return false;
            }
        }

        return true;
    }

    @Override
    public List<String> onTabComplete(
            CommandSender sender,
            Command command,
            String alias,
            String[] args
    ) {
        return Collections.emptyList();
    }
}
