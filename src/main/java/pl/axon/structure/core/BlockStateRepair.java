package pl.axon.structure.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Naprawa stanów bloków z plików .axs, których gra nie przyjmuje: zła nazwa bloku (np. {@code smooth_stone_stairs},
 * których w grze nie ma) albo właściwość, której blok nie ma (np. {@code composter[facing=north]}).
 */
public final class BlockStateRepair {

    private static final Map<String, String> ALIASES = Map.of(
            "polished_andesite_wall", "andesite_wall",
            "polished_diorite_wall", "diorite_wall",
            "polished_granite_wall", "granite_wall",
            "smooth_stone_stairs", "stone_stairs");

    private BlockStateRepair() {
    }

    /**
     * Najbliższy stan, który {@code accepts} przyjmuje: najpierw zamiana nazwy z listy zamienników, potem
     * pominięcie właściwości, których blok nie ma. Null, gdy nie da się postawić nawet samego bloku.
     */
    public static String repair(String state, Predicate<String> accepts) {
        if (state == null) {
            return null;
        }
        String aliased = alias(state);
        String base = aliased != null ? aliased : state;
        if (accepts.test(base)) {
            return base;
        }
        return dropUnknownProperties(base, accepts);
    }

    /** Stan z zamienioną nazwą bloku albo null, gdy nie znamy zamiennika. Właściwości zostają. */
    public static String alias(String state) {
        int bracket = state.indexOf('[');
        String id = bracket < 0 ? state : state.substring(0, bracket);
        String props = bracket < 0 ? "" : state.substring(bracket);
        String ns = "";
        int colon = id.indexOf(':');
        if (colon >= 0) {
            ns = id.substring(0, colon + 1);
            id = id.substring(colon + 1);
        }
        String alias = ALIASES.get(id);
        return alias == null ? null : ns + alias + props;
    }

    /** Zostawia tylko właściwości, które {@code accepts} przyjmuje, dokładane po kolei. Null = blok nieznany. */
    public static String dropUnknownProperties(String state, Predicate<String> accepts) {
        int bracket = state.indexOf('[');
        String id = bracket < 0 ? state : state.substring(0, bracket);
        if (!accepts.test(id)) {
            return null;
        }
        if (bracket < 0) {
            return id;
        }
        int end = state.lastIndexOf(']');
        String inner = state.substring(bracket + 1, end > bracket ? end : state.length());
        List<String> kept = new ArrayList<>();
        for (String prop : inner.split(",")) {
            String p = prop.trim();
            if (p.isEmpty()) {
                continue;
            }
            kept.add(p);
            if (!accepts.test(id + "[" + String.join(",", kept) + "]")) {
                kept.remove(kept.size() - 1);
            }
        }
        return kept.isEmpty() ? id : id + "[" + String.join(",", kept) + "]";
    }
}
