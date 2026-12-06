package pl.axon.structure.generator;

import pl.axon.structure.core.Blueprint;
import pl.axon.structure.core.Palette;

import java.util.Random;

/**
 * Wrak śmigłowca Mi-8 (przeniesiony z dawnej jednostki): kadłub z bloków rysowany jak dawniej, potem zamieniany
 * na bariery pod modelem {@code axon:wrak_mi8}. Współrzędne w kodzie są dawne (nos przy x 51, kadłub z 94-97);
 * {@code ox, oz} przesuwają całość, {@code g} to grunt struktury (y = 0 to podłoże lądowiska).
 */
final class Mi8 {
    private final Blueprint bp;
    private final int g;
    private final int ox;
    private final int oz;
    private final Random rnd;
    private final Palette army;

    Mi8(Blueprint bp, int g, int ox, int oz, Random rnd) {
        this.bp = bp;
        this.g = g;
        this.ox = ox;
        this.oz = oz;
        this.rnd = rnd;
        this.army = new Palette(rnd).add("green_concrete", 5).add("green_terracotta", 2).add("moss_block", 1);
    }

    /** Stawia wrak: kadłub, a potem bariery i model. */
    void place() {
        hull(51, 94, 55, true);
        toModel();
    }

    private void set(int x, int y, int z, String state) {
        bp.set(x + ox, y + g, z + oz, state);
    }

    private String get(int x, int y, int z) {
        return bp.get(x + ox, y + g, z + oz);
    }

    private boolean isAir(int x, int y, int z) {
        return bp.isAir(x + ox, y + g, z + oz);
    }

    private void fill(int x1, int y1, int z1, int x2, int y2, int z2, String state) {
        bp.fill(x1 + ox, y1 + g, z1 + oz, x2 + ox, y2 + g, z2 + oz, state);
    }

    private boolean chance(double p) {
        return rnd.nextDouble() < p;
    }

    void toModel() {
            java.util.Set<String> hull = java.util.Set.of("green_concrete", "moss_block", "green_terracotta", "glass",
                    "gray_stained_glass", "light_gray_concrete", "black_concrete", "red_concrete", "white_concrete");
            java.util.Set<String> gone = java.util.Set.of("deepslate_tile_slab", "polished_blackstone", "cobweb", "glow_lichen");
            for (int x = 50; x <= 73; x++) {
                for (int y = 1; y <= 8; y++) {
                    for (int z = 92; z <= 99; z++) {
                        String b = get(x, y, z);
                        if (b == null) {
                            continue;
                        }
                        b = b.replace("minecraft:", "");
                        int bracket = b.indexOf('[');
                        if (bracket >= 0) {
                            b = b.substring(0, bracket);
                        }
                        boolean metal = b.equals("iron_bars") || b.equals("iron_block");
                        if (x == 73 && !b.equals("iron_bars")) {
                            continue;
                        }
                        if (hull.contains(b) || (metal && x >= 71 && y >= 5)) {
                            boolean cabin = x >= 53 && x <= 62 && y >= 2 && y <= 3 && z >= 95 && z <= 96;
                            set(x, y, z, cabin || y >= 6 || metal ? "air" : "barrier");
                        } else if (gone.contains(b) && x <= 64) {
                            set(x, y, z, "air");
                        }
                    }
                }
            }
            // model ma zamkniętą tylną rampę
            for (int z = 95; z <= 96; z++) {
                if (isAir(63, 2, z)) {
                    set(63, 2, z, "barrier");
                }
            }
            bp.prop(new Blueprint.PropSpec(61.75 + ox, g + 5.0, 97.0 + oz, "axon:wrak_mi8", 8f, 0f));
        }

    void hull(int nx, int z0, int doorX, boolean tail) {
            int za = z0;
            int zb = z0 + 3;
            int c1 = nx + 2;
            int c2 = nx + 10;
            int rear = nx + 11;
            // czubek nosa i dolne okna nawigatora
            for (int z = za + 1; z <= zb - 1; z++) {
                set(nx, 1, z, army.next());
                set(nx, 2, z, "glass");
            }
            // kokpit: rama z przeszkleniem z przodu i u góry
            for (int z = za; z <= zb; z++) {
                boolean side = z == za || z == zb;
                set(nx + 1, 1, z, army.next());
                set(nx + 1, 2, z, side ? army.next() : "glass");
                set(nx + 1, 3, z, side ? army.next() : "glass");
                if (!side) {
                    set(nx + 1, 4, z, "gray_stained_glass");
                }
            }
            // kabina
            for (int x = c1; x <= c2; x++) {
                for (int z = za; z <= zb; z++) {
                    boolean side = z == za || z == zb;
                    set(x, 1, z, army.next());
                    set(x, 4, z, x == c1 && side ? "air" : army.next());
                    for (int y = 2; y <= 3; y++) {
                        if (!side) {
                            set(x, y, z, "air");
                        } else if (y == 3 && x > c1 && (x - c1) % 2 == 0) {
                            set(x, y, z, chance(0.3) ? "air" : "glass");
                        } else {
                            set(x, y, z, army.next());
                        }
                    }
                }
            }
            // boczne okna kokpitu (bąble)
            set(c1, 3, za, "glass");
            set(c1, 3, zb, "glass");
            // drzwi boczne otwarte na oścież
            fill(doorX, 2, zb, doorX + 1, 3, zb, "air");
            // fotele pilotów i ławka desantu wzdłuż północnej burty
            set(c1, 2, za + 1, "spruce_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]");
            set(c1, 2, zb - 1, "spruce_stairs[facing=east,half=bottom,shape=straight,waterlogged=false]");
            for (int x = c1 + 3; x <= c2 - 2; x++) {
                if (x < doorX - 1 || x > doorX + 2) {
                    set(x, 2, za + 1, "spruce_slab[type=bottom,waterlogged=false]");
                }
            }
            // tylna rampa otwarta: same skrzydła po bokach
            for (int z = za; z <= zb; z++) {
                set(rear, 1, z, army.next());
                set(rear, 4, z, army.next());
                for (int y = 2; y <= 3; y++) {
                    set(rear, y, z, z == za || z == zb ? army.next() : "air");
                }
            }
            // garb silników z wlotami i wydechami
            for (int x = nx + 4; x <= nx + 9; x++) {
                for (int z = za + 1; z <= zb - 1; z++) {
                    set(x, 5, z, x == nx + 4 ? "black_concrete" : "light_gray_concrete");
                }
            }
            set(nx + 9, 5, za, "black_concrete");
            set(nx + 9, 5, zb, "black_concrete");
            if (!tail) {
                for (int z = za + 1; z <= zb - 1; z++) {
                    set(rear + 1, 3, z, army.next());
                    set(rear + 1, 4, z, army.next());
                }
                return;
            }
            // belka ogonowa: gruba przy kadłubie, dalej cienka
            for (int x = rear + 1; x <= rear + 2; x++) {
                for (int z = za + 1; z <= zb - 1; z++) {
                    set(x, 3, z, army.next());
                    set(x, 4, z, army.next());
                }
            }
            for (int x = rear + 3; x <= rear + 8; x++) {
                set(x, 4, zb - 1, army.next());
            }
            fill(rear + 7, 1, zb - 1, rear + 7, 3, zb - 1, "iron_bars");
            // statecznik z szachownicą lotnictwa
            int f1 = rear + 9;
            int f2 = rear + 10;
            set(f1, 4, zb - 1, army.next());
            set(f2, 4, zb - 1, army.next());
            set(f1, 5, zb - 1, "red_concrete");
            set(f2, 5, zb - 1, "white_concrete");
            set(f1, 6, zb - 1, "white_concrete");
            set(f2, 6, zb - 1, "red_concrete");
            set(f1, 7, zb - 1, army.next());
            set(f2, 7, zb - 1, army.next());
            // śmigło ogonowe po południowej stronie statecznika
            set(f2, 6, zb, "iron_block");
            set(f2, 5, zb, "iron_bars");
            set(f2, 7, zb, "iron_bars");
            set(f2 + 1, 6, zb, "iron_bars");
            set(f1, 6, zb, "iron_bars");
        }
}
