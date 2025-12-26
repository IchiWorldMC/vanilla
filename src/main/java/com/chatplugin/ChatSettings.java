package com.chatplugin;

import org.bukkit.configuration.file.FileConfiguration;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public class ChatSettings {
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