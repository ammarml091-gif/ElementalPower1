#!/usr/bin/env python3
"""Regenerates every texture, model, animation, sound and lang file. Run from the project root."""
import json, math, os, random, subprocess, wave
import numpy as np
from PIL import Image, ImageDraw

A = "src/main/resources/assets/elementalpower"
random.seed(7)
EL = ["fire", "ice", "lightning", "nature"]
COL = {"fire": ((255,90,31),(255,194,61),(70,20,16)), "ice": ((102,217,255),(232,251,255),(30,70,120)),
       "lightning": ((255,225,77),(168,117,255),(45,30,80)), "nature": ((84,209,98),(200,240,122),(40,62,30))}

def path(p):
    full = os.path.join(A, p); os.makedirs(os.path.dirname(full), exist_ok=True); return full
def dump(p, obj):
    with open(path(p), "w", encoding="utf-8") as f: json.dump(obj, f, indent=1, ensure_ascii=False)
def shade(c, k, a=255):
    return tuple(max(0, min(255, int(v * k))) for v in c[:3]) + (a,)
def img(w, h): return Image.new("RGBA", (w, h), (0, 0, 0, 0))
def noise_fill(d, x0, y0, x1, y1, color, amp=0.16):
    for y in range(y0, y1):
        for x in range(x0, x1):
            d.point((x, y), shade(color, 1 + random.uniform(-amp, amp)))

# ---------------- item / block textures ----------------
def item_def(name, model=None):
    dump(f"items/{name}.json", {"model": {"type": "minecraft:model", "model": model or f"elementalpower:item/{name}"}})
def flat_item(name):
    dump(f"models/item/{name}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": f"elementalpower:item/{name}"}})
    item_def(name)

def gem(name, e, big):
    main, acc, dark = COL[e]; im = img(16, 16); d = ImageDraw.Draw(im)
    if big:
        d.ellipse([1,1,14,14], fill=shade(dark,1), outline=shade(acc,0.8))
        d.polygon([(8,3),(12,8),(8,13),(4,8)], fill=shade(main,1)); d.polygon([(8,3),(8,13),(4,8)], fill=shade(acc,1))
    else:
        d.polygon([(9,1),(13,6),(7,15),(3,9)], fill=shade(main,1), outline=shade(dark,1))
        d.line([(9,2),(5,9)], fill=shade(acc,1))
    im.save(path(f"textures/item/{name}.png")); flat_item(name)

ARMOR_SHAPES = {
 "helmet": [(3,3,12,6),(3,7,5,11),(10,7,12,11),(7,1,8,2)],
 "chestplate": [(2,2,5,5),(10,2,13,5),(4,4,11,13),(2,6,3,8),(12,6,13,8)],
 "leggings": [(4,2,11,5),(4,6,6,14),(9,6,11,14)],
 "boots": [(3,6,6,11),(9,6,12,11),(2,12,6,13),(9,12,13,13)]}
for e in EL:
    main, acc, dark = COL[e]
    gem(f"{e}_core", e, True); gem(f"{e}_shard", e, False)
    for piece, rects in ARMOR_SHAPES.items():
        im = img(16,16); d = ImageDraw.Draw(im)
        for r in rects: d.rectangle(r, fill=shade(dark,1.3), outline=shade(main,1))
        d.point([(7,8),(8,8),(7,7),(8,7)], fill=shade(acc,1))
        im.save(path(f"textures/item/{e}_{piece}.png")); flat_item(f"{e}_{piece}")
    # worn armor layers (standard 64x32 humanoid UV)
    for layer, rects in {"humanoid": [(0,0,64,16),(16,16,40,32),(40,16,56,32),(0,26,16,32)],
                         "humanoid_leggings": [(16,26,40,32),(0,16,16,29)]}.items():
        im = img(64,32); d = ImageDraw.Draw(im)
        for x0,y0,x1,y1 in rects:
            noise_fill(d, x0,y0,x1,y1, shade(dark,1.4), 0.12)
            for x in range(x0, x1, 4): d.line([(x,y0),(x,y1-1)], fill=shade(main,0.9))
            d.line([(x0,y1-1),(x1-1,y1-1)], fill=shade(acc,1))
        if layer == "humanoid":
            d.rectangle([9,10,14,15], fill=(0,0,0,0))  # open face
            d.rectangle([22,22,25,25], fill=shade(acc,1))  # chest emblem
            d.line([(10,9),(13,9)], fill=shade(acc,1))
        im.save(path(f"textures/entity/equipment/{layer}/{e}.png"))
    dump(f"equipment/{e}.json", {"layers": {"humanoid": [{"texture": f"elementalpower:{e}"}],
                                            "humanoid_leggings": [{"texture": f"elementalpower:{e}"}]}})
    # blocks
    ore = img(16,16); d = ImageDraw.Draw(ore); noise_fill(d,0,0,16,16,(122,122,122))
    for cx,cy in [(3,3),(11,4),(6,9),(12,12),(3,13)]:
        d.polygon([(cx,cy-2),(cx+2,cy),(cx,cy+2),(cx-2,cy)], fill=shade(main,1)); d.point((cx,cy-1), fill=shade(acc,1))
    ore.save(path(f"textures/block/{e}_ore.png"))
    alt = img(16,16); d = ImageDraw.Draw(alt); noise_fill(d,0,0,16,16,shade(dark,1))
    d.rectangle([0,0,15,15], outline=shade(main,1)); d.ellipse([3,3,12,12], outline=shade(acc,1))
    d.polygon([(8,5),(11,10),(5,10)], outline=shade(main,1.1)); alt.save(path(f"textures/block/{e}_altar.png"))
    for kind in ["ore", "altar"]:
        n = f"{e}_{kind}"
        dump(f"blockstates/{n}.json", {"variants": {"": {"model": f"elementalpower:block/{n}"}}})
        dump(f"models/block/{n}.json", {"parent": "minecraft:block/cube_all", "textures": {"all": f"elementalpower:block/{n}"}})
        item_def(n, f"elementalpower:block/{n}")

# ---------------- 3D weapons (vanilla cube models) ----------------
def box(a, b, swatch, rot=None):
    u = swatch * 4
    el = {"from": a, "to": b, "faces": {f: {"uv": [u,0,u+4,16], "texture": "#t"} for f in ["north","south","east","west","up","down"]}}
    if rot: el["rotation"] = {"origin": rot[0], "axis": "z", "angle": rot[1]}
    return el
HANDLE, MAIN, ACCENT, METAL = 0, 1, 2, 3
def blade(curved):
    parts = [box([7.25,-4,7.25],[8.75,4,8.75],HANDLE), box([6.75,-5.5,6.75],[9.25,-4,9.25],ACCENT),
             box([3.5,4,7],[12.5,5.5,9],METAL), box([7,4.25,6.5],[9,5.25,9.5],ACCENT),
             box([6,5.5,7.6],[10,22,8.4],MAIN), box([7.5,5.5,7.4],[8.5,21,8.6],ACCENT), box([7,22,7.6],[9,25,8.4],MAIN),
             box([7.6,25,7.7],[8.4,27,8.3],ACCENT)]
    if curved:  # flame tongues
        parts += [box([10,y,7.7],[11.5,y+3,8.3],ACCENT,([10,y,8],22.5)) for y in (8,14)]
    else:       # ice spurs
        parts += [box([x,7,7.7],[x+1.2,12,8.3],MAIN,([x,7,8],ang)) for x,ang in ((4.8,22.5),(10,-22.5))]
    return parts
WEAPONS = {
 "flame_blade": ("fire", blade(True)), "frost_blade": ("ice", blade(False)),
 "thunder_spear": ("lightning", [box([7.4,-14,7.4],[8.6,20,8.6],HANDLE), box([7,-15.5,7],[9,-14,9],METAL),
     box([6.5,19,6.5],[9.5,21,9.5],METAL), box([6.5,21,7.5],[9.5,27,8.5],MAIN), box([7.2,27,7.6],[8.8,31,8.4],ACCENT),
     box([4,19,7.6],[5.2,25,8.4],ACCENT,([5,19,8],22.5)), box([10.8,19,7.6],[12,25,8.4],ACCENT,([11,19,8],-22.5)),
     box([7.2,4,7.2],[8.8,6,8.8],MAIN)]),
 "nature_staff": ("nature", [box([7.2,-12,7.2],[8.8,19,8.8],HANDLE), box([4.5,18,7.3],[6,25,8.7],HANDLE,([6,18,8],22.5)),
     box([10,18,7.3],[11.5,25,8.7],HANDLE,([10,18,8],-22.5)), box([6,20,6],[10,24,10],MAIN), box([7,19,7],[9,26,9],ACCENT),
     box([5,26,7.6],[8,28,8.4],MAIN), box([8,27,7.6],[11,29,8.4],MAIN), box([7,2,7],[9,4,9],ACCENT)])}
for name,(e,parts) in WEAPONS.items():
    main, acc, dark = COL[e]; im = img(16,16); d = ImageDraw.Draw(im)
    for i,c in enumerate([shade(dark,1.1), main, acc, (170,170,190)]): noise_fill(d, i*4,0,i*4+4,16,c,0.1)
    im.save(path(f"textures/item/{name}.png"))
    dump(f"models/item/{name}.json", {"textures": {"t": f"elementalpower:item/{name}", "particle": f"elementalpower:item/{name}"},
        "elements": parts, "gui_light": "front", "display": {
        "thirdperson_righthand": {"rotation":[0,-90,10],"translation":[0,3,0.5],"scale":[0.9,0.9,0.9]},
        "thirdperson_lefthand": {"rotation":[0,90,-10],"translation":[0,3,0.5],"scale":[0.9,0.9,0.9]},
        "firstperson_righthand": {"rotation":[0,-90,-20],"translation":[1.13,3.2,1.13],"scale":[0.68,0.68,0.68]},
        "firstperson_lefthand": {"rotation":[0,90,20],"translation":[1.13,3.2,1.13],"scale":[0.68,0.68,0.68]},
        "gui": {"rotation":[0,0,-45],"translation":[-1.5,-1.5,0],"scale":[0.55,0.55,0.55]},
        "ground": {"translation":[0,3,0],"scale":[0.5,0.5,0.5]},
        "fixed": {"rotation":[0,0,-45],"scale":[0.6,0.6,0.6]}}})
    item_def(name)

# ---------------- GeckoLib models ----------------
class Geo:
    def __init__(self, name, size):
        self.name, self.size = name, size
        self.tex = img(size, size); self.d = ImageDraw.Draw(self.tex)
        self.bones = []; self.x = self.y = self.row = 0
    def bone(self, name, pivot, parent=None, rot=None):
        b = {"name": name, "pivot": pivot, "cubes": []}
        if parent: b["parent"] = parent
        if rot: b["rotation"] = rot
        self.bones.append(b); return b
    def cube(self, bone, origin, size, color, detail=None, rot=None):
        w,h,d = size; tw, th = 2*(w+d), h+d
        if self.x + tw > self.size: self.x = 0; self.y += self.row; self.row = 0
        assert self.y + th <= self.size, f"texture too small for {self.name}"
        u,v = self.x, self.y; self.x += tw; self.row = max(self.row, th)
        faces = [(u+d,v,w,d,1.2),(u+d+w,v,w,d,0.6),(u,v+d,d,h,0.8),(u+d,v+d,w,h,1.0),(u+d+w,v+d,d,h,0.8),(u+2*d+w,v+d,w,h,0.9)]
        for fx,fy,fw,fh,k in faces:
            noise_fill(self.d, fx,fy,fx+fw,fy+fh, shade(color,k), 0.13)
            if fw > 3 and fh > 3: self.d.rectangle([fx,fy,fx+fw-1,fy+fh-1], outline=shade(color,k*0.7))
        if detail: detail(self.d, u+d, v+d, w, h)  # front face
        c = {"origin": origin, "size": size, "uv": [u,v]}
        if rot: c["rotation"] = rot; c["pivot"] = [origin[i]+size[i]/2 for i in range(3)]
        bone["cubes"].append(c)
    def save(self, animations):
        dump(f"geo/entity/{self.name}.geo.json", {"format_version": "1.12.0", "minecraft:geometry": [{
            "description": {"identifier": f"geometry.{self.name}", "texture_width": self.size, "texture_height": self.size,
                            "visible_bounds_width": 8, "visible_bounds_height": 7, "visible_bounds_offset": [0,2,0]},
            "bones": self.bones}]})
        self.tex.save(path(f"textures/entity/{self.name}.png"))
        dump(f"animations/entity/{self.name}.animation.json", {"format_version": "1.8.0", "animations": animations})

def anim(length, loop, bones):
    out = {}
    for bone, channels in bones.items():
        out[bone] = {ch: {f"{t:.4g}" if t != int(t) else f"{t:.1f}": v for t,v in keys.items()} for ch,keys in channels.items()}
    a = {"animation_length": length, "bones": out}
    if loop: a["loop"] = loop
    return a
def rot(keys): return {"rotation": keys}
def pos(keys): return {"position": keys}
def scale(keys): return {"scale": {t: [s,s,s] if not isinstance(s, list) else s for t,s in keys.items()}}

# effects
def effect_anims(spin, bone="root", grow=0.25):
    return {"spawn": anim(grow, None, {bone: scale({0.0:0.05, grow*0.7:1.2, grow:1.0})}),
            "loop": anim(2.0, True, {bone: rot({0.0:[0,0,0], 1.0:[0,spin/2,0], 2.0:[0,spin,0]})})}
g = Geo("fire_orb", 64); b = g.bone("root",[0,4,0])
g.cube(b,[-4,0,-4],[8,8,8],(255,120,30)); g.cube(b,[-3,1,-3],[6,6,6],(255,210,70), rot=[45,45,0]); g.save(effect_anims(1440))
g = Geo("ice_shard", 64); b = g.bone("root",[0,3,0])
g.cube(b,[-2,-2,-2],[4,10,4],COL["ice"][0], rot=[25,0,25]); g.cube(b,[-1,-4,-1],[2,14,2],COL["ice"][1], rot=[25,0,25]); g.save(effect_anims(1080))
g = Geo("ice_spike", 128); b = g.bone("root",[0,0,0])
for x,z,h,t in [(0,0,36,0),(-9,3,22,18),(8,-4,26,-15),(4,8,16,-22),(-5,-8,18,20)]:
    g.cube(b,[x-3,0,z-3],[6,h,6],COL["ice"][0], rot=[0,0,t]); g.cube(b,[x-1,h-2,z-1],[2,8,2],COL["ice"][1], rot=[0,0,t])
g.save(effect_anims(0, grow=0.35))
g = Geo("thunder_pillar", 256); b = g.bone("root",[0,0,0])
x = 0
for i in range(8):
    nx = random.randint(-7,7); g.cube(b,[min(x,nx)-1,i*14,-2],[abs(nx-x)+3,3,3],COL["lightning"][0])
    g.cube(b,[nx-2,i*14,-2],[4,15,4],COL["lightning"][0]); g.cube(b,[nx-1,i*14,-3],[2,15,2],(255,255,240)); x = nx
g.save({"spawn": anim(0.15, None, {"root": scale({0.0:[0.2,1,0.2], 0.15:[1.3,1,1.3]})}),
        "loop": anim(0.2, True, {"root": scale({0.0:[1.3,1,1.3], 0.1:[0.6,1,0.6], 0.2:[1.1,1,1.1]})})})
g = Geo("vine", 128); parent = None
g.bone("root",[0,0,0]); parent = "root"
for i in range(5):
    b = g.bone(f"seg{i}",[0,i*7,0],parent); w = 6-i
    g.cube(b,[-w//2,i*7,-w//2],[w,8,w],(70,140,55))
    g.cube(b,[w//2,i*7+3,-1],[4,1,3],COL["nature"][1], rot=[0,i*70,25]); parent = f"seg{i}"
va = {"spawn": anim(0.3, None, {"root": scale({0.0:[1,0.05,1], 0.3:[1,1,1]})}),
      "loop": anim(1.0, True, {f"seg{i}": rot({0.0:[0,0,8], 0.5:[6,0,-8], 1.0:[0,0,8]}) for i in range(5)})}
g.save(va)

def magic_circle(e):
    main, acc, _ = COL[e]; n = 128
    im = img(n,n); d = ImageDraw.Draw(im)
    for r,w,c in [(62,3,main),(52,1,acc),(30,2,main),(12,2,acc)]:
        d.ellipse([64-r,64-r,64+r,64+r], outline=shade(c,1), width=w)
    sides = {"fire":3, "ice":6, "lightning":5, "nature":4}[e]
    for off in (0, math.pi/sides):
        pts = [(64+52*math.cos(off+2*math.pi*i/sides), 64+52*math.sin(off+2*math.pi*i/sides)) for i in range(sides)]
        d.line(pts+[pts[0]], fill=shade(main,1), width=2)
    for i in range(24):
        a = 2*math.pi*i/24; cx,cy = 64+57*math.cos(a), 64+57*math.sin(a)
        d.rectangle([cx-1,cy-2,cx+1,cy+2], fill=shade(acc,1))
    face = {"uv": [0,0], "uv_size": [n,n]}
    name = f"circle_{e}"
    dump(f"geo/entity/{name}.geo.json", {"format_version":"1.12.0","minecraft:geometry":[{
        "description":{"identifier":f"geometry.{name}","texture_width":n,"texture_height":n,"visible_bounds_width":20,"visible_bounds_height":4},
        "bones":[{"name":"root","pivot":[0,0,0],"cubes":[{"origin":[-48,0.2,-48],"size":[96,0,96],"uv":{"up":face,"down":face}}]}]}]})
    im.save(path(f"textures/entity/{name}.png"))
    dump(f"animations/entity/{name}.animation.json", {"format_version":"1.8.0","animations":effect_anims(90, grow=0.4)})
for e in EL: magic_circle(e)

# bosses
def face(eye):
    def draw(d,x,y,w,h):
        for ex in (x+w//5, x+w-w//5-2): d.rectangle([ex,y+h//3,ex+1,y+h//3+1], fill=eye+(255,))
        d.line([(x+w//4,y+3*h//4),(x+3*w//4,y+3*h//4)], fill=(20,10,10,255))
    return draw
def rune(color):
    def draw(d,x,y,w,h):
        cx,cy = x+w//2, y+h//2; r = max(2, min(w,h)//3)
        d.polygon([(cx,cy-r),(cx+r,cy),(cx,cy+r),(cx-r,cy)], outline=color+(255,))
        d.line([(cx,y+1),(cx,y+h-2)], fill=color+(255,))
    return draw

def boss_anims(walk_bones, attack, special, idle):
    return {
      "idle": anim(3.0, True, idle), "walk": anim(1.2, True, walk_bones),
      "attack": anim(0.7, None, attack), "special": anim(1.4, None, special),
      "hurt": anim(0.35, None, {"body": rot({0.0:[0,0,0], 0.1:[-14,0,6], 0.35:[0,0,0]})}),
      "awaken": anim(2.4, None, {"root": {**scale({0.0:1.0, 0.8:1.25, 1.8:1.25, 2.4:1.0}), **pos({0.0:[0,0,0], 0.8:[0,12,0], 1.8:[0,12,0], 2.4:[0,0,0]})},
                                 "head": rot({0.0:[0,0,0], 0.8:[-35,0,0], 1.8:[-35,0,0], 2.4:[0,0,0]})}),
      "death": anim(2.5, "hold_on_last_frame", {"root": {**rot({0.0:[0,0,0], 0.6:[0,0,-8], 1.8:[-85,0,0], 2.5:[-90,0,0]}),
                                                          **scale({0.0:1.0, 1.8:1.0, 2.5:0.6})}})}
def humanoid_walk(leg, arm):
    return {"right_leg": rot({0.0:[leg,0,0], 0.6:[-leg,0,0], 1.2:[leg,0,0]}), "left_leg": rot({0.0:[-leg,0,0], 0.6:[leg,0,0], 1.2:[-leg,0,0]}),
            "right_arm": rot({0.0:[-arm,0,0], 0.6:[arm,0,0], 1.2:[-arm,0,0]}), "left_arm": rot({0.0:[arm,0,0], 0.6:[-arm,0,0], 1.2:[arm,0,0]})}
HUMAN_ATTACK = {"right_arm": rot({0.0:[0,0,0], 0.2:[-140,0,20], 0.4:[-20,-30,0], 0.7:[0,0,0]}), "body": rot({0.0:[0,0,0], 0.2:[0,25,0], 0.4:[10,-25,0], 0.7:[0,0,0]})}
HUMAN_SPECIAL = {"right_arm": rot({0.0:[0,0,0], 0.6:[-165,0,25], 1.0:[-60,0,10], 1.4:[0,0,0]}), "left_arm": rot({0.0:[0,0,0], 0.6:[-165,0,-25], 1.0:[-60,0,-10], 1.4:[0,0,0]}),
                 "body": rot({0.0:[0,0,0], 0.6:[-15,0,0], 1.0:[25,0,0], 1.4:[0,0,0]})}
HUMAN_IDLE = {"body": rot({0.0:[0,0,0], 1.5:[2.5,0,0], 3.0:[0,0,0]}), "right_arm": rot({0.0:[0,0,4], 1.5:[0,0,9], 3.0:[0,0,4]}), "left_arm": rot({0.0:[0,0,-4], 1.5:[0,0,-9], 3.0:[0,0,-4]})}

def humanoid(name, skin, armor, trim, eye, glow, extras, legs=True, bulk=0):
    g = Geo(name, 128)
    g.bone("root",[0,0,0]); body = g.bone("body",[0,18,0],"root"); head = g.bone("head",[0,32,0],"body")
    g.cube(body,[-7-bulk,18,-4],[14+2*bulk,14,8],armor, rune(glow)); g.cube(body,[-5,14,-3],[10,4,6],trim)
    g.cube(head,[-5,32,-5],[10,10,10],skin, face(eye))
    for side,sx,n in ((-1,-13-bulk,"right"),(1,7+bulk,"left")):
        arm = g.bone(f"{n}_arm",[side*(9+bulk),30,0],"body")
        g.cube(arm,[sx,16,-3],[6,16,6],skin); g.cube(arm,[sx-1,27,-4],[8,6,8],armor); g.cube(arm,[sx,14,-3],[6,4,6],trim)
    if legs:
        for n,lx in (("right",-7),("left",1)):
            leg = g.bone(f"{n}_leg",[lx+3,16,0],"root")
            g.cube(leg,[lx,0,-3],[6,16,6],armor); g.cube(leg,[lx,0,-4],[6,4,8],trim)
    extras(g)
    return g

def king(g):
    head, body, arm = g.bones[2], g.bones[1], next(b for b in g.bones if b["name"]=="right_arm")
    for x in (-8,5): g.cube(head,[x,40,-1],[3,8,3],(40,24,20), rot=[0,0,30 if x<0 else -30])
    for x in (-5,-1,3): g.cube(head,[x,42,-5],[2,4,2],(255,190,50))
    g.cube(head,[-6,41,-6],[12,2,12],(255,170,40))
    g.cube(body,[-8,4,4],[16,28,1],(150,30,20))  # cape
    g.cube(arm,[-12,14,-22],[2,3,20],(255,140,30)); g.cube(arm,[-15,13,-4],[8,5,2],(60,30,30))
g = humanoid("infernal_king", (90,35,30), (48,30,34), (255,120,30), (255,230,60), (255,140,30), king, bulk=1)
g.save(boss_anims(humanoid_walk(28,18), HUMAN_ATTACK, HUMAN_SPECIAL, HUMAN_IDLE))
def queen(g):
    head, body = g.bones[2], g.bones[1]
    skirt = g.bone("skirt",[0,16,0],"root")
    for y,w in ((11,12),(6,16),(0,20)): g.cube(skirt,[-w//2,y,-w//3],[w,6 if y else 7,2*w//3],(80,150,210))
    for x,h in ((-5,5),(-2,7),(1,5),(4,4)): g.cube(head,[x,42,-4],[1,h,1],COL["ice"][1])
    g.cube(head,[-6,26,3],[12,16,3],(225,240,255))  # hair
    halo = g.bone("halo",[0,30,0],"root")
    for i in range(6):
        a = 2*math.pi*i/6; g.cube(halo,[round(18*math.cos(a))-1,28,round(18*math.sin(a))-1],[2,8,2],COL["ice"][0], rot=[15,0,15])
g = humanoid("frost_queen", (200,230,250), (60,120,190), (232,251,255), (40,110,255), (232,251,255), queen, legs=False, bulk=-1)
qi = {**HUMAN_IDLE, "halo": rot({0.0:[0,0,0], 1.5:[0,180,0], 3.0:[0,360,0]}), "root": pos({0.0:[0,2,0], 1.5:[0,6,0], 3.0:[0,2,0]})}
g.save(boss_anims({"skirt": rot({0.0:[4,0,3], 0.6:[4,0,-3], 1.2:[4,0,3]}), "halo": rot({0.0:[0,0,0], 0.6:[0,180,0], 1.2:[0,360,0]})}, HUMAN_ATTACK, HUMAN_SPECIAL, qi))
def guardian(g):
    head, body = g.bones[2], g.bones[1]
    for x,t in ((-9,35),(7,-35)):
        g.cube(head,[x,40,-1],[2,12,2],(110,80,45), rot=[0,0,t]); g.cube(head,[x-2 if x<0 else x+2,46,-1],[2,7,2],(110,80,45), rot=[0,0,t*2])
    for p in ([-11,30,-3],[5,31,-2],[-3,32,3]): g.cube(body,p,[7,4,6],(70,150,55))
    for n,sx in (("right",-16),("left",8)):
        arm = next(b for b in g.bones if b["name"]==f"{n}_arm"); g.cube(arm,[sx,8,-4],[8,8,8],(110,80,45), rune((200,240,122)))
g = humanoid("nature_guardian", (105,115,100), (88,66,44), (60,110,50), (200,255,90), (120,255,110), guardian, bulk=2)
g.save(boss_anims(humanoid_walk(22,14), HUMAN_ATTACK, HUMAN_SPECIAL, HUMAN_IDLE))

g = Geo("thunder_dragon", 256); g.bone("root",[0,0,0]); body = g.bone("body",[0,18,0],"root")
purple, belly, gold = (70,50,130), (150,125,200), COL["lightning"][0]
g.cube(body,[-9,12,-14],[18,14,28],purple); g.cube(body,[-7,11,-12],[14,2,24],belly)
for z in range(-10,14,6): g.cube(body,[-1,26,z],[2,5,3],gold)
neck = g.bone("neck",[0,22,-14],"body",[-15,0,0]); g.cube(neck,[-5,18,-26],[10,10,13],purple)
head = g.bone("head",[0,24,-26],"neck",[15,0,0]); g.cube(head,[-7,19,-39],[14,11,13],purple)
g.cube(head,[-5,19,-49],[10,6,10],belly, face((255,240,80)))
for x in (-7,4): g.cube(head,[x,29,-30],[3,3,12],gold, rot=[25,0,0])
for x in (-6,3):
    for y in (26,): g.cube(head,[x,y,-40],[3,3,1],(255,250,140))
tail = "body"
for i in range(4):
    b = g.bone(f"tail{i}",[0,19,14+i*10],tail); w = 10-2*i
    g.cube(b,[-w//2,19-w//2,14+i*10],[w,w,11],purple); tail = f"tail{i}"
g.cube(g.bones[-1],[-5,18,53],[10,2,8],gold)
for n,s in (("right",-1),("left",1)):
    wing = g.bone(f"{n}_wing",[s*9,24,-6],"body"); x0 = 9 if s>0 else -35
    g.cube(wing,[x0,23,-8],[26,3,4],purple); g.cube(wing,[x0,24,-4],[26,1,18],(120,80,190))
    tip = g.bone(f"{n}_wingtip",[s*35,24,-6],f"{n}_wing"); x1 = 35 if s>0 else -59
    g.cube(tip,[x1,23,-8],[24,2,3],gold); g.cube(tip,[x1,24,-5],[24,1,14],(150,100,220))
    for part,z in (("front",-10),("hind",8)):
        leg = g.bone(f"{n}_{part}_leg",[s*7,14,z+3],"body"); g.cube(leg,[s*7-3,0,z],[6,14,6],purple); g.cube(leg,[s*7-3,0,z-3],[6,3,4],gold)
def flap(T, amp):
    q = {}
    for n,s in (("right",1),("left",-1)):
        q[f"{n}_wing"] = rot({0.0:[0,0,s*amp], T/2:[0,0,-s*amp], T:[0,0,s*amp]})
        q[f"{n}_wingtip"] = rot({0.0:[0,0,s*amp*0.6], T/2:[0,0,-s*amp*0.6], T:[0,0,s*amp*0.6]})
    for i in range(4): q[f"tail{i}"] = rot({0.0:[0,8,0], T/2:[3,-8,0], T:[0,8,0]})
    return q
dw = flap(1.2, 30)
for n,o in (("right_front_leg",1),("left_front_leg",-1),("right_hind_leg",-1),("left_hind_leg",1)):
    dw[n] = rot({0.0:[25*o,0,0], 0.6:[-25*o,0,0], 1.2:[25*o,0,0]})
g.save(boss_anims(dw, {"neck": rot({0.0:[0,0,0], 0.2:[-30,0,0], 0.4:[35,0,0], 0.7:[0,0,0]}), "head": rot({0.0:[0,0,0], 0.2:[-20,0,0], 0.4:[25,0,0], 0.7:[0,0,0]})},
    {**flap(0.7, 45), "neck": rot({0.0:[0,0,0], 0.6:[-40,0,0], 1.0:[20,0,0], 1.4:[0,0,0]}), "head": rot({0.0:[0,0,0], 0.6:[-25,0,0], 1.4:[0,0,0]})}, flap(3.0, 12)))

# ---------------- player keyframe animations (degrees / ticks) ----------------
def clip(name, length, loop=False, **bones):
    dump(f"animations/player/{name}.json", {"length": length, "loop": loop,
        "bones": {b: {str(t): v for t,v in k.items()} for b,k in bones.items()}})
Z = [0,0,0]
def cycle(T, a, b=None): return {0:a, T/2:b if b is not None else [-v for v in a], T:a}
clip("idle", 60, True, right_arm=cycle(60,[0,0,2],[0,0,4]), left_arm=cycle(60,[0,0,-2],[0,0,-4]), body=cycle(60,Z,[1,0,0]))
clip("walk", 13, True, body=cycle(13,[2,4,0],[2,-4,0]), right_arm=cycle(13,[0,0,5],[0,0,2]), left_arm=cycle(13,[0,0,-5],[0,0,-2]))
clip("run", 10, True, body=cycle(10,[12,6,0],[12,-6,0]), head=cycle(10,Z,Z), right_arm=cycle(10,[-18,0,8],[18,0,8]), left_arm=cycle(10,[18,0,-8],[-18,0,-8]))
clip("jump", 20, True, right_arm=cycle(20,[-30,0,25],[-38,0,30]), left_arm=cycle(20,[-30,0,-25],[-38,0,-30]), right_leg=cycle(20,[-18,0,3],[-22,0,3]), left_leg=cycle(20,[14,0,-3],[18,0,-3]))
clip("stance", 40, True, right_arm=cycle(40,[-38,-12,6],[-42,-12,6]), left_arm=cycle(40,[-22,18,-10],[-26,18,-10]), body=cycle(40,[4,-14,0],[5,-14,0]), right_leg=cycle(40,[-6,0,6],[-6,0,6]), left_leg=cycle(40,[8,0,-6],[8,0,-6]))
clip("land", 8, root={0:Z,2:[0,-2.5,0],8:Z}, body={0:Z,2:[16,0,0],8:Z}, right_arm={0:Z,2:[20,0,25],8:Z}, left_arm={0:Z,2:[20,0,-25],8:Z}, right_leg={0:Z,2:[-25,0,4],8:Z}, left_leg={0:Z,2:[-25,0,-4],8:Z})
clip("dash", 10, body={0:Z,3:[32,0,0],7:[28,0,0],10:Z}, right_arm={0:Z,3:[65,0,18],10:Z}, left_arm={0:Z,3:[65,0,-18],10:Z}, right_leg={0:Z,3:[-45,0,0],10:Z}, left_leg={0:Z,3:[45,0,0],10:Z})
clip("light_1", 11, right_arm={0:[-30,0,0],2:[-120,50,20],5:[-60,-60,0],11:[-30,-10,0]}, body={0:Z,2:[0,30,0],5:[6,-35,0],11:Z}, left_arm={0:Z,2:[-30,0,-10],5:[20,0,-20],11:Z}, head={0:Z,11:Z})
clip("light_2", 11, right_arm={0:[-30,0,0],2:[-80,-70,0],5:[-100,55,30],11:[-30,0,0]}, body={0:Z,2:[0,-32,0],5:[0,35,0],11:Z}, left_arm={0:Z,5:[-20,0,-30],11:Z})
clip("light_3", 14, right_arm={0:[-30,0,0],3:[-175,10,10],6:[-35,-20,0],10:[-30,-20,0],14:Z}, left_arm={0:Z,3:[-165,-15,-10],6:[-30,20,0],14:Z}, body={0:Z,3:[-14,0,0],6:[28,0,0],14:Z}, right_leg={0:Z,6:[-35,0,0],14:Z}, left_leg={0:Z,6:[25,0,0],14:Z}, root={0:Z,3:[0,1.5,0],6:[0,-1.5,0],14:Z})
clip("heavy", 22, right_arm={0:Z,7:[-185,15,25],10:[-20,-35,0],16:[-15,-35,0],22:Z}, left_arm={0:Z,7:[-170,-25,-20],10:[-25,30,0],22:Z}, body={0:Z,7:[-18,35,0],10:[35,-30,0],16:[30,-28,0],22:Z}, right_leg={0:Z,10:[-40,0,5],22:Z}, left_leg={0:Z,10:[30,0,-5],22:Z}, root={0:Z,7:[0,2,0],10:[0,-2.5,0],22:Z})
clip("spear_thrust", 10, right_arm={0:[-40,0,0],3:[-70,25,35],5:[-92,-5,0],10:[-40,0,0]}, left_arm={0:Z,3:[-70,-30,0],5:[-85,35,0],10:Z}, body={0:Z,3:[0,35,0],5:[14,-20,0],10:Z}, right_leg={0:Z,5:[-30,0,0],10:Z}, left_leg={0:Z,5:[28,0,0],10:Z})
clip("staff_cast", 16, right_arm={0:Z,5:[-160,-15,0],9:[-85,-5,0],16:Z}, left_arm={0:Z,5:[-120,30,0],9:[-85,15,0],16:Z}, body={0:Z,5:[-10,0,0],9:[12,0,0],16:Z})
clip("cast_fire", 16, right_arm={0:Z,6:[-20,45,75],8:[-95,-5,0],12:[-92,0,0],16:Z}, left_arm={0:Z,6:[-70,30,0],8:[20,0,-35],16:Z}, body={0:Z,6:[-6,35,0],8:[12,-18,0],16:Z})
clip("cast_ice", 16, right_arm={0:Z,5:[-60,-45,0],8:[-90,20,10],16:Z}, left_arm={0:Z,5:[-60,45,0],8:[-90,-20,-10],16:Z}, body={0:Z,5:[10,0,0],8:[-6,0,0],16:Z})
clip("cast_lightning", 16, right_arm={0:Z,6:[-178,0,8],8:[-95,-10,0],12:[-90,-10,0],16:Z}, head={0:Z,6:[-30,0,0],8:[5,0,0],16:Z}, left_arm={0:Z,6:[15,0,-30],16:Z}, root={0:Z,6:[0,1.5,0],8:[0,-1,0],16:Z})
clip("cast_nature", 18, right_arm={0:Z,6:[25,0,35],9:[-140,-10,20],18:Z}, left_arm={0:Z,6:[25,0,-35],9:[-140,10,-20],18:Z}, body={0:Z,6:[28,0,0],9:[-10,0,0],18:Z}, root={0:Z,6:[0,-2,0],9:[0,1,0],18:Z})
clip("ultimate", 40, right_arm={0:Z,8:[20,0,45],20:[-170,0,35],26:[-60,-20,15],34:[-55,-20,15],40:Z}, left_arm={0:Z,8:[20,0,-45],20:[-170,0,-35],26:[-60,20,-15],34:[-55,20,-15],40:Z}, head={0:Z,8:[20,0,0],20:[-35,0,0],26:[10,0,0],40:Z}, body={0:Z,8:[22,0,0],20:[-18,0,0],26:[26,0,0],40:Z}, right_leg={0:Z,20:[-12,0,10],26:[-35,0,8],40:Z}, left_leg={0:Z,20:[12,0,-10],26:[25,0,-8],40:Z}, root={0:Z,8:[0,-2,0],20:[0,9,0],26:[0,-2,0],40:Z})
clip("awakening", 36, right_arm={0:Z,12:[-10,0,80],24:[-20,0,135],36:Z}, left_arm={0:Z,12:[-10,0,-80],24:[-20,0,-135],36:Z}, head={0:Z,24:[-30,0,0],36:Z}, body={0:Z,24:[-12,0,0],36:Z}, root={0:Z,24:[0,7,0],36:Z})
clip("equip", 9, right_arm={0:Z,3:[-110,0,30],6:[-45,-20,0],9:[-35,-12,6]}, body={0:Z,3:[0,15,0],9:Z})

# ---------------- GUI icons ----------------
def glyph(d, kind, c):
    c = shade(c,1)
    P = lambda pts: d.polygon(pts, fill=c)
    if kind=="fire": P([(16,3),(24,14),(25,22),(20,29),(12,29),(7,22),(9,14),(13,18)])
    elif kind=="ice":
        for i in range(6):
            a = math.pi*i/3; x,y = 16+13*math.cos(a), 16+13*math.sin(a); d.line([(16,16),(x,y)], fill=c, width=3); d.ellipse([x-2,y-2,x+2,y+2], fill=c)
    elif kind=="lightning": P([(19,2),(7,18),(15,18),(11,30),(26,12),(17,12)])
    elif kind=="nature": P([(6,26),(5,14),(13,6),(27,4),(25,18),(17,26)]); d.line([(5,28),(22,9)], fill=(30,60,25,255), width=2)
    elif kind=="orb": d.ellipse([9,7,27,25], fill=c); d.line([(2,30),(12,22)], fill=c, width=4)
    elif kind=="dash":
        for x in (3,11,19): d.line([(x,7),(x+9,16),(x,25)], fill=c, width=4)
    elif kind=="storm":
        for x,h in ((6,14),(13,24),(21,18)): P([(x,29),(x+3,29-h),(x+7,29)])
    elif kind=="burst":
        P([(16+(15 if i%2==0 else 6)*math.cos(math.pi*i/8), 16+(15 if i%2==0 else 6)*math.sin(math.pi*i/8)) for i in range(16)])
    elif kind=="shard":
        for x in (4,13,22): P([(x+3,4),(x+7,14),(x+3,28),(x,14)])
    elif kind=="wall":
        for x,y in ((3,12),(12,6),(21,12)): d.rectangle([x,y,x+7,29], fill=c)
    elif kind=="ring":
        for r in (13,7): d.ellipse([16-r,16-r,16+r,16+r], outline=c, width=3)
    elif kind=="chain": d.line([(3,24),(10,8),(17,20),(22,6),(29,14)], fill=c, width=3); [d.ellipse([x-3,y-3,x+3,y+3], fill=c) for x,y in ((3,24),(17,20),(29,14))]
    elif kind=="crown": P([(4,26),(3,8),(11,17),(16,4),(21,17),(29,8),(28,26)])
    elif kind=="vine":
        d.line([(5,28),(14,22),(10,14),(20,10),(26,3)], fill=c, width=4); d.ellipse([15,17,23,23], fill=c)
    elif kind=="root":
        for x in (6,13,20,27): d.line([(16,4),(x,29)], fill=c, width=3)
    elif kind=="shield": P([(16,3),(28,8),(26,21),(16,30),(6,21),(4,8)])
def icon(name, e, kind):
    main, acc, dark = COL[e]; im = img(32,32); d = ImageDraw.Draw(im)
    d.ellipse([0,0,31,31], fill=shade(dark,0.8,235), outline=shade(acc,1))
    inner = img(32,32); glyph(ImageDraw.Draw(inner), kind, main); inner = inner.resize((24,24), Image.LANCZOS)
    im.alpha_composite(inner, (4,4)); im.save(path(f"textures/gui/{name}.png"))
SKILLS = {"fire":[("fireball","orb","Fireball"),("flame_dash","dash","Flame Dash"),("fire_storm","storm","Fire Storm"),("inferno","burst","Inferno")],
 "ice":[("ice_shard","shard","Ice Shard"),("frost_wall","wall","Frost Wall"),("freeze_field","ring","Freeze Field"),("absolute_zero","ice","Absolute Zero")],
 "lightning":[("thunder_bolt","lightning","Thunder Bolt"),("flash_step","dash","Flash Step"),("chain_lightning","chain","Chain Lightning"),("thunder_god","crown","Thunder God")],
 "nature":[("vine_strike","vine","Vine Strike"),("root_trap","root","Root Trap"),("nature_shield","shield","Nature Shield"),("gaia_awakening","burst","Gaia Awakening")]}
for e in EL:
    icon(f"element_{e}", e, e)
    for key,kind,_ in SKILLS[e]: icon(f"skill_{key}", e, kind)
Image.open(path("textures/gui/element_fire.png")).resize((128,128), Image.NEAREST).save(path("icon.png"))

# ---------------- sounds (synthesised) ----------------
SR = 44100
rng = np.random.default_rng(3)
def env(n, attack=0.01, power=2.0):
    a = max(1, int(SR*attack)); e = np.ones(n); e[:a] = np.linspace(0,1,a); e[a:] *= np.linspace(1,0,n-a)**power; return e
def tone(dur, f0, f1, shape="sin"):
    n = int(SR*dur); f = np.linspace(f0,f1,n); ph = 2*np.pi*np.cumsum(f)/SR
    w = np.sin(ph) if shape=="sin" else 2*(ph/(2*np.pi)%1)-1 if shape=="saw" else np.sign(np.sin(ph))
    return w*env(n)
def noise(dur, smooth=1, power=2.0):
    n = int(SR*dur); x = rng.uniform(-1,1,n)
    if smooth>1: x = np.convolve(x, np.ones(smooth)/smooth, "same")*math.sqrt(smooth)
    return x*env(n, power=power)
def mix(*parts):
    n = max(len(p) for p in parts); out = np.zeros(n)
    for p in parts: out[:len(p)] += p
    return out/max(1e-6, np.abs(out).max())*0.8
def chord(dur, freqs, step):
    out = []
    for i,f in enumerate(freqs): out.append(np.concatenate([np.zeros(int(SR*step*i)), tone(dur,f,f)+0.4*tone(dur,f*2,f*2)]))
    return mix(*out)
S = {"cast_fire": mix(noise(0.6,24), tone(0.5,120,320,"saw")*0.3), "cast_ice": chord(0.45,[1318,1760,2093,2637],0.05),
     "cast_lightning": mix(noise(0.4,1,3), tone(0.3,1800,90,"square")*0.6), "cast_nature": chord(0.5,[392,494,587,784],0.07),
     "impact_fire": mix(noise(0.8,60,3), tone(0.6,90,35)), "impact_ice": mix(noise(0.35,2,4), chord(0.3,[2100,2750,3300],0.02)),
     "impact_lightning": mix(noise(0.7,3,3), tone(0.7,70,30,"saw")), "impact_nature": mix(noise(0.3,30), tone(0.4,160,70)),
     "swing": mix(noise(0.22,8,1.5)), "heavy": mix(noise(0.45,18), tone(0.4,110,45)), "dash": mix(noise(0.3,14), tone(0.25,300,900)*0.25),
     "ultimate": mix(tone(1.8,50,400,"saw")*0.6, noise(1.8,40,0.7), chord(1.2,[220,330,440],0.2)),
     "level_up": chord(0.6,[523,659,784,1046],0.09), "awaken": mix(chord(1.3,[330,415,494,659],0.12), tone(1.4,80,240)*0.4),
     "boss_hurt": mix(tone(0.35,180,90,"saw"), noise(0.25,20)*0.5), "boss_death": mix(tone(2.5,200,30,"saw"), noise(2.5,50,1.2))}
for i,e in enumerate(EL):
    base = [70,140,95,60][i]
    S[f"boss_roar_{e}"] = mix(tone(1.2,base*2,base,"saw"), tone(1.2,base*2.03,base*0.97,"saw"), noise(1.2,[30,6,4,70][i])*0.7)
for name,data in S.items():
    wav = path(f"sounds/{name}.wav")
    with wave.open(wav,"wb") as w:
        w.setnchannels(1); w.setsampwidth(2); w.setframerate(SR); w.writeframes((data*32767).astype(np.int16).tobytes())
    subprocess.run(["ffmpeg","-loglevel","error","-y","-i",wav,"-c:a","libvorbis","-q:a","3",path(f"sounds/{name}.ogg")], check=True)
    os.remove(wav)
dump("sounds.json", {n: {"sounds": [f"elementalpower:{n}"]} for n in S})

# ---------------- language ----------------
def title(s): return s.replace("_"," ").title()
def lang(ms):
    L = {"itemGroup.elementalpower": "Elemental Power", "category.elementalpower": "Elemental Power"}
    keys = {"skill1":("Skill 1","Kemahiran 1"),"skill2":("Skill 2","Kemahiran 2"),"skill3":("Skill 3","Kemahiran 3"),"skill4":("Ultimate","Ultimate"),
            "heavy":("Heavy Attack","Serangan Berat"),"dash":("Dash","Dash"),"stance":("Combat Stance","Mod Tempur"),"target":("Lock Target","Kunci Sasaran"),
            "skills":("Skill Menu","Menu Kemahiran"),"elements":("Element Selection","Pilih Elemen"),"forge":("Elemental Forge","Bengkel Elemen")}
    for k,(en,m) in keys.items(): L[f"key.elementalpower.{k}"] = m if ms else en
    for e in EL:
        for n in ["core","shard","helmet","chestplate","leggings","boots"]: L[f"item.elementalpower.{e}_{n}"] = title(f"{'lightning' if e=='lightning' else e}_{n}")
        L[f"block.elementalpower.{e}_ore"] = title(e)+" Ore"; L[f"block.elementalpower.{e}_altar"] = title(e)+" Altar"
        for key,_,name in SKILLS[e]: L[f"skill.elementalpower.{key}"] = name
    for n in list(WEAPONS)+[]: L[f"item.elementalpower.{n}"] = title(n)
    for n in ["infernal_king","frost_queen","thunder_dragon","nature_guardian","fire_orb","ice_shard","ice_spike","thunder_pillar","vine"]:
        L[f"entity.elementalpower.{n}"] = title(n)
    return L
dump("lang/en_us.json", lang(False)); dump("lang/ms_my.json", lang(True))
print("assets generated")
