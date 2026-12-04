#!/usr/bin/env python3
"""
Deterministic gzipped NBT structure generator for Winterheart (Minecraft 1.21.1, DataVersion 3955).
Builds:
- winterheart:storyteller_cabin
- winterheart:glacier_obelisk
- winterheart:winterheart_shrine (with Glacier Warden + unlit Winter Hearth + relic chest)
- winterheart:wayfarer_shrine
- winterheart:village/hearthkeeper_house (with Offering Table + Jigsaw connectors)
- winterheart:village/winter_lantern_post (with Jigsaw connector)
- winterheart:village/offering_spruce (with Offering Table + Jigsaw connector)
"""

import gzip
import struct
from pathlib import Path

DATA_VERSION = 3955
ROOT = Path(__file__).resolve().parent.parent
OUT = ROOT / "src" / "main" / "resources" / "data" / "winterheart" / "structure"

# Minimal typed NBT writer
TAG_END = 0
TAG_BYTE = 1
TAG_SHORT = 2
TAG_INT = 3
TAG_LONG = 4
TAG_FLOAT = 5
TAG_DOUBLE = 6
TAG_BYTE_ARRAY = 7
TAG_STRING = 8
TAG_LIST = 9
TAG_COMPOUND = 10
TAG_INT_ARRAY = 11
TAG_LONG_ARRAY = 12


class ByteTag:
    def __init__(self, v): self.v = int(v)


class IntTag:
    def __init__(self, v): self.v = int(v)


class DoubleTag:
    def __init__(self, v): self.v = float(v)


class StrTag:
    def __init__(self, v): self.v = str(v)


class ListTag:
    def __init__(self, elem_type, items):
        self.elem_type = elem_type
        self.items = list(items)


def _w_str(buf: bytearray, s: str):
    b = s.encode("utf-8")
    buf.extend(struct.pack(">H", len(b)))
    buf.extend(b)


def _infer_type(val):
    if isinstance(val, ByteTag): return TAG_BYTE
    if isinstance(val, IntTag): return TAG_INT
    if isinstance(val, int): return TAG_INT
    if isinstance(val, DoubleTag): return TAG_DOUBLE
    if isinstance(val, float): return TAG_DOUBLE
    if isinstance(val, (StrTag, str)): return TAG_STRING
    if isinstance(val, ListTag): return TAG_LIST
    if isinstance(val, dict): return TAG_COMPOUND
    raise TypeError(f"Unsupported NBT value type: {type(val)}")


def _w_payload(buf: bytearray, t: int, val):
    if t == TAG_BYTE:
        buf.extend(struct.pack(">b", val.v if isinstance(val, ByteTag) else int(val)))
    elif t == TAG_INT:
        buf.extend(struct.pack(">i", val.v if isinstance(val, IntTag) else int(val)))
    elif t == TAG_DOUBLE:
        buf.extend(struct.pack(">d", val.v if isinstance(val, DoubleTag) else float(val)))
    elif t == TAG_STRING:
        _w_str(buf, val.v if isinstance(val, StrTag) else str(val))
    elif t == TAG_LIST:
        buf.append(val.elem_type)
        buf.extend(struct.pack(">i", len(val.items)))
        for item in val.items:
            _w_payload(buf, val.elem_type, item)
    elif t == TAG_COMPOUND:
        for k, v in val.items():
            et = _infer_type(v)
            buf.append(et)
            _w_str(buf, k)
            _w_payload(buf, et, v)
        buf.append(TAG_END)
    else:
        raise ValueError(f"Unsupported tag id {t}")


def encode_nbt(root_compound: dict) -> bytes:
    buf = bytearray()
    buf.append(TAG_COMPOUND)
    _w_str(buf, "")
    _w_payload(buf, TAG_COMPOUND, root_compound)
    return bytes(buf)


class StructureBuilder:
    def __init__(self, sx: int, sy: int, sz: int):
        self.sx, self.sy, self.sz = sx, sy, sz
        self.palette = []
        self.palette_map = {}
        self.blocks = {}
        self.entities = []

    def _state_id(self, name: str, props: dict | None = None) -> int:
        key = (name, tuple(sorted((props or {}).items())))
        if key not in self.palette_map:
            entry = {"Name": StrTag(name)}
            if props:
                entry["Properties"] = {k: StrTag(v) for k, v in props.items()}
            self.palette_map[key] = len(self.palette)
            self.palette.append(entry)
        return self.palette_map[key]

    def set(self, x: int, y: int, z: int, name: str, props: dict | None = None, nbt: dict | None = None):
        if not (0 <= x < self.sx and 0 <= y < self.sy and 0 <= z < self.sz):
            return
        sid = self._state_id(name, props)
        entry = {
            "pos": ListTag(TAG_INT, [IntTag(x), IntTag(y), IntTag(z)]),
            "state": IntTag(sid),
        }
        if nbt:
            entry["nbt"] = nbt
        self.blocks[(x, y, z)] = entry

    def fill(self, x0: int, y0: int, z0: int, x1: int, y1: int, z1: int, name: str, props: dict | None = None):
        for x in range(x0, x1 + 1):
            for y in range(y0, y1 + 1):
                for z in range(z0, z1 + 1):
                    self.set(x, y, z, name, props)

    def add_entity(self, x: float, y: float, z: float, entity_id: str, extra_nbt: dict | None = None):
        nbt = {"id": StrTag(entity_id), "PersistenceRequired": ByteTag(1)}
        if extra_nbt:
            nbt.update(extra_nbt)
        self.entities.append({
            "pos": ListTag(TAG_DOUBLE, [DoubleTag(x), DoubleTag(y), DoubleTag(z)]),
            "blockPos": ListTag(TAG_INT, [IntTag(int(x)), IntTag(int(y)), IntTag(int(z))]),
            "nbt": nbt,
        })

    def save(self, rel_path: str):
        # Ensure palette always has air or at least 1 block
        if not self.palette:
            self._state_id("minecraft:air")
        root = {
            "DataVersion": IntTag(DATA_VERSION),
            "size": ListTag(TAG_INT, [IntTag(self.sx), IntTag(self.sy), IntTag(self.sz)]),
            "palette": ListTag(TAG_COMPOUND, self.palette),
            "blocks": ListTag(TAG_COMPOUND, [self.blocks[k] for k in sorted(self.blocks.keys())]),
            "entities": ListTag(TAG_COMPOUND, self.entities),
        }
        out_path = OUT / rel_path
        out_path.parent.mkdir(parents=True, exist_ok=True)
        raw = encode_nbt(root)
        with gzip.open(out_path, "wb") as gz:
            gz.write(raw)
        print(f"Wrote structure {out_path} ({len(self.blocks)} blocks, {len(self.entities)} entities)")


def build_storyteller_cabin():
    # 7x6x7 cozy log cabin with snowy roof, lit winter_hearth, kettle, chime, chest
    s = StructureBuilder(7, 6, 7)
    s.fill(0, 0, 0, 6, 0, 6, "minecraft:cobblestone")
    s.fill(1, 0, 1, 5, 0, 5, "winterheart:frostwood_planks")
    s.fill(1, 1, 1, 5, 3, 5, "minecraft:air")
    for y in (1, 2, 3):
        for x, z in [(0, 0), (6, 0), (0, 6), (6, 6)]:
            s.set(x, y, z, "winterheart:frostwood_log", {"axis": "y"})
        for x in range(1, 6):
            s.set(x, y, 0, "winterheart:frostwood_planks")
            if x != 3 or y == 3:
                s.set(x, y, 6, "winterheart:frostwood_planks")
        for z in range(1, 6):
            s.set(0, y, z, "winterheart:frostwood_planks")
            s.set(6, y, z, "winterheart:frostwood_planks")
    s.set(3, 1, 6, "minecraft:air")
    s.set(3, 2, 6, "minecraft:air")
    pane_props = {"east": "false", "north": "true", "south": "true", "waterlogged": "false", "west": "false"}
    s.set(0, 2, 3, "minecraft:glass_pane", pane_props)
    s.set(6, 2, 3, "minecraft:glass_pane", pane_props)
    s.fill(0, 4, 0, 6, 4, 6, "winterheart:frostwood_planks")
    s.fill(1, 5, 1, 5, 5, 5, "minecraft:snow_block")
    s.set(3, 1, 1, "winterheart:winter_hearth", {"facing": "south", "lit": "true"},
          {"BurnTicks": IntTag(36000)})
    s.set(3, 2, 1, "winterheart:hearth_kettle", {"facing": "south", "boiling": "false"})
    s.set(2, 3, 5, "winterheart:frost_chime")
    s.set(4, 3, 5, "winterheart:carved_winter_lantern", {"hanging": "true", "waterlogged": "false"})
    s.set(1, 1, 1, "minecraft:chest", {"facing": "south"},
          {"LootTable": StrTag("winterheart:chests/storyteller_cabin")})
    s.save("storyteller_cabin.nbt")


def build_glacier_obelisk():
    # 5x9x5 ancient froststone & packed_ice monument
    s = StructureBuilder(5, 9, 5)
    s.fill(0, 0, 0, 4, 0, 4, "winterheart:froststone_bricks")
    s.fill(0, 1, 0, 4, 8, 4, "minecraft:air")
    s.fill(1, 1, 1, 3, 1, 3, "winterheart:carved_froststone")
    for y in range(2, 7):
        s.set(2, y, 2, "minecraft:packed_ice" if y % 2 == 0 else "winterheart:carved_froststone")
    s.set(2, 7, 2, "minecraft:blue_ice")
    s.set(2, 8, 2, "winterheart:carved_froststone")
    for px, pz in [(0, 0), (4, 0), (0, 4), (4, 4)]:
        s.set(px, 1, pz, "winterheart:froststone_bricks")
        s.set(px, 2, pz, "minecraft:packed_ice")
    s.set(2, 1, 1, "minecraft:chest", {"facing": "north"},
          {"LootTable": StrTag("winterheart:chests/glacier_obelisk")})
    s.add_entity(2.5, 1.0, 0.5, "winterheart:rime_sprite")
    s.save("glacier_obelisk.nbt")


def build_winterheart_shrine():
    # 9x7x9 ancient circular sanctuary with unlit central hearth on carved_froststone, chest & Glacier Warden
    s = StructureBuilder(9, 7, 9)
    for x in range(9):
        for z in range(9):
            dist = abs(x - 4) + abs(z - 4)
            if dist <= 6:
                s.set(x, 0, z, "minecraft:blue_ice" if dist <= 1 else "winterheart:froststone_bricks")
    s.fill(1, 1, 1, 7, 5, 7, "minecraft:air")
    for px, pz in [(1, 1), (7, 1), (1, 7), (7, 7)]:
        for y in range(1, 5):
            s.set(px, y, pz, "winterheart:carved_froststone" if y in (1, 4) else "winterheart:froststone_bricks")
        s.set(px, 5, pz, "minecraft:packed_ice")
    for x in range(2, 7):
        s.set(x, 5, 1, "winterheart:froststone_bricks")
        s.set(x, 5, 7, "winterheart:froststone_bricks")
    for z in range(2, 7):
        s.set(1, 5, z, "winterheart:froststone_bricks")
        s.set(7, 5, z, "winterheart:froststone_bricks")
    s.set(4, 1, 4, "winterheart:carved_froststone")
    s.set(4, 2, 4, "winterheart:winter_hearth", {"facing": "south", "lit": "false"})
    s.set(4, 1, 2, "minecraft:chest", {"facing": "south"},
          {"LootTable": StrTag("winterheart:chests/winterheart_shrine")})
    s.add_entity(4.5, 1.0, 6.0, "winterheart:glacier_warden")
    s.save("winterheart_shrine.nbt")


def build_wayfarer_shrine():
    # 5x5x5 small roadside rest shelter (top-half slabs support roof snow layers cleanly)
    s = StructureBuilder(5, 5, 5)
    s.fill(0, 0, 0, 4, 0, 4, "minecraft:cobblestone")
    s.fill(1, 0, 1, 3, 0, 3, "winterheart:frostwood_planks")
    s.fill(0, 1, 0, 4, 3, 4, "minecraft:air")
    for px, pz in [(0, 0), (4, 0), (0, 4), (4, 4)]:
        s.set(px, 1, pz, "winterheart:frostwood_fence")
        s.set(px, 2, pz, "winterheart:frostwood_fence")
    s.fill(0, 3, 0, 4, 3, 4, "winterheart:frostwood_slab", {"type": "top", "waterlogged": "false"})
    s.fill(1, 4, 1, 3, 4, 3, "minecraft:snow")
    s.set(2, 2, 2, "winterheart:carved_winter_lantern", {"hanging": "true", "waterlogged": "false"})
    s.set(2, 1, 1, "minecraft:chest", {"facing": "south"},
          {"LootTable": StrTag("winterheart:chests/wayfarer_shrine")})
    s.save("wayfarer_shrine.nbt")


def build_village_templates():
    # 1. Hearthkeeper Cottage (for minecraft:village/snowy/houses)
    s = StructureBuilder(7, 6, 7)
    s.fill(0, 0, 0, 6, 0, 6, "minecraft:cobblestone")
    s.fill(1, 0, 1, 5, 0, 5, "winterheart:frostwood_planks")
    s.fill(1, 1, 1, 5, 3, 5, "minecraft:air")
    for y in (1, 2, 3):
        for x, z in [(0, 0), (6, 0), (0, 6), (6, 6)]:
            s.set(x, y, z, "winterheart:frostwood_log", {"axis": "y"})
        for x in range(1, 6):
            s.set(x, y, 0, "winterheart:frostwood_planks")
            if x != 3 or y == 3:
                s.set(x, y, 6, "winterheart:frostwood_planks")
        for z in range(1, 6):
            s.set(0, y, z, "winterheart:frostwood_planks")
            s.set(6, y, z, "winterheart:frostwood_planks")
    s.set(3, 1, 6, "minecraft:air")
    s.set(3, 2, 6, "minecraft:air")
    s.fill(0, 4, 0, 6, 4, 6, "winterheart:frostwood_planks")
    s.fill(1, 5, 1, 5, 5, 5, "minecraft:snow_block")

    s.set(2, 1, 2, "winterheart:offering_table", {"facing": "south", "has_offering": "false"})
    s.set(4, 1, 1, "winterheart:winter_hearth", {"facing": "south", "lit": "true"}, {"BurnTicks": IntTag(48000)})
    s.set(4, 2, 1, "winterheart:hearth_kettle", {"facing": "south", "boiling": "false"})
    s.set(2, 3, 5, "winterheart:carved_winter_lantern", {"hanging": "true", "waterlogged": "false"})

    s.set(3, 1, 6, "minecraft:jigsaw", {"orientation": "south_up"}, {
        "id": StrTag("minecraft:jigsaw"),
        "name": StrTag("minecraft:building_entrance"),
        "target": StrTag("minecraft:building_entrance"),
        "pool": StrTag("minecraft:empty"),
        "joint": StrTag("aligned"),
        "final_state": StrTag("minecraft:structure_void"),
    })
    s.set(3, 0, 3, "minecraft:jigsaw", {"orientation": "up_north"}, {
        "id": StrTag("minecraft:jigsaw"),
        "name": StrTag("minecraft:bottom"),
        "target": StrTag("minecraft:bottom"),
        "pool": StrTag("minecraft:village/snowy/villagers"),
        "joint": StrTag("rollable"),
        "final_state": StrTag("winterheart:frostwood_planks"),
    })
    s.save("village/hearthkeeper_house.nbt")

    # 2. Winter Lantern Post (for minecraft:village/snowy/decor)
    p = StructureBuilder(3, 5, 3)
    p.set(1, 0, 1, "minecraft:jigsaw", {"orientation": "down_south"}, {
        "id": StrTag("minecraft:jigsaw"),
        "name": StrTag("minecraft:bottom"),
        "target": StrTag("minecraft:bottom"),
        "pool": StrTag("minecraft:empty"),
        "joint": StrTag("rollable"),
        "final_state": StrTag("winterheart:frostwood_fence"),
    })
    p.set(1, 1, 1, "winterheart:frostwood_fence")
    p.set(1, 2, 1, "winterheart:frostwood_fence")
    p.set(1, 3, 1, "winterheart:frostwood_fence", {"east": "false", "north": "false", "south": "true", "waterlogged": "false", "west": "false"})
    p.set(1, 3, 2, "winterheart:frostwood_fence", {"east": "false", "north": "true", "south": "false", "waterlogged": "false", "west": "false"})
    p.set(1, 2, 2, "winterheart:carved_winter_lantern", {"hanging": "true", "waterlogged": "false"})
    p.save("village/winter_lantern_post.nbt")

    # 3. Village Offering Spruce (for minecraft:village/snowy/decor)
    t = StructureBuilder(5, 7, 5)
    t.set(2, 0, 2, "minecraft:jigsaw", {"orientation": "down_south"}, {
        "id": StrTag("minecraft:jigsaw"),
        "name": StrTag("minecraft:bottom"),
        "target": StrTag("minecraft:bottom"),
        "pool": StrTag("minecraft:empty"),
        "joint": StrTag("rollable"),
        "final_state": StrTag("winterheart:frostwood_log"),
    })
    for y in range(1, 6):
        t.set(2, y, 2, "winterheart:frostwood_log", {"axis": "y"})
    for x in range(1, 4):
        for z in range(1, 4):
            if not (x == 2 and z == 2):
                t.set(x, 4, z, "winterheart:frostwood_leaves", {"distance": "1", "persistent": "true", "waterlogged": "false"})
    t.set(2, 6, 2, "winterheart:frostwood_leaves", {"distance": "1", "persistent": "true", "waterlogged": "false"})
    # Solid fence arm supporting Frost Chime, solid base blocks under Offering Table and Hearth Lantern
    t.set(1, 3, 2, "winterheart:frostwood_fence", {"east": "true", "north": "false", "south": "false", "waterlogged": "false", "west": "false"})
    t.set(1, 2, 2, "winterheart:frost_chime")
    t.set(3, 0, 2, "winterheart:froststone_bricks")
    t.set(3, 1, 2, "winterheart:hearth_lantern", {"hanging": "false", "waterlogged": "false"})
    t.set(2, 0, 1, "winterheart:frostwood_planks")
    t.set(2, 1, 1, "winterheart:offering_table", {"facing": "north", "has_offering": "false"})
    t.save("village/offering_spruce.nbt")


def main():
    build_storyteller_cabin()
    build_glacier_obelisk()
    build_winterheart_shrine()
    build_wayfarer_shrine()
    build_village_templates()
    print("Generated all 7 Minecraft 1.21.1 NBT structures.")


if __name__ == "__main__":
    main()
