package com.plugins.auth;

import org.bukkit.Bukkit;
import org.bukkit.entity.Player;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitTask;
import org.mindrot.jbcrypt.BCrypt;

import java.sql.SQLException;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Consumer;

public final class AuthManager {
    private final JavaPlugin plugin;
    private final AuthConfig config;
    private final DatabaseManager database;

    private final Map<UUID, AccountRecord> accounts = new ConcurrentHashMap<>();
    private final Set<UUID> loggedIn = ConcurrentHashMap.newKeySet();
    private final Map<UUID, Tasks> tasks = new ConcurrentHashMap<>();

    public AuthManager(JavaPlugin plugin, AuthConfig config, DatabaseManager database) {
        this.plugin = plugin;
        this.config = config;
        this.database = database;
    }

    public void preload(UUID uuid) throws SQLException {
        AccountRecord account = database.load(uuid);

        if (account == null) {
            accounts.remove(uuid);
        } else {
            accounts.put(uuid, account);
        }
    }

    public boolean isRegistered(UUID uuid) {
        return accounts.containsKey(uuid);
    }

    public boolean isLoggedIn(Player player) {
        return loggedIn.contains(player.getUniqueId());
    }

    public void handleJoin(Player player) {
        UUID uuid = player.getUniqueId();
        loggedIn.remove(uuid);

        player.setInvulnerable(true);
        player.setGravity(false);
        player.setWalkSpeed(0.0F);
        player.setFlySpeed(0.0F);
        player.setFallDistance(0.0F);

        sendPrompt(player);
        startTasks(player);
    }

    private void startTasks(Player player) {
        UUID uuid = player.getUniqueId();
        cancelTasks(uuid);

        long promptTicks = Math.max(20L, config.promptIntervalSeconds() * 20L);
        long timeoutTicks = Math.max(20L, config.timeoutSeconds() * 20L);

        BukkitTask promptTask = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            if (!player.isOnline() || isLoggedIn(player)) {
                return;
            }
            sendPrompt(player);
        }, 0L, promptTicks);

        BukkitTask timeoutTask = Bukkit.getScheduler().runTaskLater(plugin, () -> {
            if (player.isOnline() && !isLoggedIn(player)) {
                player.kickPlayer("§c登录超时，请在 " + config.timeoutSeconds() + " 秒内登录");
            }
        }, timeoutTicks);

        tasks.put(uuid, new Tasks(promptTask, timeoutTask));
    }

    private void sendPrompt(Player player) {
        player.sendMessage("§8§m--------------------------------");
        player.sendMessage("§e请先登录或注册账户");
        player.sendMessage("§a注册：§f/register 密码 密码");
        player.sendMessage("§a登录：§f/login 密码");
        player.sendMessage("§a重置：§f/resetpwd 你的ID 原密码 新密码");
        player.sendMessage("§c" + config.timeoutSeconds() + " 秒内未登录将被踢出");
        player.sendMessage("§8§m--------------------------------");
    }

    public void register(Player player, String password, String confirm, Consumer<String> callback) {
        UUID uuid = player.getUniqueId();

        if (loggedIn.contains(uuid)) {
            callback.accept("§c你已经登录了");
            return;
        }

        if (accounts.containsKey(uuid)) {
            callback.accept("§c你已经注册过了，请直接 /login 密码");
            return;
        }

        if (!password.equals(confirm)) {
            callback.accept("§c两次输入的密码不一致");
            return;
        }

        if (password.length() < 6 || password.length() > 64) {
            callback.accept("§c密码长度必须在 6-64 位之间");
            return;
        }

        String username = player.getName();

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String message;

            try {
                String hash = BCrypt.hashpw(password, BCrypt.gensalt(12));
                boolean success = database.register(uuid, username, hash);

                if (success) {
                    accounts.put(uuid, new AccountRecord(uuid, username, hash));
                    message = "§a注册成功，请使用 /login 密码 登录";
                } else {
                    message = "§c该账号已经注册过了";
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("注册失败: " + e.getMessage());
                message = "§c注册失败，请稍后再试";
            }

            String finalMessage = message;
            Bukkit.getScheduler().runTask(plugin, () -> callback.accept(finalMessage));
        });
    }

    public void login(Player player, String password, Consumer<String> callback) {
        UUID uuid = player.getUniqueId();

        if (loggedIn.contains(uuid)) {
            callback.accept("§c你已经登录了");
            return;
        }

        AccountRecord account = accounts.get(uuid);

        if (account == null) {
            callback.accept("§c你还没有注册，请先 /register 密码 密码");
            return;
        }

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            boolean ok = BCrypt.checkpw(password, account.passwordHash());

            Bukkit.getScheduler().runTask(plugin, () -> {
                if (ok) {
                    completeLogin(player);
                    callback.accept("§a登录成功，欢迎回来！");
                } else {
                    callback.accept("§c密码错误");
                }
            });
        });
    }

    private void completeLogin(Player player) {
        UUID uuid = player.getUniqueId();

        loggedIn.add(uuid);
        cancelTasks(uuid);

        player.setInvulnerable(false);
        player.setGravity(true);
        player.setWalkSpeed(0.2F);
        player.setFlySpeed(0.1F);
        player.setFallDistance(0.0F);

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            try {
                database.updateLastLogin(uuid);
            } catch (SQLException e) {
                plugin.getLogger().warning("更新最后登录时间失败: " + e.getMessage());
            }
        });
    }

    public void resetPassword(
            Player player,
            String target,
            String oldPassword,
            String newPassword,
            Consumer<String> callback
    ) {
        UUID uuid = player.getUniqueId();

        if (!loggedIn.contains(uuid)) {
            callback.accept("§c请先登录");
            return;
        }

        boolean self = target.equalsIgnoreCase(player.getName())
                || target.equalsIgnoreCase(player.getUniqueId().toString());

        if (!self) {
            callback.accept("§c只能重置自己的密码");
            return;
        }

        if (newPassword.length() < 6 || newPassword.length() > 64) {
            callback.accept("§c新密码长度必须在 6-64 位之间");
            return;
        }

        AccountRecord account = accounts.get(uuid);

        if (account == null) {
            callback.accept("§c账号数据不存在");
            return;
        }

        Bukkit.getScheduler().runTaskAsynchronously(plugin, () -> {
            String message;
            boolean resetSuccess = false;

            try {
                if (!BCrypt.checkpw(oldPassword, account.passwordHash())) {
                    message = "§c原密码错误";
                } else {
                    String newHash = BCrypt.hashpw(newPassword, BCrypt.gensalt(12));
                    database.updatePassword(uuid, newHash);
                    accounts.put(uuid, new AccountRecord(uuid, account.username(), newHash));
                    message = "§a密码已重置，请重新登录";
                    resetSuccess = true;
                }
            } catch (SQLException e) {
                plugin.getLogger().severe("重置密码失败: " + e.getMessage());
                message = "§c重置密码失败，请稍后再试";
            }

            boolean finalResetSuccess = resetSuccess;
            String finalMessage = message;

            Bukkit.getScheduler().runTask(plugin, () -> {
                if (finalResetSuccess) {
                    // 重置成功后强制回到未登录状态，重新冻结并提示登录
                    handleJoin(player);
                }
                callback.accept(finalMessage);
            });
        });
    }

    public void handleQuit(Player player) {
        UUID uuid = player.getUniqueId();
        cancelTasks(uuid);
        loggedIn.remove(uuid);
        accounts.remove(uuid);
    }

    public void shutdown() {
        for (UUID uuid : List.copyOf(tasks.keySet())) {
            cancelTasks(uuid);
        }

        for (Player player : Bukkit.getOnlinePlayers()) {
            player.setInvulnerable(false);
            player.setGravity(true);
            player.setWalkSpeed(0.2F);
            player.setFlySpeed(0.1F);
        }

        loggedIn.clear();
        accounts.clear();
    }

    private void cancelTasks(UUID uuid) {
        Tasks task = tasks.remove(uuid);

        if (task != null) {
            task.promptTask().cancel();
            task.timeoutTask().cancel();
        }
    }

    private record Tasks(BukkitTask promptTask, BukkitTask timeoutTask) {
    }
}
