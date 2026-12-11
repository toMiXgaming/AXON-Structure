# AXON-Structure

Plugin na serwer **Paper 1.21.4** (Java 21) do stawiania struktur w stylu monumentów z Rusta: z plików, z odświeżanymi skrzyniami i z automatycznym generowaniem w świecie.

## Jak to działa

1. Plugin startuje **pusty** – nie ma w nim żadnej struktury.
2. Struktury to pliki `.axs`. Wrzucasz je do `plugins/AXON-Structure/struktury/` i wpisujesz `/struktury przeladuj`.
3. W pliku struktury są tylko **miejsca na skrzynie** z nazwą puli. Co się w nich pojawi, decyduje `config.yml`.
4. Postawione struktury (ręcznie i automatycznie) są zapisywane w `dane.yml`, a ich skrzynie co jakiś czas losowane od nowa.

## Komendy

| Komenda | Opis |
| --- | --- |
| `/struktury lista` | wczytane struktury |
| `/struktury wklej <nazwa>` | stawia strukturę przed tobą, na twojej wysokości, frontem do ciebie |
| `/struktury generuj <nazwa>` | stawia ją wokół ciebie na wysokości terenu (jak auto-generowanie) |
| `/struktury cofnij` | cofa twoje ostatnie postawienie (pamięta 5) |
| `/struktury odswiez` | od razu losuje skrzynie w najbliższej strukturze |
| `/struktury meble [wszystkie]` | stawia od nowa zniknięte modele mebli i pojemników w najbliższej (albo każdej wczytanej) strukturze, np. po `/killall all` z Essentials, które usuwa też modele i zostawia same bariery. Po `/killall`, `/remove`, `/butcher` i `/kill @e` plugin robi to sam we wszystkich wczytanych chunkach; komenda zostaje na wszelki wypadek. W strukturach z generatora chunków zamienia też meble, które zostały zwykłymi blokami (np. połowa łóżka w nogach) |
| `/struktury najblizsza` | pokazuje najbliższą postawioną strukturę |
| `/struktury usun [id]` | zapomina strukturę: zdejmuje ochronę i skrzynie, bloki zostają |
| `/struktury klasy` | klasy skrzyń i pule z szansami |
| `/struktury tiery` | tiery struktur: mnożnik ilości, ulepszenia skrzyń, dodatki i które struktury mają który tier |
| `/struktury pojemniki` | ile jest beczek przy drogach i pojemników-modeli w strukturach, ile rozbitych, ile czeka na odnowienie |
| `/struktury pojemnik <klasa>` | stawia pojemnik-model przed tobą (do sprawdzenia modelu i lootu, znika po restarcie); z konsoli `pojemnik <klasa> <świat> <x> <y> <z> [yaw]` |
| `/struktury zrzut [teraz]` | o której następny zrzut (`teraz`: zrzuca skrzynię z zaopatrzeniem od razu) |
| `/struktury straznicy [postaw]` | ilu strażników NPC stoi (`postaw`: stawia ich od razu we wczytanych strukturach) |
| `/struktury zycie` | żyły rudy w kopalni (ile czeka na odrośnięcie), zwierzęta, odgłosy i czy loot jest pusty |
| `/struktury przeladuj` | wczytuje config i pliki struktur od nowa |

Z konsoli: `wklej <nazwa> <świat> <x> <y> <z> [obrót 0-3]` i `generuj <nazwa> <świat> <x> <z> [obrót 0-3]`.
Alias: `/axs`. Uprawnienie: `axonstructure.use` (domyślnie OP).

Dla graczy: `/oaza` (co jest w oazie), `/oaza ranking` (strzelnica, jeśli jakaś struktura ma tarcze) i `/oaza gui` (okna oazy na pełnym ekranie albo jako skrzynia, patrz [GUI](#okna-oazy-na-pełnym-ekranie-gui)).

## Skrzynie

- **Klasa skrzyni** (`klasy:` w configu) – nazwa, blok (`skrzynia`, `beczka`, `ramka` albo `model`, patrz [pojemniki](#pojemniki-bez-bloku-beczki-i-skrzynie-modele)), opcjonalna dekoracja na wieku, opcjonalny `model` z paczki zasobów i lista lootu z ilościami i szansami.
- **Model z paczki** (`model: "axon:zrzut"`) – nad skrzynią staje niewidoczny wyświetlacz z modelem z paczki serwera (Axonguns-resourcespack), odrobinę większym od bloku, więc samego bloku nie widać, a kliknięcie dalej go otwiera. Klasa `zrzut` (pula `zrzut`, rzadko też na dachu stacji) to skrzynia zrzutu ze spadochronem. Bez paczki gracz widzi fioletowo-czarny sześcian.
- **Pula** (`pule:`) – dla danego miejsca losuje klasę według wag. Waga `brak` oznacza, że w tym miejscu nic się nie pojawi.
- **Odświeżanie** – co `odswiezanie.co-ile-minut` minut. Pełne skrzynie zostają (chyba że `zastepuj-pelne: true`), puste i zniszczone losowane są od nowa. Nie odświeża, gdy gracz stoi bliżej niż `blokada-gdy-gracz-blizej-niz`.
- **Pusty loot (opcjonalnie)** – domyślnie `loot.puste: false`, więc pojemniki dają loot od razu, także po wygenerowaniu configu od nowa. Przy `loot.puste: true` skrzynie i beczki stoją, ale są puste, skrzynia zrzutu spada pusta i znika po czasie, zabici strażnicy nic nie dają, a ramek z łupem nie ma. Po zmianie wystarczy `/struktury przeladuj`.

## Tiery struktur

Sekcja `tiery:` w `config.yml` mówi, jak bogaty jest loot w danej strukturze. Tier dostaje cała struktura (id pliku `.axs`, np. `galeria: 3`), osobno pojemniki przy drogach (`przy-drogach`), a struktura bez wpisu bierze `domyslny`. Tier `0` albo `wlaczone: false` = loot dokładnie jak w klasach i pulach.

Każdy poziom w `tiery.poziomy` ma:

- **`ilosc`** – mnożnik sztuk w stosach (1.3 = +30%). Ułamek dolosowuje sztukę, więc średnio wychodzi dokładnie ×`ilosc`. Pojedyncze przedmioty (korpusy, 1 HQM) i rzeczy niestackowalne się nie mnożą, a stos nie przekracza maksimum: tier daje więcej materiałów, ale nie podwaja rzadkości.
- **`ulepszenia`** – klasa wylosowana z puli → `{lepsza klasa: szansa %}`. Jedno losowanie na pojemnik, najwyżej jedno ulepszenie (suma szans ponad 100 jest skalowana). Ulepszona klasa ma swój loot, odnowienie, blokadę, kartę i ogłoszenie, więc np. `rzadka-skrzynia: {skrzynia-wojskowa: 30}` w tierze III daje tam prawdziwe skrzynie wojskowe z tabelą `skrzynia_wojskowa` z AxonItems. Ramka zmienia się tylko w ramkę, pojemnik-model tylko w model, skrzynia/beczka-blok w dowolną klasę poza ramką; złe wpisy są pomijane z ostrzeżeniem w logu.
- **`dodatki`** – dodatkowe pozycje lootu losowane w każdym pojemniku tej struktury, w tym samym formacie co loot klas (`przedmiot`, `ilosc`, `szansa`, `od-dnia`, `tabela:<id>`).

Tier działa na skrzynie i beczki (bloki i pojemniki-modele), ramki i zabitych strażników (u nich tylko `ilosc`, bez dodatków). Zrzuty zaopatrzenia mają własną tabelę i tieru nie mają. Tier liczy się przy każdym losowaniu, więc `/struktury przeladuj` zmienia loot od następnego odnowienia. Tier widać w `/struktury lista`, `/struktury najblizsza`, `/struktury pojemniki` i w ogłoszeniach klas (`{tier}`).

Domyślnie: **I** – gospodarstwo, osiedle, oilen, zajezdnia, ośrodek wczasowy i drogi (loot jak w klasach); **II** – kombinat, szpital, kopalnia, elektrownia, czarny rynek (×1,15, mała → lepsza skrzynia 20%, trybiki i notatki w dodatkach); **III** – galeria, jednostka i zakład karny (×1,3, skrzynie wojskowe z ulepszeń, HQM 3% od dnia 7, korpus karabinu 1% od dnia 10); oaza bez tieru.

**Statystyki lootu** (`statystyki.wlaczone`): plik `statystyki.yml` liczy dla każdego gracza, ile pojemników-modeli ograbił w strukturach każdego tieru (`pojemnik-t3`) i przy drogach (`pojemnik-droga`), ilu strażników zabił (`npc-t2`) i ile sztuk każdego przedmiotu z tego wylosował. Razem z czasem gry z `world/stats/<uuid>.json` (`minecraft:play_time`) daje prawdziwy loot na godzinę, żeby po wipe'ie skalibrować tabele i tiery. Skrzynie-bloki się nie liczą (losują się przy odświeżeniu, bez gracza).

Na serwerze ze starym `config.yml` sekcja `tiery:` dopisuje się sama przy starcie (jak każda brakująca sekcja główna) i od razu można ją edytować.

## Pojemniki bez bloku (beczki i skrzynie-modele)

Skrzynie i beczki z lootem stoją bez prawdziwego bloku: to model z paczki serwera (`axon:beczka`, `axon:skrzynia_drewniana`… z Axonguns-resourcespack, przód na południe) i niewidzialna encja Interaction, w którą się klika. Nie da się ich zabrać, wykorzystać w bazie ani nic w nich schować. Klasy są w `pojemniki.klasy` (`blok: model`) i zastępują klasy o tym samym id z `klasy:`, a pule z `pule:` dalej o nich decydują.

- **Beczka** (`model-rozbity` ustawiony): ma punkty życia (`hp` klasy, domyślnie `pojemniki.niszczenie.hp-domyslne`), a każde LPM zabiera tyle, ile daje przedmiot w ręce (`pojemniki.niszczenie`: rodzaj narzędzia × materiał, ręka, reszta przedmiotów, bonus za Ostrość/Wydajność). Niedoładowany zamach zadaje mniej, więc spam LPM nic nie daje. Gracz widzi procent i pasek na pasku akcji, a nad beczką przez kilka sekund wisi pasek HP. Przy zerze model zmienia się na rozbity, a PPM otwiera wirtualny ekwipunek z lootem wylosowanym w chwili rozbicia. Nic nie wypada na ziemię. Rozbita beczka znika, gdy jest pusta albo po `pojemniki.rozbita-znika-po-minutach`, i wraca w tym samym miejscu po `pojemniki.odnowienie-minut` od rozbicia.
- **Skrzynia** (bez `model-rozbity`): PPM otwiera ją od razu. Loot losuje się przy pierwszym otwarciu, więc nie da się go podejrzeć z daleka. Po opróżnieniu wraca po czasie odnowienia (klasa może mieć własne `odnowienie-minut` i `ogloszenie` na czacie, np. skrzynia wojskowa co 30 min).
- Nic się nie odnawia, gdy gracz stoi bliżej niż `pojemniki.blokada-gdy-gracz-blizej-niz`.
- **Przy drogach**: punkty podaje AxonMapGenerator (`setRoadsideContainers` w API), pojemnik staje na terenie i losuje się z puli `pojemniki.przy-drogach.pula` (domyślnie `droga`: niebieska, zardzewiała i czerwona beczka, rzadko skrzynka). Punkt nad wodą jest pomijany.
- **Loot z przedmiotami AxonCore**: `przedmiot: "axon:scrap"` tworzy plugin AxonItems (prawidłowy PDC i model). Bez AxonItems te pozycje są pomijane, a w logu jest jedno ostrzeżenie. Przy `loot.puste: true` pojemniki stoją i się rozbijają, ale są puste.
- Stan jest tylko w pamięci, encje nie zapisują się w świecie: stają przy wczytaniu chunka, a po restarcie wszystko losuje się od nowa. Stara skrzynia-blok w strukturze znika przy najbliższym odświeżeniu, gdy jest pusta, i w jej miejscu staje model.

## Dopasowanie do terenu

Przy każdym stawianiu plugin:

- dosypuje grunt pod strukturą aż do litej ziemi (bez dziur i jaskiń pod podłogą),
- wycina drzewa i pagórki nad nią,
- wygładza pas terenu wokół (`wygladzanie-krawedzi`) – teren łagodnie przechodzi do poziomu struktury, materiałem z okolicy (trawa, piasek, …).

Auto-generowanie stawia strukturę tylko tam, gdzie pod nią jest mało wody (`maks-woda-procent`) i teren jest w miarę równy (`maks-roznica-wysokosci`), w odstępie co najmniej `min-odleglosc-miedzy` bloków od innych struktur i `min-odleglosc-od-spawnu` od spawnu.

## Ochrona i działki AxonPlot

- Gracze nie mogą niszczyć ani budować w obrębie struktury (obrys + `ochrona.margines`, cała wysokość świata). Nie działają też wybuchy, ogień, tłoki ani wylewanie wody i lawy. Wolno otwierać skrzynie, drzwi i przyciski oraz zabierać łup z ramek. Uprawnienie `axonstructure.bypass` (domyślnie OP) pomija ochronę.
- PvP działa: region WorldGuard `struktura_<id>` ma flagę `pvp: allow` (flagi ustawisz w `ochrona.flagi-worldguard`).
- Struktura nie stanie bliżej niż `ochrona.odstep-od-dzialek` kratek od działki (regiony `dzialka_*`), licząc działkę w jej największym rozmiarze (`ochrona.promien-dzialki`). Dotyczy auto-generowania i komend.
- W drugą stronę pilnuje AxonPlot: nie da się założyć działki bliżej niż `placement.structure-buffer-blocks` od regionu `struktura_*`.
- Odstęp od działek wymaga WorldGuarda. Bez niego ochrona przed niszczeniem dalej działa.

## Modele z paczki zasobów

Plugin stawia modele z paczki serwera (Axonguns-resourcespack) jako niewidzialne wyświetlacze przedmiotów. Kolizję dają bloki bariery, model tylko rysuje. Bez paczki gracz widzi fioletowo-czarne sześciany.

- **Sekcja `modele:` w pliku `.axs`** – `x y z model skala obrót`, gdzie `x y z` to środek modelu w kratkach struktury (mogą być ułamki). Tak stoi wrak śmigłowca Mi-8 w jednostce wojskowej (`axon:wrak_mi8`, w środku skrzynia `wrak`).
- **Meble** (`meble:` w configu) – łóżka i bloki z `meble.bloki` (biblioteczka, kocioł, stół rzemieślniczy, piec, wędzarnia, obserwator...) zamieniają się na barierę, a na nich staje model z paczki: metalowe łóżko, regał, szafa kartotekowa, umywalka, stół warsztatowy, piecyk, kuchenka, radiostacja, biurko z komputerem, kroplówka, kosz na śmieci, szlifierka. Drzwi z `meble.drzwi` zostają prawdziwymi drzwiami, a model (stare drewniane albo stalowe drzwi) przestawia się przy każdym otwarciu i zamknięciu. Model obraca się jak blok. Piec i stół rzemieślniczy przestają wtedy działać. Nowe meble (krzesło, stół, szafa, ławka, kartony, worki, skrzynka warzyw, regał z zabawkami, automat do gier, opony, kaloryfer, pralka, kanapa, garnek, maszyna, gruz) stoją na szkliwionej terakocie; ich modele są w paczce Axonguns-resourcespack (`zrodla/gen_meble_struktury.py`, opony jako `axon:sterta_opon`). Do nowych struktur (sklepy, stacja, fastfood, osiedle, zajezdnia, elektrownia, galeria) są jeszcze: kasa fiskalna (skrzynia Kresu), lada sklepowa (lampion z dyni), kibel (rama portalu Kresu), regał sklepowy (gniazdo pszczół), lodówka na napoje (skalibrowany czujnik sculk), dystrybutor paliwa (zniszczone kowadło), rozdzielnia (lepki tłok), frytkownica (skarbiec), kanistry (kotwica odrodzenia) i wózek sklepowy (magnetyt). Lodówka i dystrybutor mają dwie kratki wysokości, więc nad nimi w strukturze stoi bariera. Przód modelu patrzy w stronę `facing` bloku. `meble.bez-zamiany` to struktury, w których meble zostają zwykłe (domyślnie oaza).
- `/struktury cofnij` usuwa też modele; `/struktury usun` je zostawia, tak jak bloki.

## Format pliku `.axs`

Tekstowy: nagłówek (`id`, `nazwa`, `opis`, `rozmiar`, opcjonalnie `grunt`), paleta bloków, warstwy (`y z: indeks*ile ...`), a na końcu sekcje `skrzynie:` i `ramki:` (`x y z kierunek pula`), `napisy:` oraz opcjonalnie `modele:` i `stanowiska:` (`x y z kierunek typ`). Szczegóły w `StructureFile.java`, a ściąga do robienia nowych plików, z podglądem PNG i sprawdzaniem bez serwera, w [docs/axs-format.md](docs/axs-format.md).

`grunt: N` oznacza, że warstwa `N` leży na poziomie terenu, a warstwy `0 .. N-1` to podziemie wklejane pod powierzchnię (bez tego pola grunt to warstwa 0, jak dotąd). Wysokość podawana w `/struktury wklej` i wyliczana przy auto-generowaniu to zawsze poziom gruntu.

Strefa bezpieczna (oaza) to `strefa: bezpieczna` albo `bezpieczna: tak`; stare `strefa: bezpieczna` działa jak `strefa: srodek` + `bezpieczna: tak`.

Opcjonalne pola dla AxonMapGenerator (brak pola = wartość domyślna, stare pliki działają bez zmian):

| Pole | Wartości | Domyślnie |
| --- | --- | --- |
| `wjazdy` | `x z kierunek; x z kierunek` (kierunek `north/south/east/west`, punkty na krawędzi) | brak |
| `rozmiar-klasa` | `duza`, `srednia`, `mala` | liczona z wymiarów: dłuższy bok ≥ 100 duża, ≥ 50 średnia |
| `mapa` | `tak`, `nie` | `tak` |
| `strefa` | `rownina`, `przy-gorach`, `las`, `ustronnie`, `srodek`, `plaza`, `dowolna` (lista po przecinku) | `dowolna` |
| `klimat` | `snieg`, `umiarkowany`, `suchy` (lista po przecinku) | wszystkie |
| `bezpieczna` | `tak`, `nie` | `nie` |

Błędna wartość przerywa wczytywanie pliku i pokazuje w logu nazwę pola. Zapis zachowuje pola i nieznane klucze nagłówka.

Struktury z kodu (`src/generator`) ustawiają pola przez `Blueprint.traits()`. Stacja Oilen ma `wjazdy: 8 0 north; 37 0 north` (wjazd i wyjazd z drogi biegnącej wzdłuż frontu). Galeria (`galeria`) ma `strefa: rownina` i dwa wjazdy: `69 0 north` (wjazd z drogi na parking od frontu) i `139 116 east` (droga serwisowa do ramp rozładunkowych).

### Preferencje monumentów dla AxonMapGenerator

Pliki tych struktur nie są w tym repo. Dopisz linie do nagłówka każdego pliku `.axs` (po linii `rozmiar:`):

```
oaza:         strefa: srodek     bezpieczna: tak
kopalnia:     strefa: przy-gorach
gospodarstwo: strefa: rownina
czarny-rynek: strefa: ustronnie
```

`elektrownia` jest w kodzie (`src/generator`) i ma już w nagłówku `strefa: rownina` oraz wjazd z drogi (`wjazdy: 8 0 north`, środek bramy od frontu). `jednostka`, `szpital` i `kombinat` nie mają preferencji, więc zostają z domyślnymi wartościami.

Struktury opisane w kodzie (`src/generator`):

| Plik | Struktura | Pule skrzyń |
| --- | --- | --- |
| `oilen.axs` | Opuszczona stacja paliw Oilen, 52 × 50 (`grunt: 1`): wiata z napisem OILEN i czterema dystrybutorami, pylon z cenami, pawilon (sala sprzedaży, biuro, toalety, magazyn), myjnia z wrakiem Poloneza, tylny plac z naziemnym zbiornikiem paliwa, zbiornikiem gazu, budką telefoniczną i blaszakiem mechanika, wjazdy `8 0 north` i `42 0 north` | `paliwo`, `plac`, `lada`, `sklep`, `lodowki`, `toalety`, `zaplecze`, `magazyn-regal`, `magazyn`, `dach` |
| `gospodarstwo.axs` | Gospodarstwo PGR „Agro-Pol”, 56 × 62 (`grunt: 3`), zabudowa w podkowę wokół podwórka ze studnią: stodoła z klepiskiem, warsztatem, Ursusem i strychem na siano, dom gospodarza z kuchnią, piecem kaflowym, piwnicą, piętrem i balkonem, kurnik z wybiegiem, chlewik z kojcami, grządki z rowem, szopa na węgiel i drewno, dwa silosy, Żuk na podwórzu, wjazd `28 0 north` | `parter`, `pietro`, `piwnica`, `lodowki`, `klepisko`, `strych`, `zaplecze`, `magazyn`, `plac`, `dach` |
| `kombinat.axs` | Kombinat Rolny Przyszłość, 90 × 80 (`grunt: 3`): obora ze strychem na siano pod dwuspadowym dachem (część zawalona), chlewnia z kojcami i paszarnia z piętrem, baza maszynowa z kanałem pod ciągnikiem, warsztatem (stanowisko kabla powsinogi) i pomostem, magazyn nawozów, wieża elewatora z komorami zbożowymi, suszarnia z kominem, trzy silosy. Brygadzista, traktorzysta, powsinoga. | `plac`, `paliwo`, `parter`, `klepisko`, `strych`, `magazyn`, `zaplecze`, `magazyn-nawozow`, `suwnica`, `wieza`, `elewator` |
| `kopalnia.axs` | Zamknięta kopalnia węgla Jedność, 82 × 74 (z podziemiem, `grunt: 12`): wieża szybowa z kołami linowymi i klatką schodową na pokład, nadszybie, maszynownia z bębnem i pulpitem, sortownia z galerią taśmociągu, cechownia (lampownia, łaźnia łańcuszkowa, biuro sztygara), hałda ze sztolnią; podszybie z chodnikami w obudowie, składem MW za kratą, magazynem i zalaną komorą pomp, zejścia szybem i szybikiem wentylacyjnym | `plac`, `paliwo`, `parter`, `zaplecze`, `toalety`, `lada`, `magazyn`, `strych`, `sztolnia`, `podszybie`, `podszybie-sklad`, `maszynownia`, `wieza-szybowa` |
| `elektrownia.axs` | Elektrownia Rybnica, 84 × 80 (kanał kablowy, `grunt: 4`): komin na 95 kratek z drabinami i balkonami, kotłownia z dwoma kotłami i pomostami na y 9 i 18, hala maszyn z turbozespołami, suwnicą i nastawnią na antresoli, rozdzielnia z polem transformatorów, chłodnia kominowa z rusztowaniem, skład węgla z krytą galerią taśmociągu na pomost kotłowni. Elektryk ×2, palacz, meliniarz. | `plac`, `parter`, `lada`, `lodowki`, `pietro`, `toalety`, `zaplecze`, `maszynownia`, `suwnica`, `dach`, `komin`, `magazyn`, `paliwo` |
| `jednostka.axs` | Opuszczona jednostka wojskowa JW 2137, 150 × 130 (dwupoziomowy schron, `grunt: 21`) | `plac`, `paliwo`, `parter`, `lada`, `klepisko`, `strych`, `wieza`, `izba-chorych`, `sztab`, `wieze-wartownicze`, `wrak`, `dzwig`, `schron-1`, `magazyn-broni`, `zbrojownia`, `komin`, `wieza-lotow`, `skarbiec` |
| `zaklad-karny.axs` | Zakład Karny w Szarej Woli po buncie, 130 × 130, sześciokąt za podwójnym murem (karcer i tunel ucieczki, `grunt: 6`) | `parter`, `zaplecze`, `toalety`, `wieze-wartownicze`, `sztab`, `wieza-lotow`, `skarbiec`, `dyrekcja`, `zbrojownia`, `magazyn-broni`, `izba-chorych`, `lada`, `lodowki`, `klepisko`, `plac`, `piwnica` |
| `szpital.axs` | Opuszczony Szpital Powiatowy Pod Lipami (piwnice, `grunt: 9`) | `plac`, `parter`, `lada`, `izba-chorych`, `apteka`, `blok-operacyjny`, `dyrekcja`, `kostnica`, `ladowisko` |
| `zajezdnia.axs` | Opuszczona zajezdnia kolejowa, 56 × 72 (`grunt: 3`): lokomotywownia na dwa tory z kanałami i suwnicą, dwie lokomotywy z paczki, przybudówka ze skupem złomu, socjalnym i dyspozytornią, nastawnia, cysterna z pomostem, trzy wagony (modele `wrak_wagon_towarowy` ×2 i `wrak_wagon_osobowy`) na torach za halą, złomowisko z blaszakiem, wjazd z drogi `46 0 north` | `lokomotywownia`, `kabina`, `warsztat-kolejowy`, `dyspozytornia`, `nastawnia`, `wagon`, `paliwo`, `plac`, `lodowki`, `zaplecze`, `toalety`, `zrzut` |
| `osrodek.axs` | Opuszczony ośrodek wczasowy FWP nad jeziorem, 130 × 104 (`grunt: 4`): trzypiętrowy dom wczasowy (recepcja ze sklepem kierownika, stołówka, kuchnia, 16 pokoi, łazienka, dach z drabiną), 8 domków kempingowych, kawiarnia z tarasem, plaża z wieżą ratownika i przebieralniami, przystań z pomostem, muszla koncertowa z parkietem, zalew z zaporą, boisko, plac zabaw, parking z Autosanem, Nysą, Polonezem i Maluchem, wjazd z drogi `63 0 north` | `recepcja`, `stolowka`, `pokoj`, `domek`, `przystan`, `ratownik`, `plaza`, `muszla`, `zapora`, `lada`, `lodowki`, `zaplecze`, `toalety`, `dach`, `plac`, `paliwo`, `smietnik`, `zrzut` |

Na stacji Oilen skrzynie z puli `dach` leżą na dachach: na wiatę wchodzi się drabiną przy tylnym filarze, na pawilon drabiną na tylnej ścianie, na myjnię drabiną na zachodniej ścianie, a na zbiornik paliwa drabinką od przejścia. W ladzie kasy jest punkt `punkt-sklep-stacja`, a w automacie z napojami `punkt-sklep-automat-napoje` (stanowiska GUI). Kasa, lada, dystrybutory, lodówki, kible, regały sklepowe (trzy regały 3 × 2), rozdzielnie, kanistry, wózki i frytkownica to meble z paczki (bloki `ender_chest`, `jack_o_lantern`, `damaged_anvil`, `calibrated_sculk_sensor`, `end_portal_frame`, `bee_nest`, `sticky_piston`, `respawn_anchor`, `lodestone`, `vault` w `meble.bloki`). Mechanik pracuje na tylnym placu przy zbiorniku i śpi w blaszaku, kierowca siedzi w biurze na zapleczu.

W gospodarstwie skrzynie z puli `strych` leżą na strychu stodoły (drabina przy klepisku, najwyższa na stercie siana, na którą wskakuje się po niższych balotach), `dach` na szczycie silosu (drabina od strony szopy), a `piwnica` w piwnicy domu (drabina w sieni). Na punktach zwierząt stoją kury (kurnik i wybieg), świnie (kojce chlewika), pies przy budzie i kot w kuchni. Gospodarz pracuje w kuchni i śpi w pokoju na parterze, parobek ma warsztat i łóżko w stodole.

W kombinacie: piętro paszarni – przyczepa, bela, poprzeczka silosu paszowego, daszek, okno; pomost suwnicy w hali – podniesiona wywrotka, dach kabiny ciągnika, regał; wieża elewatora – drabina na półpiętro, drzwi serwisowe na zewnętrzny pomost, drabina na ścianie i z powrotem do środka; wieża ciśnień – długa drabina bez klatki. Z kanału w hali i ze zbiornika na gnojowicę wychodzi się tylko po drabince.

W kopalni: wieża szybowa – zygzakowate schody, w trzecim biegu brakuje stopnia, więc z ostatniego skacze się na belkę kratownicy i z niej na wyższy podest; pulpit maszynisty – kratownica przy bębnie, bęben, belka suwnicy, pomost; najwyższe piętro sortowni – rampa i wąski taśmociąg z zewnątrz (schody w środku zawalone). Pod nadszybiem jest podszybie 12 bloków pod ziemią: schodzi się drabiną w szybie albo przez dziurę w kracie na dach klatki, a wychodzi tylko drabiną. Skład materiałów wybuchowych za kratą ma jedną dziurę.

W jednostce: strych garaży – zderzak Stara (albo palety przy wiacie i dach wiaty), maska, kabina, plandeka, kadłub BTR-a, wyrwana krata wentylacyjna; kosz dźwigu – palety, dach wiaty, kabina dźwigu, wysięgnik nad placem; komin kotłowni – drabina w kotłowni na dach, rura ciepłownicza, pomost w połowie komina i klamry na szczyt (dolne klamry urwane); magazyn sprzętu – stopnie z palet na regał, przeskok nad przewróconą sekcją, kładka na drugi rząd; wieża desantowa – stopień, ścianka, równoważnia nad rowem z wodą, słupki coraz wyżej; wieża kontroli lotów – schody do połowy, balkon, drabina na zewnątrz do kabiny; wieża wartownicza NW – tylko skokiem z dachu koszar A, SE – z wału ziemnego (w obu drabinach brakuje szczebli); kancelaria tajna w sztabie – tylko przez zawalony strop archiwum. Magazyn uzbrojenia ma jedną wyrwę w siatce, trzeci bunkier wejście przez dach. Schron pod lądowiskiem: grzybek i śluza na poziom 1 (9 bloków pod ziemią), drugie wejście drabiną z szybu w hangarze; poziom 2 (19 bloków) przez klatkę z urwanym biegiem; skarbiec tylko szybem wentylacyjnym z maszynowni (drzwi od korytarza zamknięte); szyb awaryjny z zalanego tunelu wyprowadza do lasu, ale wejść nim się nie da. Nowa klasa `skrzynia-broni` ma tylko zwykłe przedmioty (łuki, kusze, strzały, miecz, tarcza, proch, race).

W szpitalu: 4 piętro (dyrekcja) – schody kończą się na 3 piętrze, dalej szybem windy: z 3 piętra na dach utkniętej kabiny i drabiną serwisową do wyważonych drzwi, albo włazem z dachu; dach z lądowiskiem – właz z 4 piętra albo rusztowanie przy zachodnim szczycie (pomosty co 4 bloki, drabiny na zmianę, dziury w deskach); apteka – kosz na śmieci, kabina i skrzynia przewróconej karetki, daszek wejścia do pawilonu, sześć klimatyzatorów na ścianie, dach pawilonu, kanał wentylacyjny z drabinką; blok operacyjny – tylko łącznikiem z 1 piętra (schody pawilonu zasypane), z sali przy wschodniej ścianie można wyskoczyć oknem. Z daszku podjazdu karetek wchodzi się na dach izby przyjęć i oknami do sal 1 piętra. Piwnice mają dwa wejścia (schody w klatce zachodniej i zjazd dla karawanów do kostnicy) i tunel do kotłowni z zalanym odcinkiem.

W zajezdni: ceglana lokomotywownia na dwa tory z kanałami (pod lokomotywą w hali da się przejść kanałem), suwnica z mostem na y 8 i drabiną przy ścianie zachodniej, zawalony kawałek dachu; przybudówka z warsztatem i skupem złomu `punkt-sklep-zajezdnia`, socjalnym i dyspozytornią na piętrze (schody); nastawnia z rzędem dźwigni na piętrze; cysterna z drabiną i pomostem; za halą tory do z 68, od połowy rozkradzione, z kozłami oporowymi, trzy wagony jako modele z paczki i złomowisko z blaszakiem Wieśka. Lokomotywy to model `axon:lokomotywa`, do kabiny wchodzi się z barierowego stopnia obok ramy.

W ośrodku: zamknięty zalew (x 20-109, z około 74-98) cały w granicach działki, od wschodu betonowa zapora z przejściem koroną, niecką przelewu i budką obsługi (pula `zapora`), plaża z piasku od z 60 do brzegu, płot dookoła całego ośrodka. Dom wczasowy ma schody w holu recepcji (parter → 1. piętro wzdłuż ściany południowej, 1. → 2. piętro z powrotem), korytarz z pokojami po obu stronach i drabinę na dach w rogu holu. Kierownik stoi za ladą recepcji (`punkt-sklep-osrodek`), ratownik na wieży, ocalali w stołówce i w wypożyczalni, powsinoga na scenie muszli, śpiący w domku nr 7. Zrzut spada na parkiet przed muszlą.

**Zrzuty zaopatrzenia** (`zrzuty:` w configu): 2 razy dziennie o losowej porze między 12:00 a 22:00 (czas polski; raz w każdej połowie okna), gdy online są co najmniej 2 osoby, nad lądowiskiem jednostki albo dachem szpitala powoli (45 s z 60 bloków) spada na spadochronie skrzynia z pulą `zrzut` (rzadka skrzynia albo skrzynia broni). Komunikat nie zdradza miejsca (wie to radiostacja w oazie, za opłatą), ale zrzut widać z daleka: spadająca skrzynia i spadochron świecą na czerwono i ciągną smugę czerwonego dymu, lądowanie to czerwony fajerwerk i huk słyszany w promieniu 300 bloków (z kierunku zrzutu), a nad leżącą skrzynią stoi wysoki czerwony słup dymu (widoczny do ~500 bloków) i co 5 s wybucha flara (`dym-sygnalowy`, `flara-co-sekund`, `swiecenie`). Nieopróżniona skrzynia znika po 15 minutach. Miejsca zrzutów to punkty z pulą `zrzut` w plikach `.axs`; zwykłe odświeżanie skrzyń je pomija.

**Strażnicy NPC** (`straznicy:` w configu, wymagają pluginów [Citizens](https://ci.citizensnpcs.co/job/Citizens2/) i [Sentinel](https://ci.citizensnpcs.co/job/Sentinel/)): w jednostce 4 żołnierzy (plac apelowy, lądowisko), w szpitalu 3 szabrowników (dach, hol, piwnica), na stacji Oilen 3 szabrowników (dach pawilonu, dach myjni, tylny plac), w elektrowni 7 szabrowników (portiernia, stołówka, rozdzielnia, hala maszyn, kotłownia, chłodnia, skład węgla). Każdy zestaw ma skin (z mineskin.org albo nick gracza), broń (`ag:<id>` z AxonGuns albo zwykły przedmiot), zbroję, życie, zasięg, celność i klasę skrzyni, z której losuje się loot po zabiciu. Strażnicy pojawiają się, gdy gracz podejdzie do struktury, znikają, gdy w okolicy nikogo nie ma, a zabici wracają po 10 minutach. Bez Citizens i Sentinela miejsca zostają puste.

**Oaza Świt** (`oaza.axs`, sekcja `oaza:` w configu): okrągła, zadbana osada za palisadą (150 × 140 bloków): cztery wieże, dwie bramy z pomostami, targ ze studnią w środku, kiosk handlarza, depozyt, Bar Pod Kanistrem z piwniczką, świetlica ze sceną i automatami, radiostacja z masztem, lazaret, warsztat, noclegownia, ogrody, szklarnia, zagrody, kaplica i lądowisko. Plik ma `bezpieczna: tak` (dawniej `strefa: bezpieczna`, nadal czytane), więc oaza nie pojawia się sama (stawia ją admin: `/struktury generuj oaza`), w jej obrysie gracze nie ranią się nawzajem (też region WorldGuard z `pvp: deny`), a strażnicy z zestawu `ochroniarz` strzelają tylko do potworów i są nietykalni. Stanowiska to punkty `punkt-*` w pliku: 8 lad wymiany (pierwszy gracz klika ladę, drugi tę samą; okno wymiany z potwierdzeniem obu stron i odliczaniem, każda zmiana kasuje potwierdzenia), sklep (lada albo handlarz NPC; ceny w Vaulcie), prywatny depozyt, tablica zleceń (przynieś towar za zapłatę), automaty, radiostacja (gdzie i kiedy spadnie zrzut). Strzelnica z rankingiem (`punkt-tarcza`, `/oaza ranking`) działa dalej w pluginie, ale nowa oaza jej nie ma: w jej miejscu stoi świetlica ze sceną. Płatności idą przez Vault; bez niego płatne stanowiska grzecznie odmawiają.

**Życie w oazie i chodzący strażnicy**: wszyscy NPC poza handlarzem i paserem chodzą po okolicy swojego miejsca (`chodzi`, `promien-chodzenia` w zestawie; Citizens „wander” ograniczony do kwadratu wokół punktu). W oazie są też osadnicy: `osadnik` (4, przy grządkach i w szklarni) podchodzi do dojrzałych roślin, zbiera je i sadzi od nowa (`uprawia: true`, sam wygląd, nic nie wypada), `ocalaly` (5) kręci się przy kuchni polowej, ognisku i po korytarzach noclegowni, a `spiacy` (3) leży w łóżkach w pokojach noclegowni (`spi: true`, kładzie się w najbliższym łóżku). Wszyscy są nietykalni i nie walczą. Stary `config.yml` dostaje te zestawy sam przy starcie.

**Kryjówka czarnego rynku** (`czarny-rynek.axs`, sekcja `czarny-rynek:` w configu): mała struktura 27 × 27 bloków, zrujnowana chałupa na zarośniętym podwórku z murkami do osłony, a pod nią piwnica pasera z dwoma wyjściami drabiną. Stawia się sama jak inne struktury i PvP w niej działa. W piwnicy stoi paser (zestaw `paser`, punkt `punkt-czarny-rynek`, nietykalny), a przed nim beczka-lada (`punkt-czarny-rynek-lada`). Klik w jedno albo drugie otwiera towar: co `odswiezanie-godzin` paser losuje `ile` drogich ofert z `lista`, każda z opcjonalnym limitem `sztuk` na okres dla całego serwera. Tylko kupno, przez Vault; losowanie jest zapisane w `oaza.yml`, więc restart go nie zmienia. W składziku są skrzynie z puli `czarny-rynek`.

**Osiedle Słoneczne** (`osiedle.axs`): średnia struktura 96 × 84 bloków, grunt 6 (piwnica). Dwa czteropiętrowe bloki z wielkiej płyty z dwiema klatkami (blok 3 od ulicy, blok 4 od południa) i pięciopiętrowy punktowiec z anteną (blok 5) stoją wokół podwórka z piaskownicą, huśtawką, zjeżdżalnią, trzepakiem, ławkami i altaną śmietnikową. Od ulicy parking z wrakami (modele Fiata 126p, Poloneza, Nysy i Żuka), od zachodu uliczka z sześcioma blaszanymi garażami (w jednym maluch, w drugim WSK, w trzecim warsztat). Na każdym piętrze segmentu są dwa mieszkania (przedpokój, pokój z wersalką i balkonem, kuchnia, łazienka), a klatka ma biegi na przemian i kładkę środkiem; z ostatniego piętra drabina na dach. Pod blokiem 3 piwnica z komórkami lokatorskimi i kanciapą dozorcy (zejście z parteru pierwszej klatki), na parterze drugiej klatki sklep SAM z wejściem od ulicy. Wschodni koniec bloku 4 jest zawalony: w drugiej klatce nie ma biegu na 2 piętro, więc na 2 i 3 piętro tej klatki wchodzi się po gruzowisku od podwórka (albo dachem), i tam leżą lepsze skrzynie (`pietro`). Pule: `mieszkanie`, `garaz`, `piwnica`, `smietnik` oraz istniejące `plac`, `paliwo`, `sklep`, `lada`, `zaplecze`, `lodowki`, `pietro`, `dach`. NPC z AxonNPC2: dozorca (kanciapa w piwnicy, nocna zmiana z latarnią) i emeryt (mieszkanie na parterze bloku 4, w dzień ławki na podwórku). Wjazdy z drogi: od ulicy na parking (`22 0 north`) i uliczka do garaży od zachodu (`0 75 west`).

Wszystkie struktury mają rozpoznawalne wyposażenie (prawdziwe łóżka, krzesła ze schodków, stoliki, biurka z lampkami, kuchenki, umywalki, toalety, regały, szafy – wspólna klasa `Furniture`), dzikie obozowiska, szkielety, graffiti na tabliczkach i zapalone lampy w ciemnych wnętrzach i pod ziemią. Przy eksporcie klasa `Weathering` postarza każdą strukturę: część cegieł i bruku staje się omszała lub popękana, przy ścianach rośnie mech, na ścianach porosty. Słabszych skrzynek po pokojach jest ok. 1,5 raza więcej niż wcześniej (stacja Oilen 39, gospodarstwo 40, kombinat 51, kopalnia 38, jednostka 134, szpital 79).

Zapisuje je do plików:

```bash
./gradlew generujStruktury   # -> build/struktury/*.axs
```


### Recyklery (`stanowiska:`)

Sekcja `stanowiska:` stawia w strukturze publiczne stanowisko AxonItems, np. `38 2 34 south recykler`. Blok bazowy (stół kowalski pod Recyklerem) leży w warstwach, a AXON-Structure przy wklejaniu, generowaniu i rejestracji przez API woła `registerPublicStation` z AxonItems. AxonItems zapisuje stanowisko w bazie i stawia model przodem w stronę `kierunek`, obrócony razem ze strukturą. Przywracanie modeli po `/killall` rejestruje je ponownie, bez duplikatów. Bez AxonItems sekcja jest pomijana (zostaje sam stół kowalski).

Recyklery dokłada generator (`src/generator/.../Recyclers.java`) w 7 strukturach: Oilen, Galeria, Zajezdnia, Oaza, Czarny rynek, Kombinat i JW 2137. Starsza wersja AXON-Structure nie wczyta pliku z tą sekcją, więc pliki i plugin trzeba wgrać razem.

## Okna oazy na pełnym ekranie (GUI)

Sklep, automaty, wymiana, paser czarnego rynku i tablica zleceń otwierają się jako pełnoekranowy ekran w stylu Rusta (sekcja `gui:` w configu, pakiet `pl.axon.structure.gui`). To ten sam silnik co w AxonMap: gracz siada na niewidzialnym stojaku, przed kamerą stają niby-ramki z 15 mapami (5 × 3, 640 × 384 piksele) widoczne tylko dla niego, a shadery `rendertype_text` i `position_tex_color` z paczki zasobów serwera rozpoznają znacznik w pierwszym wierszu map, rozciągają je na cały ekran i chowają HUD (po czasie gry, który dostaje tylko ten gracz). Kursor to obrót głowy (mysz), LPM i PPM klikają, scroll przewija listy, Shift zamyka; w pierwszej osobie nie widać ręki ani hotbara.

- **Sklep i paser** – lista towarów z ilością, ceną (i skupem albo stanem u pasera), przyciskiem *Kup*, szczegółami wybranego towaru (opis, zaklęcia, ile masz) i saldem z Vaulta na pasku tytułu; w sklepie *Kup / Sprzedaj ×1 i ×4* jak LPM, PPM i shift w skrzyni.
- **Automat** – trzy bębny z rysowanymi symbolami, animacja kręcenia, stawka, saldo, wynik i tabela wypłat; *Zagraj* gra jeszcze raz.
- **Wymiana** – własny ekwipunek jako lista (LPM kładzie na ladę cały stos, PPM jedną sztukę), własna oferta (klik zabiera), oferta drugiego gracza z opisem w dymku, zatwierdzenie i odliczanie. Każdy ruch idzie przez te same metody `TradeService` co kliknięcia w skrzyni, więc zmiana dalej kasuje oba zatwierdzenia; drugi gracz może mieć skrzynię.
- **Tablica zleceń** – co przynieść, nagroda, ile już masz i przycisk *Oddaj*. Depozyt zostaje skrzynią (przekłada się w nim przedmioty).

Zasady, ceny i loot się nie zmieniają: oba widoki wołają te same metody kupna, gry i wymiany.

**Tryb awaryjny – okno skrzyni**, jak dotąd, gdy: na serwerze nie ma pluginu [PacketEvents](https://modrinth.com/plugin/packetevents) (opcjonalny, `softdepend`; klasy z nim wczytują się tylko, gdy jest), `gui.shader: false`, gracz nie wczytał paczki zasobów (`PlayerResourcePackStatusEvent` = `SUCCESSFULLY_LOADED`; `gui.wymagaj-paczki: false` to pomija), gracz wybrał skrzynię komendą `/oaza gui` (przełącznik zapisany w `gui.yml`) albo nie da się go teraz posadzić (pojazd, skok, kucanie). Na każdym ekranie przycisk **Tryb skrzyni** otwiera to samo okno jako skrzynię (wymiana i kręcący się automat trwają dalej). Ekran zamyka się sam przy obrażeniach, śmierci, teleporcie, zmianie świata, wyjściu z serwera i wyłączeniu pluginu – gracz zawsze wstaje i odzyskuje HUD. Gracze, którzy byli online przed `/reload`, dostają skrzynię aż do ponownego wejścia (serwer nie wie, czy mają paczkę).

## Sklepy i automaty w zwykłych strukturach

Te same ekrany GUI działają poza oazą (sekcja `stanowiska:` w configu). W pliku dowolnej struktury:

- `punkt-sklep-<nazwa>` – sklep z `stanowiska.sklepy.<nazwa>` (format jak `oaza.sklep`). W configu są gotowe: `stacja` (kasa Oilen), `automat-napoje`, `kiosk`, `fastfood`, `galeria` (sport i turystyka) `zajezdnia` (skup złomu) i `osrodek` (recepcja i bufet).
- `punkt-automat` – jednoręki bandyta z `oaza.automaty`.
- `punkt-radio` – namiar na zrzut za `oaza.radio.cena`.

Punkt kładzie się w bloku lady albo maszyny (jak `counterMarker` w generatorze oazy); klika się ten blok albo sąsiedni. PvP tam działa, a obrażenia zamykają ekran. `stanowiska.wlaczone: false` wyłącza wszystkie stanowiska poza oazą.

## Kopalnia, zwierzęta i odgłosy

**Żyły rudy** (`kopalnia:` w configu): punkty `punkt-ruda` w pliku struktury leżą na blokach rudy (blok zostaje przy wklejaniu). Tylko te bloki gracze mogą kopać mimo ochrony struktury:

- z rudy miedzi wypada **Surowa Siarka** identyczna z tą z głazów AxonOre (żółty barwnik, ta sama nazwa, `custom-model-data` 10001, bez opisu), więc łączy się z nią w stos i AxonPlot przyjmuje ją do rdzenia i ogniw; z innych rud zwykły drop (fortuna, jedwabny dotyk) i doświadczenie;
- wykopane miejsce zamienia się w kamień (`po-wykopaniu`: `kamien`, `bruk` albo `powietrze`; łupek przy głębokich rudach), a po `odnawianie-minut` (15) odrasta w nim losowa ruda według wag `rudy` (jak w AxonOre: węgiel 35, żelazo 25, miedź/siarka 15, złoto 10, redstone 8, lapis 4, diament 2, szmaragd 1), głęboka, jeśli w pliku była głęboka. Nie odrasta, gdy ktoś stoi bliżej niż 3 bloki. Kolejka jest w `kopalnia.yml` i przeżywa restart, a co minutę plugin dopisuje do niej miejsca, w których z jakiegoś powodu nie ma rudy.

AxonOre: jego `mining.block-natural-ores` zabiera drop rud spoza głazów (priorytet HIGH) – drop z żył ustawiamy później (HIGHEST), a siarkę wyrzucamy sami na MONITOR, więc działa też w świecie AxonOre. WorldGuard: ochronę struktury robi sam plugin (na LOWEST, przed WorldGuardem), a region `struktura_<id>` kopalni dostaje `block-break: allow`, żeby WorldGuard nie blokował kopania rud nawet przy `__global__` z `build: deny` albo bez `passthrough: allow`; inne bloki dalej chroni plugin.

**Zwierzęta** (`zwierzeta:`): punkty `punkt-zwierze-<typ>` (`chicken`, `cow`, `sheep`, `pig`, `cat`, `wolf`, `fox`, `horse`, … albo po polsku: `kura`, `krowa`, `owca`, `swinia`, `kot`, `wilk`, `lis`, `kon`). Gdy gracz podejdzie do struktury, na każdym punkcie stoi jedno zwierzę; zabite wraca po `odradzanie-minut`. Zwierzęta nie zapisują się ze światem (i mają znacznik), więc nie mnożą się po restartach; oswojone albo wzięte na smycz zostają u gracza. Zwierzę, które odejdzie dalej niż `maks-odejscie`, wraca na punkt. W oazie gracze nie mogą ich ranić.

**Odgłosy** (`zycie:`): gracz w obrysie struktury co `co-ile-sekund` z szansą `szansa-procent` słyszy (tylko on) dźwięk z listy tej struktury – wiatr i skrzypienie w ruinach, kapanie wody i osypujący się kamień w kopalni, trzaski radia i daleką strzelaninę w jednostce, szum agregatu i gwar w oazie. Jeden zegar na serwer i tylko gracze w strukturach; `wlaczone: false` wyłącza wszystko, pusta lista wycisza jedną strukturę.

## API dla innych pluginów

AXON-Structure rejestruje w ServicesManager interfejs `pl.axon.structure.api.AxonStructureApi`. Pobranie:

```java
AxonStructureApi api = AxonStructureApi.get(); // null, gdy AXON-Structure nie działa
```

Plugin musi mieć `depend: [AXON-Structure]` (AXON-Structure ładuje się przy `load: STARTUP`).

| Metoda | Wątek | Opis |
| --- | --- | --- |
| `templates()` / `template(id)` | dowolny | niemutowalne szablony (`StructureTemplate`): wymiary, `blockAt(x, y, z)`, `groundLevel()`, wjazdy, tagi, klasa rozmiaru, `mapAllowed()`, strefy, klimaty, `safe()` |
| `register(key, templateId, world, x, y, z, rotation)` | serwer | rejestruje strukturę, której bloki już stoją: skrzynie, napisy, modele, szyby i płoty łączą się z sąsiadami, ochrona, region WorldGuard, zapis w `dane.yml`. Nic nie stawia. `y` to dno szablonu. Idempotentne po `key` |
| `isRegistered(key)` | dowolny | czy klucz jest już zarejestrowany |
| `unregisterWorld(world)` | serwer | zapomina wszystkie struktury w świecie (przy wipe) |
| `claimWorld(world)` | dowolny | wyłącza auto-generowanie AXON-Structure w tym świecie |
| `setRoadsideContainers(world, spots)` | serwer | punkty beczek przy drogach (`RoadsideSpot(x, z, yaw)`), zastępuje poprzednie dla świata; trzeba je podać po każdym starcie |

`RotationUtil` (ten sam pakiet) obraca współrzędne i stany bloków tak samo jak wklejanie. Obrót 0–3 × 90°, liczby spoza zakresu są sprowadzane modulo 4.

## Budowanie

```bash
./gradlew build              # -> build/libs/AXON-Structure-<wersja>.jar
```

GitHub Actions buduje plugin, generuje pliki struktur i uruchamia prawdziwy serwer Paper 1.21.4, na którym sprawdza wklejanie, generowanie i auto-generowanie.
