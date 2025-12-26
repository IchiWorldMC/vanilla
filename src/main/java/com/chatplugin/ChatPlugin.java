package com.chatplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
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
import net.md_5.bungee.api.ChatColor;
import net.md_5.bungee.api.chat.BaseComponent;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;
import net.md_5.bungee.api.chat.hover.content.Text;

import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static com.chatplugin.PlaceholderHandler;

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
        
        // Check for caps protection
        if (settings.enableCapsProtection && isExcessiveCaps(message)) {
            player.sendMessage(ChatColor.RED + "Слишком много заглавных букв в сообщении!");
            event.setCancelled(true);
            return;
        }
        
        // Cancel default chat event
        event.setCancelled(true);
        
        // Process message based on prefix
        if (message.startsWith("!")) {
            handleGlobalChat(player, message.substring(1), settings);
        } else if (message.startsWith("#")) {
            handlePoliceChat(player, message.substring(1), settings);
        } else if (message.startsWith("..")) {
            handleWhisperChat(player, message.substring(2), settings);
        } else {
            handleLocalChat(player, message, settings);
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
                target.spigot().sendMessage(formattedMessage);
                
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
        broadcastMessage(formattedMessage, settings);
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
                target.spigot().sendMessage(formattedMessage);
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
                target.spigot().sendMessage(formattedMessage);
            }
        }
    }
    
    private String formatMessage(Player player, String message, String chatType) {
        TextComponent component = new TextComponent();
        
        // Add chat type prefix
        component.setText("[" + chatType + "] ");
        component.setColor(net.md_5.bungee.api.ChatColor.GRAY);
        
        // Add player name with hover and click events
        TextComponent playerName = new TextComponent(player.getName() + ": ");
        playerName.setColor(net.md_5.bungee.api.ChatColor.AQUA);
        playerName.setHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, 
            new ComponentBuilder("Игрок: " + player.getName()).create()));
        playerName.setClickEvent(new ClickEvent(ClickEvent.Action.SUGGEST_COMMAND, 
            "/msg " + player.getName() + " "));
        
        component.addExtra(playerName);
        
        // Process message for placeholders and mentions
        String processedMessage = processMessagePlaceholders(player, message);
        TextComponent messageComponent = new TextComponent(processMessageMentions(player, processedMessage));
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
                player.spigot().sendMessage(message);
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
        
        switch (command.getName().toLowerCase()) {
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
                
                if (args.length < 1) {
                    player.sendMessage(ChatColor.RED + "Использование: /r <сообщение>");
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
        
        sender.spigot().sendMessage(formattedMessage);
        target.spigot().sendMessage(formattedMessage);
        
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
        
        if (command.getName().equalsIgnoreCase("msg") || command.getName().equalsIgnoreCase("pm")) {
            if (args.length == 1) {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    completions.add(player.getName());
                }
            }
        } else if (command.getName().equalsIgnoreCase("ignore")) {
            if (args.length == 1) {
                for (Player player : Bukkit.getOnlinePlayers()) {
                    completions.add(player.getName());
                }
            }
        }
        
        return completions;
    }
    
    public ChatSettings getPlayerSettings(Player player) {
        return playerSettings.get(player.getUniqueId());
    }
    
    public void setPlayerSettings(Player player, ChatSettings settings) {
        playerSettings.put(player.getUniqueId(), settings);
    }
}