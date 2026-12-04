#!/usr/bin/env python3
"""
Deterministic Vanilla+ asset, audio (.ogg), model, blockstate, and RU/EN localization generator
for Winterheart (Minecraft 1.21.1).
Requires: Pillow (PIL) and vorbis-tools (oggenc).
"""

import json
import math
import os
import random
import struct
import subprocess
import tempfile
import wave
from pathlib import Path
from PIL import Image, ImageDraw

ROOT = Path(__file__).resolve().parent.parent
ASSETS = ROOT / "src" / "main" / "resources" / "assets" / "winterheart"


def write_json(path: Path, data: dict):
    path.parent.mkdir(parents=True, exist_ok=True)
    with open(path, "w", encoding="utf-8") as f:
        json.dump(data, f, indent=2, ensure_ascii=False)
        f.write("\n")


def save_png(path: Path, img: Image.Image):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.save(path, "PNG")


def px(img: Image.Image, x: int, y: int, rgba):
    if 0 <= x < img.width and 0 <= y < img.height:
        img.putpixel((x, y), rgba)


def noisy_fill(size: int, base_rgb, variance: int, seed: int, height: int = None) -> Image.Image:
    h = size if height is None else height
    rng = random.Random(seed)
    img = Image.new("RGBA", (size, h))
    r0, g0, b0 = base_rgb
    for y in range(h):
        for x in range(size):
            d = rng.randint(-variance, variance)
            px(img, x, y, (
                max(0, min(255, r0 + d)),
                max(0, min(255, g0 + d)),
                max(0, min(255, b0 + d)),
                255,
            ))
    return img


def gen_block_textures():
    tdir = ASSETS / "textures" / "block"
    rng = random.Random(42)

    # 1. Frostwood Log (side + top)
    log_side = noisy_fill(16, (78, 92, 108), 8, 101)
    for x in (2, 5, 9, 13):
        for y in range(16):
            if rng.random() < 0.75:
                px(log_side, x, y, (56, 68, 82, 255))
            if y % 3 == 0 and rng.random() < 0.4:
                px(log_side, x + 1, y, (175, 205, 224, 255)) # rime frost streaks
    save_png(tdir / "frostwood_log.png", log_side)

    log_top = noisy_fill(16, (186, 206, 218), 6, 102)
    for x in range(16):
        for y in range(16):
            if x in (0, 15) or y in (0, 15):
                px(log_top, x, y, (68, 82, 98, 255))
            elif x in (3, 12) or y in (3, 12):
                px(log_top, x, y, (148, 172, 188, 255))
    save_png(tdir / "frostwood_log_top.png", log_top)

    # 2. Stripped Frostwood Log
    stripped = noisy_fill(16, (176, 198, 212), 7, 103)
    for y in range(16):
        for x in (3, 8, 12):
            px(stripped, x, y, (152, 176, 192, 255))
    save_png(tdir / "stripped_frostwood_log.png", stripped)

    # 3. Frostwood Planks
    planks = noisy_fill(16, (168, 192, 208), 6, 104)
    for y in (0, 4, 8, 12):
        for x in range(16):
            px(planks, x, y, (124, 148, 166, 255))
    for x, y in [(4, 1), (4, 2), (4, 3), (11, 5), (11, 6), (11, 7), (7, 9), (7, 10), (7, 11), (13, 13), (13, 14)]:
        px(planks, x, y, (132, 156, 174, 255))
    save_png(tdir / "frostwood_planks.png", planks)

    # 4. Frostwood Leaves (transparent cutout pixels + silver-teal pine needles + snow tips)
    leaves = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    for y in range(16):
        for x in range(16):
            v = rng.random()
            if v < 0.20:
                continue
            elif v < 0.36:
                px(leaves, x, y, (218, 238, 246, 255)) # frost dusted needle
            elif v < 0.72:
                px(leaves, x, y, (68, 122, 128, 255))
            else:
                px(leaves, x, y, (46, 92, 100, 255))
    save_png(tdir / "frostwood_leaves.png", leaves)

    # 5. Frostwood Sapling
    sapling = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(sapling)
    d.line([(8, 15), (8, 5)], fill=(86, 98, 112, 255), width=2)
    d.polygon([(8, 2), (4, 8), (12, 8)], fill=(68, 126, 132, 255))
    d.polygon([(8, 5), (3, 11), (13, 11)], fill=(54, 108, 116, 255))
    px(sapling, 8, 2, (220, 242, 250, 255))
    px(sapling, 6, 6, (215, 238, 248, 255))
    px(sapling, 10, 9, (215, 238, 248, 255))
    save_png(tdir / "frostwood_sapling.png", sapling)

    # 6. Frost Sand
    fsand = noisy_fill(16, (214, 230, 238), 10, 105)
    for i in range(18):
        px(fsand, rng.randint(0, 15), rng.randint(0, 15), (170, 206, 226, 255))
    save_png(tdir / "frost_sand.png", fsand)

    # 7. Froststone Bricks & Carved Froststone
    bricks = noisy_fill(16, (108, 134, 154), 7, 106)
    for y in (0, 8):
        for x in range(16):
            px(bricks, x, y, (72, 94, 114, 255))
    for y in range(1, 8):
        px(bricks, 8, y, (72, 94, 114, 255))
    for y in range(9, 16):
        px(bricks, 0, y, (72, 94, 114, 255))
    save_png(tdir / "froststone_bricks.png", bricks)

    carved = noisy_fill(16, (98, 124, 146), 6, 107)
    d = ImageDraw.Draw(carved)
    d.rectangle([1, 1, 14, 14], outline=(62, 84, 104, 255))
    d.rectangle([4, 4, 11, 11], outline=(146, 212, 238, 255))
    d.rectangle([6, 6, 9, 9], fill=(182, 238, 255, 255))
    save_png(tdir / "carved_froststone.png", carved)

    # 8. Geothermal Vent
    vent = noisy_fill(16, (58, 62, 70), 8, 108)
    d = ImageDraw.Draw(vent)
    d.ellipse([4, 4, 11, 11], fill=(28, 30, 36, 255), outline=(110, 130, 142, 255))
    d.ellipse([6, 6, 9, 9], fill=(228, 138, 52, 255))
    save_png(tdir / "geothermal_vent.png", vent)

    # 9. Lantern Berry Bush stages 0..3
    for stage in range(4):
        bush = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        bd = ImageDraw.Draw(bush)
        radius = 3 + stage
        cx, cy = 8, 15 - radius
        bd.ellipse([cx - radius, cy - radius, cx + radius, 15], fill=(48, 96, 86, 255))
        bd.ellipse([cx - radius + 1, cy - radius + 1, cx + radius - 1, 14], fill=(64, 118, 106, 255))
        if stage >= 2:
            berry_col = (255, 194, 72, 255) if stage == 3 else (220, 145, 58, 255)
            for bx, by in [(6, 9), (10, 10), (8, 7), (5, 12), (11, 12)][: stage + 1]:
                px(bush, bx, by, berry_col)
                px(bush, bx, by - 1, (255, 236, 150, 255))
        save_png(tdir / f"lantern_berry_bush_stage{stage}.png", bush)

    # 10. Winter Hearth (stone frame + glowing ember front)
    hearth_stone = noisy_fill(16, (94, 102, 112), 7, 109)
    save_png(tdir / "winter_hearth_side.png", hearth_stone)

    hearth_unlit = hearth_stone.copy()
    d = ImageDraw.Draw(hearth_unlit)
    d.rectangle([3, 4, 12, 13], fill=(32, 34, 40, 255))
    d.rectangle([4, 11, 11, 13], fill=(92, 64, 44, 255))
    save_png(tdir / "winter_hearth_front.png", hearth_unlit)

    hearth_lit = hearth_stone.copy()
    d = ImageDraw.Draw(hearth_lit)
    d.rectangle([3, 4, 12, 13], fill=(42, 22, 14, 255))
    d.polygon([(5, 13), (8, 6), (11, 13)], fill=(255, 122, 24, 255))
    d.polygon([(6, 13), (8, 8), (10, 13)], fill=(255, 222, 82, 255))
    save_png(tdir / "winter_hearth_front_lit.png", hearth_lit)

    # 11. Hearth Kettle
    kettle = noisy_fill(16, (162, 104, 62), 8, 110)
    d = ImageDraw.Draw(kettle)
    d.rectangle([0, 0, 15, 2], fill=(82, 86, 94, 255))
    d.rectangle([4, 5, 11, 7], fill=(208, 142, 82, 255))
    save_png(tdir / "hearth_kettle.png", kettle)

    kettle_top = noisy_fill(16, (72, 76, 84), 5, 111)
    d = ImageDraw.Draw(kettle_top)
    d.ellipse([3, 3, 12, 12], fill=(224, 144, 62, 255))
    save_png(tdir / "hearth_kettle_top.png", kettle_top)

    # 12. Frost Chime (cutout hanging chime)
    chime = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(chime)
    d.rectangle([7, 0, 8, 3], fill=(154, 182, 202, 255))
    d.rectangle([3, 3, 12, 5], fill=(124, 152, 174, 255))
    for cx, h, col in [(4, 13, (176, 116, 68, 255)), (7, 15, (148, 224, 250, 255)), (11, 12, (176, 116, 68, 255))]:
        d.line([(cx, 6), (cx, h)], fill=col, width=2)
    save_png(tdir / "frost_chime.png", chime)

    # 13. Carved Winter Lantern & Hearth Lantern
    for name, frame_col, glow_col in [
        ("carved_winter_lantern", (76, 94, 112, 255), (144, 232, 255, 255)),
        ("hearth_lantern", (132, 92, 46, 255), (255, 198, 86, 255)),
    ]:
        limg = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(limg)
        d.line([(7, 0), (7, 3)], fill=frame_col, width=2)
        d.rectangle([4, 3, 11, 14], fill=frame_col)
        d.rectangle([5, 5, 10, 12], fill=glow_col)
        d.line([(7, 5), (7, 12)], fill=frame_col, width=1)
        save_png(tdir / f"{name}.png", limg)

    # 14. Offering Table
    otop = planks.copy()
    d = ImageDraw.Draw(otop)
    d.rectangle([3, 3, 12, 12], fill=(176, 56, 58, 255), outline=(238, 196, 92, 255))
    save_png(tdir / "offering_table_top.png", otop)

    oside = planks.copy()
    d = ImageDraw.Draw(oside)
    d.rectangle([2, 0, 13, 3], fill=(176, 56, 58, 255))
    d.rectangle([2, 3, 13, 4], fill=(238, 196, 92, 255))
    save_png(tdir / "offering_table_side.png", oside)


def gen_item_textures():
    idir = ASSETS / "textures" / "item"

    def make_berry(name, col1, col2):
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        d.line([(8, 2), (10, 5)], fill=(62, 112, 86, 255), width=1)
        d.ellipse([3, 6, 9, 12], fill=col1)
        d.ellipse([7, 7, 13, 13], fill=col1)
        d.ellipse([5, 4, 10, 9], fill=col2)
        px(img, 6, 5, (255, 248, 210, 255))
        save_png(idir / f"{name}.png", img)

    make_berry("lantern_berries", (245, 152, 42, 255), (255, 212, 92, 255))

    # Ember Heart Log
    elog = noisy_fill(16, (88, 72, 68), 6, 201)
    d = ImageDraw.Draw(elog)
    d.rectangle([0, 0, 15, 15], outline=(46, 52, 64, 255))
    d.ellipse([4, 4, 11, 11], fill=(255, 148, 42, 255))
    d.ellipse([6, 6, 9, 9], fill=(255, 232, 136, 255))
    save_png(idir / "ember_heart_log.png", elog)

    # Warmth Bundle
    wb = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(wb)
    d.ellipse([3, 5, 12, 14], fill=(178, 68, 66, 255), outline=(120, 38, 40, 255))
    d.rectangle([5, 3, 10, 6], fill=(224, 186, 118, 255))
    d.line([(6, 6), (9, 6)], fill=(255, 214, 96, 255), width=1)
    save_png(idir / "warmth_bundle.png", wb)

    # Ancient Rime Shard
    shard = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(shard)
    d.polygon([(8, 1), (12, 7), (9, 14), (4, 8)], fill=(122, 222, 252, 255), outline=(62, 148, 198, 255))
    d.line([(8, 2), (7, 12)], fill=(215, 248, 255, 255))
    save_png(idir / "ancient_rime_shard.png", shard)

    # Lanterner Ember
    lemb = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(lemb)
    d.ellipse([3, 3, 12, 12], fill=(255, 138, 38, 255))
    d.ellipse([5, 5, 10, 10], fill=(255, 228, 110, 255))
    px(lemb, 7, 7, (255, 255, 235, 255))
    save_png(idir / "lanterner_ember.png", lemb)

    # Glacier Core
    core = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(core)
    d.polygon([(8, 1), (14, 8), (8, 14), (2, 8)], fill=(72, 178, 232, 255), outline=(36, 98, 152, 255))
    d.polygon([(8, 4), (11, 8), (8, 11), (5, 8)], fill=(198, 248, 255, 255))
    save_png(idir / "glacier_core.png", core)

    # Frost Stag Antler Shard
    ant = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(ant)
    d.line([(4, 13), (11, 3)], fill=(210, 236, 248, 255), width=2)
    d.line([(8, 8), (5, 4)], fill=(168, 218, 238, 255), width=2)
    d.line([(9, 6), (13, 6)], fill=(168, 218, 238, 255), width=1)
    save_png(idir / "frost_stag_antler_shard.png", ant)

    # Drinks & Foods
    for name, liq in [
        ("spiced_berry_brew", (206, 74, 64, 255)),
        ("hearth_honey_draft", (245, 178, 44, 255)),
    ]:
        bot = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(bot)
        d.rectangle([6, 2, 9, 5], fill=(162, 118, 76, 255))
        d.rectangle([4, 6, 11, 14], fill=(208, 232, 244, 255), outline=(126, 158, 182, 255))
        d.rectangle([5, 8, 10, 13], fill=liq)
        save_png(idir / f"{name}.png", bot)

    stew = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(stew)
    d.chord([2, 6, 13, 14], 0, 180, fill=(138, 92, 56, 255))
    d.ellipse([3, 6, 12, 10], fill=(214, 138, 62, 255))
    px(stew, 6, 8, (255, 206, 84, 255))
    px(stew, 9, 7, (176, 72, 52, 255))
    save_png(idir / "wayfarer_stew.png", stew)

    flat = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(flat)
    d.ellipse([2, 4, 13, 12], fill=(216, 164, 96, 255), outline=(154, 108, 56, 255))
    d.ellipse([5, 6, 10, 9], fill=(242, 248, 255, 255))
    px(flat, 7, 7, (250, 168, 52, 255))
    save_png(idir / "frost_flatbread.png", flat)

    # Winter Attire Armor Items
    def make_armor(name, shapes):
        img = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(img)
        for kind, coords, col in shapes:
            if kind == "rect":
                d.rectangle(coords, fill=col)
        save_png(idir / f"{name}.png", img)

    wool = (72, 108, 138, 255)
    trim = (232, 240, 246, 255)
    leather = (132, 92, 62, 255)
    make_armor("winter_hood", [("rect", [3, 2, 12, 12], wool), ("rect", [5, 5, 10, 10], (32, 44, 58, 255)), ("rect", [3, 2, 12, 3], trim)])
    make_armor("winter_coat", [("rect", [2, 2, 13, 14], wool), ("rect", [5, 2, 10, 14], leather), ("rect", [2, 12, 13, 14], trim)])
    make_armor("winter_leggings", [("rect", [3, 2, 12, 6], wool), ("rect", [3, 6, 6, 14], wool), ("rect", [9, 6, 12, 14], wool), ("rect", [3, 13, 6, 14], trim), ("rect", [9, 13, 12, 14], trim)])
    make_armor("winter_boots", [("rect", [2, 7, 6, 14], leather), ("rect", [9, 7, 13, 14], leather), ("rect", [2, 7, 6, 9], trim), ("rect", [9, 7, 13, 9], trim)])

    # Eternal Hearth Lantern
    el = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(el)
    d.line([(7, 1), (8, 3)], fill=(238, 198, 72, 255), width=2)
    d.rectangle([4, 3, 11, 14], fill=(214, 166, 54, 255))
    d.rectangle([5, 5, 10, 12], fill=(255, 214, 88, 255))
    d.rectangle([6, 7, 9, 10], fill=(255, 250, 200, 255))
    save_png(idir / "eternal_hearth_lantern.png", el)

    # Horn of Calm
    horn = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(horn)
    d.polygon([(3, 12), (7, 13), (13, 4), (11, 2)], fill=(208, 236, 248, 255), outline=(78, 142, 182, 255))
    d.line([(10, 4), (12, 6)], fill=(122, 224, 255, 255), width=2)
    save_png(idir / "horn_of_calm.png", horn)

    # Rime Compass (16 directional frames 00..15)
    for i in range(16):
        c = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(c)
        d.ellipse([2, 2, 13, 13], fill=(56, 86, 114, 255), outline=(146, 212, 238, 255))
        d.ellipse([4, 4, 11, 11], fill=(28, 48, 68, 255))
        angle = (i / 16.0) * 2.0 * math.pi - math.pi / 2.0
        nx = 8 + round(math.cos(angle) * 3.5)
        ny = 8 + round(math.sin(angle) * 3.5)
        d.line([(8, 8), (nx, ny)], fill=(122, 242, 255, 255), width=1)
        px(c, 8, 8, (255, 210, 96, 255))
        save_png(idir / f"rime_compass_{i:02d}.png", c)

    # Spawn eggs (reuse crisp oval template)
    for name, c1, c2 in [
        ("frost_stag_spawn_egg", (230, 242, 250, 255), (103, 200, 217, 255)),
        ("blizzard_lanterner_spawn_egg", (57, 77, 99, 255), (245, 179, 66, 255)),
        ("rime_sprite_spawn_egg", (140, 227, 255, 255), (47, 102, 144, 255)),
        ("glacier_warden_spawn_egg", (43, 66, 87, 255), (153, 230, 255, 255)),
    ]:
        egg = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
        d = ImageDraw.Draw(egg)
        d.ellipse([4, 2, 11, 14], fill=c1, outline=(32, 42, 52, 255))
        d.ellipse([5, 5, 7, 7], fill=c2)
        d.ellipse([8, 8, 10, 11], fill=c2)
        save_png(idir / f"{name}.png", egg)


def gen_misc_textures():
    # Particles (16x16)
    pdir = ASSETS / "textures" / "particle"
    fp = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(fp)
    d.ellipse([4, 2, 11, 8], fill=(255, 255, 255, 230))
    d.ellipse([5, 10, 10, 14], fill=(255, 255, 255, 220))
    save_png(pdir / "footprint.png", fp)

    emb = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(emb)
    d.ellipse([4, 4, 11, 11], fill=(255, 186, 62, 240))
    d.ellipse([6, 6, 9, 9], fill=(255, 248, 198, 255))
    save_png(pdir / "hearth_ember.png", emb)

    snowp = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(snowp)
    d.ellipse([5, 5, 10, 10], fill=(242, 250, 255, 240))
    save_png(pdir / "frost_wind_snow.png", snowp)

    steam = Image.new("RGBA", (16, 16), (0, 0, 0, 0))
    d = ImageDraw.Draw(steam)
    d.ellipse([3, 4, 12, 12], fill=(240, 246, 250, 175))
    save_png(pdir / "geothermal_steam.png", steam)

    # Mob Effect Icons (18x18)
    edir = ASSETS / "textures" / "mob_effect"
    for name, bg, fg in [
        ("chilled", (98, 176, 226, 255), (232, 248, 255, 255)),
        ("cozy", (212, 124, 48, 255), (255, 232, 122, 255)),
        ("guides_blessing", (66, 186, 176, 255), (218, 255, 246, 255)),
    ]:
        ico = Image.new("RGBA", (18, 18), (0, 0, 0, 0))
        d = ImageDraw.Draw(ico)
        d.rectangle([1, 1, 16, 16], fill=bg, outline=(36, 48, 62, 255))
        d.ellipse([5, 5, 12, 12], fill=fg)
        save_png(edir / f"{name}.png", ico)

    # Armor Layer Textures (64x32)
    adir = ASSETS / "textures" / "models" / "armor"
    for layer_name, base_col, trim_col in [
        ("winter_attire_layer_1", (72, 108, 138, 255), (232, 240, 246, 255)),
        ("winter_attire_layer_2", (64, 96, 124, 255), (222, 234, 242, 255)),
    ]:
        arm = Image.new("RGBA", (64, 32), base_col)
        d = ImageDraw.Draw(arm)
        for x in range(0, 64, 4):
            d.line([(x, 0), (x, 31)], fill=(60, 92, 118, 255))
        d.rectangle([0, 12, 63, 14], fill=trim_col)
        d.rectangle([0, 28, 63, 30], fill=trim_col)
        save_png(adir / f"{layer_name}.png", arm)

    # Villager Profession Texture (64x64)
    vprof = Image.new("RGBA", (64, 64), (0, 0, 0, 0))
    d = ImageDraw.Draw(vprof)
    d.rectangle([16, 20, 44, 52], fill=(168, 56, 56, 230))
    d.rectangle([16, 48, 44, 52], fill=(238, 242, 246, 240))
    d.rectangle([18, 24, 34, 34], fill=(242, 198, 92, 240))
    save_png(ASSETS / "textures" / "entity" / "villager" / "profession" / "hearthkeeper.png", vprof)

    # Entity Skins
    ent_dir = ASSETS / "textures" / "entity"
    # Frost Stag: snowy white fur, cyan glowing runes/antlers at non-overlapping U:50..62, dark/cyan eyes
    stag = noisy_fill(64, (236, 244, 250), 6, 301)
    sd = ImageDraw.Draw(stag)
    sd.rectangle([50, 0, 62, 19], fill=(122, 224, 246, 255)) # antler UV region (50..62, 0..20)
    sd.rectangle([22, 26, 25, 28], fill=(72, 214, 232, 255)) # glowing eyes accent
    sd.rectangle([27, 32, 28, 33], fill=(42, 192, 220, 255))
    sd.rectangle([31, 32, 32, 33], fill=(42, 192, 220, 255))
    save_png(ent_dir / "frost_stag.png", stag)

    # Blizzard Lanterner: slate-navy winter cloak, bright golden lantern UV
    lant = noisy_fill(64, (48, 66, 86), 8, 302)
    ld = ImageDraw.Draw(lant)
    ld.rectangle([44, 0, 62, 16], fill=(255, 196, 72, 255)) # lantern UV
    ld.rectangle([10, 2, 16, 6], fill=(255, 212, 110, 255)) # warm eyes under hood
    save_png(ent_dir / "blizzard_lanterner.png", lant)

    # Rime Sprite: bright icy turquoise crystal body
    sprite = noisy_fill(64, (132, 224, 252), 12, 303)
    spd = ImageDraw.Draw(sprite)
    spd.rectangle([0, 15, 20, 22], fill=(214, 248, 255, 255)) # horns
    spd.rectangle([8, 9, 13, 12], fill=(255, 255, 255, 255)) # mischievous glowing eyes
    save_png(ent_dir / "rime_sprite.png", sprite)

    # Glacier Warden (64x128): carved dark froststone & glowing cyan glacier core matching non-overlapping UVs
    warden = noisy_fill(64, (64, 92, 118), 9, 304, height=128)
    wd = ImageDraw.Draw(warden)
    # Head face (U:9..18, V:9..17): glowing cyan eyes
    wd.rectangle([10, 12, 12, 13], fill=(166, 244, 255, 255))
    wd.rectangle([15, 12, 17, 13], fill=(166, 244, 255, 255))
    # Frost horns (U:36..48, V:0..16)
    wd.rectangle([36, 0, 48, 16], fill=(166, 238, 255, 255))
    # Torso front (U:11..29, V:28..46): glowing glacier core
    wd.rectangle([16, 33, 24, 41], fill=(102, 214, 248, 255))
    wd.rectangle([18, 35, 22, 39], fill=(178, 248, 255, 255))
    # Arm frost runes (left_arm 0,46; right_arm 26,46)
    wd.rectangle([7, 58, 12, 65], fill=(134, 226, 252, 255))
    wd.rectangle([33, 58, 38, 65], fill=(134, 226, 252, 255))
    save_png(ent_dir / "glacier_warden.png", warden)

    # Mod Icon (64x64)
    icon = noisy_fill(64, (28, 46, 68), 6, 401)
    idraw = ImageDraw.Draw(icon)
    idraw.rectangle([4, 4, 59, 59], outline=(146, 218, 246, 255), width=3)
    idraw.polygon([(32, 12), (52, 50), (12, 50)], fill=(58, 86, 112, 255), outline=(182, 236, 255, 255))
    idraw.polygon([(32, 24), (44, 48), (20, 48)], fill=(255, 138, 42, 255))
    idraw.polygon([(32, 32), (39, 48), (25, 48)], fill=(255, 226, 102, 255))
    save_png(ASSETS / "icon.png", icon)


def gen_models_and_blockstates():
    bs = ASSETS / "blockstates"
    mb = ASSETS / "models" / "block"
    mi = ASSETS / "models" / "item"

    # Cube all blocks
    for name in ["frostwood_planks", "frostwood_leaves", "frost_sand", "carved_froststone", "froststone_bricks", "geothermal_vent"]:
        write_json(mb / f"{name}.json", {
            "parent": "minecraft:block/cube_all",
            "textures": {"all": f"winterheart:block/{name}"},
        })
        write_json(bs / f"{name}.json", {
            "variants": {"": {"model": f"winterheart:block/{name}"}}
        })
        write_json(mi / f"{name}.json", {
            "parent": f"winterheart:block/{name}"
        })

    # Logs (pillar)
    for log_name, tex_side, tex_top in [
        ("frostwood_log", "frostwood_log", "frostwood_log_top"),
        ("stripped_frostwood_log", "stripped_frostwood_log", "frostwood_log_top"),
    ]:
        write_json(mb / f"{log_name}.json", {
            "parent": "minecraft:block/cube_column",
            "textures": {"end": f"winterheart:block/{tex_top}", "side": f"winterheart:block/{tex_side}"},
        })
        write_json(mb / f"{log_name}_horizontal.json", {
            "parent": "minecraft:block/cube_column_horizontal",
            "textures": {"end": f"winterheart:block/{tex_top}", "side": f"winterheart:block/{tex_side}"},
        })
        write_json(bs / f"{log_name}.json", {
            "variants": {
                "axis=x": {"model": f"winterheart:block/{log_name}_horizontal", "x": 90, "y": 90},
                "axis=y": {"model": f"winterheart:block/{log_name}"},
                "axis=z": {"model": f"winterheart:block/{log_name}_horizontal", "x": 90},
            }
        })
        write_json(mi / f"{log_name}.json", {"parent": f"winterheart:block/{log_name}"})

    # Slab
    write_json(mb / "frostwood_slab.json", {
        "parent": "minecraft:block/slab",
        "textures": {"bottom": "winterheart:block/frostwood_planks", "side": "winterheart:block/frostwood_planks", "top": "winterheart:block/frostwood_planks"},
    })
    write_json(mb / "frostwood_slab_top.json", {
        "parent": "minecraft:block/slab_top",
        "textures": {"bottom": "winterheart:block/frostwood_planks", "side": "winterheart:block/frostwood_planks", "top": "winterheart:block/frostwood_planks"},
    })
    write_json(bs / "frostwood_slab.json", {
        "variants": {
            "type=bottom": {"model": "winterheart:block/frostwood_slab"},
            "type=double": {"model": "winterheart:block/frostwood_planks"},
            "type=top": {"model": "winterheart:block/frostwood_slab_top"},
        }
    })
    write_json(mi / "frostwood_slab.json", {"parent": "winterheart:block/frostwood_slab"})

    # Stairs
    for suffix, parent in [("", "minecraft:block/stairs"), ("_inner", "minecraft:block/inner_stairs"), ("_outer", "minecraft:block/outer_stairs")]:
        write_json(mb / f"frostwood_stairs{suffix}.json", {
            "parent": parent,
            "textures": {"bottom": "winterheart:block/frostwood_planks", "side": "winterheart:block/frostwood_planks", "top": "winterheart:block/frostwood_planks"},
        })
    stair_variants = {}
    rot_facing = {"east": 0, "south": 90, "west": 180, "north": 270}
    for facing, y_base in rot_facing.items():
        for half in ("bottom", "top"):
            for shape in ("straight", "inner_left", "inner_right", "outer_left", "outer_right"):
                m = "frostwood_stairs"
                if shape.startswith("inner"): m = "frostwood_stairs_inner"
                elif shape.startswith("outer"): m = "frostwood_stairs_outer"
                y_rot = y_base
                if half == "bottom" and shape in ("inner_left", "outer_left"):
                    y_rot = (y_base + 270) % 360
                elif half == "top" and shape in ("inner_right", "outer_right"):
                    y_rot = (y_base + 90) % 360
                v = {"model": f"winterheart:block/{m}"}
                if half == "top":
                    v["x"] = 180
                if y_rot != 0:
                    v["y"] = y_rot
                if v.get("x") or v.get("y"):
                    v["uvlock"] = True
                stair_variants[f"facing={facing},half={half},shape={shape}"] = v
    write_json(bs / "frostwood_stairs.json", {"variants": stair_variants})
    write_json(mi / "frostwood_stairs.json", {"parent": "winterheart:block/frostwood_stairs"})

    # Fence
    write_json(mb / "frostwood_fence_post.json", {
        "parent": "minecraft:block/fence_post",
        "textures": {"texture": "winterheart:block/frostwood_planks"},
    })
    write_json(mb / "frostwood_fence_side.json", {
        "parent": "minecraft:block/fence_side",
        "textures": {"texture": "winterheart:block/frostwood_planks"},
    })
    write_json(mb / "frostwood_fence_inventory.json", {
        "parent": "minecraft:block/fence_inventory",
        "textures": {"texture": "winterheart:block/frostwood_planks"},
    })
    write_json(bs / "frostwood_fence.json", {
        "multipart": [
            {"apply": {"model": "winterheart:block/frostwood_fence_post"}},
            {"when": {"north": "true"}, "apply": {"model": "winterheart:block/frostwood_fence_side", "uvlock": True}},
            {"when": {"east": "true"}, "apply": {"model": "winterheart:block/frostwood_fence_side", "y": 90, "uvlock": True}},
            {"when": {"south": "true"}, "apply": {"model": "winterheart:block/frostwood_fence_side", "y": 180, "uvlock": True}},
            {"when": {"west": "true"}, "apply": {"model": "winterheart:block/frostwood_fence_side", "y": 270, "uvlock": True}},
        ]
    })
    write_json(mi / "frostwood_fence.json", {"parent": "winterheart:block/frostwood_fence_inventory"})

    # Sapling
    write_json(mb / "frostwood_sapling.json", {
        "parent": "minecraft:block/cross",
        "textures": {"cross": "winterheart:block/frostwood_sapling"},
    })
    write_json(bs / "frostwood_sapling.json", {
        "variants": {"": {"model": "winterheart:block/frostwood_sapling"}}
    })
    write_json(mi / "frostwood_sapling.json", {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "winterheart:block/frostwood_sapling"},
    })

    # Lantern Berry Bush
    bush_vars = {}
    for stage in range(4):
        write_json(mb / f"lantern_berry_bush_stage{stage}.json", {
            "parent": "minecraft:block/cross",
            "textures": {"cross": f"winterheart:block/lantern_berry_bush_stage{stage}"},
        })
        bush_vars[f"age={stage}"] = {"model": f"winterheart:block/lantern_berry_bush_stage{stage}"}
    write_json(bs / "lantern_berry_bush.json", {"variants": bush_vars})

    # Winter Hearth (custom block model)
    for lit_suffix, front_tex in [("", "winter_hearth_front"), ("_lit", "winter_hearth_front_lit")]:
        write_json(mb / f"winter_hearth{lit_suffix}.json", {
            "parent": "minecraft:block/orientable",
            "textures": {
                "top": "winterheart:block/winter_hearth_side",
                "front": f"winterheart:block/{front_tex}",
                "side": "winterheart:block/winter_hearth_side",
            },
        })
    wh_vars = {}
    for facing, y_rot in [("north", 0), ("east", 90), ("south", 180), ("west", 270)]:
        for lit in ("false", "true"):
            m = "winterheart:block/winter_hearth_lit" if lit == "true" else "winterheart:block/winter_hearth"
            entry = {"model": m}
            if y_rot: entry["y"] = y_rot
            wh_vars[f"facing={facing},lit={lit}"] = entry
    write_json(bs / "winter_hearth.json", {"variants": wh_vars})
    write_json(mi / "winter_hearth.json", {"parent": "winterheart:block/winter_hearth_lit"})

    # Hearth Kettle
    for b_suffix in ("", "_boiling"):
        write_json(mb / f"hearth_kettle{b_suffix}.json", {
            "parent": "minecraft:block/block",
            "textures": {
                "side": "winterheart:block/hearth_kettle",
                "top": "winterheart:block/hearth_kettle_top",
                "particle": "winterheart:block/hearth_kettle",
            },
            "elements": [{
                "from": [3, 0, 3],
                "to": [13, 10, 13],
                "faces": {
                    "north": {"texture": "#side"},
                    "east": {"texture": "#side"},
                    "south": {"texture": "#side"},
                    "west": {"texture": "#side"},
                    "up": {"texture": "#top"},
                    "down": {"texture": "#side"},
                },
            }],
        })
    ket_vars = {}
    for facing, y_rot in [("north", 0), ("east", 90), ("south", 180), ("west", 270)]:
        for boiling in ("false", "true"):
            e = {"model": "winterheart:block/hearth_kettle_boiling" if boiling == "true" else "winterheart:block/hearth_kettle"}
            if y_rot: e["y"] = y_rot
            ket_vars[f"facing={facing},boiling={boiling}"] = e
    write_json(bs / "hearth_kettle.json", {"variants": ket_vars})
    write_json(mi / "hearth_kettle.json", {"parent": "winterheart:block/hearth_kettle"})

    # Frost Chime (cross cutout)
    write_json(mb / "frost_chime.json", {
        "parent": "minecraft:block/cross",
        "textures": {"cross": "winterheart:block/frost_chime"},
    })
    write_json(bs / "frost_chime.json", {"variants": {"": {"model": "winterheart:block/frost_chime"}}})
    write_json(mi / "frost_chime.json", {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "winterheart:block/frost_chime"},
    })

    # Lanterns (cross cutout floor/hanging)
    for lname in ("carved_winter_lantern", "hearth_lantern"):
        write_json(mb / f"{lname}.json", {
            "parent": "minecraft:block/cross",
            "textures": {"cross": f"winterheart:block/{lname}"},
        })
        write_json(bs / f"{lname}.json", {
            "variants": {
                "hanging=false": {"model": f"winterheart:block/{lname}"},
                "hanging=true": {"model": f"winterheart:block/{lname}"},
            }
        })
        write_json(mi / f"{lname}.json", {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"winterheart:block/{lname}"},
        })

    # Offering Table
    for suf in ("", "_active"):
        write_json(mb / f"offering_table{suf}.json", {
            "parent": "minecraft:block/orientable",
            "textures": {
                "top": "winterheart:block/offering_table_top",
                "front": "winterheart:block/offering_table_side",
                "side": "winterheart:block/offering_table_side",
            },
        })
    ot_vars = {}
    for facing, y_rot in [("north", 0), ("east", 90), ("south", 180), ("west", 270)]:
        for ho in ("false", "true"):
            e = {"model": "winterheart:block/offering_table_active" if ho == "true" else "winterheart:block/offering_table"}
            if y_rot: e["y"] = y_rot
            ot_vars[f"facing={facing},has_offering={ho}"] = e
    write_json(bs / "offering_table.json", {"variants": ot_vars})
    write_json(mi / "offering_table.json", {"parent": "winterheart:block/offering_table"})

    # Simple generated item models
    simple_items = [
        "lantern_berries", "ember_heart_log", "warmth_bundle",
        "ancient_rime_shard", "lanterner_ember", "glacier_core", "frost_stag_antler_shard",
        "spiced_berry_brew", "hearth_honey_draft", "wayfarer_stew", "frost_flatbread",
        "winter_hood", "winter_coat", "winter_leggings", "winter_boots",
        "eternal_hearth_lantern", "horn_of_calm",
        "frost_stag_spawn_egg", "blizzard_lanterner_spawn_egg",
        "rime_sprite_spawn_egg", "glacier_warden_spawn_egg",
    ]
    for it in simple_items:
        write_json(mi / f"{it}.json", {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"winterheart:item/{it}"},
        })

    # Rime Compass 16-frame model overrides
    overrides = []
    for i in range(16):
        sub_name = f"rime_compass_{i:02d}"
        write_json(mi / f"{sub_name}.json", {
            "parent": "minecraft:item/generated",
            "textures": {"layer0": f"winterheart:item/{sub_name}"},
        })
        overrides.append({
            "predicate": {"angle": round(i / 16.0, 5)},
            "model": f"winterheart:item/{sub_name}",
        })
    write_json(mi / "rime_compass.json", {
        "parent": "minecraft:item/generated",
        "textures": {"layer0": "winterheart:item/rime_compass_00"},
        "overrides": overrides,
    })

    # Particle definitions
    pdir = ASSETS / "particles"
    write_json(pdir / "snow_footprint.json", {"textures": ["winterheart:footprint"]})
    write_json(pdir / "spirit_footprint.json", {"textures": ["winterheart:footprint"]})
    write_json(pdir / "hearth_ember.json", {"textures": ["winterheart:hearth_ember"]})
    write_json(pdir / "frost_wind_snow.json", {"textures": ["winterheart:frost_wind_snow"]})
    write_json(pdir / "geothermal_steam.json", {"textures": ["winterheart:geothermal_steam"]})


def synth_ogg(out_ogg: Path, samples: list[float], sample_rate: int = 22050):
    out_ogg.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.NamedTemporaryFile(suffix=".wav", delete=False) as tmp:
        wav_path = tmp.name
    try:
        with wave.open(wav_path, "wb") as wf:
            wf.setnchannels(1)
            wf.setsampwidth(2)
            wf.setframerate(sample_rate)
            pcm = bytearray()
            for s in samples:
                v = max(-32767, min(32767, int(s * 32767.0)))
                pcm.extend(struct.pack("<h", v))
            wf.writeframes(bytes(pcm))
        subprocess.run(["oggenc", "-Q", "-q", "4", "-o", str(out_ogg), wav_path], check=True)
    finally:
        if os.path.exists(wav_path):
            os.remove(wav_path)


def make_wind(duration_s: float, cutoff: float, seed: int, amp: float) -> list[float]:
    sr = 22050
    n = int(duration_s * sr)
    rng = random.Random(seed)
    out = []
    lp = 0.0
    lp2 = 0.0
    for i in range(n):
        t = i / sr
        lfo = 0.65 + 0.35 * math.sin(2.0 * math.pi * (t / duration_s) * 2.0)
        white = rng.uniform(-1.0, 1.0)
        lp += cutoff * (white - lp)
        lp2 += (cutoff * 0.5) * (lp - lp2)
        howl = 0.12 * math.sin(2.0 * math.pi * (170.0 + 35.0 * math.sin(2.0 * math.pi * t / duration_s)) * t)
        val = (lp2 * 2.4 + howl * lfo) * amp * lfo
        # Crossfade ends for seamless looping
        fade = 1.0
        if i < 1500: fade = i / 1500.0
        elif i > n - 1500: fade = (n - i) / 1500.0
        out.append(val * fade)
    return out


def make_crackle(seed: int) -> list[float]:
    sr = 22050
    n = int(2.0 * sr)
    rng = random.Random(seed)
    out = [0.0] * n
    lp = 0.0
    for i in range(n):
        lp += 0.04 * (rng.uniform(-0.2, 0.2) - lp)
        out[i] = lp
    for _ in range(14):
        idx = rng.randint(500, n - 500)
        for j in range(180):
            env = math.exp(-j / 35.0)
            out[idx + j] += rng.uniform(-0.7, 0.7) * env
    return [max(-0.9, min(0.9, x * 0.75)) for x in out]


def make_chime(freqs: list[float], dur_s: float = 1.4) -> list[float]:
    sr = 22050
    n = int(dur_s * sr)
    out = []
    for i in range(n):
        t = i / sr
        env = math.exp(-t * 3.2)
        s = sum(math.sin(2.0 * math.pi * f * t) for f in freqs) / len(freqs)
        out.append(s * env * 0.55)
    return out


def make_crunch(seed: int) -> list[float]:
    sr = 22050
    n = int(0.32 * sr)
    rng = random.Random(seed)
    out = []
    prev = 0.0
    for i in range(n):
        t = i / n
        env = math.sin(math.pi * t) ** 1.4
        w = rng.uniform(-1.0, 1.0)
        hp = w - prev * 0.65
        prev = w
        out.append(hp * env * 0.45)
    return out


def make_horn() -> list[float]:
    sr = 22050
    n = int(2.6 * sr)
    out = []
    for i in range(n):
        t = i / sr
        env = min(1.0, t / 0.15) * math.exp(-max(0.0, t - 0.9) * 1.4)
        s = (0.55 * math.sin(2.0 * math.pi * 146.83 * t)
             + 0.30 * math.sin(2.0 * math.pi * 220.0 * t)
             + 0.15 * math.sin(2.0 * math.pi * 293.66 * t))
        out.append(s * env * 0.75)
    return out


def make_tone(base_freq: float, end_freq: float, dur_s: float, grit: float = 0.0) -> list[float]:
    sr = 22050
    n = int(dur_s * sr)
    rng = random.Random(int(base_freq * 13))
    out = []
    phase = 0.0
    for i in range(n):
        frac = i / n
        freq = base_freq + (end_freq - base_freq) * frac
        phase += 2.0 * math.pi * freq / sr
        env = math.sin(math.pi * frac) ** 0.8
        s = math.sin(phase) + grit * rng.uniform(-0.3, 0.3)
        out.append(s * env * 0.5)
    return out


def gen_sounds():
    sdir = ASSETS / "sounds"
    specs = {
        "ambient/blizzard_wind_outdoor": ("ambient.blizzard_wind_outdoor", make_wind(4.0, 0.09, 1, 0.55), "ambient", False),
        "ambient/blizzard_wind_indoor": ("ambient.blizzard_wind_indoor", make_wind(4.0, 0.025, 2, 0.38), "ambient", False),
        "block/hearth_crackle": ("block.hearth_crackle", make_crackle(3), "block", False),
        "block/frost_chime": ("block.frost_chime", make_chime([1046.5, 1318.5, 1567.98]), "block", False),
        "block/kettle_bubble": ("block.kettle_bubble", make_tone(320.0, 520.0, 0.35, 0.25), "block", False),
        "step/deep_snow": ("step.deep_snow", make_crunch(4), "player", False),
        "item/horn_of_calm": ("item.horn_of_calm", make_horn(), "record", False),
        "entity/frost_stag_ambient": ("entity.frost_stag.ambient", make_tone(340.0, 260.0, 0.55), "neutral", False),
        "entity/frost_stag_hurt": ("entity.frost_stag.hurt", make_tone(420.0, 220.0, 0.32, 0.2), "neutral", False),
        "entity/blizzard_lanterner_ambient": ("entity.blizzard_lanterner.ambient", make_chime([392.0, 587.3], 1.1), "neutral", False),
        "entity/blizzard_lanterner_gift": ("entity.blizzard_lanterner.gift", make_chime([523.25, 659.25, 783.99, 1046.5], 1.3), "neutral", False),
        "entity/rime_sprite_ambient": ("entity.rime_sprite.ambient", make_tone(880.0, 1240.0, 0.28), "hostile", False),
        "entity/rime_sprite_flee": ("entity.rime_sprite.flee", make_tone(1120.0, 1620.0, 0.36), "hostile", False),
        "entity/rime_sprite_hurt": ("entity.rime_sprite.hurt", make_tone(780.0, 480.0, 0.26, 0.3), "hostile", False),
        "entity/glacier_warden_ambient": ("entity.glacier_warden.ambient", make_tone(110.0, 92.0, 0.8, 0.15), "hostile", False),
        "entity/glacier_warden_slam": ("entity.glacier_warden.slam", make_tone(140.0, 52.0, 0.55, 0.5), "hostile", False),
        "entity/glacier_warden_hurt": ("entity.glacier_warden.hurt", make_tone(180.0, 110.0, 0.35, 0.35), "hostile", False),
        "entity/glacier_warden_death": ("entity.glacier_warden.death", make_tone(160.0, 42.0, 1.1, 0.4), "hostile", False),
    }

    sounds_json = {}
    for rel_path, (event_key, waveform, category, stream) in specs.items():
        synth_ogg(sdir / f"{rel_path}.ogg", waveform)
        sounds_json[event_key] = {
            "category": category,
            "subtitle": f"subtitles.winterheart.{event_key}",
            "sounds": [
                {
                    "name": f"winterheart:{rel_path}",
                    "stream": stream,
                }
            ],
        }
    write_json(ASSETS / "sounds.json", sounds_json)


def gen_lang():
    en = {
        "itemGroup.winterheart.main": "Winterheart",

        # Biomes
        "biome.winterheart.frostwood_forest": "Ancient Frostwood Forest",
        "biome.winterheart.frost_dunes": "Frost Dunes",
        "biome.winterheart.geothermal_springs": "Geothermal Springs",

        # Blocks
        "block.winterheart.frostwood_log": "Frostwood Log",
        "block.winterheart.stripped_frostwood_log": "Stripped Frostwood Log",
        "block.winterheart.frostwood_planks": "Frostwood Planks",
        "block.winterheart.frostwood_stairs": "Frostwood Stairs",
        "block.winterheart.frostwood_slab": "Frostwood Slab",
        "block.winterheart.frostwood_fence": "Frostwood Fence",
        "block.winterheart.frostwood_leaves": "Frostwood Leaves",
        "block.winterheart.frostwood_sapling": "Frostwood Sapling",
        "block.winterheart.frost_sand": "Frost Sand",
        "block.winterheart.carved_froststone": "Carved Froststone",
        "block.winterheart.froststone_bricks": "Froststone Bricks",
        "block.winterheart.geothermal_vent": "Geothermal Vent",
        "block.winterheart.lantern_berry_bush": "Lantern Berry Bush",
        "block.winterheart.winter_hearth": "Winter Hearth",
        "block.winterheart.hearth_kettle": "Hearth Kettle",
        "block.winterheart.frost_chime": "Frost Chime",
        "block.winterheart.carved_winter_lantern": "Carved Winter Lantern",
        "block.winterheart.hearth_lantern": "Hearth Lantern",
        "block.winterheart.offering_table": "Offering Altar",

        # Items
        "item.winterheart.lantern_berries": "Lantern Berries",
        "item.winterheart.ember_heart_log": "Ember-Heart Log",
        "item.winterheart.warmth_bundle": "Warmth Bundle",
        "item.winterheart.ancient_rime_shard": "Ancient Rime Shard",
        "item.winterheart.lanterner_ember": "Lanterner's Ember",
        "item.winterheart.glacier_core": "Glacier Core",
        "item.winterheart.frost_stag_antler_shard": "Frost Stag Antler Shard",
        "item.winterheart.spiced_berry_brew": "Spiced Berry Brew",
        "item.winterheart.hearth_honey_draft": "Hearth Honey Draft",
        "item.winterheart.wayfarer_stew": "Wayfarer's Warm Stew",
        "item.winterheart.frost_flatbread": "Glazed Winter Flatbread",
        "item.winterheart.winter_hood": "Winter Fur Hood",
        "item.winterheart.winter_coat": "Winter Wool Coat",
        "item.winterheart.winter_leggings": "Winter Lined Leggings",
        "item.winterheart.winter_boots": "Snowshoe Winter Boots",
        "item.winterheart.eternal_hearth_lantern": "Lantern of Eternal Fire",
        "item.winterheart.horn_of_calm": "Horn of Calm",
        "item.winterheart.rime_compass": "Rime Shrine Compass",
        "item.winterheart.shrine_map": "Winterheart Shrine Map",
        "item.winterheart.frost_stag_spawn_egg": "Frost Stag Spawn Egg",
        "item.winterheart.blizzard_lanterner_spawn_egg": "Blizzard Lanterner Spawn Egg",
        "item.winterheart.rime_sprite_spawn_egg": "Rime Sprite Spawn Egg",
        "item.winterheart.glacier_warden_spawn_egg": "Glacier Warden Spawn Egg",

        # Entities & Villager Profession
        "entity.winterheart.frost_stag": "White Guide Stag",
        "entity.winterheart.blizzard_lanterner": "Blizzard Lanterner",
        "entity.winterheart.rime_sprite": "Rime Sprite",
        "entity.winterheart.glacier_warden": "Glacier Warden",
        "entity.winterheart.rime_shard": "Rime Shard",
        "entity.minecraft.villager.winterheart.hearthkeeper": "Hearthkeeper",
        "entity.minecraft.villager.hearthkeeper": "Hearthkeeper",

        # Effects
        "effect.winterheart.chilled": "Winter Chill",
        "effect.winterheart.cozy": "Hearth Cozy",
        "effect.winterheart.guides_blessing": "Guide's Blessing",

        # HUD & Messages & Tooltips
        "hud.winterheart.cozy": "Cozy %s%%",
        "hud.winterheart.chilled": "Chill %s%%",
        "message.winterheart.hearth_unlit": "The Winter Hearth is cold. Add firewood, coal, or an Ember-Heart Log.",
        "message.winterheart.hearth_burning": "Hearth burning warmly (~%s min remaining).",
        "message.winterheart.hearth_ritual": "The Sharing of Warmth warms all nearby hearts!",
        "message.winterheart.kettle_no_heat": "Place the Hearth Kettle over a lit Winter Hearth or campfire.",
        "message.winterheart.kettle_empty": "Add 3 ingredients (e.g. Snowball/Water + Lantern Berries + Sugar or Honey + Wheat).",
        "message.winterheart.kettle_ingredients": "Kettle holds %s/3 ingredients.",
        "message.winterheart.kettle_brewing": "Simmering warm brew... %s%%",
        "message.winterheart.kettle_ready": "Ready: %s (%s servings). Right-click with bottle/bowl.",
        "message.winterheart.kettle_need_bottle": "You need an empty Glass Bottle to draw this brew.",
        "message.winterheart.kettle_need_bowl": "You need an empty Bowl to serve this stew.",
        "message.winterheart.kettle_cleared": "Emptied ingredients from the kettle.",
        "message.winterheart.offering_hint": "Place a Warmth Bundle upon the altar to honor the Hearthkeeper tradition.",
        "message.winterheart.offering_accepted": "Your Warmth Bundle was honored with a traveler's gift.",
        "message.winterheart.offering_accepted_keeper": "The Hearthkeeper blesses your Warmth Bundle with rare gifts!",
        "message.winterheart.stag_guiding": "The White Stag bounds toward hidden warmth...",
        "message.winterheart.stag_blessed": "The White Stag grants its blessing.",
        "message.winterheart.lanterner_gift": "The Blizzard Lanterner bows softly, leaving a glowing ember.",
        "message.winterheart.horn_of_calm": "The Horn of Calm hushes the howling blizzard.",
        "message.winterheart.compass_mode_shrine": "Rime Compass attuned: Winterheart Shrine",
        "message.winterheart.compass_mode_springs": "Rime Compass attuned: Geothermal Springs",
        "message.winterheart.compass_found_shrine": "Winterheart Shrine located ~%s blocks away.",
        "message.winterheart.compass_found_springs": "Geothermal Springs located ~%s blocks away.",
        "message.winterheart.compass_not_found": "No matching landmark found within range.",

        "tooltip.winterheart.winter_attire": "Reduces chill buildup in harsh winter winds.",
        "tooltip.winterheart.winter_boots_snow": "Prevents sinking and slowing in deep snowdrifts.",
        "tooltip.winterheart.spiced_berry_brew": "Steaming berry tea: clears chill & grants Cozy.",
        "tooltip.winterheart.hearth_honey_draft": "Rich honey draft: Cozy II and strong storm warmth.",
        "tooltip.winterheart.wayfarer_stew": "Hearty travel stew granting long-lasting Cozy.",
        "tooltip.winterheart.frost_flatbread": "Sweet winter flatbread with gentle warmth.",
        "tooltip.winterheart.eternal_hearth_lantern": "Relic: Radiates Cozy warmth in your hand and wards off Rime Sprites.",
        "tooltip.winterheart.horn_of_calm": "Relic: Silences active blizzards and warms allies nearby.",
        "tooltip.winterheart.rime_compass": "Relic: Right-click to locate; Shift+Right-click to switch target.",

        # Subtitles
        "subtitles.winterheart.ambient.blizzard_wind_outdoor": "Howling winter wind",
        "subtitles.winterheart.ambient.blizzard_wind_indoor": "Muffled storm outside",
        "subtitles.winterheart.block.hearth_crackle": "Hearth crackles warmly",
        "subtitles.winterheart.block.frost_chime": "Frost chime rings",
        "subtitles.winterheart.block.kettle_bubble": "Kettle simmers",
        "subtitles.winterheart.step.deep_snow": "Footsteps crunch in deep snow",
        "subtitles.winterheart.item.horn_of_calm": "Horn of Calm resonates",
        "subtitles.winterheart.entity.frost_stag.ambient": "White Stag calls softly",
        "subtitles.winterheart.entity.frost_stag.hurt": "White Stag hurts",
        "subtitles.winterheart.entity.blizzard_lanterner.ambient": "Lanterner chimes",
        "subtitles.winterheart.entity.blizzard_lanterner.gift": "Lanterner bestows an ember",
        "subtitles.winterheart.entity.rime_sprite.ambient": "Rime Sprite giggles",
        "subtitles.winterheart.entity.rime_sprite.flee": "Rime Sprite scatters",
        "subtitles.winterheart.entity.rime_sprite.hurt": "Rime Sprite cracks",
        "subtitles.winterheart.entity.glacier_warden.ambient": "Glacier Warden rumbles",
        "subtitles.winterheart.entity.glacier_warden.slam": "Glacier Warden slams the ice",
        "subtitles.winterheart.entity.glacier_warden.hurt": "Glacier Warden fractures",
        "subtitles.winterheart.entity.glacier_warden.death": "Glacier Warden shatters",

        # Advancements
        "advancements.winterheart.root.title": "Winterheart",
        "advancements.winterheart.root.description": "Step into an eternal winter of hearth traditions and ancient legends.",
        "advancements.winterheart.first_blizzard.title": "Into the White Gale",
        "advancements.winterheart.first_blizzard.description": "Brave your first howling blizzard outdoors.",
        "advancements.winterheart.light_hearth.title": "Heart of the Home",
        "advancements.winterheart.light_hearth.description": "Kindle a Winter Hearth to push back the frost.",
        "advancements.winterheart.hang_chime.title": "Song Against the Frost",
        "advancements.winterheart.hang_chime.description": "Hang a Frost Chime to ward off mischievous Rime Sprites.",
        "advancements.winterheart.brew_warmth.title": "Warmth in a Cup",
        "advancements.winterheart.brew_warmth.description": "Simmer a soothing winter drink or stew in the Hearth Kettle.",
        "advancements.winterheart.tradition_of_giving.title": "Tradition of Giving",
        "advancements.winterheart.tradition_of_giving.description": "Offer a Warmth Bundle at a Hearthkeeper's Offering Altar.",
        "advancements.winterheart.guide_stag.title": "Path of the White Stag",
        "advancements.winterheart.guide_stag.description": "Feed Lantern Berries to a White Guide Stag and follow its glowing tracks.",
        "advancements.winterheart.blizzard_lanterner.title": "Light Through the Storm",
        "advancements.winterheart.blizzard_lanterner.description": "Share warmth with a Blizzard Lanterner during a storm.",
        "advancements.winterheart.horn_of_calm.title": "Hush After the Gale",
        "advancements.winterheart.horn_of_calm.description": "Silence a raging blizzard with the Horn of Calm.",
        "advancements.winterheart.heart_of_winter.title": "Heart of Winter",
        "advancements.winterheart.heart_of_winter.description": "Rekindle the ancient hearth atop Carved Froststone at the Winterheart Shrine.",
    }

    ru = {
        "itemGroup.winterheart.main": "Сердце Зимы (Winterheart)",

        # Biomes
        "biome.winterheart.frostwood_forest": "Древний Инеевый Бор",
        "biome.winterheart.frost_dunes": "Хрустальные Дюны",
        "biome.winterheart.geothermal_springs": "Геотермальные Источники",

        # Blocks
        "block.winterheart.frostwood_log": "Бревно инеевого дерева",
        "block.winterheart.stripped_frostwood_log": "Обтёсанное инеевое бревно",
        "block.winterheart.frostwood_planks": "Инеевые доски",
        "block.winterheart.frostwood_stairs": "Ступеньки из инеевого дерева",
        "block.winterheart.frostwood_slab": "Плита из инеевого дерева",
        "block.winterheart.frostwood_fence": "Забор из инеевого дерева",
        "block.winterheart.frostwood_leaves": "Заснеженная инеевая хвоя",
        "block.winterheart.frostwood_sapling": "Саженец инеевого дерева",
        "block.winterheart.frost_sand": "Морозный песок",
        "block.winterheart.carved_froststone": "Резной ледокамень",
        "block.winterheart.froststone_bricks": "Кирпичи из ледокамня",
        "block.winterheart.geothermal_vent": "Геотермальный выход",
        "block.winterheart.lantern_berry_bush": "Куст фонарных ягод",
        "block.winterheart.winter_hearth": "Зимний Очаг",
        "block.winterheart.hearth_kettle": "Очажный котелок",
        "block.winterheart.frost_chime": "Морозные колокольчики",
        "block.winterheart.carved_winter_lantern": "Резной зимний фонарь",
        "block.winterheart.hearth_lantern": "Очажный фонарь",
        "block.winterheart.offering_table": "Алтарь Подношений",

        # Items
        "item.winterheart.lantern_berries": "Фонарные ягоды",
        "item.winterheart.ember_heart_log": "Сердце-полено",
        "item.winterheart.warmth_bundle": "Узелок Тепла",
        "item.winterheart.ancient_rime_shard": "Осколок Древнего Инея",
        "item.winterheart.lanterner_ember": "Искра Фонарника",
        "item.winterheart.glacier_core": "Сердце Ледника",
        "item.winterheart.frost_stag_antler_shard": "Роговой осколок Оленя",
        "item.winterheart.spiced_berry_brew": "Пряный ягодный отвар",
        "item.winterheart.hearth_honey_draft": "Медовый сбитень очага",
        "item.winterheart.wayfarer_stew": "Тёплая похлёбка странника",
        "item.winterheart.frost_flatbread": "Глазированная зимняя лепёшка",
        "item.winterheart.winter_hood": "Тёплый меховой капюшон",
        "item.winterheart.winter_coat": "Шерстяная зимняя шуба",
        "item.winterheart.winter_leggings": "Утеплённые штаны",
        "item.winterheart.winter_boots": "Сапоги-снегоступы",
        "item.winterheart.eternal_hearth_lantern": "Фонарь Вечного Огня",
        "item.winterheart.horn_of_calm": "Рог Затишья",
        "item.winterheart.rime_compass": "Ледяной компас святилищ",
        "item.winterheart.shrine_map": "Карта Святилища Сердца Зимы",
        "item.winterheart.frost_stag_spawn_egg": "Яйцо призыва Белого Оленя",
        "item.winterheart.blizzard_lanterner_spawn_egg": "Яйцо призыва Фонарника Вьюги",
        "item.winterheart.rime_sprite_spawn_egg": "Яйцо призыва Духа Инея",
        "item.winterheart.glacier_warden_spawn_egg": "Яйцо призыва Стража Ледника",

        # Entities & Villager Profession
        "entity.winterheart.frost_stag": "Белый Олень-Проводник",
        "entity.winterheart.blizzard_lanterner": "Фонарник Вьюги",
        "entity.winterheart.rime_sprite": "Дух Инея",
        "entity.winterheart.glacier_warden": "Страж Ледника",
        "entity.winterheart.rime_shard": "Осколок инея",
        "entity.minecraft.villager.winterheart.hearthkeeper": "Хранитель Очага",
        "entity.minecraft.villager.hearthkeeper": "Хранитель Очага",

        # Effects
        "effect.winterheart.chilled": "Зимняя стужа",
        "effect.winterheart.cozy": "Уют Очага",
        "effect.winterheart.guides_blessing": "Благословение Проводника",

        # HUD & Messages & Tooltips
        "hud.winterheart.cozy": "Уют %s%%",
        "hud.winterheart.chilled": "Стужа %s%%",
        "message.winterheart.hearth_unlit": "Зимний Очаг остыл. Подбросьте дров, угля или Сердце-полено.",
        "message.winterheart.hearth_burning": "Очаг дарит тепло (осталось ~%s мин.).",
        "message.winterheart.hearth_ritual": "Обряд Разделения Тепла согрел всех вокруг!",
        "message.winterheart.kettle_no_heat": "Поставьте котелок на горящий Зимний Очаг или костёр.",
        "message.winterheart.kettle_empty": "Добавьте 3 ингредиента (снежок/вода + ягоды + сахар, или мёд + пшеница).",
        "message.winterheart.kettle_ingredients": "В котелке ингредиентов: %s/3.",
        "message.winterheart.kettle_brewing": "Напиток томится на огне... %s%%",
        "message.winterheart.kettle_ready": "Готово: %s (порций: %s). Нажмите ПКМ бутылочкой или миской.",
        "message.winterheart.kettle_need_bottle": "Нужна пустая стеклянная бутылочка, чтобы налить отвар.",
        "message.winterheart.kettle_need_bowl": "Нужна пустая миска, чтобы налить похлёбку.",
        "message.winterheart.kettle_cleared": "Ингредиенты из котелка вынуты.",
        "message.winterheart.offering_hint": "Положите Узелок Тепла на алтарь для обряда благодарности.",
        "message.winterheart.offering_accepted": "Ваш Узелок Тепла принят с благодарностью!",
        "message.winterheart.offering_accepted_keeper": "Хранитель Очага благословил подношение редкими дарами!",
        "message.winterheart.stag_guiding": "Белый Олень ведёт вас к скрытому теплу...",
        "message.winterheart.stag_blessed": "Белый Олень дарует вам своё благословение.",
        "message.winterheart.lanterner_gift": "Фонарник Вьюги тихо склонил голову, оставив тёплую искру.",
        "message.winterheart.horn_of_calm": "Зов Рога Затишья утихомирил бушующую метель.",
        "message.winterheart.compass_mode_shrine": "Компас настроен: Святилище Сердца Зимы",
        "message.winterheart.compass_mode_springs": "Компас настроен: Геотермальные Источники",
        "message.winterheart.compass_found_shrine": "Святилище Сердца Зимы найдено в ~%s блоках.",
        "message.winterheart.compass_found_springs": "Геотермальные Источники найдены в ~%s блоках.",
        "message.winterheart.compass_not_found": "Поблизости не удалось нащупать ориентир.",

        "tooltip.winterheart.winter_attire": "Замедляет накопление стужи на морозе и в буране.",
        "tooltip.winterheart.winter_boots_snow": "Позволяют уверенно идти по глубоким сугробам без замедления.",
        "tooltip.winterheart.spiced_berry_brew": "Горячий ягодный чай: снимает стужу и дарит Уют.",
        "tooltip.winterheart.hearth_honey_draft": "Медовый сбитень: Уют II и стойкая защита от метели.",
        "tooltip.winterheart.wayfarer_stew": "Наваристая похлёбка путника с долгим ощущением уюта.",
        "tooltip.winterheart.frost_flatbread": "Румяная зимняя лепёшка с лёгким теплом.",
        "tooltip.winterheart.eternal_hearth_lantern": "Реликвия: согревает союзников вокруг и отгоняет Духов Инея.",
        "tooltip.winterheart.horn_of_calm": "Реликвия: успокаивает метель и дарит Уют союзникам.",
        "tooltip.winterheart.rime_compass": "Реликвия: ПКМ — поиск; Shift+ПКМ — сменить цель.",

        # Subtitles
        "subtitles.winterheart.ambient.blizzard_wind_outdoor": "Вой зимней метели",
        "subtitles.winterheart.ambient.blizzard_wind_indoor": "Приглушённый гул вьюги за стенами",
        "subtitles.winterheart.block.hearth_crackle": "Уютный треск очага",
        "subtitles.winterheart.block.frost_chime": "Звон морозных колокольчиков",
        "subtitles.winterheart.block.kettle_bubble": "Котелок тихо булькает",
        "subtitles.winterheart.step.deep_snow": "Хруст глубокого снега под ногами",
        "subtitles.winterheart.item.horn_of_calm": "Глубокий зов Рога Затишья",
        "subtitles.winterheart.entity.frost_stag.ambient": "Голос Белого Оленя",
        "subtitles.winterheart.entity.frost_stag.hurt": "Белый Олень ранен",
        "subtitles.winterheart.entity.blizzard_lanterner.ambient": "Тихий звон Фонарника",
        "subtitles.winterheart.entity.blizzard_lanterner.gift": "Фонарник дарит искру",
        "subtitles.winterheart.entity.rime_sprite.ambient": "Шелестящий смех Духа Инея",
        "subtitles.winterheart.entity.rime_sprite.flee": "Дух Инея пугливо разлетается",
        "subtitles.winterheart.entity.rime_sprite.hurt": "Дух Инея звенит от удара",
        "subtitles.winterheart.entity.glacier_warden.ambient": "Гудение Стража Ледника",
        "subtitles.winterheart.entity.glacier_warden.slam": "Страж Ледника сотрясает лёд",
        "subtitles.winterheart.entity.glacier_warden.hurt": "Лёд Стража трескается",
        "subtitles.winterheart.entity.glacier_warden.death": "Страж Ледника рассыпается",

        # Advancements
        "advancements.winterheart.root.title": "Сердце Зимы",
        "advancements.winterheart.root.description": "Ступите в мир вечной зимы, тёплых традиций и древних преданий.",
        "advancements.winterheart.first_blizzard.title": "В объятиях вьюги",
        "advancements.winterheart.first_blizzard.description": "Встретьте свою первую настоящую метель под открытым небом.",
        "advancements.winterheart.light_hearth.title": "Сердце дома",
        "advancements.winterheart.light_hearth.description": "Растопите Зимний Очаг, чтобы стужа осталась за порогом.",
        "advancements.winterheart.hang_chime.title": "Перезвон на ветру",
        "advancements.winterheart.hang_chime.description": "Повесьте морозные колокольчики — оберег от Духов Инея.",
        "advancements.winterheart.brew_warmth.title": "Тепло в кружке",
        "advancements.winterheart.brew_warmth.description": "Сварите согревающий напиток или похлёбку в очажном котелке.",
        "advancements.winterheart.tradition_of_giving.title": "Традиция дара",
        "advancements.winterheart.tradition_of_giving.description": "Принесите Узелок Тепла на Алтарь Подношений у Хранителя Очага.",
        "advancements.winterheart.guide_stag.title": "Тропа Белого Оленя",
        "advancements.winterheart.guide_stag.description": "Угостите Белого Оленя фонарными ягодами и проследуйте за ним.",
        "advancements.winterheart.blizzard_lanterner.title": "Огонёк сквозь буран",
        "advancements.winterheart.blizzard_lanterner.description": "Разделите тепло с загадочным Фонарником Вьюги.",
        "advancements.winterheart.horn_of_calm.title": "Тишина после бури",
        "advancements.winterheart.horn_of_calm.description": "Усмирите бушующую метель звуком Рога Затишья.",
        "advancements.winterheart.heart_of_winter.title": "Возрождённое Сердце Зимы",
        "advancements.winterheart.heart_of_winter.description": "Зажгите древний очаг на резном ледокамне в Святилище Сердца Зимы.",
    }

    assert set(en.keys()) == set(ru.keys()), "EN and RU localization key sets must match!"
    write_json(ASSETS / "lang" / "en_us.json", en)
    write_json(ASSETS / "lang" / "ru_ru.json", ru)


def main():
    gen_block_textures()
    gen_item_textures()
    gen_misc_textures()
    gen_models_and_blockstates()
    gen_sounds()
    gen_lang()
    print("Generated all Winterheart textures, models, blockstates, OGG audio, and RU/EN lang files.")


if __name__ == "__main__":
    main()
