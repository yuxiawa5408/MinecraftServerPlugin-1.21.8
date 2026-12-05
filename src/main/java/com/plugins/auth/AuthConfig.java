package com.plugins.auth;

import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.plugin.java.JavaPlugin;

import java.io.File;

public final class AuthConfig {
    private final String host;
    private final int port;
    private final String database;
    private final String username;
    private final String password;
    private final boolean useSSL;
    private final boolean allowPublicKeyRetrieval;
    private final int timeoutSeconds;
    private final int promptIntervalSeconds;

    private AuthConfig(
            String host,
            int port,
            String database,
            String username,
            String password,
            boolean useSSL,
            boolean allowPublicKeyRetrieval,
            int timeoutSeconds,
            int promptIntervalSeconds
    ) {
        this.host = host;
        this.port = port;
        this.database = database;
        this.username = username;
        this.password = password;
        this.useSSL = useSSL;
        this.allowPublicKeyRetrieval = allowPublicKeyRetrieval;
        this.timeoutSeconds = timeoutSeconds;
        this.promptIntervalSeconds = promptIntervalSeconds;
    }

    public static AuthConfig load(JavaPlugin plugin) {
        File file = new File(plugin.getDataFolder(), "auth.yml");

        if (!file.exists()) {
            plugin.saveResource("auth.yml", false);
        }

        YamlConfiguration config = YamlConfiguration.loadConfiguration(file);

        String host = config.getString("mysql.host", "127.0.0.1");
        int port = config.getInt("mysql.port", 3306);
        String database = config.getString("mysql.database", "minecraft");
        String username = config.getString("mysql.username", "root");
        String password = config.getString("mysql.password", "change_me");
        boolean useSSL = config.getBoolean("mysql.useSSL", false);
        boolean allowPublicKeyRetrieval = config.getBoolean("mysql.allowPublicKeyRetrieval", true);
        int timeoutSeconds = config.getInt("auth.timeout-seconds", 60);
        int promptIntervalSeconds = config.getInt("auth.prompt-interval-seconds", 5);

        plugin.getLogger().warning("========================================");
        plugin.getLogger().warning("请配置 MySQL 登录信息：plugins/" + plugin.getName() + "/auth.yml");
        plugin.getLogger().warning("需要填写 mysql.host、port、database、username、password");
        plugin.getLogger().info("当前数据库：" + host + ":" + port + "/" + database + "，用户：" + username);
        if ("change_me".equals(password)) {
            plugin.getLogger().warning("检测到默认密码 change_me，请立即修改！");
        }
        plugin.getLogger().warning("========================================");

        return new AuthConfig(
                host,
                port,
                database,
                username,
                password,
                useSSL,
                allowPublicKeyRetrieval,
                timeoutSeconds,
                promptIntervalSeconds
        );
    }

    public String jdbcUrl() {
        return "jdbc:mysql://" + host + ":" + port + "/" + database
                + "?useSSL=" + useSSL
                + "&allowPublicKeyRetrieval=" + allowPublicKeyRetrieval
                + "&characterEncoding=utf8"
                + "&serverTimezone=Asia/Shanghai"
                + "&connectTimeout=5000"
                + "&socketTimeout=5000";
    }

    public String serverJdbcUrl() {
        return "jdbc:mysql://" + host + ":" + port + "/"
                + "?useSSL=" + useSSL
                + "&allowPublicKeyRetrieval=" + allowPublicKeyRetrieval
                + "&characterEncoding=utf8"
                + "&serverTimezone=Asia/Shanghai"
                + "&connectTimeout=5000"
                + "&socketTimeout=5000";
    }

    public String database() {
        return database;
    }

    public String username() {
        return username;
    }

    public String password() {
        return password;
    }

    public int timeoutSeconds() {
        return timeoutSeconds;
    }

    public int promptIntervalSeconds() {
        return promptIntervalSeconds;
    }
}
