package pl.axon.structure.world;

import org.bukkit.Bukkit;
import org.bukkit.Chunk;
import org.bukkit.Material;
import org.bukkit.World;
import org.bukkit.event.EventHandler;
import org.bukkit.event.Listener;
import org.bukkit.event.world.EntitiesLoadEvent;
import pl.axon.structure.AxonStructurePlugin;
import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Placement;
import pl.axon.structure.core.StructureInstance;
import pl.axon.structure.loot.AxonItemsBridge;

import java.util.ArrayList;
import java.util.List;

/**
 * Po wczytaniu chunku stawia jeszcze raz stanowiska AxonItems (recyklery) w strukturach, gdy w ich miejscu stoi
 * bariera. Sama bariera zostawała, kiedy AxonItems nie zapisał stanowiska przy stawianiu struktury.
 * Rejestracja jest idempotentna. Tylko tam, gdzie stoi bariera, więc w nowym świecie po wipe nic nie pojawi się
 * w przypadkowym miejscu.
 */
public final class StationRepairListener implements Listener {

    private record Spot(int x, int y, int z, String type, String facing) {
    }

    private final AxonStructurePlugin plugin;

    public StationRepairListener(AxonStructurePlugin plugin) {
        this.plugin = plugin;
    }

    @EventHandler
    public void onEntitiesLoad(EntitiesLoadEvent event) {
        Chunk chunk = event.getChunk();
        World world = chunk.getWorld();
        List<Spot> spots = spots(world.getName(), chunk.getX(), chunk.getZ());
        if (!spots.isEmpty()) {
            // tick później: model stanowiska to encja, nie dokładamy go w trakcie wczytywania encji
            plugin.getServer().getScheduler().runTask(plugin, () -> repair(world, spots));
        }
    }

    /** Chunki wczytane przed startem usług (okolice spawnu) nie zgłoszą się już zdarzeniem. */
    public void repairLoaded() {
        for (World world : Bukkit.getWorlds()) {
            for (Chunk chunk : world.getLoadedChunks()) {
                if (chunk.isEntitiesLoaded()) {
                    repair(world, spots(world.getName(), chunk.getX(), chunk.getZ()));
                }
            }
        }
    }

    private List<Spot> spots(String world, int cx, int cz) {
        List<Spot> spots = new ArrayList<>();
        for (StructureInstance instance : plugin.store().all()) {
            Placement placement = instance.placement();
            if (!placement.world().equals(world)) {
                continue;
            }
            Blueprint bp = plugin.library().get(instance.structureId());
            if (bp == null) {
                continue;
            }
            for (Blueprint.StationSpec station : bp.stations()) {
                Blueprint.Pos p = station.pos();
                int[] w = placement.toWorld(p.x(), p.y(), p.z());
                if (w[0] >> 4 == cx && w[2] >> 4 == cz) {
                    spots.add(new Spot(w[0], w[1], w[2], station.type(), placement.rotateFacing(station.facing())));
                }
            }
        }
        return spots;
    }

    private void repair(World world, List<Spot> spots) {
        for (Spot spot : spots) {
            if (world.isChunkLoaded(spot.x() >> 4, spot.z() >> 4)
                    && world.getBlockAt(spot.x(), spot.y(), spot.z()).getType() == Material.BARRIER) {
                AxonItemsBridge.registerStation(world.getName(), spot.x(), spot.y(), spot.z(), spot.type(),
                        spot.facing());
            }
        }
    }
}
