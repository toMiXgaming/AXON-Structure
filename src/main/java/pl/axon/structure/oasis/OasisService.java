package pl.axon.structure.oasis;

import net.kyori.adventure.text.serializer.legacy.LegacyComponentSerializer;
import org.bukkit.Bukkit;
import org.bukkit.Location;
import org.bukkit.Sound;
import org.bukkit.World;
import org.bukkit.block.Block;
import org.bukkit.configuration.ConfigurationSection;
import org.bukkit.configuration.file.YamlConfiguration;
import org.bukkit.entity.AreaEffectCloud;
import org.bukkit.entity.Entity;
import org.bukkit.entity.Player;
import org.bukkit.entity.Projectile;
import org.bukkit.entity.TNTPrimed;
import org.bukkit.entity.Tameable;
import org.bukkit.entity.LivingEntity;
import org.bukkit.event.EventHandler;
import org.bukkit.event.EventPriority;
import org.bukkit.event.Listener;
import org.bukkit.event.block.Action;
import org.bukkit.event.entity.EntityDamageByEntityEvent;
import org.bukkit.event.entity.EntityDamageEvent;
import org.bukkit.event.entity.AreaEffectCloudApplyEvent;
import org.bukkit.event.entity.PotionSplashEvent;
import org.bukkit.event.entity.ProjectileHitEvent;
import org.bukkit.event.player.PlayerFishEvent;
import org.bukkit.event.inventory.InventoryClickEvent;
import org.bukkit.event.inventory.InventoryCloseEvent;
import org.bukkit.event.inventory.InventoryDragEvent;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.event.player.PlayerMoveEvent;
import org.bukkit.event.player.PlayerQuitEvent;
import org.bukkit.inventory.EquipmentSlot;
import org.bukkit.plugin.java.JavaPlugin;
import org.bukkit.projectiles.ProjectileSource;
import org.bukkit.scheduler.BukkitTask;
import pl.axon.structure.StructureLibrary;
import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Box;
import pl.axon.structure.core.StructureInstance;
import pl.axon.structure.gui.GuiScreen;
import pl.axon.structure.gui.ShaderGui;
import pl.axon.structure.loot.LootConfig;
import pl.axon.structure.world.InstanceStore;

import java.io.File;
import java.io.IOException;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Predicate;

/**
 * Oaza: struktury ze {@code strefa: bezpieczna}. W ich obrysie nie ma PvP, strażnicy bronią tylko przed potworami,
 * a punkty z pliku struktury ({@code punkt-*}) to stanowiska: wymiana, sklep, depozyt, tablica zleceń, automaty,
 * strzelnica. Dane graczy (depozyty, zlecenia, ranking) są w {@code oaza.yml}.
 * <p>
 * Stanowiska poza oazą (sekcja {@code stanowiska}): w każdej strukturze {@code punkt-sklep-<nazwa>} otwiera sklep
 * z {@code stanowiska.sklepy.<nazwa>}, a {@code punkt-automat} działa jak w oazie. PvP tam działa.
 */
public final class OasisService implements Listener {

    /** Punkt oazy w świecie. */
    public record Point(StructureInstance instance, World world, int x, int y, int z, String facing, String pool) {

        public Location center() {
            return new Location(world, x + 0.5, y + 0.5, z + 0.5);
        }

        String key() {
            return instance.id() + ":" + x + ":" + y + ":" + z;
        }
    }

    /** Punkty-lady: klika się sam blok (albo zaraz obok). */
    private static final Set<String> COUNTERS = Set.of("punkt-handel", "punkt-sklep", "punkt-depozyt", "punkt-automat");
    private static final String BLACK_MARKET_COUNTER = "punkt-czarny-rynek-lada";
    private static final long POINTS_TTL_MS = 10_000;
    private static final long WARN_COOLDOWN_MS = 2_000;
    /** Sklepy stanowisk poza oazą: {@code punkt-sklep-<nazwa>}. */
    private static final String STATION_SHOP = "punkt-sklep-";

    private final JavaPlugin plugin;
    private final StructureLibrary library;
    private final InstanceStore store;
    private final Vault vault = new Vault();
    private final File dataFile;
    private YamlConfiguration data;
    private boolean dirty;

    private final TradeService trade = new TradeService(this);
    private final ShopService shop = new ShopService(this);
    private final StashService stash = new StashService(this);
    private final JobBoard jobs = new JobBoard(this);
    private final SlotMachine slots = new SlotMachine(this);
    private final ShootingRange range = new ShootingRange(this);
    private final BlackMarketService blackMarket = new BlackMarketService(this);
    /** Sklepy stanowisk po nazwie (część po {@code punkt-sklep-}). */
    private final Map<String, ShopService> stationShops = new HashMap<>();
    private boolean stationsEnabled = true;
    /** Pełnoekranowe GUI; bez niego (null) wszystkie okna są skrzyniami. */
    private ShaderGui gui;

    private boolean enabled = true;
    private String enterTitle = "";
    private String enterSubtitle = "";
    private String leaveTitle = "";
    private String leaveSubtitle = "";
    private String pvpMessage = "";

    private List<Point> points = List.of();
    private long pointsAt;
    private final Map<UUID, String> inside = new HashMap<>();
    private final Map<UUID, Long> lastWarn = new HashMap<>();
    private BukkitTask task;

    public OasisService(JavaPlugin plugin, StructureLibrary library, InstanceStore store) {
        this.plugin = plugin;
        this.library = library;
        this.store = store;
        this.dataFile = new File(plugin.getDataFolder(), "oaza.yml");
        this.data = YamlConfiguration.loadConfiguration(dataFile);
    }

    public void configure(ConfigurationSection section, ZoneId zone) {
        enabled = section == null || section.getBoolean("wlaczona", true);
        enterTitle = text(section, "tytul-wejscie", "&a&lOaza Świt");
        enterSubtitle = text(section, "podtytul-wejscie", "&7Strefa bez przemocy. Broń w kaburze.");
        leaveTitle = text(section, "tytul-wyjscie", "&c&lOpuszczasz oazę");
        leaveSubtitle = text(section, "podtytul-wyjscie", "&7Dalej już strzelają.");
        pvpMessage = text(section, "komunikat-pvp", "&cW oazie się nie strzela do ludzi.");
        shop.configure(section == null ? null : section.getConfigurationSection("sklep"), plugin.getLogger());
        jobs.configure(section == null ? null : section.getConfigurationSection("zlecenia"), plugin.getLogger());
        slots.configure(section == null ? null : section.getConfigurationSection("automaty"));
        range.configure(section == null ? null : section.getConfigurationSection("strzelnica"), zone);
        pointsAt = 0;
    }

    /** Ponownie wczytuje towary sklepu w oazie (po starcie pozostałych pluginów). */
    public void reloadShop(ConfigurationSection oaza) {
        shop.configure(oaza == null ? null : oaza.getConfigurationSection("sklep"), plugin.getLogger());
    }

    /** Paser w kryjówkach czarnego rynku (sekcja {@code czarny-rynek}). */
    public void configureBlackMarket(ConfigurationSection section) {
        blackMarket.configure(section, plugin.getLogger());
    }

    /**
     * Towar spod lady dla okna handlu pasera z AxonNPC2 (wołane refleksją). Wiersz: {indeks, przedmiot, cena,
     * zostało sztuk (-1 = bez limitu), ms do nowego towaru}.
     */
    public java.util.List<Object[]> fenceOffers() {
        return blackMarket.rows();
    }

    /** Kupno spod lady z okna AxonNPC2 (wołane refleksją). Komunikaty idą na czat jak przy ladzie. */
    public boolean fenceBuy(Player player, int index) {
        return blackMarket.buyCurrent(player, index);
    }

    /**
     * Lada pasera otwiera to samo okno handlu co klik w pasera (AxonNPC2 {@code openFence}). {@code false}, gdy
     * AxonNPC2 nie ma albo jest za stary (lada daje wtedy sam komunikat).
     */
    private boolean openFenceWindow(Player player, Block counter) {
        var npc = plugin.getServer().getPluginManager().getPlugin("AxonNPC2");
        if (npc == null || !npc.isEnabled()) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(npc.getClass().getMethod("openFence", Player.class, org.bukkit.Location.class)
                    .invoke(npc, player, counter.getLocation().add(0.5, 0.5, 0.5)));
        } catch (NoSuchMethodException ex) {
            return false;
        } catch (ReflectiveOperationException | RuntimeException | LinkageError ex) {
            plugin.getLogger().warning("Lada pasera: AxonNPC2 openFence: " + ex);
            return false;
        }
    }

    /** Sklepy, automaty i radia w zwykłych strukturach (sekcja {@code stanowiska}). */
    public void configureStations(ConfigurationSection section) {
        stationsEnabled = section == null || section.getBoolean("wlaczone", true);
        stationShops.clear();
        ConfigurationSection shops = section == null ? null : section.getConfigurationSection("sklepy");
        if (shops != null) {
            for (String name : shops.getKeys(false)) {
                ShopService station = new ShopService(this);
                station.configure(shops.getConfigurationSection(name), plugin.getLogger(), "Sklep '" + name + "'");
                stationShops.put(name.toLowerCase(Locale.ROOT), station);
            }
        }
        pointsAt = 0;
    }

    private static String text(ConfigurationSection section, String key, String fallback) {
        return LootConfig.color(section == null ? fallback : section.getString(key, fallback));
    }

    public void start() {
        stop();
        range.hookAxonGuns();
        task = Bukkit.getScheduler().runTaskTimer(plugin, () -> {
            range.rollWeek();
            range.prune();
            save(false);
        }, 20L * 60, 20L * 60);
    }

    public void stop() {
        if (task != null) {
            task.cancel();
            task = null;
        }
        try {
            trade.cancelAll();
        } catch (RuntimeException e) {
            plugin.getLogger().warning("Nie udało się przerwać wymian: " + e);
        }
        slots.settleAll();
        // otwarte okna oazy (sklep, depozyt, automat) zamykamy, żeby nie zostały martwe po przeładowaniu
        for (Player player : Bukkit.getOnlinePlayers()) {
            if (player.getOpenInventory().getTopInventory().getHolder() instanceof Menu) {
                player.closeInventory();
            }
        }
        range.prune();
        save(true);
    }

    JavaPlugin plugin() {
        return plugin;
    }

    /** Okna oazy otwierają się jako ekrany z shaderem, gdy gracz może je dostać (patrz {@link ShaderGui}). */
    public void gui(ShaderGui gui) {
        this.gui = gui;
    }

    /** Pokazuje ekran GUI; false = trzeba otworzyć zwykłe okno skrzyni (tryb awaryjny). */
    boolean openScreen(Player player, GuiScreen screen) {
        return gui != null && gui.open(player, screen);
    }

    /** Gracz wybrał okna jako skrzynie ({@code /oaza gui}). */
    boolean chestMode(Player player) {
        return gui != null && gui.chestMode(player);
    }

    void closeScreen(Player player, Predicate<GuiScreen> which) {
        if (gui != null) {
            gui.closeIf(player, which);
        }
    }

    Vault vault() {
        return vault;
    }

    YamlConfiguration data() {
        return data;
    }

    void markDirty() {
        dirty = true;
    }

    /** Zapisuje oaza.yml od razu (np. po zamknięciu depozytu, żeby awaria serwera nie cofnęła schowka). */
    void flush() {
        save(false);
    }

    private void save(boolean force) {
        if (!dirty && !force) {
            return;
        }
        try {
            data.save(dataFile);
            dirty = false;
        } catch (IOException e) {
            plugin.getLogger().warning("Nie udało się zapisać " + dataFile.getName() + ": " + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ strefa i punkty

    /** Oaza, w której obrysie stoi to miejsce, albo null. */
    public StructureInstance safeAt(Location location) {
        if (!enabled || location.getWorld() == null) {
            return null;
        }
        String world = location.getWorld().getName();
        for (StructureInstance instance : store.inWorld(world)) {
            Blueprint bp = library.get(instance.structureId());
            if (bp == null || !bp.safeZone()) {
                continue;
            }
            Box box = instance.footprint() != null ? instance.footprint() : Box.of(bp, instance.placement());
            if (box.contains(location.getBlockX(), location.getBlockZ())) {
                return instance;
            }
        }
        return null;
    }

    private static boolean blackMarketPool(String pool) {
        return pool.startsWith("punkt-czarny-rynek");
    }

    /** Punkty, które działają w każdej strukturze, nie tylko w oazie. */
    private static boolean stationPool(String pool) {
        return pool.startsWith(STATION_SHOP) || pool.equals("punkt-automat");
    }

    /** Punkty {@code punkt-*} postawionych oaz i lady paserów z kryjówek czarnego rynku (odświeżane co kilka sekund). */
    public List<Point> points() {
        long now = System.currentTimeMillis();
        if (now - pointsAt < POINTS_TTL_MS) {
            return points;
        }
        List<Point> out = new ArrayList<>();
        for (StructureInstance instance : store.all()) {
            Blueprint bp = library.get(instance.structureId());
            World world = Bukkit.getWorld(instance.world());
            if (bp == null || world == null) {
                continue;
            }
            for (Blueprint.SpawnPoint p : bp.spawnPoints()) {
                String pool = p.pool().toLowerCase(Locale.ROOT);
                if (!pool.startsWith("punkt-")
                        || !(bp.safeZone() || blackMarketPool(pool) || (stationsEnabled && stationPool(pool)))) {
                    continue;
                }
                int[] w = instance.placement().toWorld(p.pos().x(), p.pos().y(), p.pos().z());
                out.add(new Point(instance, world, w[0], w[1], w[2], instance.placement().rotateFacing(p.facing()), pool));
            }
        }
        points = out;
        pointsAt = now;
        return out;
    }

    public int count(String pool) {
        int n = 0;
        for (Point p : points()) {
            if (p.pool().equals(pool)) {
                n++;
            }
        }
        return n;
    }

    /** Najbliższy punkt danej puli w promieniu {@code maxDistance} od środka bloku albo null. */
    Point pointAt(Block block, String pool, double maxDistance) {
        Point best = null;
        double bestDistance = maxDistance * maxDistance + 1e-6;
        for (Point p : points()) {
            if (!p.pool().equals(pool) || !p.world().equals(block.getWorld())) {
                continue;
            }
            double dx = p.x() - block.getX();
            double dy = p.y() - block.getY();
            double dz = p.z() - block.getZ();
            double d = dx * dx + dy * dy + dz * dz;
            if (d <= bestDistance) {
                best = p;
                bestDistance = d;
            }
        }
        return best;
    }

    /** Najbliższy punkt stanowiska ({@link #stationPool}) w bloku albo zaraz obok, w dowolnej strukturze. */
    private Point stationAt(Block block) {
        Point best = null;
        double bestDistance = 1.0 + 1e-6;
        for (Point p : points()) {
            if (!stationPool(p.pool()) || !p.world().equals(block.getWorld())) {
                continue;
            }
            double dx = p.x() - block.getX();
            double dy = p.y() - block.getY();
            double dz = p.z() - block.getZ();
            double d = dx * dx + dy * dy + dz * dz;
            if (d <= bestDistance) {
                best = p;
                bestDistance = d;
            }
        }
        return best;
    }

    Point nearestPoint(Location location, String pool) {
        Point best = null;
        double bestDistance = Double.MAX_VALUE;
        for (Point p : points()) {
            if (p.pool().equals(pool) && p.world().equals(location.getWorld())) {
                double d = p.center().distanceSquared(location);
                if (d < bestDistance) {
                    best = p;
                    bestDistance = d;
                }
            }
        }
        return best;
    }

    @SuppressWarnings("deprecation")
    static void actionBar(Player player, String text) {
        player.sendActionBar(LegacyComponentSerializer.legacySection().deserialize(text));
    }

    // ------------------------------------------------------------------ bez PvP

    private static Player attacker(Entity damager) {
        if (damager instanceof Player p) {
            return p;
        }
        ProjectileSource source = null;
        if (damager instanceof Projectile projectile) {
            source = projectile.getShooter();
        } else if (damager instanceof AreaEffectCloud cloud) {
            source = cloud.getSource();
        } else if (damager instanceof TNTPrimed tnt && tnt.getSource() instanceof Player p) {
            return p;
        } else if (damager instanceof Tameable pet && pet.getOwner() instanceof Player p) {
            return p; // oswojony wilk gracza
        }
        return source instanceof Player p ? p : null;
    }

    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onDamage(EntityDamageByEntityEvent event) {
        if (!enabled) {
            return;
        }
        Player attacker = attacker(event.getDamager());
        if (attacker == null) {
            return;
        }
        Entity victim = event.getEntity();
        if (protectedPair(attacker, victim)) {
            event.setCancelled(true);
            long now = System.currentTimeMillis();
            Long last = lastWarn.get(attacker.getUniqueId());
            if (last == null || now - last > WARN_COOLDOWN_MS) {
                lastWarn.put(attacker.getUniqueId(), now);
                actionBar(attacker, pvpMessage);
            }
        }
    }

    /**
     * Ogień i wybuchy nie ranią graczy w oazie: mołotow, C4 i mina też od właściciela, który wyszedł z serwera
     * (wtedy obrażenia nie mają sprawcy i {@link #onDamage} ich nie widzi).
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onHarm(EntityDamageEvent event) {
        if (!enabled || !(event.getEntity() instanceof Player player)) {
            return;
        }
        switch (event.getCause()) {
            case FIRE, FIRE_TICK, ENTITY_EXPLOSION, BLOCK_EXPLOSION -> {
                if (safeAt(player.getLocation()) != null) {
                    event.setCancelled(true);
                    player.setFireTicks(0);
                }
            }
            default -> {
            }
        }
    }

    /** Czy gracz {@code attacker} nie może tu działać na gracza {@code victim} (któryś z nich stoi w oazie). */
    private boolean protectedPair(Player attacker, Entity victim) {
        return victim instanceof Player && !victim.equals(attacker)
                && (safeAt(victim.getLocation()) != null || safeAt(attacker.getLocation()) != null);
    }

    /** Mikstury rzucane: w oazie nie działają na innych graczy (leczenie też, żeby nie było wyjątków). */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onSplash(PotionSplashEvent event) {
        if (!enabled || !(event.getEntity().getShooter() instanceof Player attacker)) {
            return;
        }
        for (LivingEntity victim : event.getAffectedEntities()) {
            if (protectedPair(attacker, victim)) {
                event.setIntensity(victim, 0);
            }
        }
    }

    /** Chmury z mikstur trwałych. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onCloud(AreaEffectCloudApplyEvent event) {
        if (!enabled || !(event.getEntity().getSource() instanceof Player attacker)) {
            return;
        }
        event.getAffectedEntities().removeIf(victim -> protectedPair(attacker, victim));
    }

    /**
     * Pociski (śnieżki, jajka, wiatrowe ładunki, strzały) nie trafiają innych graczy w oazie, więc nie dają też
     * odrzutu, którym dało się zepchnąć kogoś z muru albo za bramę.
     */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onProjectileHitPlayer(ProjectileHitEvent event) {
        if (enabled && event.getHitEntity() instanceof Player victim
                && event.getEntity().getShooter() instanceof Player attacker && protectedPair(attacker, victim)) {
            event.setCancelled(true);
        }
    }

    /** Wędka: w oazie nie da się przyciągać innych graczy. */
    @EventHandler(priority = EventPriority.HIGH, ignoreCancelled = true)
    public void onFish(PlayerFishEvent event) {
        if (enabled && event.getState() == PlayerFishEvent.State.CAUGHT_ENTITY
                && protectedPair(event.getPlayer(), event.getCaught())) {
            event.setCancelled(true);
            event.getHook().remove();
        }
    }

    // ------------------------------------------------------------------ wejście i wyjście

    @SuppressWarnings("deprecation")
    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onMove(PlayerMoveEvent event) {
        Location to = event.getTo();
        if (to.getBlockX() == event.getFrom().getBlockX() && to.getBlockZ() == event.getFrom().getBlockZ()
                && to.getWorld() == event.getFrom().getWorld()) {
            return;
        }
        Player player = event.getPlayer();
        StructureInstance now = safeAt(to);
        String was = inside.get(player.getUniqueId());
        if (now != null && !now.id().equals(was)) {
            inside.put(player.getUniqueId(), now.id());
            if (pl.axon.structure.settings.PlayerPrefs.oasisTitle(player)) {
                player.sendTitle(enterTitle, enterSubtitle, 10, 50, 15);
            }
            if (pl.axon.structure.settings.PlayerPrefs.oasisSound(player)) {
                player.playSound(player.getLocation(), Sound.BLOCK_BEACON_ACTIVATE, 0.4f, 1.4f);
            }
        } else if (now == null && was != null) {
            inside.remove(player.getUniqueId());
            if (pl.axon.structure.settings.PlayerPrefs.oasisTitle(player)) {
                player.sendTitle(leaveTitle, leaveSubtitle, 10, 40, 15);
            }
            if (pl.axon.structure.settings.PlayerPrefs.oasisSound(player)) {
                player.playSound(player.getLocation(), Sound.BLOCK_BEACON_DEACTIVATE, 0.4f, 1.0f);
            }
        }
    }

    @EventHandler
    public void onQuit(PlayerQuitEvent event) {
        inside.remove(event.getPlayer().getUniqueId());
        lastWarn.remove(event.getPlayer().getUniqueId());
    }

    // ------------------------------------------------------------------ stanowiska

    @EventHandler(priority = EventPriority.HIGH)
    public void onInteract(PlayerInteractEvent event) {
        if (!enabled || event.getAction() != Action.RIGHT_CLICK_BLOCK || event.getHand() != EquipmentSlot.HAND
                || event.getClickedBlock() == null) {
            return;
        }
        Block block = event.getClickedBlock();
        Player player = event.getPlayer();
        if (gui != null && gui.isOpen(player)) {
            return; // przed ekranem GUI kliknięcia nie trafiają w świat
        }
        if (pointAt(block, BLACK_MARKET_COUNTER, 1.0) != null) {
            event.setCancelled(true);
            if (!openFenceWindow(player, block)) {
                player.sendMessage("§8Paser: §7Dziś nie handluję. (Sklep pasera wymaga AxonNPC2 0.1.25 lub nowszego.)");
            }
            return;
        }
        if (safeAt(block.getLocation()) == null) {
            Point station = stationsEnabled ? stationAt(block) : null;
            if (station != null) {
                event.setCancelled(true);
                useStation(player, station);
            }
            return;
        }
        Point point = null;
        for (String pool : COUNTERS) {
            Point p = pointAt(block, pool, 1.0);
            if (p != null && (point == null || p.center().distanceSquared(block.getLocation().add(0.5, 0.5, 0.5))
                    < point.center().distanceSquared(block.getLocation().add(0.5, 0.5, 0.5)))) {
                point = p;
            }
        }
        if (point == null) {
            point = pointAt(block, "punkt-zlecenia", 3.0);
        }
        if (point == null && stationsEnabled) {
            point = stationAt(block);
        }
        if (point == null) {
            return;
        }
        event.setCancelled(true);
        switch (point.pool()) {
            case "punkt-handel" -> trade.use(player, point);
            case "punkt-sklep" -> shop.open(player);
            case "punkt-depozyt" -> stash.open(player);
            case "punkt-automat" -> slots.play(player);
            case "punkt-zlecenia" -> jobs.open(player);
            default -> {
                if (point.pool().startsWith(STATION_SHOP)) {
                    useStation(player, point);
                }
            }
        }
    }

    /** Stanowisko w zwykłej strukturze: sklep z {@code stanowiska.sklepy} albo automat. */
    private void useStation(Player player, Point point) {
        switch (point.pool()) {
            case "punkt-automat" -> slots.play(player);
            default -> {
                String name = point.pool().substring(STATION_SHOP.length());
                ShopService station = stationShops.get(name);
                if (station == null) {
                    player.sendMessage("§7Tu już nikt nie handluje.");
                    plugin.getLogger().warning("Punkt " + point.pool() + " w " + point.instance().id()
                            + ": nie ma sklepu stanowiska.sklepy." + name + " w configu.");
                    return;
                }
                station.open(player);
            }
        }
    }

    @EventHandler(priority = EventPriority.MONITOR, ignoreCancelled = true)
    public void onProjectileHit(ProjectileHitEvent event) {
        if (event.getHitBlock() != null && event.getEntity().getShooter() instanceof Player player) {
            range.hit(player, event.getHitBlock());
        }
    }

    // ------------------------------------------------------------------ okna

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onClick(InventoryClickEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu menu) {
            menu.click(event);
        }
    }

    @EventHandler(priority = EventPriority.HIGHEST)
    public void onDrag(InventoryDragEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu menu) {
            menu.drag(event);
        }
    }

    @EventHandler
    public void onClose(InventoryCloseEvent event) {
        if (event.getView().getTopInventory().getHolder() instanceof Menu menu) {
            menu.close(event);
        }
    }

    // ------------------------------------------------------------------ do komend

    public void showRanking(org.bukkit.command.CommandSender sender) {
        range.showRanking(sender);
    }

    /** Krótki opis stanu oazy (do /struktury oaza). */
    public List<String> status() {
        List<String> lines = new ArrayList<>();
        lines.add("§eOaz postawionych: §f" + points().stream().filter(p -> !blackMarketPool(p.pool()))
                .map(p -> p.instance().id()).distinct().count()
                + "§e, ekonomia (Vault): " + (vault.available() ? "§atak" : "§cnie"));
        lines.add("§eStanowisk wymiany: §f" + count("punkt-handel") + "§e, sklep: §f" + count("punkt-sklep")
                + " §e(" + shop.size() + " towarów), depozyt: §f" + count("punkt-depozyt") + "§e, automaty: §f"
                + count("punkt-automat") + "§e, tarcze: §f" + count("punkt-tarcza"));
        // lady i tarcze to prawdziwe bloki: sprawdzamy, czy stoją (wczytuje chunki, to komenda admina)
        int total = 0;
        int standing = 0;
        for (Point p : points()) {
            if (COUNTERS.contains(p.pool()) || p.pool().equals("punkt-tarcza") || p.pool().equals(BLACK_MARKET_COUNTER)) {
                total++;
                if (!p.world().getBlockAt(p.x(), p.y(), p.z()).getType().isAir()) {
                    standing++;
                }
            }
        }
        lines.add("§eLady i tarcze na miejscu: §f" + standing + "/" + total);
        long stationShopPoints = points().stream().filter(p -> p.pool().startsWith(STATION_SHOP)).count();
        lines.add("§eStanowiska poza oazą: " + (stationsEnabled ? "§awłączone" : "§cwyłączone") + "§e, sklepów w configu: §f"
                + stationShops.size() + "§e, punktów sklepów: §f" + stationShopPoints);
        lines.add("§eKryjówek czarnego rynku: §f" + count(BLACK_MARKET_COUNTER) + "§e, towarów u pasera: §f" + blackMarket.size());
        plugin.getLogger().info("Oaza: lady i tarcze na miejscu " + standing + "/" + total + ", stanowisk wymiany "
                + count("punkt-handel") + ", lad paserów " + count(BLACK_MARKET_COUNTER));
        return lines;
    }
}
