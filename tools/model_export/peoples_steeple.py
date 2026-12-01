"""Bake the People's Steeple Blockbench source into its Java layer, texture and glow layer.

Source: outputs/peoples-steeple/PeoplesSteeple.bbmodel (built by build_peoples_steeple.py there). Every outliner group
that exports becomes a part; groups nested in groups become child parts. Blockbench's entity export maps a point
(X, Y, Z) to model (-X, -Y, Z); the root sits Blockbench Y 12 (the upper grip, where the hand holds) at model y 0.
Hidden groups (the flat flame planes) are left out: the game draws the flame with a shader.

The hilt's travel and timing are read from the build script so the preview and the game agree.

Run:  python -I tools/model_export/peoples_steeple.py
"""

import base64
import io
import json
import re
import sys
from pathlib import Path

from PIL import Image

ROOT = Path(__file__).resolve().parents[2]
SOURCE_DIR = ROOT / "outputs/peoples-steeple"
PROJECT = SOURCE_DIR / "PeoplesSteeple.bbmodel"
ASSETS = ROOT / "src/main/resources/assets/hemomancy"
TEXTURE = ASSETS / "textures/entity/unstained_weapons/peoples_steeple.png"
GLOW = ASSETS / "textures/entity/unstained_weapons/peoples_steeple_glow.png"
PACKAGE = "com.vincenthuto.hemomancy.client.model.item.unstained"
JAVA = ROOT / "src/main/java" / PACKAGE.replace(".", "/") / "PeoplesSteepleModel.java"
ANCHOR_Y = 12.0
GLOWING_GROUP = "Pale blue settings"
MOVING = ("upper_grip", "lower_assembly", "binding", "outer_sleeve", "inner_sleeve", "butt_spike")


def build_constants():
    text = (SOURCE_DIR / "build_peoples_steeple.py").read_text(encoding="utf-8")
    found = {}
    for line in text.splitlines():
        match = re.match(r"^([A-Z_, ]+) = ([\d, ]+)$", line)
        if match:
            for name, value in zip(match.group(1).split(","), match.group(2).split(",")):
                found[name.strip()] = int(value)
    return found


def f(value):
    return f"{float(value):.6g}F"


def snake(name):
    return re.sub(r"[^a-z0-9]+", "_", name.lower()).strip("_")


def model_point(point):
    x, y, z = point
    return (-x, -y + ANCHOR_Y, z)


def main():
    project = json.loads(PROJECT.read_text(encoding="utf-8"))
    groups = {g["uuid"]: g for g in project["groups"]}
    elements = {e["uuid"]: e for e in project["elements"]}
    tex, = project["textures"]
    image = Image.open(io.BytesIO(base64.b64decode(tex["source"].split(",", 1)[1]))).convert("RGBA")
    glow = Image.new("RGBA", image.size)
    lines = []

    def cube(element, pivot):
        x0, y0, z0 = element["from"]
        x1, y1, z1 = element["to"]
        size = (x1 - x0, y1 - y0, z1 - z0)
        assert all(s == int(s) and s >= 1 for s in size), (element["name"], size)
        assert not any(element.get("rotation", [0, 0, 0])), element["name"]
        u, v = element["uv_offset"]
        corner = (-x1 - pivot[0], -y1 + ANCHOR_Y - pivot[1], z0 - pivot[2])
        inflate = element.get("inflate", 0)
        deformation = f", new CubeDeformation({f(inflate)})" if inflate else ""
        return (f".texOffs({u}, {v}).addBox({f(corner[0])}, {f(corner[1])}, {f(corner[2])}, "
                f"{f(size[0])}, {f(size[1])}, {f(size[2])}{deformation})")

    def copy_glow(element):
        u, v = element["uv_offset"]
        w, h, d = (int(element["to"][i] - element["from"][i]) for i in range(3))
        for x in range(u, u + 2 * (d + w)):
            for y in range(v, v + d + h):
                if 0 <= x < image.width and 0 <= y < image.height:
                    glow.putpixel((x, y), image.getpixel((x, y)))

    def emit(node, parent_var, parent_pivot):
        group = groups[node["uuid"]]
        if not group.get("export", True) or not group.get("visibility", True):
            return
        name = snake(group["name"])
        pivot = model_point(group["origin"])
        offset = tuple(pivot[i] - parent_pivot[i] for i in range(3))
        cubes = []
        children = []
        for child in node["children"]:
            if isinstance(child, str):
                element = elements[child]
                if element.get("export", True) is False or element.get("visibility", True) is False:
                    continue
                cubes.append(cube(element, pivot))
                if group["name"] == GLOWING_GROUP:
                    copy_glow(element)
            else:
                children.append(child)
        builder = "CubeListBuilder.create()" + "".join("\n\t\t\t\t" + c for c in cubes)
        lines.append(f"\t\tPartDefinition {name} = {parent_var}.addOrReplaceChild(\"{name}\", {builder},\n"
                     f"\t\t\t\tPartPose.offset({f(offset[0])}, {f(offset[1])}, {f(offset[2])}));")
        for child in children:
            emit(child, name, pivot)

    for node in project["outliner"]:
        emit(node, "root", (0.0, 0.0, 0.0))

    constants = build_constants()
    width, height = image.size
    fields = "\n".join(f"\tpublic final ModelPart {snake_to_camel(n)};" for n in MOVING)
    lookups = {"upper_grip": "root.getChild(\"upper_grip\")", "lower_assembly": "root.getChild(\"lower_assembly\")",
               "binding": "root.getChild(\"lower_assembly\").getChild(\"binding\")",
               "outer_sleeve": "root.getChild(\"outer_sleeve\")", "inner_sleeve": "root.getChild(\"inner_sleeve\")",
               "butt_spike": "root.getChild(\"butt_spike\")"}
    assigns = "\n".join(f"\t\tthis.{snake_to_camel(n)} = {lookups[n]};" for n in MOVING)
    JAVA.write_text(f"""// Generated by tools/model_export/peoples_steeple.py from outputs/peoples-steeple/PeoplesSteeple.bbmodel.
package {PACKAGE};

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.vincenthuto.hemomancy.Hemomancy;
import net.minecraft.client.model.Model;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.client.model.geom.PartPose;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.CubeListBuilder;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.model.geom.builders.MeshDefinition;
import net.minecraft.client.model.geom.builders.PartDefinition;
import net.minecraft.client.renderer.RenderType;

/**
 * The People's Steeple: pale silver blade, verdigris bell guard and a hilt that draws out into a haft. The moving parts
 * are posed by {{@link PeoplesSteeplePose}} from one extension value; the travel below is the Blockbench build's.
 */
public class PeoplesSteepleModel extends Model {{
	public static final ModelLayerLocation LAYER_LOCATION = new ModelLayerLocation(Hemomancy.rloc("peoples_steeple"), "root");
	/** Blockbench pixels each moving part travels down at full extension, and the change's length in ticks. */
	public static final float LOWER_DROP = {f(constants['LOWER_DROP'])}, INNER_DROP = {f(constants['INNER_DROP'])},
			OUTER_DROP = {f(constants['OUTER_DROP'])}, SPIKE_EXTRA = {f(constants['SPIKE_EXTRA'])};
	public static final int TICKS = {constants['TICKS']}, UNLOCK_END = {constants['UNLOCK_END']}, SLIDE_END = {constants['SLIDE_END']};

	private final ModelPart root;
{fields}

	public PeoplesSteepleModel(ModelPart root) {{
		super(RenderType::entityCutoutNoCull);
		this.root = root.getChild("root");
		ModelPart parts = this.root;
{assigns.replace("root.getChild", "parts.getChild")}
	}}

	public ModelPart root() {{
		return root;
	}}

	public static LayerDefinition createBodyLayer() {{
		MeshDefinition mesh = new MeshDefinition();
		PartDefinition root = mesh.getRoot().addOrReplaceChild("root", CubeListBuilder.create(),
				PartPose.offset(0.0F, 0.0F, 0.0F));
{chr(10).join(lines)}
		return LayerDefinition.create(mesh, {width}, {height});
	}}

	@Override
	public void renderToBuffer(PoseStack poseStack, VertexConsumer vertexConsumer, int packedLight, int packedOverlay,
			int color) {{
		root.render(poseStack, vertexConsumer, packedLight, packedOverlay, color);
	}}
}}
""", encoding="utf-8")
    TEXTURE.parent.mkdir(parents=True, exist_ok=True)
    image.save(TEXTURE)
    glow.save(GLOW)
    print(f"wrote {JAVA.name}, {TEXTURE.name}, {GLOW.name}")


def snake_to_camel(name):
    head, *rest = name.split("_")
    return head + "".join(part.title() for part in rest)


if __name__ == "__main__":
    sys.exit(main())
