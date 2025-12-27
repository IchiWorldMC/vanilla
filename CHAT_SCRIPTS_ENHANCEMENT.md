# Enhanced Chat Scripts Documentation

This document explains how the existing chat scripts in `chat_scripts.yml` can be enhanced to support the new features from the comprehensive configuration.

## Current Script Overview

The existing `chat_scripts.yml` file contains a sophisticated chat system with:
- Multiple chat ranges (global, local, police, whisper)
- Message formatting with colors and placeholders
- Spam and caps protection
- Player setting toggles
- Chat bubbles functionality
- Permission-based access
- Placeholder processing

## Integration Points for New Features

### 1. New Chat Channels Integration
The current script supports global, local, police, and whisper chat. The new configuration adds:
- Staff chat (@ prefix)
- Admin chat (# prefix)
- Trade chat ($ prefix)
- Help chat (? prefix)
- Party chat
- Town chat

These can be added by extending the range selection logic in the `chatHandler` event.

### 2. Emoji Integration
The script can be enhanced to process emoji replacements by adding a new procedure that processes the emoji mappings from the configuration file.

### 3. New Player Restrictions
The script can check player playtime and apply restrictions based on the configuration settings.

### 4. Advanced Filtering
The existing filter system can be enhanced to include the AI-based toxicity detection and advanced spam detection.

### 5. RP Commands Integration
The script already includes `/try`, `/me`, and `/do` commands which can be enhanced with the new configuration settings.

## Example Enhancement for Additional Chat Channels

Here's an example of how to extend the range selection in the chat handler:

```yaml
      - choose <context.message.split[].first||null>:
        - case !:
          - define range global
          - define message <context.message.substring[2].trim>
          - flag server global
          - flag server local:!
          - flag server racia:!
        - case @:
          - if <player.has_permission[chat.staff]>:
            - define range staff
            - define message <context.message.substring[2].trim>
            - flag server global:!
            - flag server local:!
            - flag server staff
          - else:
            - narrate '<&c>У вас нет прав для использования чата персонала!'
            - stop
        - case #:
          - if <player.has_permission[chat.admin]>:
            - define range admin
            - define message <context.message.substring[2].trim>
            - flag server global:!
            - flag server local:!
            - flag server admin
          - else:
            - narrate '<&c>У вас нет прав для использования админ-чата!'
            - stop
        - case $:
          - define range trade
          - define message <context.message.substring[2].trim>
          - flag server global
          - flag server local:!
          - flag server trade
        - case ?:
          - define range help
          - define message <context.message.substring[2].trim>
          - flag server global
          - flag server local:!
          - flag server help
        - case *:
          - if <player.in_group[police]>:
            - define range police
            - define message <context.message.substring[2].trim>
            - flag server global:!
            - flag server local:!
            - flag server racia
          - else:
            - define range local
            - define message <context.message.trim>
            - flag server global:!
            - flag server local
            - flag server racia:!
        - case ~:
            - define range whisper
            - define message <context.message.substring[2].trim>
            - flag server global:!
            - flag server whisper
            - flag server racia:!
            - flag server local:!
        - default:
          - define range local
          - define message <context.message.trim>
          - flag server global:!
          - flag server local
          - flag server racia:!
```

## Emoji Processing Enhancement

A new procedure can be added to process emoji replacements:

```yaml
emojiProcessor:
  type: procedure
  debug: false
  definitions: input_text
  script:
    - define processed_text <[input_text]>
    - foreach <script[comprehensive_config].data_key[emoji].get[replacements]> key:emoji:
      - define replacement <script[comprehensive_config].data_key[emoji].get[replacements].get[<[key]>]>
      - define processed_text <[processed_text].replace_text[<[key]>].with[<[replacement]>]>
    - determine <[processed_text]>
```

## New Player Restrictions Enhancement

The chat handler can be enhanced to check player playtime:

```yaml
      # Check if player is a new player and has restrictions
      - if <player.flag[new_player_restricted]||false> && <player.has_permission[chat.newplayer.bypass].not>:
        - define playtime_hours <player.stats.playtime.div[3600000].round>
        - if <[playtime_hours]> < <script[comprehensive_config].data_key[new-player-restrictions].get[max-playtime-hours]||24>:
          - define restricted_channels <script[comprehensive_config].data_key[new-player-restrictions].get[restricted-channels]||<list[global,trade,admin,staff]>>
          - if <[restricted_channels].contains[<[range]>]||false>:
            - narrate <script[comprehensive_config].data_key[messages].get[chat-restricted]||'&cНовичкам запрещено писать в этот чат!'>
            - stop
```

## Conclusion

The existing chat scripts provide a solid foundation that can be enhanced to support all the new features from the comprehensive configuration. The main enhancements needed are:

1. Adding support for new chat channels
2. Integrating emoji processing
3. Adding new player restrictions
4. Enhancing the filtering system with AI-based detection
5. Improving the RP commands with new settings
6. Adding announcement and auto-message systems
7. Implementing voting functionality
8. Adding welcome and restart management features

The comprehensive configuration file provides all the settings needed for these enhancements, making it easy to implement all the requested plugin functionalities in a unified system.