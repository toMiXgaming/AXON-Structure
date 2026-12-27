package pl.axon.structure.loot;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.function.ObjIntConsumer;
import java.util.function.Predicate;

/** Dzieli HQM jednej struktury między jej pojemniki. */
final class HqmShare {

    private HqmShare() {
    }

    /**
     * Zeruje przydział wszystkim pojemnikom, a potem daje po sztuce losowym z tych, które mogą go przyjąć
     * (gdy sztuk jest więcej niż miejsc, idą w kółko).
     *
     * @return pojemniki, które mogły dostać HQM (do zapisania)
     */
    static <T> List<T> share(List<T> all, Predicate<T> free, ObjIntConsumer<T> set, int amount, Random random) {
        List<T> open = new ArrayList<>();
        for (T spot : all) {
            set.accept(spot, 0);
            if (free.test(spot)) {
                open.add(spot);
            }
        }
        Collections.shuffle(open, random);
        int[] pieces = new int[open.size()];
        for (int i = 0; i < amount && !open.isEmpty(); i++) {
            pieces[i % open.size()]++;
        }
        for (int i = 0; i < open.size(); i++) {
            set.accept(open.get(i), pieces[i]);
        }
        return open;
    }
}
