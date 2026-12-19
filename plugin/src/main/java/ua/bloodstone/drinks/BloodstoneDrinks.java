package ua.bloodstone.drinks;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.serializer.plain.PlainTextComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.NamespacedKey;
import org.bukkit.Sound;
import org.bukkit.entity.Entity;
import org.bukkit.entity.EntityType;
import org.bukkit.entity.LivingEntity;
import org.bukkit.entity.Player;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.player.PlayerItemConsumeEvent;
import org.bukkit.inventory.*;
import org.bukkit.inventory.meta.ItemMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;

import java.util.*;

public final class BloodstoneDrinks extends JavaPlugin implements Listener {
    private NamespacedKey drinkKey;
    private final Map<String, Drink> drinks = new LinkedHashMap<>();
    private static final String MENU = "Напитки Bloodstone";
    private static final String LOW = "Слабоалкогольные";
    private static final String FERMENTED = "Сброженные";
    private static final String WINE = "Вина и креплёные";
    private static final String STRONG = "Крепкие напитки";
    private static final String HERBAL = "Ликёры, настойки и бальзамы";

    private record Drink(String id, String name, String group, Effect effect) {}
    private enum Effect { LOW, NONE, STRONG, HEAL }

    @Override public void onEnable() {
        drinkKey = new NamespacedKey(this, "drink_id");
        add("beer", "Пиво", "low", Effect.LOW);
        add("cider", "Сидр", "low", Effect.LOW);
        add("perry", "Перри (пуаре)", "low", Effect.LOW);
        add("mead", "Медовуха", "fermented", Effect.NONE);
        add("pulque", "Пульке", "fermented", Effect.NONE);
        add("kumis", "Кумыс", "fermented", Effect.NONE);
        add("still_wine", "Тихое вино", "wine", Effect.NONE);
        add("sparkling_wine", "Шампанское / игристое", "wine", Effect.NONE);
        add("port", "Портвейн", "wine", Effect.NONE);
        add("sherry", "Херес", "wine", Effect.NONE);
        add("madeira", "Мадера", "wine", Effect.NONE);
        add("marsala", "Марсала", "wine", Effect.NONE);
        add("vermouth", "Вермут", "wine", Effect.NONE);
        add("sake", "Саке", "wine", Effect.NONE);
        add("mulled_wine", "Глинтвейн", "wine", Effect.NONE);

        add("vodka", "Водка", "strong", Effect.STRONG);
        add("whisky", "Виски", "strong", Effect.STRONG);
        add("rum", "Ром", "strong", Effect.STRONG);
        add("gin", "Джин", "strong", Effect.STRONG);
        add("tequila", "Текила", "strong", Effect.STRONG);
        add("cognac", "Коньяк", "strong", Effect.STRONG);
        add("absinthe", "Абсент", "strong", Effect.STRONG);
        add("brandy", "Бренди", "strong", Effect.STRONG);

        add("liqueur", "Ликёр", "herbal", Effect.HEAL);
        add("bitter", "Биттер", "herbal", Effect.HEAL);
        add("balsam", "Бальзам", "herbal", Effect.HEAL);

        getServer().getPluginManager().registerEvents(this, this);
        Objects.requireNonNull(getCommand("drinks")).setExecutor((sender, command, label, args) -> {
            if (!(sender instanceof Player p)) {
                sender.sendMessage("Команда доступна только игроку.");
                return true;
            }
            openMain(p);
            return true;
        });
        getLogger().info("BloodstoneDrinks enabled.");
    }

    private void add(String id, String name, String group, Effect effect) {
        drinks.put(id, new Drink(id, name, group, effect));
    }

    private ItemStack icon(Material material, String title, String... lore) {
        ItemStack item = new ItemStack(material);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(title, NamedTextColor.GOLD));
        List<Component> lines = new ArrayList<>();
        for (String s : lore) lines.add(Component.text(s, NamedTextColor.GRAY));
        meta.lore(lines);
        item.setItemMeta(meta);
        return item;
    }

    private void openMain(Player p) {
        Inventory inv = Bukkit.createInventory(null, 45, Component.text(MENU));
        inv.setItem(10, icon(Material.HONEY_BOTTLE, LOW, "Пиво, сидр, перри"));
        inv.setItem(12, icon(Material.POTION, FERMENTED, "Медовуха, пульке, кумыс"));
        inv.setItem(14, icon(Material.GLASS_BOTTLE, WINE, "Вино и креплёные напитки"));
        inv.setItem(16, icon(Material.POTION, STRONG, "Водка, виски, ром и другие"));
        inv.setItem(31, icon(Material.SUSPICIOUS_STEW, HERBAL, "Ликёр, биттер, бальзам"));
        p.openInventory(inv);
    }

    private String categoryTitle(String group) {
        return switch (group) {
            case "low" -> LOW;
            case "fermented" -> FERMENTED;
            case "wine" -> WINE;
            case "strong" -> STRONG;
            default -> HERBAL;
        };
    }

    private void openCategory(Player p, String group) {
        Inventory inv = Bukkit.createInventory(null, 54, Component.text(categoryTitle(group)));
        int[] slots = {10,11,12,13,14,15,16,19,20,21,22,23,24,25,28,29,30,31,32,33,34};
        int index = 0;
        for (Drink d : drinks.values()) {
            if (!d.group().equals(group) || index >= slots.length) continue;
            inv.setItem(slots[index++], makeDrink(d, 1));
        }
        inv.setItem(49, icon(Material.ARROW, "Назад", "Вернуться в категории"));
        p.openInventory(inv);
    }

    private ItemStack makeDrink(Drink d, int amount) {
        ItemStack item = new ItemStack(Material.POTION, amount);
        ItemMeta meta = item.getItemMeta();
        meta.displayName(Component.text(d.name(), NamedTextColor.GOLD));
        String effectText = switch (d.effect()) {
            case LOW -> "Игровой эффект: −2 сердца";
            case STRONG -> "Игровой эффект: −7 сердец, муть и видения";
            case HEAL -> "Игровой эффект: +4 сердца";
            default -> "Фэнтезийный напиток";
        };
        meta.lore(List.of(Component.text(effectText, NamedTextColor.GRAY),
                Component.text("Нажми, чтобы получить", NamedTextColor.DARK_GRAY)));
        meta.setItemModel(new NamespacedKey("bloodstone_drinks", d.id()));
        meta.getPersistentDataContainer().set(drinkKey, PersistentDataType.STRING, d.id());
        item.setItemMeta(meta);
        return item;
    }

    @EventHandler public void onClick(InventoryClickEvent e) {
        if (!(e.getWhoClicked() instanceof Player p)) return;
        String title = PlainTextComponentSerializer.plainText().serialize(e.getView().title());
        if (!title.equals(MENU) && !drinks.values().stream().map(d -> categoryTitle(d.group())).anyMatch(title::equals)) return;
        e.setCancelled(true);
        if (e.getCurrentItem() == null) return;
        int slot = e.getRawSlot();
        if (title.equals(MENU)) {
            if (slot == 10) openCategory(p, "low");
            if (slot == 12) openCategory(p, "fermented");
            if (slot == 14) openCategory(p, "wine");
            if (slot == 16) openCategory(p, "strong");
            if (slot == 31) openCategory(p, "herbal");
            return;
        }
        if (slot == 49) { openMain(p); return; }
        ItemMeta meta = e.getCurrentItem().getItemMeta();
        if (meta == null) return;
        String id = meta.getPersistentDataContainer().get(drinkKey, PersistentDataType.STRING);
        if (id == null) return;
        Drink d = drinks.get(id);
        if (d == null) return;
        HashMap<Integer, ItemStack> left = p.getInventory().addItem(makeDrink(d, 1));
        left.values().forEach(item -> p.getWorld().dropItemNaturally(p.getLocation(), item));
        p.playSound(p.getLocation(), Sound.ENTITY_ITEM_PICKUP, 0.7f, 1.2f);
        p.sendMessage(Component.text("Получено: " + d.name(), NamedTextColor.GREEN));
    }

    @EventHandler public void onConsume(PlayerItemConsumeEvent e) {
        ItemMeta meta = e.getItem().getItemMeta();
        if (meta == null) return;
        String id = meta.getPersistentDataContainer().get(drinkKey, PersistentDataType.STRING);
        if (id == null) return;
        Drink d = drinks.get(id);
        if (d == null) return;
        Player p = e.getPlayer();
        Bukkit.getScheduler().runTask(this, () -> {
            switch (d.effect()) {
                case LOW -> p.damage(4.0);
                case STRONG -> {
                    p.damage(14.0);
                    p.addPotionEffect(new PotionEffect(PotionEffectType.NAUSEA, 100, 0, false, false, true));
                    spawnHallucinations(p);
                }
                case HEAL -> p.setHealth(Math.min(p.getMaxHealth(), p.getHealth() + 8.0));
                default -> { }
            }
        });
    }

    private void spawnHallucinations(Player viewer) {
        EntityType[] types = {EntityType.ZOMBIE, EntityType.ENDERMAN, EntityType.SPIDER};
        Location base = viewer.getLocation();
        for (int i = 0; i < types.length; i++) {
            double angle = (Math.PI * 2 * i) / types.length;
            Location at = base.clone().add(Math.cos(angle) * 2.5, 0, Math.sin(angle) * 2.5);
            Entity entity = viewer.getWorld().spawnEntity(at, types[i]);
            if (entity instanceof LivingEntity mob) {
                mob.setAI(false);
                mob.setInvulnerable(true);
                mob.setSilent(true);
                mob.setGravity(false);
                mob.setCollidable(false);
                mob.setRemoveWhenFarAway(false);
            }
            for (Player other : Bukkit.getOnlinePlayers()) {
                if (!other.getUniqueId().equals(viewer.getUniqueId())) other.hideEntity(this, entity);
            }
            viewer.showEntity(this, entity);
            Bukkit.getScheduler().runTaskLater(this, entity::remove, 100L);
        }
    }
}
