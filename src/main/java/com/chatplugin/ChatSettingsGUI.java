package com.chatplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.ItemMeta;

import java.util.ArrayList;
import java.util.List;

public class ChatSettingsGUI implements Listener {
    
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