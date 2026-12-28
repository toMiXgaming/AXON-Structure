package pl.axon.structure;

import java.util.*;
import org.bukkit.*;
import org.bukkit.block.BlockFace;
import org.bukkit.entity.*;
import org.bukkit.event.*;
import org.bukkit.event.block.Action;
import org.bukkit.event.player.PlayerInteractEvent;
import org.bukkit.inventory.*;
import org.bukkit.persistence.PersistentDataType;
import org.bukkit.util.BoundingBox;
import org.bukkit.util.Vector;
import org.bukkit.plugin.java.JavaPlugin;

final class Furniture implements Listener {
    private record Entry(String id,String name,String mount,Vector low,Vector high) {}
    private final JavaPlugin plugin;
    private final NamespacedKey key;
    private final Map<String,Entry> entries = new LinkedHashMap<>();
    Furniture(JavaPlugin plugin) {
        this.plugin=plugin;
        key=new NamespacedKey(plugin,"furniture");
        try(var input=new Scanner(Objects.requireNonNull(plugin.getResource("meble.tsv")), java.nio.charset.StandardCharsets.UTF_8)){
            while(input.hasNextLine()){
                String[] a=input.nextLine().split("\t");
                entries.put(a[0],new Entry(a[0],a[1],a[2],vec(a,3),vec(a,6)));
            }
        }
        plugin.getCommand("meble").setExecutor((sender,cmd,label,args)->{
            if(sender instanceof Player p && allowed(p)) open(p);
            else sender.sendMessage("Tylko dla administratora OP w grze.");
            return true;
        });
        Bukkit.getPluginManager().registerEvents(this,plugin);
    }
    private static Vector vec(String[] a,int i){
        return new Vector(Double.parseDouble(a[i]),Double.parseDouble(a[i+1]),Double.parseDouble(a[i+2]));
    }
    private boolean allowed(Player p){return p.isOp() && p.hasPermission("axonstructure.meble");}
    private ItemStack button(Material material,String label){
        ItemStack item=new ItemStack(material);
        var meta=item.getItemMeta();meta.setDisplayName("§a"+label);item.setItemMeta(meta);
        return item;
    }
    private ItemStack item(Entry e){
        ItemStack item=button(Material.PAPER,e.name);
        var meta=item.getItemMeta();
        meta.setItemModel(NamespacedKey.fromString("axon:"+e.id));
        meta.getPersistentDataContainer().set(key,PersistentDataType.STRING,e.id);
        String surface=switch(e.mount){case "C"->"sufit";case "W"->"ściana";default->"podłoga lub blat";};
        meta.setLore(List.of("§7PPM • "+surface,"§7Shift + PPM • usuń wskazany mebel","§8Dekoracja wielorazowa"));
        item.setItemMeta(meta);
        return item;
    }
    /** Katalog mebli w oknie w stylu /ustawienia: kafel na mebel, klik daje przedmiot. */
    private void open(Player p){
        if(!allowed(p))return;
        pl.axon.structure.oasis.OasisPanel.open(plugin,p,this::build,null,null);
    }
    private Map<String,Object> build(Player p){
        if(!p.isOnline()||!allowed(p))return null;
        List<Map<String,Object>> tiles=new ArrayList<>();
        for(Entry e:entries.values()){
            String surface=switch(e.mount){case "C"->"sufit";case "W"->"ściana";default->"podłoga lub blat";};
            tiles.add(pl.axon.structure.oasis.OasisPanel.tile(item(e),e.name,surface,"LPM weź",null,
                who->{if(allowed(p)&&!p.getInventory().addItem(item(e)).isEmpty())p.sendMessage("§cBrak miejsca w ekwipunku.");},null));
        }
        Map<String,Object> spec=pl.axon.structure.oasis.OasisPanel.spec("Meble AxonCore","PPM stawia mebel, Shift + PPM usuwa wskazany");
        spec.put("blocks",List.of(pl.axon.structure.oasis.OasisPanel.tiles(tiles,4)));
        return spec;
    }
    private Vector world(Vector local,Location loc){
        return local.clone().rotateAroundY(-Math.toRadians(loc.getYaw())).add(loc.toVector());
    }
    @EventHandler(priority=EventPriority.HIGH)
    public void place(PlayerInteractEvent event){
        if(event.getHand()!=EquipmentSlot.HAND||event.getItem()==null||
           (event.getAction()!=Action.RIGHT_CLICK_AIR&&event.getAction()!=Action.RIGHT_CLICK_BLOCK))return;
        var meta=event.getItem().getItemMeta();
        if(meta==null)return;
        Entry e=entries.get(meta.getPersistentDataContainer().get(key,PersistentDataType.STRING));
        if(e==null)return;
        if(event.getAction()==Action.RIGHT_CLICK_BLOCK&&event.isCancelled())return;
        event.setCancelled(true);
        Player p=event.getPlayer();
        if(!allowed(p)||p.getGameMode()==GameMode.SPECTATOR)return;
        var eye=p.getEyeLocation();
        var ray=eye.getDirection();
        var hit=p.getWorld().rayTraceBlocks(eye,ray,5,FluidCollisionMode.NEVER,true);
        double limit=hit==null?5:eye.toVector().distance(hit.getHitPosition());
        ItemDisplay target=null;
        for(Entity ent:p.getWorld().getNearbyEntities(eye,8,8,8)){
            if(!(ent instanceof ItemDisplay display))continue;
            Entry other=entries.get(display.getPersistentDataContainer().get(key,PersistentDataType.STRING));
            if(other==null)continue;
            Location l=display.getLocation();
            var box=BoundingBox.of(world(other.low,l),world(other.high,l));
            var intersection=box.rayTrace(eye.toVector(),ray,limit);
            if(intersection==null)continue;
            limit=eye.toVector().distance(intersection.getHitPosition());
            hit=intersection;target=display;
        }
        if(p.isSneaking()){
            if(target!=null)target.remove();
            else p.sendMessage("§7Wskaż dekorację postawioną przez menu.");
            return;
        }
        if(hit==null)return;
        BlockFace face=hit.getHitBlockFace();
        String mount=face==BlockFace.UP?"F":face==BlockFace.DOWN?"C":"W";
        if(!mount.equals(e.mount)){p.sendMessage("§7Wybierz powierzchnię z opisu przedmiotu.");return;}
        Location pos=hit.getHitPosition().toLocation(p.getWorld());
        pos.setYaw(90*Math.round((p.getLocation().getYaw()+180)/90));
        if(mount.equals("W")){
            pos.setDirection(face.getDirection());
            pos.add(face.getDirection().multiply(.002-e.low.getZ()));
        }else pos.add(0,mount.equals("F")?-e.low.getY():-e.high.getY(),0);
        p.getWorld().spawn(pos,ItemDisplay.class,display->{
            display.setRotation(pos.getYaw(),0);
            display.setItemDisplayTransform(ItemDisplay.ItemDisplayTransform.NONE);
            display.setTransformationMatrix(new org.joml.Matrix4f().rotationY((float)Math.PI));
            display.setItemStack(item(e));
            display.setPersistent(true);
            display.getPersistentDataContainer().set(key,PersistentDataType.STRING,e.id);
        });
    }
}
