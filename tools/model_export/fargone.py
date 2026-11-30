"""Bake the five Fargone rigs and atlases from their editable Blockbench projects."""

from base64 import b64decode
import argparse
import json

from export_choir_keeper_java import ASSETS, ROOT, export_mesh, resolve_outliner


ART = ROOT / "docs/art/fargone-redesign"
JAVA = ROOT / "src/main/java/com/vincenthuto/hemomancy/client/model/entity/mob/monster"
TEXTURES = ASSETS / "textures/entity/fargone"
VARIANTS = ("Scout", "Attendant", "Guard", "Elder", "Reclaimed")


def name_groups(group):
    name = group["name"]
    group["name"] = "root" if name == "Fargone" else name.lower().replace(" ", "_")
    for child in group["children"]:
        if isinstance(child, dict):
            name_groups(child)


def export(variant):
    source = ART / f"Fargone{variant}.bbmodel"
    project = json.loads(source.read_bytes())
    if "groups" in project:
        resolve_outliner(project)
    root, = project["outliner"]
    name_groups(root)
    texture, = project["textures"]
    filename = f"fargone_{variant.lower()}.png"
    png = b64decode(texture["source"].split(",", 1)[1], validate=True)
    if png != (ART / filename).read_bytes():
        raise ValueError(f"{source.name}: embedded and standalone atlases differ")

    mesh_name = f"Fargone{variant}Mesh"
    mesh = export_mesh(
        project,
        package="com.vincenthuto.hemomancy.client.model.entity.mob.monster",
        mesh_name=mesh_name,
        source=f"tools/model_export/fargone.py from {source.relative_to(ROOT).as_posix()}",
        split_parts=True,
    )
    return {JAVA / f"{mesh_name}.java": mesh.encode("utf-8"), TEXTURES / filename: png}


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--check", action="store_true", help="Check generated assets without writing them")
    args = parser.parse_args()
    for variant in VARIANTS:
        for path, expected in export(variant).items():
            if args.check:
                actual = path.read_bytes() if path.exists() else None
                if actual is not None and path.suffix == ".java":
                    actual = actual.replace(b"\r\n", b"\n")
                if actual != expected:
                    raise SystemExit(f"Stale Fargone asset: {path.relative_to(ROOT)}")
            else:
                path.write_bytes(expected)


if __name__ == "__main__":
    main()
