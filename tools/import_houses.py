"""Переносит авторские структуры в ресурсы мода без окружающего грунта и инвентарей."""
import argparse
import gzip
from pathlib import Path

import nbtlib as nbt


_SURFACE = 20
_GROUND = {"stone", "grass_block", "dirt", "tuff", "deepslate", "granite",
           "andesite", "diorite", "gravel", "sand", "clay", "bedrock", "water", "lava"}


def _convert(source, tier):
    original = nbt.load(source)
    if tuple(original["size"]) != (9, 40, 9):
        raise ValueError(f"Unexpected size in {source}")
    states, blocks, indices = [], [], {}
    signs = 0
    for block in original["blocks"]:
        index = int(block["state"])
        state = original["palette"][index]
        name = str(state["id"]).removeprefix("minecraft:")
        y = int(block["pos"][1])
        if name in _GROUND or name.endswith("_ore") or name in {"cave_air", "void_air"}:
            continue
        if name == "air" and y >= _SURFACE:
            continue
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
    source = parser.parse_args().source.resolve()
    output = Path(__file__).resolve().parents[1] / "src/main/resources/data/livingvillages/structure"
    if source == output.resolve():
        raise ValueError("Keep original structures outside the output directory")
    plans = {}
    for tier in range(1, 12):
        name = f"wood_man_house_level_{tier}.nbt"
        plans[name] = _convert(source / name, tier)
    output.mkdir(parents=True, exist_ok=True)
    for name, plan in plans.items():
        with (output / name).open("wb") as sink, gzip.GzipFile(filename="", mode="wb", fileobj=sink, mtime=0) as stream:
            plan.write(stream)


if __name__ == "__main__":
    _main()
