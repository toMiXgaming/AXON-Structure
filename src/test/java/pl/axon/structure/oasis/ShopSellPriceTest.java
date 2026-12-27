package pl.axon.structure.oasis;

import static org.junit.jupiter.api.Assertions.assertEquals;

import org.junit.jupiter.api.Test;

import java.util.Map;

/** Cena skupu w sklepach: procent tylko dla naszych rzeczy – bez serwera. */
class ShopSellPriceTest {

    @Test
    void zwykleRzeczyMajaWlasnySkup() {
        assertEquals(10, ShopService.sellFor(Map.of("przedmiot", "oak_planks", "kupno", 60, "skup", 10), 50));
        assertEquals(0, ShopService.sellFor(Map.of("przedmiot", "torch", "kupno", 30, "skup", 0), 50));
        assertEquals(0, ShopService.sellFor(Map.of("przedmiot", "compass", "kupno", 120), 50));
    }

    @Test
    void naszeRzeczySkupujemyZaProcentWartosci() {
        assertEquals(150, ShopService.sellFor(Map.of("przedmiot", "axon:hqm", "kupno", 0, "wartosc", 300), 50));
        assertEquals(30, ShopService.sellFor(Map.of("przedmiot", "axon:tulacz_helm", "kupno", 60), 50));
        assertEquals(1500, ShopService.sellFor(Map.of("przedmiot", "ag:ak47", "kupno", 3000, "skup", 700), 50));
        assertEquals(50, ShopService.sellFor(Map.of("przedmiot", "diamond", "wartosc", 100), 50));
    }

    @Test
    void zeroProcentToStarySkup() {
        assertEquals(700, ShopService.sellFor(Map.of("przedmiot", "ag:ak47", "kupno", 3000, "skup", 700), 0));
    }

    @Test
    void zuzyteRzeczySkupujemyProporcjonalnie() {
        assertEquals(100, ShopService.wornPrice(100, 1, 1.0));
        assertEquals(50, ShopService.wornPrice(100, 1, 0.5));
        assertEquals(150, ShopService.wornPrice(100, 1, 1.5));   // dwie sztuki: nowa i w połowie
        assertEquals(32, ShopService.wornPrice(32, 16, 16.0));   // pakiety (np. amunicja)
        assertEquals(1, ShopService.wornPrice(100, 1, 0.0));
        assertEquals(0.25, Items.share(25, 100));
        assertEquals(1.0, Items.share(120, 100));
    }
}
