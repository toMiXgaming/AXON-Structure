"""Dojścia w gotowym AXS. Zezwala na skoki przez jedną kratkę na belach."""
import sys
from collections import deque
from sprawdz_axs import wczytaj

meta, pal, rows, points, _, props = wczytaj(sys.argv[1])
assert meta['id'] == 'gospodarstwo'
blocks = {(x,y,z):pal[i].removeprefix('minecraft:') for (y,z),row in rows.items()
          for x,i in enumerate(row) if i}
for _,x,y,z,_,pool in points:
    if not pool.startswith('npc-'): blocks[x,y,z]='barrier'
def block(x,y,z):
    return blocks.get((x,y,z),'air').split('[')[0]

def open_at(x,y,z):
    return block(x,y,z) in ('air','ladder','short_grass','fern','oak_wall_sign','wheat','carrots')

def stand(x,y,z):
    below = block(x,y-1,z)
    return (open_at(x,y,z) and open_at(x,y+1,z) and
            (block(x,y,z)=='ladder' or below=='ladder' or
             (not open_at(x,y-1,z) and below not in ('water','iron_bars','barrier','cobweb')
              and not below.endswith(('shulker_box','glazed_terracotta','glass_pane')))))

dirs = [(1,0),(-1,0),(0,1),(0,-1)]
start = (25,1,5)
assert stand(*start)
seen = {start}
queue = deque([start])
while queue:
    x,y,z = queue.popleft()
    candidates = []
    for dx,dz in dirs:
        for dy in (0,1,-1):
            if dy==1 and not open_at(x,y+2,z): continue
            if dy==-1 and not open_at(x+dx,y+1,z+dz): continue
            candidates.append((x+dx,y+dy,z+dz))
    if block(x,y,z)=='ladder' or block(x,y-1,z)=='ladder':
        candidates.extend([(x,y+1,z),(x,y-1,z)])
    if block(x,y-1,z)=='hay_block' and open_at(x,y+2,z) and all(open_at(x,y+i,z+1) for i in range(3)):
        candidates.append((x,y+1,z+2))
    for p in candidates:
        if p not in seen and stand(*p):
            seen.add(p)
            queue.append(p)

beds = [p for p,v in blocks.items() if '_bed[' in v and 'part=head' in v]
def adjacent(x,y,z):
    return any((x+a,y,z+b) in seen for a,b in dirs)

assert sorted(p[-1] for p in points if p[-1].startswith('npc-')) == ['npc-gospodarz','npc-parobek']
for _,x,y,z,_,pool in points:
    assert (not pool.startswith("npc-") or (x,y,z) in seen) and adjacent(x,y,z), (x,y,z,pool)
    if pool.startswith('npc-'):
        bed = next((p for p in beds if (x-p[0])**2+(z-p[2])**2<=64
                    and abs(y-p[1])<=2 and adjacent(*p)),None)
        assert bed, pool
        beds.remove(bed)
        print(pool,bed)
print(len(points),'osiągalnych punktów, nośniki:',sum('shulker_box' in v or 'glazed_terracotta' in v for v in blocks.values()))

for station in [(9,1,14),(45,3,14),(12,1,51),(47,1,38),(33,1,35)]:
    assert adjacent(*station), station
