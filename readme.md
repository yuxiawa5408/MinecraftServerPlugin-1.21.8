# MinecraftServerPlugin-1.21.8

A lightweight Paper/Spigot plugin for Minecraft 1.21.8.

It provides simple server utilities and a MySQL-based player account system with register, login and password reset.

**Author:** yuxiluer  
**Version:** 2.0.0  
**Compatibility:** Paper / Spigot 1.21.8  
**Java:** 21

---

## Features

### Account System

- Register an account bound to the player UUID
- Login with `/login <password>`
- Register with `/register <password> <confirm-password>`
- Reset your own password with `/resetpwd <player-id> <old-password> <new-password>`
- Unauthenticated players are frozen in place
- Unauthenticated players are invulnerable and cannot be damaged
- Unauthenticated players cannot chat, use normal commands, break/place blocks, drop/pick up items, open containers, or use portals
- Login instructions are sent only to the player, never broadcast
- Login instructions repeat every 5 seconds
- Players are kicked after 60 seconds without logging in
- Password reset logs the player out and requires a new login
- Passwords are stored as BCrypt hashes, never plaintext
- MySQL table and database are created automatically when the plugin starts

### Existing Utilities

- Player movement speed display
- Hotbar sound effect switching
- Join broadcast messages
- Server memory usage scoreboard
- `/fun` command to control plugin features

---

## Requirements

- Paper or Spigot 1.21.8
- Java 21
- MySQL 8.0 or newer

The MySQL user needs permission to create the configured database and table.  
If the database user does not have `CREATE DATABASE` permission, create the database manually first.

---

## Installation

1. Build the plugin:

```bash
mvn clean package
```

2. Put the built JAR into the server `plugins` folder:

```text
target/plugins-2.0.0.jar
```

3. Start the server once.

The plugin will generate:

```text
plugins/plugins/auth.yml
```

4. Edit the MySQL settings in `auth.yml`:

```yaml
mysql:
  host: 127.0.0.1
  port: 3306
  database: minecraft
  username: root
  password: "change_me"
  useSSL: false
  allowPublicKeyRetrieval: true

auth:
  timeout-seconds: 60
  prompt-interval-seconds: 5
```

5. Restart the server.

On startup the plugin will:

- Create the configured database if it does not exist
- Create the `mc_accounts` table if it does not exist
- Print a warning in the console reminding you to configure `auth.yml`

Do not use the default password `change_me` in production.

---

## Commands

| Command | Description |
|---|---|
| `/register <password> <confirm-password>` | Register an account |
| `/login <password>` | Log in |
| `/resetpwd <player-id> <old-password> <new-password>` | Reset your own password |
| `/fun` | Control existing plugin features |

`<player-id>` can be your current player name or your UUID.

After a successful password reset, the player is frozen again and must log in with the new password.

---

## Account Rules

- Accounts are bound to the player UUID, not only the player name.
- Passwords must be 6–64 characters.
- Unauthenticated players are frozen and invulnerable.
- Login prompts are sent only to the player who needs to log in.
- Players who do not log in within 60 seconds are kicked.
- Login prompts repeat every 5 seconds.
- All database queries use `PreparedStatement`.
- Passwords are hashed with BCrypt.

### Security Notes

- `auth.yml` contains the MySQL password in plaintext. Restrict access to this file and do not commit it to a public repository.
- Avoid using the MySQL `root` account. Create a dedicated database user with access only to the plugin database.
- `/login <password>` may appear in the player's command history or server logs. For higher security, a GUI or book-based login input can be added later.

---

## Build

Requirements: JDK 21 and Maven.

```bash
mvn clean package
```

Output:

```text
target/plugins-2.0.0.jar
```

---

## Changelog

### v2.0.0

- Added MySQL-based player account system
- Added `/register`, `/login`, `/resetpwd`
- Added UUID-based account binding
- Added unauthenticated player freeze
- Added invulnerability and damage protection before login
- Added movement, chat, command, block, item and inventory restrictions before login
- Added player-only login prompts every 5 seconds
- Added 60-second login timeout
- Added BCrypt password hashing
- Added automatic database and table creation
- Added separate `auth.yml` MySQL configuration
- Password reset now forces the player to log in again

### v1.0.0

- Initial release
- Player movement speed display
- Hotbar sound effect switching
- Join broadcast messages
- Server memory usage display
- `/fun` command
