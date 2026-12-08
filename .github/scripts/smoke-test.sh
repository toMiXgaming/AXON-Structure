#!/usr/bin/env bash
# Uruchamia prawdziwy serwer Paper 1.21.4 z pluginem i sprawdza wklejanie, generowanie, auto-generowanie,
# ochronę przed wybuchami i zapominanie struktur. Regiony WorldGuard i odstęp od działek sprawdzane są ręcznie.
set -euo pipefail

VERSION=1.21.4
DIR=smoke-server
mkdir -p "$DIR/plugins/AXON-Structure/struktury"
cp build/libs/AXON-Structure-*.jar "$DIR/plugins/"
cp build/struktury/*.axs "$DIR/plugins/AXON-Structure/struktury/"
cd "$DIR"

URL=$(curl -fsS "https://fill.papermc.io/v3/projects/paper/versions/$VERSION/builds/latest" \
  | jq -r '.downloads["server:default"].url' 2>/dev/null || true)
if [ -z "$URL" ] || [ "$URL" = "null" ]; then
  BUILD=$(curl -fsS "https://api.papermc.io/v2/projects/paper/versions/$VERSION/builds" | jq -r '.builds[-1].build')
  URL="https://api.papermc.io/v2/projects/paper/versions/$VERSION/builds/$BUILD/downloads/paper-$VERSION-$BUILD.jar"
fi
echo "Paper: $URL"
curl -fsSL -o paper.jar "$URL"

echo "eula=true" > eula.txt
cat > server.properties <<'PROPS'
level-seed=axon-smoke
online-mode=false
spawn-protection=0
view-distance=4
simulation-distance=4
PROPS

# Pierwsze uruchomienie z configem testowym: auto-generowanie przy każdym nowym chunku.
mkdir -p plugins/AXON-Structure
unzip -p ../build/libs/AXON-Structure-*.jar config.yml \
  | sed 's/szansa-procent: 0.5/szansa-procent: 100/; s/min-odleglosc-od-spawnu: 300/min-odleglosc-od-spawnu: 0/; s/min-odleglosc-miedzy: 1000/min-odleglosc-miedzy: 200/; s/maks-roznica-wysokosci: 6/maks-roznica-wysokosci: 12/; s/maks-woda-procent: 3/maks-woda-procent: 10/; s/czas-spadania-sekund: 45/czas-spadania-sekund: 10/' \
  > plugins/AXON-Structure/config.yml

rm -f in && mkfifo in
java -Xms1G -Xmx3G -jar paper.jar --nogui < in > server.log 2>&1 &
PID=$!
exec 3>in

wait_for() { # wzorzec, limit sekund
  local pattern="$1" limit="$2" waited=0
  until grep -q "$pattern" server.log; do
    sleep 2; waited=$((waited + 2))
    if [ "$waited" -ge "$limit" ] || ! kill -0 "$PID" 2>/dev/null; then
      echo "::error::Nie doczekano się: $pattern"
      # grep bez trafień kończy się kodem 1, a przy set -e i pipefail ucięłoby to wydruk logu
      grep -nE -A3 "ERROR|Could not load|Exception" server.log | head -n 60 || true; tail -n 60 server.log; return 1
    fi
  done
}
cmd() { echo "> $1"; echo "$1" >&3; }
# Wklejanie i generowanie: auto-generowanie przy spawnie może akurat coś stawiać ("Trwa już stawianie"),
# wtedy komenda jest odrzucana – ponawiamy ją, aż przejdzie.
place() {
  local tries=0 busy
  while :; do
    busy=$(grep -c "Trwa już stawianie" server.log || true)
    cmd "$1"; sleep 2
    [ "$(grep -c "Trwa już stawianie" server.log || true)" -le "$busy" ] && return 0
    tries=$((tries + 1)); [ "$tries" -ge 30 ] && return 0
    sleep 3
  done
}

wait_for 'Done (' 600
cmd "struktury lista"
cmd "struktury klasy"
place "struktury wklej oilen world 0 90 0 0"
wait_for 'Gotowe!' 120
place "struktury generuj oilen world 400 400 1"
wait_gotowe() { # ile postawień, limit sekund
  local waited=0
  until [ "$(grep -c 'Gotowe!' server.log)" -ge "$1" ] || [ "$waited" -ge "$2" ]; do sleep 2; waited=$((waited + 2)); done
}
wait_gotowe 2 180
place "struktury wklej gospodarstwo world -300 90 0 2"
wait_gotowe 3 180
# Obrót 180 stopni, 56 × 62, punkt odniesienia (-272,87,31), lokalne (x,z) -> (-272-x, 31-z).
# Studnia na (28, 22), drabina silosu na (36, 50), y 8 nad gruntem.
cmd "forceload add -300 9"
cmd "forceload add -308 -19"
sleep 3
cmd "execute if block -300 91 9 minecraft:water_cauldron run say PGR-STUDNIA-OK"
cmd "execute if block -308 98 -19 minecraft:ladder run say PGR-SILOS-OK"
place "struktury wklej kombinat world 0 90 -300 1"
wait_gotowe 4 240
# Kopalnia ma 12 warstw podziemia: posadzka nadszybia ma wypaść na y 90, drabina w szybie 5 bloków niżej.
place "struktury wklej kopalnia world 300 90 -300 0"
wait_gotowe 5 300
cmd "forceload add 298 -300"
sleep 3
cmd "execute if block 300 90 -300 minecraft:polished_andesite run say GRUNT-OK"
cmd "execute if block 298 85 -299 minecraft:ladder run say PODZIEMIE-OK"
# Jednostka ma 14 warstw podziemia (schron na -6 i -12): posadzka wyjścia awaryjnego na y 90,
# drabina awaryjna w schronie na y 85, krata zbrojowni na poziomie 2 na y 79.
place "struktury wklej jednostka world -300 90 -300 0"
wait_gotowe 6 420
cmd "forceload add -254 -245"
cmd "forceload add -275 -253"
sleep 3
cmd "execute if block -254 90 -245 minecraft:polished_andesite run say JW-GRUNT-OK"
cmd "execute if block -253 85 -244 minecraft:ladder if block -275 79 -253 minecraft:iron_bars run say JW-SCHRON-OK"
# Szpital ma 9 warstw podziemia: posadzka budki przy bramie na y 90, schody zjazdu do kostnicy na y 85.
place "struktury wklej szpital world 300 90 0 0"
wait_gotowe 7 300
cmd "forceload add 305 -38"
cmd "forceload add 261 4"
sleep 3
cmd "execute if block 305 90 -38 minecraft:smooth_stone run say SZPITAL-GRUNT-OK"
cmd "execute if block 261 85 4 #minecraft:stairs run say SZPITAL-PIWNICA-OK"
# Oaza: strefa bez PvP; lady stanowisk, sklepu, depozytu i automaty muszą stać po wklejeniu (to bloki-znaczniki).
place "struktury wklej oaza world 0 90 300 0"
wait_gotowe 8 420
# Kryjówka czarnego rynku: mała struktura z piwnicą; beczka-lada pasera ma stać po wklejeniu.
place "struktury wklej czarny-rynek world -300 90 300 0"
wait_gotowe 9 180
# Zakład karny ma 6 warstw podziemia: posadzka śluzy na y 90, schody do karceru i drabina tunelu ucieczki niżej.
place "struktury wklej zaklad-karny world 600 90 0 0"
wait_gotowe 10 420
cmd "forceload add 599 -48"
cmd "forceload add 572 20"
cmd "forceload add 542 15"
sleep 3
cmd "execute if block 599 90 -48 minecraft:polished_andesite run say ZK-GRUNT-OK"
cmd "execute if block 572 87 20 #minecraft:stairs if block 542 88 15 minecraft:ladder run say ZK-KARCER-OK"
cmd "struktury oaza"
# Żyły rudy w kopalni (punkt-ruda), zwierzęta i pusty loot: stan do logu.
cmd "struktury zycie"
sleep 5
# Pojemniki-modele: beczka z komendy (ItemDisplay + Interaction bez bloku) i pojemniki w miejscach skrzyń stacji.
cmd "forceload add 0 600"
sleep 3
cmd "struktury pojemnik beczka world 0 120 600 0"
sleep 2
cmd "execute if entity @e[type=item_display,tag=axs_pojemnik,x=0,y=120.5,z=600,distance=..2] run say POJEMNIK-MODEL-OK"
cmd "execute if entity @e[type=interaction,tag=axs_pojemnik,x=0,y=120,z=600,distance=..2] run say POJEMNIK-KLIK-OK"
cmd "execute if block 0 120 600 minecraft:air run say POJEMNIK-BEZ-BLOKU-OK"
# stacja przy spawnie: bez graczy jej chunki mogą być zwolnione, a pojemniki stoją tylko we wczytanych
cmd "forceload add -16 -16 64 64"
sleep 4
cmd "execute if entity @e[type=interaction,tag=axs_pojemnik,x=0,y=90,z=0,distance=..80] run say POJEMNIKI-STACJA-OK"
cmd "forceload remove -16 -16 64 64"
cmd "struktury pojemniki"
# Zrzut zaopatrzenia: spada na lądowisko jednostki albo dach szpitala (czas spadania 10 s).
cmd "struktury zrzut teraz"
sleep 14
# Wybuch TNT nad środkiem stacji Oilen nie może nic zniszczyć, ten sam wybuch poza strukturą tak.
# Środek pierwszej wklejonej stacji (auto-generowanie mogło już coś postawić przy spawnie, więc nie bierzemy pierwszego wpisu).
# Bierzemy stację wklejoną komendą na 0 0 (środek blisko zera), nie tę z auto-generowania: ta potrafi stanąć tuż przy
# jednostce i wtedy punkt „poza strukturą” wypada w jej obrysie.
read -r CX CZ < <(awk '/struktura:/ {s=$2} /srodek-x:/ {x=$2} /srodek-z:/ {z=$2; if (s=="oilen" && x*x < 3600 && z*z < 3600) {print x, z; exit}}' plugins/AXON-Structure/dane.yml)
OX=$((CX + 120))
cmd "forceload add $CX $CZ"
cmd "forceload add $OX $CZ"
# Chunk poza stacją Oilen ładuje się asynchronicznie i serwer potrafi go długo mielić (wtedy TNT wybucha przed czasem),
# więc dajemy mu czas, zanim cokolwiek postawimy.
sleep 10
cmd "setblock $CX 200 $CZ minecraft:gold_block"
cmd "setblock $OX 200 $CZ minecraft:gold_block"
sleep 2
cmd "execute if block $OX 200 $CZ minecraft:gold_block run say OCHRONA-ZLOTO-OK"
cmd "summon minecraft:tnt $CX 201 $CZ {fuse:5}"
cmd "summon minecraft:tnt $OX 201 $CZ {fuse:5}"
sleep 10
cmd "execute if block $CX 200 $CZ minecraft:gold_block run say OCHRONA-STRUKTURA-OK"
cmd "execute unless block $OX 200 $CZ minecraft:gold_block run say OCHRONA-POZA-OK"
sleep 2

cmd "forceload add 1500 1500 1700 1700"
sleep 60
cmd "forceload add 2500 -2500 2700 -2300"
sleep 60
cmd "save-all"
sleep 5
# Zapominanie struktury.
FORGET=$(grep -oE "^  '?[0-9a-f]{8}'?:$" plugins/AXON-Structure/dane.yml | head -n 1 | tr -d " ':" || true)
cmd "struktury usun $FORGET"
sleep 3
cmd "stop"
wait "$PID" || true

echo "================ log serwera (AXON) ================"
grep -E "AXON|struktur|Gotowe|Auto-generowanie|Teren|skrzyn|Exception|ERROR|WARN.*AXON" server.log || true
echo "================ dane.yml ================"
cat plugins/AXON-Structure/dane.yml || true
FAIL=0
if grep -nE "Exception|Nieprawidłowy stan bloku|nieznany przedmiot|nieznanej klasy|Zła dekoracja|Brak puli|Błąd w pliku" server.log; then
  echo "::error::W logu serwera są błędy"; FAIL=1
fi
GOT=$(grep -c "Gotowe!" server.log || true)
if [ "$GOT" -lt 9 ]; then
  echo "::error::Oczekiwano 9 postawień z komend, jest $GOT"; FAIL=1
fi
for check in PGR-STUDNIA-OK PGR-SILOS-OK; do
  grep -qF "Server] $check" server.log || { echo "::error::Agro-Pol $check"; FAIL=1; }
done
grep -qF "Server] GRUNT-OK" server.log || { echo "::error::Kopalnia: grunt nie wypadł na poziomie wklejenia"; FAIL=1; }
grep -qF "Server] PODZIEMIE-OK" server.log || { echo "::error::Kopalnia: brak drabiny w szybie pod ziemią"; FAIL=1; }
grep -qF "Server] JW-GRUNT-OK" server.log || { echo "::error::Jednostka: grunt nie wypadł na poziomie wklejenia"; FAIL=1; }
grep -qF "Server] JW-SCHRON-OK" server.log || { echo "::error::Jednostka: brak drabiny awaryjnej albo kraty zbrojowni w schronie"; FAIL=1; }
grep -qF "Server] SZPITAL-GRUNT-OK" server.log || { echo "::error::Szpital: grunt nie wypadł na poziomie wklejenia"; FAIL=1; }
grep -qF "Server] SZPITAL-PIWNICA-OK" server.log || { echo "::error::Szpital: brak schodów do piwnicy"; FAIL=1; }
grep -qF "Server] ZK-GRUNT-OK" server.log || { echo "::error::Zakład karny: grunt nie wypadł na poziomie wklejenia"; FAIL=1; }
grep -qF "Server] ZK-KARCER-OK" server.log || { echo "::error::Zakład karny: brak schodów do karceru albo drabiny tunelu"; FAIL=1; }
grep -qF "Server] OCHRONA-ZLOTO-OK" server.log || { echo "::error::Złoty blok poza strukturą nie został postawiony (chunk się nie załadował)"; FAIL=1; }
grep -qF "Server] OCHRONA-STRUKTURA-OK" server.log || { echo "::error::Wybuch zniszczył blok w strukturze"; FAIL=1; }
grep -qF "Server] OCHRONA-POZA-OK" server.log || { echo "::error::Test wybuchu poza strukturą nie zadziałał"; FAIL=1; }
# Wszystkie lady stoją (N/N); auto-generowanie może dołożyć własną kryjówkę czarnego rynku, więc paserów jest co najmniej 1.
grep -qE "Oaza: lady i tarcze na miejscu ([1-9][0-9])/\1, stanowisk wymiany 8, lad paserów [1-9]" server.log || { echo "::error::Oaza/czarny rynek: brak lad, tarcz albo stanowisk"; grep "Oaza:" server.log; FAIL=1; }
grep -q "Kopalnia: żył rudy" server.log || { echo "::error::Komenda zycie nie zadziałała"; FAIL=1; }
if grep -q "Kopalnia: żył rudy 0," server.log; then
  echo "::warning::Postawiona kopalnia nie ma żył rudy (punkt-ruda)"
fi
grep -q "Zrzut wylądował" server.log || { echo "::error::Zrzut zaopatrzenia nie wylądował"; FAIL=1; }
grep -qF "Server] POJEMNIK-MODEL-OK" server.log || { echo "::error::Pojemnik z komendy: brak modelu (ItemDisplay)"; FAIL=1; }
grep -qF "Server] POJEMNIK-KLIK-OK" server.log || { echo "::error::Pojemnik z komendy: brak encji Interaction"; FAIL=1; }
grep -qF "Server] POJEMNIK-BEZ-BLOKU-OK" server.log || { echo "::error::Pojemnik z komendy postawił blok"; FAIL=1; }
grep -qF "Server] POJEMNIKI-STACJA-OK" server.log || echo "::warning::Na stacji Oilen nie stanął żaden pojemnik-model (pule mogły wylosować brak)"
grep -q "Zapomniano" server.log || { echo "::error::Komenda usun nie zadziałała"; FAIL=1; }
if grep -q "Auto-generowanie: postawiono" server.log; then
  echo "Auto-generowanie zadziałało."
else
  echo "::warning::Auto-generowanie nie znalazło dobrego terenu w testowanym obszarze"
fi
exit $FAIL
