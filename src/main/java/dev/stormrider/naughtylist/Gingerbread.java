package dev.stormrider.naughtylist;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.attribute.Attribute;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.*;
import org.bukkit.inventory.ItemStack;
import org.bukkit.inventory.meta.LeatherArmorMeta;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.Vector;
import java.util.*;

/** Gingerbread golem: a big, slow cookie that wakes up next to an XmasWorld gingerbread house at night. */
final class Gingerbread implements Listener {
    static final String HOUSE = "gingerbread-house";
    private static final String P = "gingerbread-golem.";
    private final NaughtyListPlugin p;
    private final Random rnd = new Random();
    private final NamespacedKey home, manualKey;
    private final Map<UUID, Integer> justHit = new HashMap<>();
    Gingerbread(NaughtyListPlugin p) { this.p = p; home = p.key("golem_home"); manualKey = p.key("manual"); }

    static boolean is(NaughtyListPlugin p, Entity e) { return "golem".equals(p.type(e)); }
    private static String id(Hooks.Struct s) { return s.x() + "_" + s.z(); }
    private NamespacedKey cdKey(Hooks.Struct s) { return new NamespacedKey(p, "golem_" + id(s).replace('-', 'm')); }

    void tick(int clock) {
        if (clock % 20 == 0 && p.b(P + "enabled", true) && p.b("events.enabled", true)) {
            for (World w : Bukkit.getWorlds()) {
                if (!p.world(w) || !p.night(w)) continue;
                for (Player pl : w.getPlayers())
                    if (p.events.eligible(pl) && rnd.nextDouble() < p.d(P + "chance-per-minute", .25) / 60.0) wakeNear(pl, false);
            }
        }
        // crumble at sunrise (not command spawns), in safe zones, or when nobody is around
        for (World w : Bukkit.getWorlds()) {
            if (!p.world(w)) continue;
            boolean day = !p.night(w);
            for (Husk h : w.getEntitiesByClass(Husk.class)) {
                if (!is(p, h)) continue;
                boolean manual = h.getPersistentDataContainer().has(manualKey);
                boolean alone = true;
                for (Player pl : w.getPlayers()) if (pl.getLocation().distanceSquared(h.getLocation()) < 96 * 96) { alone = false; break; }
                if ((day && !manual) || p.zones.safe(h.getLocation()) || alone) crumble(h);
                else if (h.getTarget() == null || h.getTarget() instanceof Player t && !p.canHurt(t)) {
                    Player t = p.threats.nearest(h.getLocation(), p.d(P + "follow-range", 35));
                    h.setTarget(t != null && p.canHurt(t) ? t : null);
                }
            }
        }
    }
    void crumble(Husk h) {
        h.getWorld().spawnParticle(Particle.ITEM, h.getLocation().add(0, 1.5, 0), 40, .6, 1, .6, .1, new ItemStack(Material.COOKIE));
        h.getWorld().playSound(h.getLocation(), Sound.BLOCK_ROOTED_DIRT_BREAK, 1.2f, .7f);
        h.remove();
    }
    private Hooks.Struct nearestHouse(Player pl, int range) {
        Hooks.Struct best = null; double bd = Double.MAX_VALUE;
        Location l = pl.getLocation();
        for (var s : p.hooks.structures(pl.getWorld(), l.getBlockX(), l.getBlockZ(), range)) {
            if (!HOUSE.equals(s.type())) continue;
            double d = Math.hypot(s.x() - l.getX(), s.z() - l.getZ());
            if (d < bd) { bd = d; best = s; }
        }
        return best;
    }
    /** null = woke one; otherwise why not. forced (command) skips the cooldown and the night check. */
    String wakeNear(Player pl, boolean forced) {
        if (!p.hooks.xmas) return "Needs the XmasWorld API (XmasWorld 1.3.0+) to find gingerbread houses.";
        World w = pl.getWorld();
        Hooks.Struct s = nearestHouse(pl, forced ? 96 : p.i(P + "trigger-distance", 24));
        if (s == null) return "No gingerbread house near " + pl.getName() + (forced ? " (within 96 blocks)." : ".");
        Location house = new Location(w, s.x() + .5, s.y(), s.z() + .5);
        if (p.zones.safe(house) || p.hooks.spawnDenied(house)) return "That gingerbread house is in a safe zone.";
        for (Husk h : w.getEntitiesByClass(Husk.class))
            if (is(p, h) && id(s).equals(h.getPersistentDataContainer().get(home, PersistentDataType.STRING))) return "That house's golem is already awake.";
        var chunk = w.getChunkAt(s.x() >> 4, s.z() >> 4);
        Long last = chunk.getPersistentDataContainer().get(cdKey(s), PersistentDataType.LONG);
        if (!forced && last != null && System.currentTimeMillis() - last < 60_000 * p.d(P + "house-cooldown-minutes", 60)) return "That house's golem woke up recently.";
        if (w.getLivingEntities().stream().filter(x -> p.type(x) != null).count() >= p.i("max-mobs-per-world", 80)) return "max-mobs-per-world reached.";
        // step out of the house's footprint toward the player
        Vector dir = pl.getLocation().toVector().subtract(house.toVector()).setY(0);
        if (dir.lengthSquared() < .01) dir = new Vector(1, 0, 0);
        double base = Math.atan2(dir.getZ(), dir.getX());
        int out = Math.max(4, Math.min(s.radius(), 12)) + 2;
        Location spot = null;
        for (int i = 0; i < 16 && spot == null; i++) {
            double a = base + (i % 2 == 0 ? 1 : -1) * (i / 2) * Math.PI / 8;
            int x = (int) Math.floor(house.getX() + Math.cos(a) * out), z = (int) Math.floor(house.getZ() + Math.sin(a) * out);
            var top = w.getHighestBlockAt(x, z);
            if (top.isLiquid() || !top.getType().isSolid()) continue;
            Location l = top.getLocation().add(.5, 1, .5);
            boolean clear = true;
            for (int dy = 0; dy < 4 && clear; dy++) if (!l.clone().add(0, dy, 0).getBlock().isPassable()) clear = false;
            if (clear && !p.protectedAt(l) && Math.abs(l.getY() - pl.getLocation().getY()) < 12) spot = l;
        }
        if (spot == null) return "No open ground next to that house for the golem.";
        Husk h = spawn(spot, forced, id(s));
        if (h == null) return "Spawn refused.";
        h.setTarget(pl);
        chunk.getPersistentDataContainer().set(cdKey(s), PersistentDataType.LONG, System.currentTimeMillis());
        pl.sendMessage(Component.text("The gingerbread house's cookie guard has woken up! Run!", NamedTextColor.GOLD));
        p.log("Gingerbread golem woke at house " + id(s) + " for " + pl.getName());
        return null;
    }
    Husk spawn(Location l, boolean manual, String houseId) {
        if (p.protectedAt(l)) return null;
        Husk h = l.getWorld().spawn(l, Husk.class, CreatureSpawnEvent.SpawnReason.CUSTOM, z -> {
            p.tag(z, "golem");
            if (manual) z.getPersistentDataContainer().set(manualKey, PersistentDataType.BYTE, (byte) 1);
            if (houseId != null) z.getPersistentDataContainer().set(home, PersistentDataType.STRING, houseId);
            z.setAdult(); z.setShouldBurnInDay(false); z.setCanPickupItems(false); z.setCanBreakDoors(false);
            z.setRemoveWhenFarAway(false); z.setPersistent(true);
            double hp = p.d(P + "health", 60);
            Threats.attr(z, Attribute.MAX_HEALTH, hp); z.setHealth(hp);
            Threats.attr(z, Attribute.SCALE, p.d(P + "scale", 1.5));
            Threats.attr(z, Attribute.MOVEMENT_SPEED, p.d(P + "speed", .17));
            Threats.attr(z, Attribute.KNOCKBACK_RESISTANCE, 1);
            Threats.attr(z, Attribute.FOLLOW_RANGE, p.d(P + "follow-range", 35));
            Threats.attr(z, Attribute.SPAWN_REINFORCEMENTS, 0);
            var eq = z.getEquipment();
            eq.setHelmet(dyed(Material.LEATHER_HELMET, 0x8B4F24)); eq.setChestplate(dyed(Material.LEATHER_CHESTPLATE, 0x8B4F24));
            eq.setLeggings(dyed(Material.LEATHER_LEGGINGS, 0x7A4420)); eq.setBoots(dyed(Material.LEATHER_BOOTS, 0xF9FFFE));
            eq.setItemInMainHand(null);
            eq.setHelmetDropChance(0); eq.setChestplateDropChance(0); eq.setLeggingsDropChance(0); eq.setBootsDropChance(0); eq.setItemInMainHandDropChance(0);
            p.name(z, "Gingerbread Golem", true);
        });
        l.getWorld().spawnParticle(Particle.ITEM, l.clone().add(0, 1.5, 0), 40, .6, 1, .6, .1, new ItemStack(Material.COOKIE));
        l.getWorld().playSound(l, Sound.BLOCK_ROOTED_DIRT_BREAK, 1.5f, .5f);
        return h;
    }
    private static ItemStack dyed(Material m, int rgb) {
        ItemStack it = new ItemStack(m);
        it.editMeta(LeatherArmorMeta.class, meta -> { meta.setColor(Color.fromRGB(rgb)); meta.setUnbreakable(true); });
        return it;
    }

    // --- combat & safety -----------------------------------------------------------------------
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void punch(EntityDamageByEntityEvent e) {
        if (!is(p, e.getDamager()) || !(e.getEntity() instanceof Player pl)) return;
        if (!p.canHurt(pl)) { e.setCancelled(true); return; }
        e.setDamage(p.d(P + "damage", 6.0));
        justHit.put(pl.getUniqueId(), Bukkit.getCurrentTick());
        Vector v = pl.getLocation().toVector().subtract(e.getDamager().getLocation().toVector()).setY(0);
        if (v.lengthSquared() > .01) {
            Vector kb = v.normalize().multiply(p.d(P + "knockback", .6)).setY(.35);
            Bukkit.getScheduler().runTask(p, () -> { if (pl.isValid()) pl.setVelocity(pl.getVelocity().add(kb)); });
        }
    }
    /** a husk's punch normally adds Hunger: not this cookie's */
    @EventHandler(ignoreCancelled = true) public void hunger(EntityPotionEffectEvent e) {
        if (e.getCause() != EntityPotionEffectEvent.Cause.ATTACK || !(e.getEntity() instanceof Player pl)) return;
        Integer t = justHit.remove(pl.getUniqueId());
        if (t != null && Bukkit.getCurrentTick() - t <= 1 && e.getNewEffect() != null && e.getNewEffect().getType().equals(PotionEffectType.HUNGER)) e.setCancelled(true);
    }
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void crumbly(EntityDamageEvent e) {
        if (!is(p, e.getEntity())) return;
        crumbs(e.getEntity().getLocation().add(0, 1.6, 0));
    }
    private void crumbs(Location l) {
        l.getWorld().spawnParticle(Particle.ITEM, l, 14, .5, .8, .5, .08, new ItemStack(Material.COOKIE));
        l.getWorld().spawnParticle(Particle.BLOCK, l, 10, .5, .8, .5, .1, Material.BROWN_TERRACOTTA.createBlockData());
        l.getWorld().playSound(l, Sound.BLOCK_ROOTED_DIRT_BREAK, 1f, 1.3f);
    }
    /** our cookie guard only chases players, and never in safe zones */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void target(EntityTargetLivingEntityEvent e) {
        if (is(p, e.getEntity()) && e.getTarget() != null && !(e.getTarget() instanceof Player)) e.setCancelled(true);
    }
    /** never breaks blocks or the house, never turns into a zombie in water */
    @EventHandler(ignoreCancelled = true) public void blocks(EntityChangeBlockEvent e) { if (is(p, e.getEntity())) e.setCancelled(true); }
    @EventHandler(ignoreCancelled = true) public void doors(EntityBreakDoorEvent e) { if (is(p, e.getEntity())) e.setCancelled(true); }
    @EventHandler(ignoreCancelled = true) public void transform(EntityTransformEvent e) { if (is(p, e.getEntity())) e.setCancelled(true); }
    @EventHandler public void death(EntityDeathEvent e) {
        if (!is(p, e.getEntity())) return;
        e.getDrops().clear();
        int cmin = p.i(P + "drops.cookies-min", 4), cmax = Math.max(cmin, p.i(P + "drops.cookies-max", 8));
        int smin = p.i(P + "drops.sugar-min", 2), smax = Math.max(smin, p.i(P + "drops.sugar-max", 5));
        if (cmax > 0) e.getDrops().add(new ItemStack(Material.COOKIE, Math.max(1, cmin + rnd.nextInt(cmax - cmin + 1))));
        if (smax > 0) e.getDrops().add(new ItemStack(Material.SUGAR, Math.max(1, smin + rnd.nextInt(smax - smin + 1))));
        ItemStack button = new ItemStack(Material.RED_DYE);
        button.editMeta(m -> {
            m.customName(Component.text("Gumdrop Button", NamedTextColor.GOLD));
            m.lore(List.of(Component.text("Popped off a Gingerbread Golem", NamedTextColor.GRAY)));
        });
        e.getDrops().add(button);
        e.setDroppedExp(p.i(P + "xp", 30));
        crumbs(e.getEntity().getLocation().add(0, 1.2, 0));
        p.reward("golem-kill", e.getEntity().getKiller());
    }
}
