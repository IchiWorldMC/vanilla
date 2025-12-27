# Comprehensive Chat Plugin with Multi-Plugin Functionality Integration

This is a comprehensive Minecraft chat plugin that provides advanced chat functionality by integrating features from multiple popular plugins. The plugin consolidates functionality from EssentialsX, VentureChat, ChatFeelings, Chatty, ChatControl/ChatControl Pro, DeluxeChat, CMI, ChatEx, fcChat, HayaMessage, rChat, NightChatRestricter, EmojiChatReplacer, XKiBlockMessages, JustRPChat, Filter, un-Restart, WolfyCMDSelection, PromisedChat, XKiMessages, FlectoneChat/FlectonePulse, rmAnnouncer, Socialismus, DevVote, StrictBroadCast, KrutikovSCBungee, DevFilter, Herochat Pro, ChatHelper, WelcomeServer, Proxychat, newChat, CarbonChat, sBroadcast and more.

## Features

### Core Chat Channels
- **Local Chat**: Messages visible only to players within 100 blocks of the sender
- **Global Chat**: Messages visible to all players on the server (prefix: `!`)
- **Police Chat**: Messages visible only to players with police permissions (prefix: `*`)
- **Whisper Chat**: Messages visible only to players within 5 blocks of the sender (prefix: `~`)

### Additional Chat Channels
- **Staff Chat**: Administrative communication (prefix: `@`)
- **Admin Chat**: High-level administrative communication (prefix: `#`)
- **Trade Chat**: Trading and economy discussions (prefix: `$`)
- **Help Chat**: Support and assistance (prefix: `?`)
- **Party Chat**: Group communication
- **Town Chat**: Local area communication

### Chat Settings GUI
- Dialog interface to configure chat preferences
- Toggle for local chat visibility
- Toggle for global chat visibility
- Toggle for police chat visibility (if player has police permissions)
- Toggle for whisper chat visibility
- Toggle for staff chat visibility
- Toggle for admin chat visibility
- Toggle for join/leave messages
- Toggle for private message visibility
- Toggle for mention pings (@player)
- Toggle for @everyone pings
- Toggle for chat bubbles above player heads
- Toggle for caps protection (prevents excessive uppercase text)
- Toggle for announcements
- Toggle for auto-messages

### Private Messaging & Social Features
- `/pm <player> <message>` or `/msg <player> <message>` to send private messages
- `/r <message>` to reply to the last person who messaged you
- `/ignore <player>` to ignore/unignore a player (blocks all messages from them)
- `/try <action>` - RP command for trying actions with success/failure
- `/do <action>` - RP command for third-person actions
- `/me <action>` - RP command for first-person actions

### Placeholders
- `^loc` - Shows player's current world and coordinates
- `^item` - Shows the item currently in player's hand
- `^inv` - Creates clickable text to view player's inventory
- `^ec` - Creates clickable text to view player's ender chest

### Mentions and Pings
- `@player` - Pings the specified player with sound, title, and action bar message
- `@everyone` - Pings all players who haven't disabled @everyone pings

### Advanced Filtering System
- Word filtering with customizable banned words
- AI-based toxicity detection using Russian toxicity classifier
- Spam detection and prevention
- Caps protection (prevents excessive uppercase text)
- Duplicate message detection
- Emoji spam prevention
- Automated blocking and warning systems

### Emoji Support
- Comprehensive emoji replacement system
- Over 150+ emoji mappings
- Custom emoji functionality

### Player Restrictions
- New player restrictions based on playtime
- Command blocking for new players
- Channel access limitations for new players
- Configurable restriction periods

### Auto Messages System
- Scheduled announcement broadcasting
- Configurable intervals
- Multiple message types

### Player Head Messages (Chat Bubbles)
- Messages displayed above player heads
- Configurable distance and duration
- Customizable formatting

### Welcome & Join/Leave Features
- Custom welcome messages
- Boss-bar, title, and action-bar greetings
- First join messages
- Custom quit messages

### Restart Management
- Scheduled automatic restarts
- Multiple warning systems (boss-bar, title, action-bar, chat)
- Configurable warning intervals

### Voting System
- Integration with voting sites
- Reward distribution
- Cooldown management
- Vote announcements

### Moderation Tools
- Mute system with duration settings
- Gag system for chat silencing
- Warning system with auto-punishment
- Violation tracking

### Announcements
- Multiple announcement types (broadcast, boss-bar, title, action-bar)
- Scheduling system
- Permission-based access
- Customizable formats

### Performance Optimizations
- Message caching
- Async processing
- Performance monitoring
- Resource optimization

### Advanced Features
- Hex color support
- RGB color formatting
- Gradient text effects
- Sound notifications
- Particle effects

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
- `/try <action>` - Perform an action with success/failure chance
- `/do <action>` - Perform a third-person action
- `/me <action>` - Perform a first-person action
- `/vote` - Vote for the server
- `/nick <name>` - Change your nickname
- `/color <color> <message>` - Send a colored message
- `/emote <action>` - Send an emote
- `/whisper <message>` - Whisper to nearby players
- `/shout <message>` - Shout to a larger area
- `/filter <add/remove/list> <word>` - Manage chat filter
- `/gag <player>` - Gag a player
- `/mute <player>` - Mute a player
- `/warn <player> <reason>` - Warn a player
- `/report <player> <reason>` - Report a player
- `/chatlog [player] [count]` - View chat logs
- `/findchat <keyword>` - Search chat logs
- `/glow <message>` - Send glowing text

## Permissions

- `chatplugin.police` - Access to police chat
- `chatplugin.viewinv` - View other players' inventories
- `chatplugin.viewec` - View other players' ender chests
- `chatplugin.admin` - Access to admin commands (default: op)
- `chatplugin.nick` - Change nickname
- `chatplugin.color` - Use colored text
- `chatplugin.emote` - Use emotes
- `chatplugin.whisper` - Whisper to nearby players
- `chatplugin.shout` - Shout to larger area
- `chatplugin.filter` - Manage chat filter
- `chatplugin.gag` - Gag players
- `chatplugin.mute` - Mute players
- `chatplugin.warn` - Warn players
- `chatplugin.report` - Report players
- `chatplugin.chatlog` - View chat logs
- `chatplugin.findchat` - Search chat logs
- `chatplugin.glow` - Send glowing text
- `chatplugin.moderator` - Moderator permissions
- `chat.global` - Access to global chat
- `chat.local` - Access to local chat
- `chat.staff` - Access to staff chat
- `chat.admin` - Access to admin chat
- `chat.trade` - Access to trade chat
- `chat.help` - Access to help chat
- `chat.announce` - Make announcements
- `chat.announce.bossbar` - Make boss-bar announcements
- `chat.announce.title` - Make title announcements
- `chat.announce.actionbar` - Make action-bar announcements
- `chat.formatter` - Use advanced formatting
- `chat.staffchat` - Access to staff chat
- `chat.adminchat` - Access to admin chat
- `chat.moderation` - Access to moderation tools
- `chat.socialspy` - Spy on private messages

## Installation

1. Compile the plugin using Maven: `mvn clean install`
2. Place the generated JAR file in your server's `plugins` folder
3. Restart your server

## Configuration

The plugin comes with a comprehensive configuration file that includes all the features from the integrated plugins. The main configuration file is `comprehensive_chat_config.yml` which contains settings for:

- Chat formatting and prefixes
- Message templates
- Filter settings and banned words
- Auto-caps protection
- Chat logging
- Discord integration
- Default player settings
- Command configurations
- Emoji mappings
- New player restrictions
- Auto messages
- Welcome messages
- Restart announcements
- Chat channels
- Player ranks and permissions
- Moderation tools
- Announcements
- Performance settings
- Compatibility options
- Advanced features

The plugin saves player settings individually, so each player can have their own chat preferences.
