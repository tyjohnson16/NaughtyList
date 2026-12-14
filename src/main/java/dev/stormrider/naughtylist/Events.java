package dev.stormrider.naughtylist;

import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.format.NamedTextColor;
import org.bukkit.*;
import org.bukkit.block.Block;
import org.bukkit.block.data.Levelled;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.damage.DamageSource;
import org.bukkit.damage.DamageType;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.entity.CreatureSpawnEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.ItemStack;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.potion.PotionEffect;
import org.bukkit.potion.PotionEffectType;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import java.io.File;
import java.util.*;

/** Random night events near players outdoors: snowball ambush, ice crack, coal storm. */
final class Events implements Listener {
    static final List<String> NAMES = List.of("snowball-ambush", "ice-crack", "coal-storm");
    private final NaughtyListPlugin p;
    private final Random rnd = new Random();
    private final Map<String, Map<UUID, Long>> playerCool = new HashMap<>();
    private final Map<UUID, Long> gap = new HashMap<>();
    private final Map<String, Long> globalCool = new HashMap<>();
    private final Map<UUID, Storm> storms = new HashMap<>();
    /** ice blocks waiting to freeze again; persisted in ice-restores.yml so restarts and chunk unloads never lose one */
    private final List<IceRestore> ice = new ArrayList<>();
    private final File iceFile;
    private final NamespacedKey stormKey;

    private static final class IceRestore {
        final String world; final int x, y, z; final long due; final String mat; // world by name: stable across restarts
        IceRestore(String world, int x, int y, int z, long due, String mat) { this.world = world; this.x = x; this.y = y; this.z = z; this.due = due; this.mat = mat; }
        String encode() { return world + "|" + x + "|" + y + "|" + z + "|" + due + "|" + mat; }
        static IceRestore decode(String s) {
            String[] a = s.split("\\|");
            return new IceRestore(a[0], Integer.parseInt(a[1]), Integer.parseInt(a[2]), Integer.parseInt(a[3]), Long.parseLong(a[4]), a.length > 5 ? a[5] : "ICE");
        }
    }
    private static final class Storm { int ticksLeft, bugsLeft; final List<Item> items = new ArrayList<>(); }

    Events(NaughtyListPlugin p) {
        this.p = p; stormKey = p.key("coalstorm");
        iceFile = new File(p.getDataFolder(), "ice-restores.yml");
        var y = YamlConfiguration.loadConfiguration(iceFile);
        for (String s : y.getStringList("pending")) {
            try { ice.add(IceRestore.decode(s)); } catch (RuntimeException ex) { p.getLogger().warning("Bad ice-restores.yml entry " + s); }
        }
        if (!ice.isEmpty()) p.log("Ice crack: " + ice.size() + " ice block(s) waiting to refreeze");
    }
    int pendingIce() { return ice.size(); }
    int activeStorms() { return storms.size(); }
    private String pre(String ev) { return "events." + ev + "."; }

    // --- scheduling ------------------------------------------------------------------------
    void tick(int clock) {
        tickStorms();
        if (clock % 20 != 0) return;
        restoreIce(false);
        if (!p.b("events.enabled", true)) return;
        for (World w : Bukkit.getWorlds()) {
            if (!p.world(w) || !p.night(w)) continue;
            for (Player pl : w.getPlayers()) {
                if (!eligible(pl)) continue;
                if (roll("snowball-ambush", pl, .08) && ambush(pl, false) > 0) used("snowball-ambush", pl);
                else if (onRiverIce(pl) && roll("ice-crack", pl, .5) && iceCrack(pl) == null) used("ice-crack", pl);
                else if (roll("coal-storm", pl, .05) && coalStorm(pl) == null) used("coal-storm", pl);
            }
        }
    }
    /** a survival player outdoors, outside safe zones / WG no-spawn areas */
    boolean eligible(Player pl) { return p.canHurt(pl) && p.blizzard.outdoors(pl) && !p.protectedAt(pl.getLocation()); }
    private boolean roll(String ev, Player pl, double defChance) {
        if (!p.b(pre(ev) + "enabled", true)) return false;
        long now = System.currentTimeMillis();
        if (gap.getOrDefault(pl.getUniqueId(), 0L) > now) return false;
        if (playerCool.getOrDefault(ev, Map.of()).getOrDefault(pl.getUniqueId(), 0L) > now) return false;
        if (globalCool.getOrDefault(ev, 0L) > now) return false;
        return rnd.nextDouble() < p.d(pre(ev) + "chance-per-minute", defChance) / 60.0; // rolled once a second
    }
    private void used(String ev, Player pl) {
        long now = System.currentTimeMillis();
        playerCool.computeIfAbsent(ev, k -> new HashMap<>()).put(pl.getUniqueId(), now + (long) (60_000 * p.d(pre(ev) + "player-cooldown-minutes", 10)));
        gap.put(pl.getUniqueId(), now + (long) (60_000 * p.d("events.player-gap-minutes", 3)));
        globalCool.put(ev, now + (long) (1000 * p.d(pre(ev) + "global-cooldown-seconds", 30)));
        if (p.b("debug", false)) p.log("Event " + ev + " for " + pl.getName());
    }
    @EventHandler public void quit(PlayerQuitEvent e) { endStorm(e.getPlayer().getUniqueId(), false); }

    /** /naughty event <name> [player]: ignores night/chance/cooldowns, never the safety rules */
    String force(String ev, Player pl) {
        if (!p.world(pl.getWorld())) return "NaughtyList is not enabled in that world (or it's Peaceful).";
        if (!p.player(pl)) return pl.getName() + " is in creative/spectator, has naughtylist.ignore, or is vanished.";
        if (p.protectedAt(pl.getLocation())) return pl.getName() + " is in a safe zone (or WorldGuard denies mob spawning there).";
        return switch (ev) {
            case "ambush", "snowball-ambush" -> { int n = ambush(pl, true); yield n > 0 ? null : "No room: no free snowy spots nearby or the max-mobs-per-world cap is reached."; }
            case "icecrack", "ice-crack" -> onRiverIce(pl) ? iceCrack(pl) : pl.getName() + " must stand on ice with water under it (a frozen river).";
            case "coalstorm", "coal-storm" -> coalStorm(pl);
            case "golem", "gingerbread-golem" -> p.golems.wakeNear(pl, true);
            default -> "Unknown event. Use ambush, icecrack, coalstorm or golem.";
        };
    }

    private int ourMobs(World w) { return (int) w.getLivingEntities().stream().filter(x -> p.type(x) != null).count(); }
    private int room(World w) { return Math.max(0, p.i("max-mobs-per-world", 80) - ourMobs(w)); }

    // --- snowball ambush -------------------------------------------------------------------
    int ambush(Player pl, boolean manual) {
        String pre = pre("snowball-ambush");
        int min = Math.max(1, p.i(pre + "min", 4)), max = Math.max(min, p.i(pre + "max", 6));
        int n = Math.min(min + rnd.nextInt(max - min + 1), room(pl.getWorld()));
        double r = Math.max(3, p.d(pre + "radius", 6));
        int made = 0;
        for (int tries = 0; tries < n * 8 && made < n; tries++) {
            double a = rnd.nextDouble() * Math.PI * 2, d = 3 + rnd.nextDouble() * (r - 3);
            Location l = surface(pl.getWorld(), pl.getLocation().getX() + Math.cos(a) * d, pl.getLocation().getZ() + Math.sin(a) * d, pl.getLocation().getY(), false);
            if (l == null) continue;
            Snowman s = p.threats.snowman(l, false, manual);
            if (s == null) continue;
            made++;
            s.setTarget(pl);
            l.getWorld().spawnParticle(Particle.BLOCK, l.clone().add(0, .6, 0), 40, .5, .6, .5, .1, Material.SNOW_BLOCK.createBlockData());
            l.getWorld().spawnParticle(Particle.SNOWFLAKE, l.clone().add(0, 1, 0), 20, .5, .8, .5, .05);
            l.getWorld().playSound(l, Sound.BLOCK_SNOW_BREAK, 1.2f, .7f);
        }
        if (made > 0) {
            pl.sendActionBar(Component.text("❄ Ambush! Evil snowmen burst out of the snow! ❄", NamedTextColor.AQUA));
            pl.playSound(pl.getLocation(), Sound.ENTITY_SNOW_GOLEM_AMBIENT, 1f, .6f);
            p.log("Snowball ambush on " + pl.getName() + ": " + made + " snowmen");
        }
        return made;
    }
    /** standing spot on top of the ground near x/z, within 4 blocks of height; bank = not ice, water or snow-on-ice */
    private Location surface(World w, double x, double z, double nearY, boolean bank) {
        Block top = w.getHighestBlockAt((int) Math.floor(x), (int) Math.floor(z));
        if (top.isLiquid() || !top.getType().isSolid()) return null;
        if (bank && (isIce(top.getType()) || top.getRelative(0, -1, 0).isLiquid())) return null;
        Block feet = top.getRelative(0, 1, 0), head = feet.getRelative(0, 1, 0);
        if (!feet.isPassable() || feet.isLiquid() || !head.isPassable() || head.isLiquid()) return null;
        if (Math.abs(feet.getY() - nearY) > (bank ? 6 : 4)) return null;
        return feet.getLocation().add(.5, 0, .5);
    }
    private static boolean isIce(Material m) { return m == Material.ICE || m == Material.PACKED_ICE || m == Material.BLUE_ICE || m == Material.FROSTED_ICE; }

    // --- ice crack ---------------------------------------------------------------------------
    Block underFeet(Player pl) { return pl.getLocation().clone().subtract(0, .2, 0).getBlock(); }
    boolean onRiverIce(Player pl) {
        Block b = underFeet(pl);
        return pl.isOnGround() && b.getType() == Material.ICE && b.getRelative(0, -1, 0).getType() == Material.WATER;
    }
    private boolean pending(Block b) {
        for (IceRestore r : ice) if (r.x == b.getX() && r.y == b.getY() && r.z == b.getZ() && r.world.equals(b.getWorld().getName())) return true;
        return false;
    }
    /** plain ice over water, every side held by ice/water/solid blocks (so the water can't spill), outside claims, regions and safe zones */
    private boolean crackable(Block b) {
        if (b.getType() != Material.ICE || b.getRelative(0, -1, 0).getType() != Material.WATER || pending(b)) return false;
        for (int[] d : new int[][]{{1, 0}, {-1, 0}, {0, 1}, {0, -1}}) {
            Block n = b.getRelative(d[0], 0, d[1]);
            if (!(isIce(n.getType()) || n.getType() == Material.WATER || n.getType().isSolid())) return false;
        }
        Location l = b.getLocation();
        return !p.hooks.claim(l) && !p.hooks.anyRegion(l) && !p.zones.safe(l) && !p.hooks.spawnDenied(l);
    }
    String iceCrack(Player pl) {
        String pre = pre("ice-crack");
        Block c = underFeet(pl);
        int r = Math.max(0, Math.min(4, p.i(pre + "radius", 2)));
        List<Block> blocks = new ArrayList<>();
        for (int dx = -r; dx <= r; dx++) for (int dz = -r; dz <= r; dz++)
            if (dx * dx + dz * dz <= r * r + 1 && crackable(c.getRelative(dx, 0, dz))) blocks.add(c.getRelative(dx, 0, dz));
        if (blocks.isEmpty()) return "No breakable river ice there (claims, WorldGuard regions and safe zones never crack).";
        long due = System.currentTimeMillis() + (long) (1000 * Math.max(5, p.d(pre + "restore-seconds", 60)));
        for (Block b : blocks) {
            ice.add(new IceRestore(b.getWorld().getName(), b.getX(), b.getY(), b.getZ(), due, b.getType().name()));
            b.setType(Material.WATER);
        }
        saveIce();
        World w = pl.getWorld();
        Location at = c.getLocation().add(.5, 1, .5);
        w.spawnParticle(Particle.BLOCK, at, 80, r + .5, .2, r + .5, .1, Material.ICE.createBlockData());
        w.playSound(at, Sound.BLOCK_GLASS_BREAK, 1.2f, .6f);
        w.playSound(at, Sound.ENTITY_PLAYER_HURT_FREEZE, 1f, 1f);
        pl.addPotionEffect(new PotionEffect(PotionEffectType.SLOWNESS, 20 * p.i(pre + "slowness-seconds", 4), Math.max(0, p.i(pre + "slowness-level", 2) - 1)));
        pl.setFreezeTicks(Math.min(139, Math.max(pl.getFreezeTicks(), 120)));
        pl.sendActionBar(Component.text("CRACK! The ice gave way!", NamedTextColor.AQUA));
        int min = Math.max(0, p.i(pre + "snowmen-min", 2)), max = Math.max(min, p.i(pre + "snowmen-max", 3));
        int n = Math.min(min + rnd.nextInt(max - min + 1), room(w)), made = 0;
        // on the bank if there is one within 16 blocks, else on solid ice outside the hole
        for (int tries = 0; tries < 120 && made < n; tries++) {
            boolean bank = tries < 80;
            double a = rnd.nextDouble() * Math.PI * 2, d = r + 2 + rnd.nextDouble() * (14 - r);
            Location l = surface(w, pl.getLocation().getX() + Math.cos(a) * d, pl.getLocation().getZ() + Math.sin(a) * d, c.getY() + 1, bank);
            if (l == null) continue;
            Snowman s = p.threats.snowman(l, false, false);
            if (s == null) continue;
            made++; s.setTarget(pl);
            w.spawnParticle(Particle.SNOWFLAKE, l.clone().add(0, 1, 0), 20, .4, .8, .4, .05);
        }
        p.log("Ice crack under " + pl.getName() + ": " + blocks.size() + " ice -> water, " + made + " snowmen on the bank");
        return null;
    }
    /** put ice back once due, only if the block is still the still water we left and nobody is in or just under it */
    void restoreIce(boolean now) {
        if (ice.isEmpty()) return;
        long t = System.currentTimeMillis();
        boolean changed = false;
        Iterator<IceRestore> it = ice.iterator();
        while (it.hasNext()) {
            IceRestore r = it.next();
            if (!now && r.due > t) continue;
            World w = world(r.world);
            if (w == null || !w.isChunkLoaded(r.x >> 4, r.z >> 4)) continue; // wait for the chunk; never load it
            Block b = w.getBlockAt(r.x, r.y, r.z);
            if (b.getType() != Material.WATER || !(b.getBlockData() instanceof Levelled lv) || lv.getLevel() != 0) { it.remove(); changed = true; continue; }
            // never freeze anyone in: wait while a player swims in or just under the hole, or a land mob stands in it (fish don't count)
            var deep = new BoundingBox(r.x - .8, r.y - 3, r.z - .8, r.x + 1.8, r.y + 1, r.z + 1.8);
            var block = new BoundingBox(r.x, r.y, r.z, r.x + 1, r.y + 1, r.z + 1);
            if (!w.getNearbyEntities(deep, e -> e instanceof Player).isEmpty()
                    || !w.getNearbyEntities(block, e -> e instanceof LivingEntity && !(e instanceof WaterMob)).isEmpty()) {
                if (p.b("debug", false)) p.log("ice restore at " + r.x + " " + r.y + " " + r.z + " waits: someone is in the water");
                continue; // try again in a second
            }
            Material m = Material.matchMaterial(r.mat);
            b.setType(m == null ? Material.ICE : m);
            it.remove(); changed = true;
        }
        if (changed) saveIce();
    }
    private static World world(String id) {
        World w = Bukkit.getWorld(id);
        if (w == null) try { w = Bukkit.getWorld(UUID.fromString(id)); } catch (IllegalArgumentException ignored) {}
        return w;
    }
    /** for /naughty ice */
    List<String> iceInfo() {
        List<String> out = new ArrayList<>();
        long t = System.currentTimeMillis();
        for (IceRestore r : ice.subList(0, Math.min(5, ice.size()))) {
            World w = world(r.world);
            boolean loaded = w != null && w.isChunkLoaded(r.x >> 4, r.z >> 4);
            out.add(" " + r.world + " " + r.x + " " + r.y + " " + r.z + ": " + (r.due > t ? "due in " + (r.due - t) / 1000 + " s" : "due") + (w == null ? ", world not loaded" : loaded ? ", now " + w.getBlockAt(r.x, r.y, r.z).getType() : ", chunk not loaded"));
        }
        return out;
    }
    private void saveIce() {
        var y = new YamlConfiguration();
        y.set("pending", ice.stream().map(IceRestore::encode).toList());
        try { y.save(iceFile); } catch (Exception ex) { p.getLogger().warning("Could not save ice-restores.yml: " + ex); }
    }

    // --- coal storm --------------------------------------------------------------------------
    String coalStorm(Player pl) {
        String pre = pre("coal-storm");
        if (storms.containsKey(pl.getUniqueId())) return "A coal storm is already falling on " + pl.getName() + ".";
        if (storms.size() >= p.i(pre + "max-active", 3)) return "Too many coal storms at once (max-active).";
        Storm s = new Storm();
        s.ticksLeft = 20 * Math.max(5, p.i(pre + "seconds", 60));
        s.bugsLeft = Math.max(0, p.i(pre + "bugs", 3));
        storms.put(pl.getUniqueId(), s);
        pl.sendMessage(Component.text("The sky turns sooty... it's raining coal! Wear a helmet or find a roof!", NamedTextColor.DARK_GRAY));
        pl.playSound(pl.getLocation(), Sound.ENTITY_LIGHTNING_BOLT_THUNDER, .4f, 1.6f);
        p.log("Coal storm on " + pl.getName());
        return null;
    }
    private void endStorm(UUID id, boolean msg) {
        Storm s = storms.remove(id);
        if (s == null) return;
        Player pl = Bukkit.getPlayer(id);
        if (msg && pl != null) pl.sendMessage(Component.text("The coal storm is over. Finders keepers on the coal!", NamedTextColor.GRAY));
    }
    private void tickStorms() {
        if (storms.isEmpty()) return;
        String pre = pre("coal-storm");
        for (UUID id : new ArrayList<>(storms.keySet())) {
            Storm s = storms.get(id);
            Player pl = Bukkit.getPlayer(id);
            if (pl == null || !p.canHurt(pl) || p.protectedAt(pl.getLocation())) { endStorm(id, pl != null); continue; }
            s.ticksLeft -= 10;
            if (s.ticksLeft <= 0) { endStorm(id, true); continue; }
            World w = pl.getWorld();
            s.items.removeIf(i -> !i.isValid());
            double perHalfSec = p.d(pre + "items-per-second", 2) / 2.0;
            int drop = (int) perHalfSec + (rnd.nextDouble() < perHalfSec % 1 ? 1 : 0);
            double r = p.d(pre + "radius", 8);
            for (int i = 0; i < drop && s.items.size() < p.i(pre + "max-items", 40); i++) {
                double x = pl.getLocation().getX() + (rnd.nextDouble() * 2 - 1) * r, z = pl.getLocation().getZ() + (rnd.nextDouble() * 2 - 1) * r;
                int y = Math.max(w.getHighestBlockYAt((int) Math.floor(x), (int) Math.floor(z)), pl.getLocation().getBlockY()) + 10 + rnd.nextInt(4);
                Location l = new Location(w, x, Math.min(y, w.getMaxHeight() - 2), z);
                if (p.zones.safe(l)) continue;
                Item it = w.dropItem(l, new ItemStack(Material.COAL), x2 -> {
                    x2.getPersistentDataContainer().set(stormKey, PersistentDataType.BYTE, (byte) 1);
                    x2.setVelocity(new Vector(0, -.6, 0));
                });
                s.items.add(it);
                w.spawnParticle(Particle.LARGE_SMOKE, l, 3, .1, .1, .1, .01);
            }
            if (s.ticksLeft % 20 != 0) continue;
            // bonk: tiny damage unless a helmet or a roof
            if (rnd.nextDouble() < p.d(pre + "hit-chance", .2) && p.blizzard.outdoors(pl)) {
                ItemStack helmet = pl.getInventory().getHelmet();
                if (helmet == null || helmet.getType().isAir()) {
                    double dmg = p.d(pre + "damage", 1.0), min = p.d(pre + "min-health", 2);
                    if (min > 0) dmg = Math.min(dmg, pl.getHealth() - min);
                    if (dmg > .01) pl.damage(dmg, DamageSource.builder(DamageType.FALLING_BLOCK).build());
                    if (p.b("debug", false)) p.log("Coal storm bonk on " + pl.getName() + ": " + String.format("%.1f", Math.max(0, dmg)) + " HP");
                    pl.playSound(pl.getLocation(), Sound.BLOCK_STONE_HIT, 1f, 1.4f);
                    pl.sendActionBar(Component.text("Bonk! A lump of coal hit you. Wear a helmet!", NamedTextColor.DARK_GRAY));
                } else pl.playSound(pl.getLocation(), Sound.ITEM_ARMOR_EQUIP_IRON, .5f, 1.8f);
            }
            // a few landed lumps hatch into Coal Bugs
            int secsLeft = Math.max(1, s.ticksLeft / 20);
            if (s.bugsLeft > 0 && rnd.nextDouble() < (double) s.bugsLeft / secsLeft * 1.5) {
                for (Item it : s.items) {
                    if (!it.isValid() || !it.isOnGround() || it.isInWater() || p.protectedAt(it.getLocation()) || room(w) <= 0) continue;
                    Location l = it.getLocation();
                    ItemStack st = it.getItemStack();
                    if (st.getAmount() > 1) { st.setAmount(st.getAmount() - 1); it.setItemStack(st); } else it.remove();
                    w.spawn(l.clone().add(0, .2, 0), Silverfish.class, CreatureSpawnEvent.SpawnReason.CUSTOM, m -> { p.tag(m, "bug"); p.name(m, "Coal Bug", false); });
                    w.spawnParticle(Particle.SMOKE, l, 15, .2, .2, .2, .02);
                    w.playSound(l, Sound.ENTITY_SILVERFISH_AMBIENT, 1f, .8f);
                    s.bugsLeft--;
                    break;
                }
            }
        }
    }

    void close() {
        storms.clear();
        saveIce();
    }
}
