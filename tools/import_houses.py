"""Переносит авторские структуры в ресурсы мода без окружающего грунта и инвентарей."""
import argparse
import gzip
import io
from pathlib import Path

import nbtlib as nbt


_SURFACE = 20
_GROUND = {"stone", "grass_block", "dirt", "tuff", "deepslate", "granite",
           "andesite", "diorite", "gravel", "sand", "clay", "bedrock", "water", "lava",
           "dirt_path"}


def _convert(source, tier, width, profession):
    original = nbt.load(source)
    if tuple(original["size"]) != (width, 40, width):
        raise ValueError(f"Unexpected size in {source}")
    states, blocks, indices = [], [], {}
    signs = 0
    for block in original["blocks"]:
        index = int(block["state"])
        state = original["palette"][index]
        name = str(state["id"]).removeprefix("minecraft:")
        y = int(block["pos"][1])
        if (name in _GROUND and (name != "dirt_path" or profession == "wood_man")
                or name.endswith("_ore") or name in {"cave_air", "void_air"}):
            continue
        if name == "air" and y >= _SURFACE:
            continue
        if name == "straw_bed":
            state = nbt.Compound({"id": nbt.String("minecraft:white_bed"),
                                  "properties": nbt.Compound(state["properties"])})
            state["properties"]["occupied"] = nbt.String("false")
        elif name == "chiseled_bookshelf":
            state = nbt.Compound(state)
            state["properties"] = nbt.Compound(state["properties"])
            for key in state["properties"]:
                if key.startswith("slot_"):
                    state["properties"][key] = nbt.String("false")
        if index not in indices:
            indices[index] = len(states)
            states.append(state)
        # Текст создаёт сервер. Не переносим команды, содержимое сундуков и сущности.
        blocks.append(nbt.Compound(pos=block["pos"], state=nbt.Int(indices[index])))
        signs += int(name.endswith("_sign"))
    if signs != 1:
        raise ValueError(f"Expected one sign in {source}")
    result = nbt.File({
        "size": original["size"], "surface": nbt.Int(_SURFACE), "tier": nbt.Int(tier),
        "palette": nbt.List[nbt.Compound](states), "blocks": nbt.List[nbt.Compound](blocks),
        "entities": nbt.List[nbt.Compound](),
    })
    if "DataVersion" in original:
        result["DataVersion"] = original["DataVersion"]
    return result


def _main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("source", type=Path)
    parser.add_argument("--from-level", type=int, default=1, choices=range(1, 17))
    parser.add_argument("--profession", choices=("wood_man", "miner", "wheat_farmer"), default="wood_man")
    args = parser.parse_args()
    source = args.source.resolve()
    output = Path(__file__).resolve().parents[1] / "src/main/resources/data/livingvillages/structure"
    if source == output.resolve():
        raise ValueError("Keep original structures outside the output directory")
    plans = {}
    levels = {"wood_man": range(1, 17), "miner": (1, 2, 3, 5), "wheat_farmer": range(1, 7)}
    for tier in levels[args.profession]:
        if tier < args.from_level:
            continue
        name = f"{args.profession}_house_level_{tier}.nbt"
        plans[name] = _convert(source / name, tier, 18 if args.profession == "miner" else 9, args.profession)
    encoded = {}
    for name, plan in plans.items():
        buffer = io.BytesIO()
        plan.write(buffer)
        encoded[name] = gzip.compress(buffer.getvalue(), mtime=0)
    output.mkdir(parents=True, exist_ok=True)
    for name, contents in encoded.items():
        (output / name).write_bytes(contents)


if __name__ == "__main__":
    _main()
