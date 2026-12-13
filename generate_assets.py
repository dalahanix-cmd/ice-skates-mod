import os, json, zlib, struct

def make_png(path, w, h, pixels):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    raw = bytearray()
    for y in range(h):
        raw.append(0)
        for x in range(w):
            raw.extend(pixels[y][x])
    def chunk(tag, data):
        return struct.pack("!I", len(data)) + tag + data + struct.pack("!I", zlib.crc32(tag + data) & 0xffffffff)
    ihdr = struct.pack("!IIBBBBB", w, h, 8, 6, 0, 0, 0)
    png = b"\x89PNG\r\n\x1a\n" + chunk(b"IHDR", ihdr) + chunk(b"IDAT", zlib.compress(bytes(raw))) + chunk(b"IEND", b"")
    with open(path, "wb") as f:
        f.write(png)

def write_json(path, obj):
    os.makedirs(os.path.dirname(path), exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(obj, f, ensure_ascii=False, indent=2)

T = (0, 0, 0, 0)
WL = (255, 255, 255, 255)
WM = (220, 222, 228, 255)
WD = (175, 178, 188, 255)
SOLE = (45, 42, 48, 255)
LACE = (245, 245, 250, 255)
LBG = (90, 92, 100, 255)
STEEL = (135, 148, 165, 255)
EDGE = (215, 230, 245, 255)
PAP = (235, 225, 200, 255)
PAPB = (195, 180, 150, 255)

boot = [[T]*16 for _ in range(16)]
for y in range(2, 11):
    for x in range(4, 9):
        boot[y][x] = WD if (x == 4 or y == 2) else (WL if x == 7 else WM)
for y in range(8, 11):
    for x in range(9, 14):
        boot[y][x] = WD if y == 10 else (WL if y == 8 else WM)
make_png("src/main/resources/assets/iceskates/textures/item/ice_skates.png", 16, 16, boot)

over = [[T]*16 for _ in range(16)]
for y in (4, 6, 8): over[y][8] = LACE
for x in range(4, 14): over[11][x] = SOLE
for x in (5, 11): over[12][x] = STEEL
for x in range(3, 15): over[13][x] = EDGE
over[12][14] = EDGE
make_png("src/main/resources/assets/iceskates/textures/item/ice_skates_overlay.png", 16, 16, over)

abase = [[T]*64 for _ in range(32)]
for y in range(16, 26):
    for x in range(0, 28):
        abase[y][x] = WD if (x % 4 == 0 or y % 4 == 0) else (WL if x % 4 == 2 else WM)
make_png("src/main/resources/assets/iceskates/textures/models/armor/skates_layer_1.png", 64, 32, abase)

aover = [[T]*64 for _ in range(32)]
for y in range(20, 26):
    aover[y][5] = LACE if y % 2 == 0 else LBG
    aover[y][6] = LACE if y % 2 == 0 else LBG
for y in range(18, 22): aover[y][19] = LACE if y % 2 == 0 else LBG
for y in range(16, 24):
    for x in range(32, 64): aover[y][x] = SOLE
for y in range(23, 32):
    for x in range(0, 64):
        aover[y][x] = EDGE if y >= 30 else STEEL
make_png("src/main/resources/assets/iceskates/textures/models/armor/skates_layer_1_overlay.png", 64, 32, aover)
patterns = {
    "lightning": ("Lightning Pattern", "Узор: Молния", "minecraft:redstone", (
        "..XX",
        ".XX.",
        "XXXX",
        ".XX.",
        "XX.."
    )),
    "star": ("Star Pattern", "Узор: Звезда", "minecraft:glowstone_dust", (
        ".XX.",
        "XXXX",
        ".XX.",
        "X..X",
        "...."
    )),
    "stripes": ("Stripes Pattern", "Узор: Полосы", "minecraft:string", (
        "XXXX",
        "....",
        "XXXX",
        "....",
        "XXXX"
    )),
    "skull": ("Skull Pattern", "Узор: Череп", "minecraft:bone", (
        ".XX.",
        "X..X",
        "XXXX",
        ".XX.",
        "...."
    )),
    "heart": ("Heart Pattern", "Узор: Сердечко", "minecraft:sweet_berries", (
        "X..X",
        "XXXX",
        "XXXX",
        ".XX.",
        "...."
    )),
    "feather": ("Feather Pattern", "Узор: Перо", "minecraft:feather", (
        "..XX",
        ".XXX",
        "XXX.",
        "XX..",
        "X..."
    )),
    "creeper": ("Creeper Pattern", "Узор: Голова крипера", "minecraft:gunpowder", (
        "X..X",
        "....",
        ".XX.",
        "XXXX",
        "X..X"
    )),
    "pumpkin": ("Pumpkin Pattern", "Узор: Тыква", "minecraft:pumpkin", (
        ".XX.",
        "X..X",
        "XXXX",
        "X..X",
        ".XX."
    ))
}

card = [[T]*16 for _ in range(16)]
for y in range(2, 14):
    for x in range(3, 13): card[y][x] = PAPB if (x in (3, 12) or y in (2, 13)) else PAP
make_png("src/main/resources/assets/iceskates/textures/item/pattern_base.png", 16, 16, card)

dyeable = ["iceskates:ice_skates"]
en = {"item.iceskates.ice_skates": "Ice Skates", "tooltip.iceskates.pattern": "Pattern: %s"}
ru = {"item.iceskates.ice_skates": "Коньки", "tooltip.iceskates.pattern": "Узор: %s"}

for pid, (ename, rname, ing, grid) in patterns.items():
    iid = f"pattern_{pid}"
    dyeable.append(f"iceskates:{iid}")
    en[f"item.iceskates.{iid}"] = ename
    ru[f"item.iceskates.{iid}"] = rname
    en[f"pattern.iceskates.{pid}"] = ename.replace(" Pattern", "")
    ru[f"pattern.iceskates.{pid}"] = rname.replace("Узор: ", "")

    # Иконка трафарета 16x16 (увеличиваем сетку 4x5 в 2 раза -> 8x10 по центру свитка)
    iover = [[T]*16 for _ in range(16)]
    for gy in range(5):
        for gx in range(4):
            if grid[gy][gx] == "X":
                for dy in (0, 1):
                    for dx in (0, 1):
                        iover[3 + gy * 2 + dy][4 + gx * 2 + dx] = WL

    # Текстура узора 16x16 строго по UV-координатам внешней стороны правого (X=0..3) и левого (X=8..11) ботинка
    apat = [[T]*16 for _ in range(16)]
    for gy in range(5):
        for gx in range(4):
            if grid[gy][gx] == "X":
                apat[4 + gy][3 - gx] = WL
                apat[4 + gy][11 - gx] = WL

    make_png(f"src/main/resources/assets/iceskates/textures/item/{iid}_overlay.png", 16, 16, iover)
    make_png(f"src/main/resources/assets/iceskates/textures/models/armor/pattern_{pid}.png", 16, 16, apat)
    write_json(f"src/main/resources/assets/iceskates/models/item/{iid}.json", {"parent": "minecraft:item/generated", "textures": {"layer0": "iceskates:item/pattern_base", "layer1": f"iceskates:item/{iid}_overlay"}})
    write_json(f"src/main/resources/data/iceskates/recipe/{iid}.json", {"type": "minecraft:crafting_shapeless", "category": "misc", "ingredients": [{"item": "minecraft:paper"}, {"item": ing}], "result": {"id": f"iceskates:{iid}", "count": 1}})

write_json("src/main/resources/data/minecraft/tags/item/dyeable.json", {"replace": False, "values": dyeable})
write_json("src/main/resources/assets/iceskates/lang/en_us.json", en)
write_json("src/main/resources/assets/iceskates/lang/ru_ru.json", ru)
