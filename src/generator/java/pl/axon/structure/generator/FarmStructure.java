package pl.axon.structure.generator;

import pl.axon.structure.core.Blueprint;


import java.util.Random;
import java.util.ArrayList;
import java.util.Map;
import static pl.axon.structure.generator.Furniture.*;

/** Agro-Pol. Północna brama otwiera widok na studnię i baterię silosów. */
public final class FarmStructure implements StructureDefinition {
    @Override
    public String id() {
        return "gospodarstwo";
    }

    @Override
    public String displayName() {
        return "Opuszczone gospodarstwo Agro-Pol";
    }

    @Override
    public String description() {
        return "Dawny PGR: stodoła ze strychem, dom-kostka z balkonem, silosy, ogród, kurnik i chlewik";
    }

    @Override
    public Blueprint build(Random random) {
        pl.axon.structure.core.Traits d = pl.axon.structure.core.Traits.defaults();
        return new Builder(random).build().traits(new pl.axon.structure.core.Traits(d.entrances(), d.mapAllowed(),
                d.sizeClass(), java.util.Set.of("rownina"), d.climates(), d.safe(), d.tags()));
    }

    private static final class Builder {
        private static final int G = 0;
        private final Blueprint bp = new Blueprint(51, 20, 61);
        private final ArrayList<Runnable> residents = new ArrayList<>();
        private final Furniture f;
        private final Random rnd;

        Builder(Random rnd) {
            this.rnd = rnd;
            f = new Furniture(bp, G, rnd);
        }

        Blueprint build() {
            yard();
            house();
            barn();
            sheds();
            silos();
            connect();
            residents.forEach(Runnable::run);
            return bp;
        }

        private void shell(int a, int b, int c, int d, int h, String wall) {
            fill(a,0,b,c,0,d,"stone_bricks");
            for (int x=a; x<=c; x++) for (int z=b; z<=d; z++) {
                if (x!=a && x!=c && z!=b && z!=d) continue;
                set(x,1,z,chance(.12) ? "mossy_stone_bricks" : "bricks");
                fill(x,2,z,x,h,z,wall);
            }
        }

        private void yard() {
            for (int x=0; x<=50; x++) for (int z=0; z<=60; z++) {
                boolean lane = z<4 || (x>=20 && x<=30 && z<46);
                set(x,0,z,lane ? (chance(.12) ? "gravel" : "andesite")
                        : (chance(.18) ? "coarse_dirt" : "grass_block"));
                if (z>=5 && (x==1 || x==49 || (x>=1 && x<=49 &&
                        (z==59 || z==5 && (x<=20 || x>=30))))) {
                    set(x,1,z,"stone_bricks");
                    set(x,2,z,(x+z)%5==0 ? "bricks" : "iron_bars");
                }
            }
            for (int x : new int[]{20,30}) fill(x,1,5,x,5,5,"bricks");
            fill(20,5,5,30,5,5,"green_concrete");
            bp.sign(25,5,4,"oak_wall_sign[facing=north]","PGR","AGRO-POL","ZAKŁAD NR 3","");
            fill(24,1,24,26,1,26,"mossy_stone_bricks");
            set(25,1,25,"water_cauldron[level=3]");
            for (int x : new int[]{24,26}) fill(x,2,25,x,4,25,"spruce_log");
            fill(23,5,24,27,5,26,"dark_oak_slab");
            set(25,4,25,"chain");
            vehicle(18,1,13,false,"wrak_ursus");
            vehicle(30,1,34,false,"wrak_zuk");
            f.bench(30,1,25,3,false,"east","spruce");
        }

        private void house() {
            shell(34,9,48,28,8,"white_terracotta");
            fill(34,9,9,48,9,28,"gray_concrete");
            fill(35,1,10,47,2,17,"oak_planks");
            fill(35,4,19,47,4,27,"spruce_planks");
            fill(34,1,23,34,3,24,"air");
            flight(37,1,19,2,"north",2,1);
            flight(43,3,17,2,"south",2,1);
            // Dwa pokoje ze wspólnym korytarzem przy schodach.
            fill(41,5,22,41,8,27,"birch_planks");
            fill(31,4,20,34,4,26,"smooth_stone");
            fill(31,5,20,31,5,26,"iron_bars");
            for (int z : new int[]{20,26}) fill(32,5,z,33,5,z,"iron_bars");
            fill(34,5,22,34,7,23,"air");
            for (int x : new int[]{36,43}) {
                fill(x,4,9,x+2,6,9,"glass_pane");
                for (int y : new int[]{2,6}) fill(x,y,28,x+2,y+1,28,"glass_pane");
            }
            fill(34,4,12,34,6,15,"glass_pane");
            set(34,6,12,"air");
            fill(46,3,11,47,6,12,"green_terracotta");
            f.stove(46,3,12,"south");
            fill(47,7,11,47,11,11,"bricks");
            f.sink(44,3,10,"north");
            set(45,3,14,"water_cauldron[level=2]");
            f.prop(42,3,10,LODOWKA_DOMOWA,"south");
            f.dining(38,3,13,true,"oak");
            f.sofa(42,1,26,3,true,"north");
            f.prop(43,1,24,STOL,"north");
            f.bed(46,5,21,"south","red");
            f.bed(36,5,25,"south","brown");
            for (int x : new int[]{39,44}) f.prop(x,5,27,SZAFA,"north");
            fill(47,1,29,47,9,29,"ladder[facing=south]");
            crate(40,3,10,"south","parter");
            crate(47,1,25,"west","parter");
            residents.add(() -> bp.crate(45,G+3,16,"north","npc-gospodarz"));
        }

        private void barn() {
            shell(2,9,15,40,6,"bricks");
            for (int x=2; x<=15; x++) {
                int ridge=7+Math.min(x-2,15-x)/2;
                for (int z : new int[]{9,40}) fill(x,6,z,x,ridge,z,"spruce_planks");
                fill(x,ridge,8,x,ridge,41,"red_terracotta");
            }
            fill(5,8,34,5,8,35,"air");
            for (int z=11; z<=38; z+=5) {
                fill(15,1,z,15,6,z,"spruce_log");
                fill(15,3,z+1,15,4,z+3,"glass_pane");
            }
            fill(15,1,21,15,4,25,"air");
            fill(16,1,11,16,7,11,"ladder[facing=east]");
            f.bed(4,1,12,"north","gray");
            fill(6,1,10,6,3,13,"spruce_planks");
            f.prop(10,1,10,TOKARKA,"south");
            f.prop(13,1,12,MASZYNA,"west");
            set(9,1,14,"anvil");
            vehicle(6,1,22,false,"wrak_ursus");
            fill(3,5,31,14,5,39,"spruce_planks");
            // Przerwy między belami wymagają skoku na strych.
            for (int i=0;i<4;i++) fill(9,1,23+2*i,10,i+1,23+2*i,"hay_block");
            fill(3,1,31,6,3,38,"hay_block");
            for (int z=32;z<=38;z++) for (int x=5;x<=7;x++)
                for (int y=6;y<=7;y++) f.prop(x,y,z,WORKI,"east");
            for (int z=32;z<=38;z++) for (int x=12;x<=13;x++)
                f.prop(x,6,z,KARTONY,"west");
            // Zapasy ziarna pod strychem, z wolnym przejściem od wrót.
            for (int z=32;z<=39;z++) for (int x=7;x<=9;x++)
                for (int y=1;y<=3;y++) f.prop(x,y,z,WORKI,"east");
            crate(12,1,15,"west","klepisko");
            crate(13,1,37,"west","klepisko");
            crate(10,6,38,"north","sztolnia");
            residents.add(() -> bp.crate(7,G+1,15,"east","npc-parobek"));
        }

        private void sheds() {
            shell(3,46,15,56,4,"dark_oak_planks");
            fill(3,5,45,15,5,57,"deepslate_tiles");
            fill(9,1,46,11,3,46,"air");
            fill(4,1,49,7,2,55,"coal_block");
            fill(12,1,51,14,3,55,"oak_log[axis=z]");
            fill(16,1,53,16,5,53,"ladder[facing=east]");
            crate(13,1,48,"west","klepisko");
            for (int z : new int[]{35,47}) {
                shell(41,z,48,z+9,3,z==35 ? "spruce_planks" : "white_terracotta");
                fill(41,4,z,48,4,z+9,"brick_slab[type=top]");
                fill(41,1,z+3,41,2,z+4,"air");
                fill(41,2,z+6,41,2,z+7,"iron_bars");
                fill(47,1,z+2,47,1,z+7,z==35 ? "hay_block" : "mud");
                set(43,1,z+8,"water_cauldron[level=2]");
                fill(40,1,z+1,40,4,z+1,"ladder[facing=west]");
                bp.sign(40,3,z+3,"oak_wall_sign[facing=west]",z==35 ? "KURNIK" : "CHLEW","","","");
            }
            // Punkt skupu przy ogrodzie. Przejście do kurnika biegnie od północy.
            for (int x=27;x<=30;x++) for (int z=40;z<=44;z++)
                for (int y=1;y<=2;y++) f.prop(x,y,z,SKRZYNKA_WARZYW,"east");
            for (int z=32;z<=44;z++) for (int x=33;x<=37;x++) {
                if (x==35) set(x,0,z,"water");
                else {
                    set(x,0,z,"farmland[moisture=7]");
                    set(x,1,z,(x<35?"carrots":"wheat")+"[age="+(4+rnd.nextInt(4))+"]");
                }
            }
        }

        private void silos() {
            for (int cx : new int[]{22,32}) {
                int h=cx==22 ? 15 : 12;
                for (int x=-4;x<=4;x++) for (int z=-4;z<=4;z++) {
                    int r=x*x+z*z;
                    if (r>20) continue;
                    for (int y=1;y<=h;y++) if (r>=10 || y==h)
                        set(cx+x,y,52+z,y%5==0 ? "gray_concrete" : "light_gray_concrete");
                    if (r<10) set(cx+x,h+1,52+z,"smooth_stone");
                }
                fill(cx,1,47,cx,h,47,"ladder[facing=north]");
                fill(cx+2,1,47,cx+2,h-2,47,"oxidized_copper");
                set(cx-2,1,46,"barrel[facing=up]");
            }
            fill(25,10,52,29,10,52,"oxidized_copper");
            crate(22,17,52,"north","sztolnia");
        }

        private void set(int x, int y, int z, String state) {
            bp.set(x, y + G, z, state);
        }

        private void fill(int x1, int y1, int z1, int x2, int y2, int z2, String state) {
            bp.fill(x1, y1 + G, z1, x2, y2 + G, z2, state);
        }

        private boolean air(int x, int y, int z) {
            return bp.isAir(x, y + G, z);
        }

        private boolean chance(double p) {
            return rnd.nextDouble() < p;
        }

        private void crate(int x, int y, int z, String facing, String pool) {
            bp.crate(x, y + G, z, facing, pool);
        }
        private static String stairs(String mat, String facing) {
            return mat + "_stairs[facing=" + facing + ",half=bottom,shape=straight,waterlogged=false]";
        }
        private void vehicle(int x, int y, int z, boolean alongX, String id) {
            pl.axon.structure.vehicle.VehicleModel m = pl.axon.structure.vehicle.VehicleModel.byId(id);
            int hx = (int) Math.floor((alongX ? m.length() : m.width()) / 2.0 + 1e-9);
            int hz = (int) Math.floor((alongX ? m.width() : m.length()) / 2.0 + 1e-9);
            int layers = Math.max(1, (int) Math.round(m.height()));
            for (int dy = 0; dy < layers; dy++) {
                for (int dx = -hx; dx <= hx; dx++) {
                    for (int dz = -hz; dz <= hz; dz++) {
                        if (air(x + dx, y + dy, z + dz)) {
                            set(x + dx, y + dy, z + dz, "barrier");
                        }
                    }
                }
            }
            float yaw = alongX ? (chance(0.5) ? 90f : 270f) : (chance(0.5) ? 0f : 180f);
            bp.prop(new Blueprint.PropSpec(x + 0.5, G + y + m.centerHeight(), z + 0.5, "axon:" + id, (float) m.scale(), yaw));
        }

        /** Bieg schodów: {@code n} stopni w górę w stronę {@code dir}, trzy kratki luzu nad, podmurówka od base. */
        private void flight(int x, int y, int z, int n, String dir, int width, int base) {
            int dx = Furniture.dx(dir);
            int dz = Furniture.dz(dir);
            int wx = dz != 0 ? 1 : 0;
            int wz = dx != 0 ? 1 : 0;
            for (int k = 0; k < n; k++) {
                for (int w = 0; w < width; w++) {
                    int px = x + dx * k + wx * w;
                    int pz = z + dz * k + wz * w;
                    int py = y + k;
                    fill(px, py + 1, pz, px, py + 3, pz, "air");
                    if (py - 1 >= base) {
                        fill(px, base, pz, px, py - 1, pz, "stone_bricks");
                    }
                    set(px, py, pz, stairs("stone_brick", dir));
                }
            }
        }
        private static String bare(String state) {
            String s = state.replace("minecraft:", "");
            int i = s.indexOf('[');
            return i < 0 ? s : s.substring(0, i);
        }

        private static boolean solid(String state) {
            String n = bare(state);
            if (n.equals("air")) {
                return false;
            }
            return Weathering.isFullBlock("minecraft:" + n) && !n.contains("cobweb");
        }

        private static boolean connects(String other) {
            String o = bare(other);
            return o.endsWith("glass_pane") || o.equals("iron_bars") || solid(other);
        }

        /** Łączy kraty i szyby z sąsiadami (plugin wkleja bloki bez aktualizacji kształtu). */
        private void connect() {
            int[][] d = {{0, -1}, {0, 1}, {1, 0}, {-1, 0}};
            for (Map.Entry<Blueprint.Pos, String> e : new ArrayList<>(bp.blocks().entrySet())) {
                String s = e.getValue();
                if (s.contains("[")) {
                    continue;
                }
                String n = bare(s);
                if (!n.endsWith("glass_pane") && !n.equals("iron_bars")) {
                    continue;
                }
                Blueprint.Pos p = e.getKey();
                boolean[] c = new boolean[4];
                for (int i = 0; i < 4; i++) {
                    c[i] = connects(bp.get(p.x() + d[i][0], p.y(), p.z() + d[i][1]));
                }
                bp.set(p.x(), p.y(), p.z(), "minecraft:" + n + "[east=" + c[2] + ",north=" + c[0] + ",south=" + c[1]
                        + ",waterlogged=false,west=" + c[3] + "]");
            }
        }
    }
}
