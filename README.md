# Advanced Chat Plugin

This is a comprehensive Minecraft chat plugin that provides advanced chat functionality with multiple chat channels, settings, and features.

## Features

### Chat Channels
- **Local Chat**: Messages visible only to players within 100 blocks of the sender
- **Global Chat**: Messages visible to all players on the server (prefix: `!`)
- **Police Chat**: Messages visible only to players with police permissions (prefix: `#`)
- **Whisper Chat**: Messages visible only to players within 5 blocks of the sender (prefix: `..`)

### Chat Settings GUI
- Dialog interface to configure chat preferences
- Toggle for local chat visibility
- Toggle for global chat visibility
- Toggle for police chat visibility (if player has police permissions)
- Toggle for whisper chat visibility
- Toggle for join/leave messages
- Toggle for private message visibility
- Toggle for mention pings (@player)
- Toggle for @everyone pings
- Toggle for chat bubbles above player heads
- Toggle for caps protection (prevents excessive uppercase text)

### Private Messaging
- `/pm <player> <message>` or `/msg <player> <message>` to send private messages
- `/r <message>` to reply to the last person who messaged you
- `/ignore <player>` to ignore/unignore a player (blocks all messages from them)

### Placeholders
- `^loc` - Shows player's current world and coordinates
- `^item` - Shows the item currently in player's hand
- `^inv` - Creates clickable text to view player's inventory
- `^ec` - Creates clickable text to view player's ender chest

### Mentions and Pings
- `@player` - Pings the specified player with sound, title, and action bar message
- `@everyone` - Pings all players who haven't disabled @everyone pings

### Additional Features
- Protection against caps spam (more than 60% uppercase letters)
- Join/leave messages with configurable visibility
- Chat bubbles showing messages above player heads (optional)
- Ignored players functionality (blocks messages across all chat channels)

## Commands

- `/chatsettings` - Opens the chat settings GUI
- `/pm <player> <message>` - Send private message
- `/msg <player> <message>` - Send private message (alias of /pm)
- `/w <player> <message>` - Send private message (alias of /pm)
- `/tell <player> <message>` - Send private message (alias of /pm)
- `/r <message>` - Reply to last private message
- `/ignore <player>` - Ignore/unignore a player
- `/viewinv <player>` - View another player's inventory (requires permission)
- `/viewec <player>` - View another player's ender chest (requires permission)

## Permissions

- `chatplugin.police` - Access to police chat
- `chatplugin.viewinv` - View other players' inventories
- `chatplugin.viewec` - View other players' ender chests
- `chatplugin.admin` - Access to admin commands (default: op)

## Installation

1. Compile the plugin using Maven: `mvn clean install`
2. Place the generated JAR file in your server's `plugins` folder
3. Restart your server

## Configuration

The plugin saves player settings individually, so each player can have their own chat preferences.
