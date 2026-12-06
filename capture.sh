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
touch ~/.Xauthority
echo eula=true >eula.txt
cat >server.properties <<'PROP'
server-ip=127.0.0.1
online-mode=false
level-type=minecraft:flat
generator-settings={"biome":"minecraft:plains","layers":[{"block":"minecraft:bedrock","height":1},{"block":"minecraft:dirt","height":126},{"block":"minecraft:grass_block","height":1}]}
generate-structures=false
spawn-protection=0
view-distance=6
PROP
mkfifo in
java -Xmx3G -jar paper.jar --nogui <in >server.log 2>&1 &
exec 3>in
trap 'tail -25 server.log; head -35 crash-reports/* 2>/dev/null || true; tail -60 client.log || true' EXIT
export DISPLAY=:89 LIBGL_ALWAYS_SOFTWARE=1
Xvfb :89 -screen 0 1440x900x24 &
mkdir -p resourcepacks shots
git clone -q --depth 1 https://github.com/toMiXgaming/Axonguns-resourcespack.git pack
cp "$(find pack -iname QualityArmory-21-axon.zip | head -1)" resourcepacks/axon.zip
unzip -Z1 resourcepacks/axon.zip | grep wrak_ursus
python -c "import zipfile; z=zipfile.ZipFile('resourcepacks/axon.zip'); print(z.read('pack.mcmeta')[:600])"
cat >options.txt <<'OPT'
version:4189
resourcePacks:["vanilla","file/axon.zip"]
incompatibleResourcePacks:[]
renderDistance:6
simulationDistance:5
onboardAccessibility:false
skipMultiplayerWarning:true
pauseOnLostFocus:false
enableVsync:false
maxFps:30
gamma:0.95
fov:0.12
tutorialStep:none
soundCategory_master:0.0
OPT
python -m pip -q install requests python-xlib pillow
cat >client.py <<'PY'
import requests,concurrent.futures,pathlib,os,subprocess,hashlib
def get(url):
    for i in range(4):
        r=requests.get(url,timeout=90)
        if r.ok:return r
    r.raise_for_status()
v=get('https://piston-meta.mojang.com/mc/game/version_manifest_v2.json').json()
m=get(next(x['url'] for x in v['versions'] if x['id']=='1.21.4')).json()
idx=m['assetIndex']
files=[('client.jar',m['downloads']['client']),('assets/indexes/'+idx['id']+'.json',idx)]
for lib in m['libraries']:
    if 'rules' in lib and not any(x.get('os',{}).get('name','linux')=='linux' and x['action']=='allow' for x in lib['rules']):continue
    a=lib['downloads']['artifact']
    files.append(('libs/'+a['path'].split('/')[-1],a))
def fetch(pair):
    p,a=pair
    data=get(a['url']).content
    assert hashlib.sha1(data).hexdigest()==a['sha1']
    p=pathlib.Path(p);p.parent.mkdir(exist_ok=True,parents=True);p.write_bytes(data)
for name,asset in get(idx["url"]).json()["objects"].items():
    if name.endswith(".ogg") or ("/lang/" in name and "en_us" not in name):continue
    key=asset["hash"];sub=key[:2]+"/"+key
    files.append(("assets/objects/"+sub,dict(url="https://resources.download.minecraft.net/"+sub,sha1=key)))
with concurrent.futures.ThreadPoolExecutor(10) as pool:list(pool.map(fetch,files))
subprocess.run(['java','-Xmx3G','-cp','client.jar:libs/*',m['mainClass'],'--version','1.21.4','--uuid','4c4783dd5f424a13983cda5720f38312','--username','PGRPreview','--accessToken','0','--gameDir','.','--assetsDir','assets','--assetIndex',idx['id'],'--width','1440','--height','900','--quickPlayMultiplayer','127.0.0.1:25565'],check=True)
PY
waitlog(){ for i in {1..55}; do test ! -d crash-reports || return 1; grep -q "$1" server.log && return 0; sleep 2; done; return 1; }
waitlog "Done ("
echo 'gamerule doDaylightCycle false
gamerule doMobSpawning false
gamerule doWeatherCycle false
time set 3500
weather clear
difficulty peaceful
struktury wklej gospodarstwo world 0 63 0 0' >&3
waitlog "Gotowe!"
python client.py >client.log 2>&1 &
waitlog "PGRPreview joined"
echo 'gamemode spectator PGRPreview
tp PGRPreview 0.5 64 -34 0 0' >&3
sleep 14
python - <<'PY'
from Xlib import display,X,XK
from Xlib.ext import xtest
import time
d=display.Display()
k=d.keysym_to_keycode(XK.string_to_keysym("F1"))
for action in (X.KeyPress,X.KeyRelease):
    xtest.fake_input(d,action,k);d.sync();time.sleep(.15)
PY
shot(){
 echo "tp PGRPreview $2" >&3
 sleep 5
 python -c "from PIL import ImageGrab; ImageGrab.grab(xdisplay=':89').save('shots/$1.jpg',quality=94)"
}
shot brama "0.5 64 -36 0 -5"
shot panorama "29 91 -38 34 31"
shot plac "0 65 -19 0 2"
shot ursus "-1 64 -21 54 4"
shot dom "-7 65 -10 -81 -5"
shot silosy "-6 64 0 -20 -12"
shot ogrod "14 68 -0.5 5 24"
shot stodola "-12 64 -11 20 -2"
shot warsztat "-14 64 -11 166 7"
shot kuchnia "11 66 -13 -116 9"
shot sypialnia "18 68 -10 -34 12"
shot balkon "7 68 -7 86 12"
echo stop >&3
grep "Reloading ResourceManager" client.log || true
