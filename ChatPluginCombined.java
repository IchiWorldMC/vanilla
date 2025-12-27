package com.chatplugin;

import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.command.Command;
import org.bukkit.command.CommandExecutor;
import org.bukkit.command.CommandSender;
import org.bukkit.command.TabCompleter;
import org.bukkit.configuration.file.FileConfiguration;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.player.AsyncPlayerChatEvent;
import org.bukkit.event.player.PlayerJoinEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.scheduler.BukkitRunnable;
import org.bukkit.scoreboard.Scoreboard;
import org.bukkit.scoreboard.Team;
import org.bukkit.ChatColor; // Using Bukkit ChatColor instead of Bungee ChatColor
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.Date;

public class ChatPlugin extends JavaPlugin implements Listener, CommandExecutor, TabCompleter {
    
    private static ChatPlugin instance;
    private FileConfiguration config;
    private Map<UUID, ChatSettings> playerSettings = new HashMap<>();
    private Map<UUID, UUID> lastMessagedPlayers = new HashMap<>();
    private Set<UUID> ignoredPlayers = new HashSet<>();
    
    @Override
    public void onEnable() {
        instance = this;
        saveDefaultConfig();
        getServer().getPluginManager().registerEvents(this, this);
        getServer().getPluginManager().registerEvents(new ChatSettingsGUI(), this); // Register GUI listener
        getCommand("chatsettings").setExecutor(this);
        getCommand("pm").setExecutor(this);
        getCommand("msg").setExecutor(this);
        getCommand("r").setExecutor(this);
        getCommand("ignore").setExecutor(this);
        getCommand("viewinv").setExecutor(this);
        getCommand("viewec").setExecutor(this);
        getCommand("nick").setExecutor(this);
        getCommand("color").setExecutor(this);
        getCommand("emote").setExecutor(this);
        getCommand("whisper").setExecutor(this);
        getCommand("shout").setExecutor(this);
        getCommand("filter").setExecutor(this);
        getCommand("gag").setExecutor(this);
        getCommand("mute").setExecutor(this);
        getCommand("warn").setExecutor(this);
        getCommand("report").setExecutor(this);
        getCommand("chatlog").setExecutor(this);
        getCommand("findchat").setExecutor(this);
        getCommand("glow").setExecutor(this);
        
        loadPlayerSettings();
    }
    
    @Override
    public void onDisable() {
        savePlayerSettings();
    }
    
    public static ChatPlugin getInstance() {
        return instance;
    }
    
    private void loadPlayerSettings() {
        // Load player settings from config or create default
        for (Player player : Bukkit.getOnlinePlayers()) {
            UUID playerId = player.getUniqueId();
            ChatSettings settings = new ChatSettings();
            
            // Load settings from config if available
            if (getConfig().contains("players." + playerId.toString())) {
                settings.loadFromConfig(getConfig(), "players." + playerId.toString());
            }
            
            playerSettings.put(playerId, settings);
        }
    }
    
    private void savePlayerSettings() {
        // Save all player settings to config
        for (Map.Entry<UUID, ChatSettings> entry : playerSettings.entrySet()) {
            entry.getValue().saveToConfig(getConfig(), "players." + entry.getKey().toString());
        }
        saveConfig();
    }
    
    @EventHandler
    public void onPlayerJoin(PlayerJoinEvent event) {
        Player player = event.getPlayer();
        UUID playerId = player.getUniqueId();
        
        // Load settings for joining player
        ChatSettings settings = new ChatSettings();
        if (getConfig().contains("players." + playerId.toString())) {
            settings.loadFromConfig(getConfig(), "players." + playerId.toString());
        }
        playerSettings.put(playerId, settings);
        
        // Handle join message visibility
        if (settings.showJoinLeave) {
            String joinMessage = ChatColor.GREEN + "[+] " + player.getName();
            if (player.hasMetadata("afk")) {
                joinMessage += " (возвращается из AFK)";
                player.removeMetadata("afk", this);
            }
            broadcastMessage(joinMessage, settings);
        }
    }
    
    @EventHandler
    public void onPlayerQuit(PlayerQuitEvent event) {
        Player player = event.getPlayer();
        
        // Handle quit message visibility
        ChatSettings settings = playerSettings.get(player.getUniqueId());
        if (settings != null && settings.showJoinLeave) {
            String quitMessage = ChatColor.RED + "[-] " + player.getName();
            if (player.hasMetadata("afk")) {
                quitMessage += " (ушел в AFK)";
            }
            broadcastMessage(quitMessage, settings);
        }
        
        // Save settings when player leaves
        savePlayerSettings();
    }
    
    @EventHandler
    public void onPlayerChat(AsyncPlayerChatEvent event) {
        Player player = event.getPlayer();
        String message = event.getMessage();
        ChatSettings settings = playerSettings.get(player.getUniqueId());
        
        if (settings == null) {
            settings = new ChatSettings();
            playerSettings.put(player.getUniqueId(), settings);
        }
        
        // Check if player is muted
        if (player.hasMetadata("muted")) {
            player.sendMessage(ChatColor.RED + "Вы не можете писать в чат, пока вы в муте!");
            event.setCancelled(true);
            return;
        }
        
        // Check if player is gagged (can't speak, but can still receive messages)
        if (player.hasMetadata("gagged")) {
            player.sendMessage(ChatColor.RED + "Вы заглушены и не можете писать в чат!");
            event.setCancelled(true);
            return;
        }
        
        // Check for caps protection
        if (settings.enableCapsProtection && isExcessiveCaps(message)) {
            player.sendMessage(ChatColor.RED + "Слишком много заглавных букв в сообщении!");
            event.setCancelled(true);
            return;
        }
        
        // Apply auto-filter
        String filteredMessage = filterMessage(message);
        
        // Apply emoji replacement
        String processedMessage = replaceEmojis(filteredMessage);
        
        // Cancel default chat event
        event.setCancelled(true);
        
        // Log the message
        logMessage(player.getName(), processedMessage);
        
        // Process message based on prefix
        if (message.startsWith("!")) {
            handleGlobalChat(player, processedMessage.substring(1), settings);
        } else if (message.startsWith("#")) {
            handlePoliceChat(player, processedMessage.substring(1), settings);
        } else if (message.startsWith("..")) {
            handleWhisperChat(player, processedMessage.substring(2), settings);
        } else if (message.startsWith("/me ")) {
            handleActionMessage(player, processedMessage.substring(4), settings);
        } else if (message.startsWith("/r ")) {
            handleReplyMessage(player, processedMessage.substring(3), settings);
        } else if (message.startsWith("/afk")) {
            handleAFKCommand(player, settings);
        } else {
            handleGlobalChat(player, processedMessage, settings); // All chat now goes to global
        }
    }
    
    private void handleLocalChat(Player player, String message, ChatSettings settings) {
        if (!settings.showLocalChat) {
            player.sendMessage(ChatColor.RED + "Вы отключили локальный чат!");
            return;
        }
        
        Location playerLoc = player.getLocation();
        String formattedMessage = formatMessage(player, message, "Локальный");
        
        for (Player target : player.getWorld().getPlayers()) {
            if (target.getLocation().distance(playerLoc) <= 100) {
                if (isPlayerIgnored(target, player)) continue;
                target.spigot().sendMessage(net.md_5.bungee.api.chat.TextComponent.fromLegacyText(formattedMessage));
                
                // Handle chat bubbles
                if (settings.showChatBubbles) {
                    sendChatBubble(target, formattedMessage);
                }
            }
        }
    }
    
    private void handleGlobalChat(Player player, String message, ChatSettings settings) {
        if (!settings.showGlobalChat) {
            player.sendMessage(ChatColor.RED + "Вы отключили глобальный чат!");
            return;
        }
        
        String formattedMessage = formatMessage(player, message, "Глобальный");
        broadcastMessageFromPlayer(formattedMessage, player);
    }
    
    private void handlePoliceChat(Player player, String message, ChatSettings settings) {
        if (!settings.showPoliceChat) {
            player.sendMessage(ChatColor.RED + "Вы отключили полицейский чат!");
            return;
        }
        
        // Check if player has police permissions
        if (!player.hasPermission("chatplugin.police")) {
            player.sendMessage(ChatColor.RED + "У вас нет прав для использования полицейского чата!");
            return;
        }
        
        String formattedMessage = formatMessage(player, message, "Полиция");
        for (Player target : Bukkit.getOnlinePlayers()) {
            if (target.hasPermission("chatplugin.police")) {
                if (isPlayerIgnored(target, player)) continue;
                target.spigot().sendMessage(net.md_5.bungee.api.chat.TextComponent.fromLegacyText(formattedMessage));
            }
        }
    }
    
    private void handleWhisperChat(Player player, String message, ChatSettings settings) {
        if (!settings.showWhisperChat) {
            player.sendMessage(ChatColor.RED + "Вы отключили шепчущий чат!");
            return;
        }
        
        Location playerLoc = player.getLocation();
        String formattedMessage = formatMessage(player, message, "Шепот");
        
        for (Player target : player.getWorld().getPlayers()) {
            if (target.getLocation().distance(playerLoc) <= 5) {
                if (isPlayerIgnored(target, player)) continue;
                target.spigot().sendMessage(net.md_5.bungee.api.chat.TextComponent.fromLegacyText(formattedMessage));
            }
        }
    }
    
    private String formatMessage(Player player, String message, String chatType) {
        TextComponent component = new TextComponent();
        
        // Add chat type prefix
        component.setText("[" + chatType + "] ");
        component.setColor(net.md_5.bungee.api.ChatColor.GRAY);
        
        // Add player name with hover and click events
        String displayName = player.hasMetadata("originalName") ? 
            player.getMetadata("originalName").get(0).asString() : player.getName();
        TextComponent playerName = new TextComponent(displayName + ": ");
        playerName.setColor(net.md_5.bungee.api.ChatColor.AQUA);
        playerName.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, 
            new ComponentBuilder("Игрок: " + displayName).create()));
        playerName.setClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, 
            "/msg " + displayName + " "));
        
        component.addExtra(playerName);
        
        // Process message for placeholders, mentions, and emojis
        String processedMessage = processMessagePlaceholders(player, message);
        processedMessage = processMessageMentions(player, processedMessage);
        processedMessage = replaceEmojis(processedMessage); // Apply emoji replacement
        TextComponent messageComponent = new TextComponent(processedMessage);
        messageComponent.setColor(net.md_5.bungee.api.ChatColor.WHITE);
        
        component.addExtra(messageComponent);
        
        return component.toLegacyText();
    }
    
    private String processMessagePlaceholders(Player player, String message) {
        return PlaceholderHandler.processPlaceholders(player, message);
    }
    
    private String processMessageMentions(Player sender, String message) {
        String result = message;
        
        // Handle @everyone mentions
        if (result.contains("@everyone")) {
            result = result.replace("@everyone", 
                ChatColor.LIGHT_PURPLE + "@everyone" + ChatColor.RESET);
            
            // Send ping to all players who haven't disabled pings
            for (Player target : Bukkit.getOnlinePlayers()) {
                ChatSettings targetSettings = playerSettings.get(target.getUniqueId());
                if (targetSettings != null && targetSettings.receiveEveryonePings) {
                    sendEveryonePing(target, sender);
                }
            }
        }
        
        // Handle @player mentions
        Pattern pattern = Pattern.compile("@(\\w+)");
        Matcher matcher = pattern.matcher(result);
        
        while (matcher.find()) {
            String playerName = matcher.group(1);
            Player target = Bukkit.getPlayerExact(playerName);
            
            if (target != null && target.isOnline()) {
                result = result.replace("@" + playerName, 
                    ChatColor.YELLOW + "@" + playerName + ChatColor.RESET);
                
                // Send ping to mentioned player
                ChatSettings targetSettings = playerSettings.get(target.getUniqueId());
                if (targetSettings != null && targetSettings.receiveMentionPings) {
                    sendMentionPing(target, sender);
                }
            }
        }
        
        return result;
    }
    
    private void sendMentionPing(Player target, Player sender) {
        target.playSound(target.getLocation(), "note.pling", 1.0f, 1.0f);
        
        // Send fake achievement (using title)
        target.sendTitle(ChatColor.GOLD + "Пинг!", 
            ChatColor.WHITE + sender.getName() + " упомянул вас в чате", 
            10, 70, 20);
        
        // Send action bar message
        target.spigot().sendMessage(net.md_5.bungee.api.chat.TextComponent.fromLegacyText(
            ChatColor.GOLD + "Вас пинганули в чате игроком " + sender.getName()));
    }
    
    private void sendEveryonePing(Player target, Player sender) {
        target.playSound(target.getLocation(), "note.pling", 1.0f, 1.0f);
        
        // Send fake achievement (using title)
        target.sendTitle(ChatColor.LIGHT_PURPLE + "@everyone", 
            ChatColor.WHITE + "Вас пинганули @everyone", 
            10, 70, 20);
        
        // Send action bar message
        target.spigot().sendMessage(net.md_5.bungee.api.chat.TextComponent.fromLegacyText(
            ChatColor.LIGHT_PURPLE + "Вас пинганули @everyone от " + sender.getName()));
    }
    
    private void sendChatBubble(Player player, String message) {
        // This is a simplified implementation - in a real plugin you'd use text displays
        // For now, we'll just send the message to the player as a title
        player.sendTitle("", ChatColor.stripColor(message), 0, 40, 10);
    }
    
    private boolean isExcessiveCaps(String message) {
        int totalLetters = 0;
        int capitalLetters = 0;
        
        for (char c : message.toCharArray()) {
            if (Character.isLetter(c)) {
                totalLetters++;
                if (Character.isUpperCase(c)) {
                    capitalLetters++;
                }
            }
        }
        
        if (totalLetters == 0) return false;
        
        double capPercentage = (double) capitalLetters / totalLetters;
        return capPercentage > 0.6; // More than 60% caps
    }
    
    private boolean isPlayerIgnored(Player target, Player sender) {
        ChatSettings targetSettings = playerSettings.get(target.getUniqueId());
        if (targetSettings == null) return false;
        
        return targetSettings.ignoredPlayers.contains(sender.getUniqueId());
    }
    
    private void broadcastMessage(String message, ChatSettings excludeSettings) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            ChatSettings settings = playerSettings.get(player.getUniqueId());
            if (settings != null && settings.showGlobalChat) {
                // Check if player is ignoring the sender (this would require tracking the sender)
                // For now, we'll broadcast to all players who have global chat enabled
                player.spigot().sendMessage(net.md_5.bungee.api.chat.TextComponent.fromLegacyText(message));
            }
        }
    }
    
    // Broadcast message from a specific player (to properly handle ignoring)
    private void broadcastMessageFromPlayer(String message, Player sender) {
        for (Player player : Bukkit.getOnlinePlayers()) {
            // Skip the sender
            if (player.getUniqueId().equals(sender.getUniqueId())) {
                continue;
            }
            
            ChatSettings settings = playerSettings.get(player.getUniqueId());
            if (settings != null && settings.showGlobalChat) {
                // Check if this player is ignoring the sender
                if (isPlayerIgnored(player, sender)) {
                    continue; // Skip this player
                }
                
                player.spigot().sendMessage(net.md_5.bungee.api.chat.TextComponent.fromLegacyText(message));
            }
        }
    }
    
    @Override
    public boolean onCommand(CommandSender sender, Command command, String label, String[] args) {
        if (!(sender instanceof Player)) {
            sender.sendMessage("Только игроки могут использовать эту команду!");
            return true;
        }
        
        Player player = (Player) sender;
        String commandName = command.getName().toLowerCase();
        
        switch (commandName) {
            case "chatsettings":
                openChatSettingsGUI(player);
                break;
            case "pm":
            case "msg":
                if (args.length < 2) {
                    player.sendMessage(ChatColor.RED + "Использование: /" + label + " <игрок> <сообщение>");
                    return true;
                }
                
                String targetName = args[0];
                String message = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                
                Player target = Bukkit.getPlayerExact(targetName);
                if (target == null || !target.isOnline()) {
                    player.sendMessage(ChatColor.RED + "Игрок не найден или не в сети!");
                    return true;
                }
                
                // Check if sender is ignored by target
                ChatSettings targetSettings = playerSettings.get(target.getUniqueId());
                if (targetSettings != null && targetSettings.ignoredPlayers.contains(player.getUniqueId())) {
                    player.sendMessage(ChatColor.RED + "Ваше сообщение не доставлено - вы заблокированы у этого игрока!");
                    return true;
                }
                
                // Send private message
                sendPrivateMessage(player, target, message);
                break;
            case "r":
                if (args.length < 1) {
                    player.sendMessage(ChatColor.RED + "Использование: /r <сообщение>");
                    return true;
                }
                
                UUID lastMessaged = lastMessagedPlayers.get(player.getUniqueId());
                if (lastMessaged == null) {
                    player.sendMessage(ChatColor.RED + "Нету последнего сообщения для ответа!");
                    return true;
                }
                
                Player replyTarget = Bukkit.getPlayer(lastMessaged);
                if (replyTarget == null || !replyTarget.isOnline()) {
                    player.sendMessage(ChatColor.RED + "Игрок не в сети!");
                    return true;
                }
                
                message = String.join(" ", args);
                
                // Check if sender is ignored by target
                targetSettings = playerSettings.get(replyTarget.getUniqueId());
                if (targetSettings != null && targetSettings.ignoredPlayers.contains(player.getUniqueId())) {
                    player.sendMessage(ChatColor.RED + "Ваше сообщение не доставлено - вы заблокированы у этого игрока!");
                    return true;
                }
                
                sendPrivateMessage(player, replyTarget, message);
                break;
            case "ignore":
                if (args.length < 1) {
                    player.sendMessage(ChatColor.RED + "Использование: /ignore <игрок>");
                    return true;
                }
                
                targetName = args[0];
                target = Bukkit.getPlayerExact(targetName);
                if (target == null || !target.isOnline()) {
                    player.sendMessage(ChatColor.RED + "Игрок не найден или не в сети!");
                    return true;
                }
                
                toggleIgnorePlayer(player, target);
                break;
            case "viewinv":
                if (args.length < 1) {
                    player.sendMessage(ChatColor.RED + "Использование: /viewinv <игрок>");
                    return true;
                }
                
                String invTargetName = args[0];
                Player invTarget = Bukkit.getPlayerExact(invTargetName);
                if (invTarget == null || !invTarget.isOnline()) {
                    player.sendMessage(ChatColor.RED + "Игрок не найден или не в сети!");
                    return true;
                }
                
                PlaceholderHandler.openInventoryView(player, invTarget);
                break;
            case "viewec":
                if (args.length < 1) {
                    player.sendMessage(ChatColor.RED + "Использование: /viewec <игрок>");
                    return true;
                }
                
                String ecTargetName = args[0];
                Player ecTarget = Bukkit.getPlayerExact(ecTargetName);
                if (ecTarget == null || !ecTarget.isOnline()) {
                    player.sendMessage(ChatColor.RED + "Игрок не найден или не в сети!");
                    return true;
                }
                
                PlaceholderHandler.openEnderChestView(player, ecTarget);
                break;
            case "nick":
                if (args.length < 1) {
                    player.sendMessage(ChatColor.RED + "Использование: /nick <ник>");
                    return true;
                }
                
                String newNick = String.join("_", args); // Join with underscores to allow spaces
                changeNickname(player, newNick);
                player.sendMessage(ChatColor.GREEN + "Ваш ник изменен на " + newNick);
                break;
            case "color":
                if (args.length < 2) {
                    player.sendMessage(ChatColor.RED + "Использование: /color <цвет> <сообщение>");
                    return true;
                }
                
                String colorCode = args[0];
                String colorMessage = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                String coloredMessage = applyColorCode(colorMessage, colorCode);
                
                // Log and broadcast the message
                logMessage(player.getName(), coloredMessage);
                String formattedMessage = ChatColor.AQUA + "[" + player.getName() + "] " + coloredMessage;
                broadcastMessage(formattedMessage, getPlayerSettings(player));
                break;
            case "emote":
                if (args.length < 1) {
                    player.sendMessage(ChatColor.RED + "Использование: /emote <действие>");
                    return true;
                }
                
                String emoteAction = String.join(" ", args);
                handleEmote(player, emoteAction, getPlayerSettings(player));
                break;
            case "whisper":
                if (args.length < 1) {
                    player.sendMessage(ChatColor.RED + "Использование: /whisper <сообщение>");
                    return true;
                }
                
                String whisperMessage = String.join(" ", args);
                handleWhisper(player, whisperMessage, getPlayerSettings(player));
                break;
            case "shout":
                if (args.length < 1) {
                    player.sendMessage(ChatColor.RED + "Использование: /shout <сообщение>");
                    return true;
                }
                
                String shoutMessage = String.join(" ", args);
                handleShout(player, shoutMessage, getPlayerSettings(player));
                break;
            case "filter":
                if (!player.hasPermission("chatplugin.filter")) {
                    player.sendMessage(ChatColor.RED + "У вас нет прав для использования этой команды!");
                    return true;
                }
                
                if (args.length < 1) {
                    player.sendMessage(ChatColor.RED + "Использование: /filter <add/remove/list> <слово>");
                    return true;
                }
                
                String action = args[0].toLowerCase();
                switch (action) {
                    case "add":
                        if (args.length < 2) {
                            player.sendMessage(ChatColor.RED + "Использование: /filter add <слово>");
                            return true;
                        }
                        bannedWords.add(args[1].toLowerCase());
                        player.sendMessage(ChatColor.GREEN + "Слово '" + args[1] + "' добавлено в фильтр");
                        break;
                    case "remove":
                        if (args.length < 2) {
                            player.sendMessage(ChatColor.RED + "Использование: /filter remove <слово>");
                            return true;
                        }
                        bannedWords.remove(args[1].toLowerCase());
                        player.sendMessage(ChatColor.GREEN + "Слово '" + args[1] + "' удалено из фильтра");
                        break;
                    case "list":
                        player.sendMessage(ChatColor.AQUA + "Фильтр слов: " + String.join(", ", bannedWords));
                        break;
                    default:
                        player.sendMessage(ChatColor.RED + "Доступные действия: add, remove, list");
                        break;
                }
                break;
            case "gag":
                if (!player.hasPermission("chatplugin.gag")) {
                    player.sendMessage(ChatColor.RED + "У вас нет прав для использования этой команды!");
                    return true;
                }
                
                if (args.length < 1) {
                    player.sendMessage(ChatColor.RED + "Использование: /gag <игрок>");
                    return true;
                }
                
                String gagTargetName = args[0];
                Player gagTarget = Bukkit.getPlayerExact(gagTargetName);
                if (gagTarget == null || !gagTarget.isOnline()) {
                    player.sendMessage(ChatColor.RED + "Игрок не найден или не в сети!");
                    return true;
                }
                
                // Toggle gag status
                boolean isGagged = gagTarget.hasMetadata("gagged");
                if (isGagged) {
                    gagTarget.removeMetadata("gagged", this);
                    player.sendMessage(ChatColor.GREEN + "Игрок " + gagTargetName + " больше не заглушен");
                    gagTarget.sendMessage(ChatColor.GREEN + "Вы были разглушены администратором");
                } else {
                    gagTarget.setMetadata("gagged", new org.bukkit.metadata.FixedMetadataValue(this, true));
                    player.sendMessage(ChatColor.GREEN + "Игрок " + gagTargetName + " заглушен");
                    gagTarget.sendMessage(ChatColor.RED + "Вы были заглушены администратором");
                }
                break;
            case "mute":
                if (!player.hasPermission("chatplugin.mute")) {
                    player.sendMessage(ChatColor.RED + "У вас нет прав для использования этой команды!");
                    return true;
                }
                
                if (args.length < 1) {
                    player.sendMessage(ChatColor.RED + "Использование: /mute <игрок>");
                    return true;
                }
                
                String muteTargetName = args[0];
                Player muteTarget = Bukkit.getPlayerExact(muteTargetName);
                if (muteTarget == null || !muteTarget.isOnline()) {
                    player.sendMessage(ChatColor.RED + "Игрок не найден или не в сети!");
                    return true;
                }
                
                // Toggle mute status
                boolean isMuted = muteTarget.hasMetadata("muted");
                if (isMuted) {
                    muteTarget.removeMetadata("muted", this);
                    player.sendMessage(ChatColor.GREEN + "Игрок " + muteTargetName + " больше не в муте");
                    muteTarget.sendMessage(ChatColor.GREEN + "Вы были размучены администратором");
                } else {
                    muteTarget.setMetadata("muted", new org.bukkit.metadata.FixedMetadataValue(this, true));
                    player.sendMessage(ChatColor.GREEN + "Игрок " + muteTargetName + " в муте");
                    muteTarget.sendMessage(ChatColor.RED + "Вы были замучены администратором");
                }
                break;
            case "warn":
                if (!player.hasPermission("chatplugin.warn")) {
                    player.sendMessage(ChatColor.RED + "У вас нет прав для использования этой команды!");
                    return true;
                }
                
                if (args.length < 2) {
                    player.sendMessage(ChatColor.RED + "Использование: /warn <игрок> <причина>");
                    return true;
                }
                
                String warnTargetName = args[0];
                String warnReason = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                
                Player warnTarget = Bukkit.getPlayerExact(warnTargetName);
                if (warnTarget == null || !warnTarget.isOnline()) {
                    player.sendMessage(ChatColor.RED + "Игрок не найден или не в сети!");
                    return true;
                }
                
                player.sendMessage(ChatColor.YELLOW + "Игрок " + warnTargetName + " получил предупреждение за: " + warnReason);
                warnTarget.sendMessage(ChatColor.RED + "Вы получили предупреждение за: " + warnReason);
                
                // Log the warning
                String logEntry = "[" + new Date() + "] " + player.getName() + " warned " + warnTarget.getName() + " for: " + warnReason;
                // In a real implementation, you would save this to a file or database
                break;
            case "report":
                if (args.length < 2) {
                    player.sendMessage(ChatColor.RED + "Использование: /report <игрок> <причина>");
                    return true;
                }
                
                String reportedName = args[0];
                String reportReason = String.join(" ", Arrays.copyOfRange(args, 1, args.length));
                
                Player reportedPlayer = Bukkit.getPlayerExact(reportedName);
                if (reportedPlayer == null || !reportedPlayer.isOnline()) {
                    player.sendMessage(ChatColor.RED + "Игрок не найден или не в сети!");
                    return true;
                }
                
                // Find the last message from the reported player to include in the report
                List<String> playerLog = getPlayerChatLog(reportedPlayer.getName(), 1);
                String lastMessage = playerLog.isEmpty() ? "No recent messages" : playerLog.get(0);
                
                addReport(player, reportedPlayer, lastMessage, reportReason);
                player.sendMessage(ChatColor.GREEN + "Жалоба на игрока " + reportedName + " отправлена модераторам");
                break;
            case "chatlog":
                if (!player.hasPermission("chatplugin.chatlog")) {
                    player.sendMessage(ChatColor.RED + "У вас нет прав для использования этой команды!");
                    return true;
                }
                
                int count = 10; // Default count
                String playerName = null;
                
                if (args.length >= 1) {
                    try {
                        count = Integer.parseInt(args[args.length - 1]);
                    } catch (NumberFormatException e) {
                        // If last argument is not a number, treat it as player name
                        playerName = args[0];
                    }
                    
                    if (args.length == 2) {
                        playerName = args[0];
                        try {
                            count = Integer.parseInt(args[1]);
                        } catch (NumberFormatException e) {
                            // Use default count
                        }
                    }
                }
                
                List<String> logEntries;
                if (playerName != null) {
                    logEntries = getPlayerChatLog(playerName, count);
                    player.sendMessage(ChatColor.AQUA + "Последние " + count + " сообщений игрока " + playerName + ":");
                } else {
                    logEntries = chatLog.subList(
                        Math.max(chatLog.size() - count, 0), 
                        chatLog.size()
                    );
                    player.sendMessage(ChatColor.AQUA + "Последние " + count + " сообщений в чате:");
                }
                
                for (String logEntry : logEntries) {
                    player.sendMessage(ChatColor.GRAY + logEntry);
                }
                break;
            case "findchat":
                if (!player.hasPermission("chatplugin.findchat")) {
                    player.sendMessage(ChatColor.RED + "У вас нет прав для использования этой команды!");
                    return true;
                }
                
                if (args.length < 1) {
                    player.sendMessage(ChatColor.RED + "Использование: /findchat <ключевое слово>");
                    return true;
                }
                
                String keyword = String.join(" ", args);
                List<String> searchResults = searchChatLog(keyword);
                
                player.sendMessage(ChatColor.AQUA + "Найдено " + searchResults.size() + " результатов для '" + keyword + "':");
                for (String result : searchResults) {
                    player.sendMessage(ChatColor.GRAY + result);
                }
                break;
            case "glow":
                if (args.length < 1) {
                    player.sendMessage(ChatColor.RED + "Использование: /glow <сообщение>");
                    return true;
                }
                
                String glowMessage = String.join(" ", args);
                // Create glowing text using formatting
                String glowingText = ChatColor.WHITE + "" + ChatColor.BOLD + "" + ChatColor.MAGIC + glowMessage + ChatColor.RESET;
                
                // Log and broadcast the message
                logMessage(player.getName(), glowingText);
                String formattedGlowMessage = ChatColor.AQUA + "[" + player.getName() + "] " + glowingText;
                broadcastMessage(formattedGlowMessage, getPlayerSettings(player));
                break;
            default:
                player.sendMessage(ChatColor.RED + "Неизвестная команда: " + commandName);
                return false;
        }
        
        return true;
    }
    
    private void openChatSettingsGUI(Player player) {
        // Open the GUI
        ChatSettingsGUI gui = new ChatSettingsGUI();
        gui.openSettingsGUI(player);
    }
    
    private void sendPrivateMessage(Player sender, Player target, String message) {
        ChatSettings senderSettings = playerSettings.get(sender.getUniqueId());
        ChatSettings targetSettings = playerSettings.get(target.getUniqueId());
        
        if (targetSettings != null && !targetSettings.showPrivateMessages) {
            sender.sendMessage(ChatColor.RED + "Игрок отключил личные сообщения!");
            return;
        }
        
        // Format private message
        String formattedMessage = ChatColor.GOLD + "[ЛС] " + 
            ChatColor.AQUA + sender.getName() + " -> " + 
            ChatColor.AQUA + target.getName() + ": " + 
            ChatColor.WHITE + message;
        
        sender.spigot().sendMessage(net.md_5.bungee.api.chat.TextComponent.fromLegacyText(formattedMessage));
        target.spigot().sendMessage(net.md_5.bungee.api.chat.TextComponent.fromLegacyText(formattedMessage));
        
        // Update last messaged players
        lastMessagedPlayers.put(sender.getUniqueId(), target.getUniqueId());
        lastMessagedPlayers.put(target.getUniqueId(), sender.getUniqueId());
        
        // Play sound for target
        target.playSound(target.getLocation(), "random.pop", 1.0f, 1.0f);
    }
    
    private void toggleIgnorePlayer(Player player, Player target) {
        ChatSettings settings = playerSettings.get(player.getUniqueId());
        if (settings == null) {
            settings = new ChatSettings();
            playerSettings.put(player.getUniqueId(), settings);
        }
        
        if (settings.ignoredPlayers.contains(target.getUniqueId())) {
            settings.ignoredPlayers.remove(target.getUniqueId());
            player.sendMessage(ChatColor.GREEN + "Вы разблокировали игрока " + target.getName());
        } else {
            settings.ignoredPlayers.add(target.getUniqueId());
            player.sendMessage(ChatColor.RED + "Вы заблокировали игрока " + target.getName());
        }
    }
    
    @Override
    public List<String> onTabComplete(CommandSender sender, Command command, String alias, String[] args) {
        List<String> completions = new ArrayList<>();
        
        String cmdName = command.getName().toLowerCase();
        
        switch (cmdName) {
            case "msg":
            case "pm":
            case "ignore":
            case "viewinv":
            case "viewec":
            case "gag":
            case "mute":
            case "warn":
            case "report":
                if (args.length == 1) {
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        completions.add(player.getName());
                    }
                }
                break;
            case "filter":
                if (args.length == 1) {
                    completions.add("add");
                    completions.add("remove");
                    completions.add("list");
                } else if (args.length == 2 && "remove".equalsIgnoreCase(args[0])) {
                    completions.addAll(bannedWords);
                }
                break;
            case "color":
                if (args.length == 1) {
                    completions.add("BLACK");
                    completions.add("DARK_BLUE");
                    completions.add("DARK_GREEN");
                    completions.add("DARK_AQUA");
                    completions.add("DARK_RED");
                    completions.add("DARK_PURPLE");
                    completions.add("GOLD");
                    completions.add("GRAY");
                    completions.add("DARK_GRAY");
                    completions.add("BLUE");
                    completions.add("GREEN");
                    completions.add("AQUA");
                    completions.add("RED");
                    completions.add("LIGHT_PURPLE");
                    completions.add("YELLOW");
                    completions.add("WHITE");
                }
                break;
            case "chatlog":
                if (args.length == 1) {
                    for (Player player : Bukkit.getOnlinePlayers()) {
                        completions.add(player.getName());
                    }
                    // Add number suggestions for count
                    for (int i = 1; i <= 50; i++) {
                        completions.add(String.valueOf(i));
                    }
                } else if (args.length == 2) {
                    for (int i = 1; i <= 50; i++) {
                        completions.add(String.valueOf(i));
                    }
                }
                break;
        }
        
        // Filter completions based on what the user has typed
        if (args.length > 0 && !args[args.length - 1].isEmpty()) {
            String lastArg = args[args.length - 1].toLowerCase();
            completions.removeIf(completion -> !completion.toLowerCase().startsWith(lastArg));
        }
        
        return completions;
    }
    
    public ChatSettings getPlayerSettings(Player player) {
        return playerSettings.get(player.getUniqueId());
    }
    
    public void setPlayerSettings(Player player, ChatSettings settings) {
        playerSettings.put(player.getUniqueId(), settings);
    }
    
    // Emoji replacement system
    private String replaceEmojis(String message) {
        String result = message;
        
        // Common emoji replacements
        result = result.replaceAll(":\\)", "☺");
        result = result.replaceAll(":\\\\\\(", "☹");
        result = result.replaceAll(":D", "☻");
        result = result.replaceAll(":p", "😛");
        result = result.replaceAll(":P", "😛");
        result = result.replaceAll(":o", "😮");
        result = result.replaceAll(":O", "😮");
        result = result.replaceAll(":\\*", "😘");
        result = result.replaceAll("B\\)", "😎");
        result = result.replaceAll(":\\|", "😐");
        result = result.replaceAll("<3", "❤");
        result = result.replaceAll(":\\/", "😕");
        result = result.replaceAll(":s", "😅");
        result = result.replaceAll(":S", "😅");
        result = result.replaceAll("o_O", "😳");
        result = result.replaceAll(":@", "😠");
        result = result.replaceAll(">:\\\\(", "😡");
        result = result.replaceAll(":3", "😺");
        result = result.replaceAll("\\^_\\^", "😊");
        result = result.replaceAll("\\-_\\-", "😑");
        result = result.replaceAll("\\.\\-\\.", "😐");
        result = result.replaceAll(":\\+1:", "👍");
        result = result.replaceAll(":'\\(", "😢");
        result = result.replaceAll(":heel:", "🖕");
        result = result.replaceAll(":shrug:", "¯\\\\_(ツ)_/¯");
        result = result.replaceAll(":tableflip:", "╯°□°）╯");
        result = result.replaceAll(":lenny:", "( ͡° ͜ʖ ͡°)");
        
        return result;
    }
    
    // New chat mechanics
    private void handleActionMessage(Player player, String action, ChatSettings settings) {
        if (!settings.showGlobalChat) {
            player.sendMessage(ChatColor.RED + "Вы отключили глобальный чат!");
            return;
        }
        
        String formattedMessage = ChatColor.GOLD + "* " + player.getName() + " " + action;
        broadcastMessage(formattedMessage, settings);
    }
    
    private void handleReplyMessage(Player player, String message, ChatSettings settings) {
        UUID lastMessaged = lastMessagedPlayers.get(player.getUniqueId());
        if (lastMessaged == null) {
            player.sendMessage(ChatColor.RED + "Нету последнего сообщения для ответа!");
            return;
        }
        
        Player replyTarget = Bukkit.getPlayer(lastMessaged);
        if (replyTarget == null || !replyTarget.isOnline()) {
            player.sendMessage(ChatColor.RED + "Игрок не в сети!");
            return;
        }
        
        // Check if sender is ignored by target
        ChatSettings targetSettings = playerSettings.get(replyTarget.getUniqueId());
        if (targetSettings != null && targetSettings.ignoredPlayers.contains(player.getUniqueId())) {
            player.sendMessage(ChatColor.RED + "Ваше сообщение не доставлено - вы заблокированы у этого игрока!");
            return;
        }
        
        sendPrivateMessage(player, replyTarget, message);
    }
    
    private void handleAFKCommand(Player player, ChatSettings settings) {
        // Toggle AFK status
        boolean isAFK = !player.hasMetadata("afk");
        
        if (isAFK) {
            player.setMetadata("afk", new org.bukkit.metadata.FixedMetadataValue(this, true));
            String afkMessage = ChatColor.YELLOW + player.getName() + " теперь в AFK";
            broadcastMessage(afkMessage, settings);
        } else {
            player.removeMetadata("afk", this);
            String afkMessage = ChatColor.YELLOW + player.getName() + " больше не в AFK";
            broadcastMessage(afkMessage, settings);
        }
    }
    
    // Command for nicknames
    public void changeNickname(Player player, String newNick) {
        // Store original name if not already stored
        if (!player.hasMetadata("originalName")) {
            player.setMetadata("originalName", new org.bukkit.metadata.FixedMetadataValue(this, player.getName()));
        }
        
        // Set new display name
        player.setDisplayName(newNick);
        player.setPlayerListName(newNick);
    }
    
    // Command for colored text
    public String applyColorCode(String message, String colorCode) {
        ChatColor color = ChatColor.getByChar(colorCode);
        if (color != null) {
            return color + message;
        }
        return message;
    }
    
    // Emote system
    public void handleEmote(Player player, String emote, ChatSettings settings) {
        String formattedMessage = ChatColor.AQUA + "* " + player.getName() + " " + emote;
        broadcastMessage(formattedMessage, settings);
    }
    
    // Whisper system (very close players)
    public void handleWhisper(Player player, String message, ChatSettings settings) {
        Location playerLoc = player.getLocation();
        String formattedMessage = ChatColor.GRAY + "[Шепот] " + ChatColor.WHITE + player.getName() + ": " + message;
        
        for (Player target : player.getWorld().getPlayers()) {
            if (target.getLocation().distance(playerLoc) <= 3) { // 3 block radius
                if (isPlayerIgnored(target, player)) continue;
                target.spigot().sendMessage(net.md_5.bungee.api.chat.TextComponent.fromLegacyText(formattedMessage));
            }
        }
    }

    // Shout system (broadcast to larger area)
    public void handleShout(Player player, String message, ChatSettings settings) {
        if (!settings.showGlobalChat) {
            player.sendMessage(ChatColor.RED + "Вы отключили глобальный чат!");
            return;
        }

        Location playerLoc = player.getLocation();
        String formattedMessage = ChatColor.RED + "[Крик] " + ChatColor.WHITE + player.getName() + ": " + message.toUpperCase();

        for (Player target : player.getWorld().getPlayers()) {
            if (target.getLocation().distance(playerLoc) <= 200) { // 200 block radius
                if (isPlayerIgnored(target, player)) continue;
                target.spigot().sendMessage(net.md_5.bungee.api.chat.TextComponent.fromLegacyText(formattedMessage));
            }
        }
    }

    // Message logging system
    private List<String> chatLog = new ArrayList<>();
    private Map<String, List<String>> playerChatLog = new HashMap<>();

    public void logMessage(String playerName, String message) {
        String logEntry = "[" + new Date() + "] " + playerName + ": " + message;
        chatLog.add(logEntry);

        // Keep only last 1000 messages
        if (chatLog.size() > 1000) {
            chatLog = chatLog.subList(chatLog.size() - 1000, chatLog.size());
        }

        // Log player-specific messages
        playerChatLog.computeIfAbsent(playerName, k -> new ArrayList<>()).add(logEntry);

        // Keep only last 100 messages per player
        List<String> playerLog = playerChatLog.get(playerName);
        if (playerLog.size() > 100) {
            playerChatLog.put(playerName, playerLog.subList(playerLog.size() - 100, playerLog.size()));
        }
    }

    public List<String> getPlayerChatLog(String playerName, int count) {
        List<String> log = playerChatLog.getOrDefault(playerName, new ArrayList<>());
        int size = log.size();
        if (size <= count) {
            return new ArrayList<>(log);
        } else {
            return new ArrayList<>(log.subList(size - count, size));
        }
    }

    public List<String> searchChatLog(String keyword) {
        List<String> results = new ArrayList<>();
        for (String logEntry : chatLog) {
            if (logEntry.toLowerCase().contains(keyword.toLowerCase())) {
                results.add(logEntry);
            }
        }
        return results;
    }

    // Auto-filter system
    private List<String> bannedWords = Arrays.asList("badword1", "badword2"); // In real implementation, load from config

    public String filterMessage(String message) {
        String filtered = message;
        for (String word : bannedWords) {
            filtered = filtered.replaceAll("(?i)" + Pattern.quote(word), "***");
        }
        return filtered;
    }

    // Report system
    private Map<UUID, List<String>> reports = new HashMap<>();

    public void addReport(Player reporter, Player reported, String message, String reason) {
        UUID reportedId = reported.getUniqueId();
        String reportEntry = "[" + new Date() + "] " + reporter.getName() + " reported " +
                           reported.getName() + " for: " + reason + " (Message: " + message + ")";

        reports.computeIfAbsent(reportedId, k -> new ArrayList<>()).add(reportEntry);

        // Notify online moderators
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.hasPermission("chatplugin.moderator")) {
                player.sendMessage(ChatColor.RED + "[REPORT] " + ChatColor.WHITE + reportEntry);
            }
        }
    }
}

class ChatSettings {
    public boolean showLocalChat = true;
    public boolean showGlobalChat = true;
    public boolean showWhisperChat = true;
    public boolean showPoliceChat = true;
    public boolean showJoinLeave = true;
    public boolean showPrivateMessages = true;
    public boolean receiveMentionPings = true;
    public boolean receiveEveryonePings = true;
    public boolean showChatBubbles = false;
    public boolean enableCapsProtection = true;
    public Set<UUID> ignoredPlayers = new HashSet<>();
    
    public void loadFromConfig(FileConfiguration config, String path) {
        showLocalChat = config.getBoolean(path + ".showLocalChat", true);
        showGlobalChat = config.getBoolean(path + ".showGlobalChat", true);
        showWhisperChat = config.getBoolean(path + ".showWhisperChat", true);
        showPoliceChat = config.getBoolean(path + ".showPoliceChat", true);
        showJoinLeave = config.getBoolean(path + ".showJoinLeave", true);
        showPrivateMessages = config.getBoolean(path + ".showPrivateMessages", true);
        receiveMentionPings = config.getBoolean(path + ".receiveMentionPings", true);
        receiveEveryonePings = config.getBoolean(path + ".receiveEveryonePings", true);
        showChatBubbles = config.getBoolean(path + ".showChatBubbles", false);
        enableCapsProtection = config.getBoolean(path + ".enableCapsProtection", true);
        
        // Load ignored players
        ignoredPlayers.clear();
        for (String uuidStr : config.getStringList(path + ".ignoredPlayers")) {
            try {
                ignoredPlayers.add(UUID.fromString(uuidStr));
            } catch (IllegalArgumentException e) {
                // Invalid UUID, skip
            }
        }
    }
    
    public void saveToConfig(FileConfiguration config, String path) {
        config.set(path + ".showLocalChat", showLocalChat);
        config.set(path + ".showGlobalChat", showGlobalChat);
        config.set(path + ".showWhisperChat", showWhisperChat);
        config.set(path + ".showPoliceChat", showPoliceChat);
        config.set(path + ".showJoinLeave", showJoinLeave);
        config.set(path + ".showPrivateMessages", showPrivateMessages);
        config.set(path + ".receiveMentionPings", receiveMentionPings);
        config.set(path + ".receiveEveryonePings", receiveEveryonePings);
        config.set(path + ".showChatBubbles", showChatBubbles);
        config.set(path + ".enableCapsProtection", enableCapsProtection);
        
        // Save ignored players
        java.util.List<String> ignoredList = new java.util.ArrayList<>();
        for (UUID uuid : ignoredPlayers) {
            ignoredList.add(uuid.toString());
        }
        config.set(path + ".ignoredPlayers", ignoredList);
    }
}

class ChatSettingsGUI implements Listener {
    
    private static final int INVENTORY_SIZE = 27;
    private static final String INVENTORY_TITLE = "Настройки чата";
    
    public void openSettingsGUI(Player player) {
        ChatSettings settings = ChatPlugin.getInstance().getPlayerSettings(player);
        if (settings == null) {
            settings = new ChatSettings();
            ChatPlugin.getInstance().setPlayerSettings(player, settings);
        }
        
        Inventory inventory = Bukkit.createInventory(null, INVENTORY_SIZE, INVENTORY_TITLE);
        
        // Local chat toggle
        ItemStack localChatItem = createToggleItem(
            Material.STONE, 
            "Локальный чат", 
            "Показывать локальный чат", 
            settings.showLocalChat
        );
        localChatItem.setAmount(1);
        inventory.setItem(0, localChatItem);
        
        // Global chat toggle
        ItemStack globalChatItem = createToggleItem(
            Material.IRON_INGOT, 
            "Глобальный чат", 
            "Показывать глобальный чат", 
            settings.showGlobalChat
        );
        globalChatItem.setAmount(2);
        inventory.setItem(1, globalChatItem);
        
        // Whisper chat toggle
        ItemStack whisperChatItem = createToggleItem(
            Material.FEATHER, 
            "Шепчущий чат", 
            "Показывать шепчущий чат", 
            settings.showWhisperChat
        );
        whisperChatItem.setAmount(3);
        inventory.setItem(2, whisperChatItem);
        
        // Police chat toggle
        ItemStack policeChatItem = createToggleItem(
            Material.BLUE_DYE, 
            "Полицейский чат", 
            "Показывать полицейский чат", 
            settings.showPoliceChat
        );
        policeChatItem.setAmount(4);
        inventory.setItem(3, policeChatItem);
        
        // Join/leave messages toggle
        ItemStack joinLeaveItem = createToggleItem(
            Material.PAPER, 
            "Сообщения о входе/выходе", 
            "Показывать сообщения о входе и выходе игроков", 
            settings.showJoinLeave
        );
        joinLeaveItem.setAmount(5);
        inventory.setItem(4, joinLeaveItem);
        
        // Private messages toggle
        ItemStack privateMsgItem = createToggleItem(
            Material.WRITABLE_BOOK, 
            "Личные сообщения", 
            "Показывать личные сообщения", 
            settings.showPrivateMessages
        );
        privateMsgItem.setAmount(6);
        inventory.setItem(5, privateMsgItem);
        
        // Mention pings toggle
        ItemStack mentionPingsItem = createToggleItem(
            Material.NOTE_BLOCK, 
            "Пинги упоминаний", 
            "Получать пинги при упоминании", 
            settings.receiveMentionPings
        );
        mentionPingsItem.setAmount(7);
        inventory.setItem(6, mentionPingsItem);
        
        // Everyone pings toggle
        ItemStack everyonePingsItem = createToggleItem(
            Material.BELL, 
            "@everyone пинги", 
            "Получать @everyone пинги", 
            settings.receiveEveryonePings
        );
        everyonePingsItem.setAmount(8);
        inventory.setItem(7, everyonePingsItem);
        
        // Chat bubbles toggle
        ItemStack chatBubblesItem = createToggleItem(
            Material.SEA_LANTERN, 
            "Чат-баблы", 
            "Показывать сообщения над головой", 
            settings.showChatBubbles
        );
        chatBubblesItem.setAmount(9);
        inventory.setItem(8, chatBubblesItem);
        
        // Caps protection toggle
        ItemStack capsProtectionItem = createToggleItem(
            Material.ANVIL, 
            "Защита от капса", 
            "Включить защиту от капса", 
            settings.enableCapsProtection
        );
        capsProtectionItem.setAmount(10);
        inventory.setItem(9, capsProtectionItem);
        
        // Ignored players info
        ItemStack ignoredInfoItem = new ItemStack(Material.BARRIER);
        ItemMeta ignoredMeta = ignoredInfoItem.getItemMeta();
        ignoredMeta.setDisplayName(ChatColor.RED + "Игнорируемые игроки");
        
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + "Список игроков, чьи");
        lore.add(ChatColor.GRAY + "сообщения вы не видите");
        lore.add("");
        lore.add(ChatColor.YELLOW + "Всего: " + settings.ignoredPlayers.size());
        
        ignoredMeta.setLore(lore);
        ignoredInfoItem.setItemMeta(ignoredMeta);
        inventory.setItem(11, ignoredInfoItem);
        
        // Close button
        ItemStack closeItem = new ItemStack(Material.BARRIER);
        ItemMeta closeMeta = closeItem.getItemMeta();
        closeMeta.setDisplayName(ChatColor.RED + "Закрыть");
        closeItem.setItemMeta(closeMeta);
        inventory.setItem(26, closeItem);
        
        player.openInventory(inventory);
    }
    
    private ItemStack createToggleItem(Material material, String name, String description, boolean enabled) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        
        meta.setDisplayName((enabled ? ChatColor.GREEN : ChatColor.RED) + name);
        
        List<String> lore = new ArrayList<>();
        lore.add(ChatColor.GRAY + description);
        lore.add("");
        lore.add(enabled ? ChatColor.GREEN + "Включено" : ChatColor.RED + "Выключено");
        lore.add(ChatColor.YELLOW + "Нажмите для изменения");
        
        meta.setLore(lore);
        item.setItemMeta(meta);
        
        return item;
    }
    
    @EventHandler
    public void onInventoryClick(InventoryClickEvent event) {
        if (!(event.getWhoClicked() instanceof Player)) {
            return;
        }
        
        Player player = (Player) event.getWhoClicked();
        String inventoryTitle = event.getView().getTitle();
        
        if (!inventoryTitle.equals(INVENTORY_TITLE)) {
            return;
        }
        
        event.setCancelled(true); // Prevent taking items
        
        ItemStack clickedItem = event.getCurrentItem();
        if (clickedItem == null || clickedItem.getType() == Material.AIR) {
            return;
        }
        
        ChatSettings settings = ChatPlugin.getInstance().getPlayerSettings(player);
        if (settings == null) {
            settings = new ChatSettings();
            ChatPlugin.getInstance().setPlayerSettings(player, settings);
        }
        
        int slot = event.getSlot();
        
        switch (slot) {
            case 0: // Local chat
                settings.showLocalChat = !settings.showLocalChat;
                updateInventoryItem(player, slot, settings.showLocalChat);
                break;
            case 1: // Global chat
                settings.showGlobalChat = !settings.showGlobalChat;
                updateInventoryItem(player, slot, settings.showGlobalChat);
                break;
            case 2: // Whisper chat
                settings.showWhisperChat = !settings.showWhisperChat;
                updateInventoryItem(player, slot, settings.showWhisperChat);
                break;
            case 3: // Police chat
                settings.showPoliceChat = !settings.showPoliceChat;
                updateInventoryItem(player, slot, settings.showPoliceChat);
                break;
            case 4: // Join/leave messages
                settings.showJoinLeave = !settings.showJoinLeave;
                updateInventoryItem(player, slot, settings.showJoinLeave);
                break;
            case 5: // Private messages
                settings.showPrivateMessages = !settings.showPrivateMessages;
                updateInventoryItem(player, slot, settings.showPrivateMessages);
                break;
            case 6: // Mention pings
                settings.receiveMentionPings = !settings.receiveMentionPings;
                updateInventoryItem(player, slot, settings.receiveMentionPings);
                break;
            case 7: // Everyone pings
                settings.receiveEveryonePings = !settings.receiveEveryonePings;
                updateInventoryItem(player, slot, settings.receiveEveryonePings);
                break;
            case 8: // Chat bubbles
                settings.showChatBubbles = !settings.showChatBubbles;
                updateInventoryItem(player, slot, settings.showChatBubbles);
                break;
            case 9: // Caps protection
                settings.enableCapsProtection = !settings.enableCapsProtection;
                updateInventoryItem(player, slot, settings.enableCapsProtection);
                break;
            case 26: // Close button
                player.closeInventory();
                break;
        }
        
        // Save settings
        ChatPlugin.getInstance().setPlayerSettings(player, settings);
    }
    
    private void updateInventoryItem(Player player, int slot, boolean enabled) {
        Inventory inventory = player.getOpenInventory().getTopInventory();
        ItemStack item = inventory.getItem(slot);
        
        if (item != null) {
            ItemMeta meta = item.getItemMeta();
            String name = meta.getDisplayName().replace(ChatColor.GREEN.toString(), "")
                                   .replace(ChatColor.RED.toString(), "");
            
            meta.setDisplayName((enabled ? ChatColor.GREEN : ChatColor.RED) + name);
            
            List<String> lore = meta.getLore();
            if (lore != null && lore.size() >= 3) {
                lore.set(2, enabled ? ChatColor.GREEN + "Включено" : ChatColor.RED + "Выключено");
                meta.setLore(lore);
            }
            
            item.setItemMeta(meta);
            inventory.setItem(slot, item);
        }
    }
}

class PlaceholderHandler {
    
    public static String processPlaceholders(Player player, String message) {
        String result = message;
        
        // Handle ^loc placeholder (world and coordinates)
        if (result.contains("^loc")) {
            String locText = ChatColor.GOLD + "[" + 
                player.getWorld().getName() + 
                " X:" + player.getLocation().getBlockX() + 
                " Y:" + player.getLocation().getBlockY() + 
                " Z:" + player.getLocation().getBlockZ() + "]";
            result = result.replace("^loc", locText);
        }
        
        // Handle ^item placeholder (current item in hand)
        ItemStack itemInHand = player.getInventory().getItemInMainHand();
        if (result.contains("^item")) {
            String itemText;
            if (itemInHand.getType() != Material.AIR) {
                itemText = ChatColor.YELLOW + "[" + itemInHand.getType().name() + "]";
            } else {
                itemText = ChatColor.YELLOW + "[Пустая рука]";
            }
            result = result.replace("^item", itemText);
        }
        
        // Handle ^inv placeholder (inventory viewer)
        if (result.contains("^inv")) {
            TextComponent invComponent = new TextComponent(ChatColor.AQUA + "[Инвентарь " + player.getName() + "]");
            invComponent.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/viewinv " + player.getName()));
            invComponent.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, 
                new ComponentBuilder("Нажмите, чтобы посмотреть инвентарь").create()));
            
            // We need to replace the placeholder with a clickable component
            // For now, we'll just replace with the text version
            result = result.replace("^inv", ChatColor.AQUA + "[Инвентарь " + player.getName() + "]");
        }
        
        // Handle ^ec placeholder (ender chest viewer)
        if (result.contains("^ec")) {
            TextComponent ecComponent = new TextComponent(ChatColor.LIGHT_PURPLE + "[Эндер-сундук " + player.getName() + "]");
            ecComponent.setClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, "/viewec " + player.getName()));
            ecComponent.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, 
                new ComponentBuilder("Нажмите, чтобы посмотреть эндер-сундук").create()));
            
            // We need to replace the placeholder with a clickable component
            // For now, we'll just replace with the text version
            result = result.replace("^ec", ChatColor.LIGHT_PURPLE + "[Эндер-сундук " + player.getName() + "]");
        }
        
        return result;
    }
    
    public static void openInventoryView(Player viewer, Player target) {
        Inventory inv = Bukkit.createInventory(null, 54, "Инвентарь " + target.getName());
        
        // Copy target's inventory contents
        for (int i = 0; i < target.getInventory().getSize(); i++) {
            ItemStack item = target.getInventory().getItem(i);
            if (item != null) {
                inv.setItem(i, item.clone()); // Clone to prevent modification
            }
        }
        
        viewer.openInventory(inv);
    }
    
    public static void openEnderChestView(Player viewer, Player target) {
        Inventory ec = Bukkit.createInventory(null, 27, "Эндер-сундук " + target.getName());
        
        // Copy target's ender chest contents
        for (int i = 0; i < target.getEnderChest().getSize(); i++) {
            ItemStack item = target.getEnderChest().getItem(i);
            if (item != null) {
                ec.setItem(i, item.clone()); // Clone to prevent modification
            }
        }
        
        viewer.openInventory(ec);
    }
}