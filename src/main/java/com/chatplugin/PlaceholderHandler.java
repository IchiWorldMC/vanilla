package com.chatplugin;

import org.bukkit.Bukkit;
import org.bukkit.ChatColor;
import org.bukkit.Material;
import org.bukkit.entity.Player;
import org.bukkit.inventory.Inventory;
import org.bukkit.inventory.ItemStack;
import net.md_5.bungee.api.chat.ClickEvent;
import net.md_5.bungee.api.chat.ComponentBuilder;
import net.md_5.bungee.api.chat.HoverEvent;
import net.md_5.bungee.api.chat.TextComponent;

public class PlaceholderHandler {
    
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