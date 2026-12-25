"""Render the original catalog GLBs in a physically lit studio.
Run with Blender 4.3+: blender -b -t 6 -P scripts/render_spatial_studio.py
Optional product keys after --. Never overwrites source GLB models.
"""
import bpy
import json
import sys
from pathlib import Path
from mathutils import Vector

ROOT = Path(__file__).resolve().parents[1]
CATALOG = json.loads((ROOT / 'src/components/spatialCatalog.json').read_text())
SUBSET = set(sys.argv[sys.argv.index('--') + 1:]) if '--' in sys.argv else set()

def aim(obj, target):
    obj.rotation_euler = (Vector(target) - obj.location).to_track_quat('-Z', 'Y').to_euler()

def area(name, center, offset, power, size, extent, color):
    data = bpy.data.lights.new(name, 'AREA')
    data.energy = power * extent ** 2
    data.shape = 'DISK'
    data.size = size * extent
    data.color = color
    light = bpy.data.objects.new(name, data)
    bpy.context.collection.objects.link(light)
    light.location = center + Vector(offset) * extent
    aim(light, center)

def render(row):
    bpy.ops.object.select_all(action='SELECT')
    bpy.ops.object.delete(use_global=False)
    # Use the shipped asset itself, not a reconstruction or stock photograph.
    bpy.ops.import_scene.gltf(filepath=str(ROOT / 'public' / row['model'].lstrip('/')))
    items = [obj for obj in bpy.context.scene.objects if obj.type == 'MESH']
    bpy.context.view_layer.update()
    bounds = [o.matrix_world @ Vector(v) for o in items for v in o.bound_box]
    lo = Vector(tuple(min(v[i] for v in bounds) for i in range(3)))
    hi = Vector(tuple(max(v[i] for v in bounds) for i in range(3)))
    center = (lo + hi) / 2
    extent = max(hi - lo)

    # Matte seamless backdrop; soft physically based key, fill and rim shadows.
    bpy.ops.mesh.primitive_plane_add(size=200 * extent, location=(center.x, center.y, lo.z - extent * .005))
    ground = bpy.context.object
    ground.name = 'Studio floor'
    material = bpy.data.materials.get('Studio warm porcelain')
    if material is None:
        material = bpy.data.materials.new('Studio warm porcelain')
        material.use_nodes = True
        bsdf = material.node_tree.nodes.get('Principled BSDF')
        bsdf.inputs['Base Color'].default_value = (.79, .74, .65, 1)
        bsdf.inputs['Roughness'].default_value = .88
    ground.data.materials.append(material)
    scene = bpy.context.scene
    scene.world = bpy.data.worlds.new('Studio world') if not scene.world else scene.world
    scene.world.use_nodes = True
    background = scene.world.node_tree.nodes.get('Background')
    background.inputs['Color'].default_value = (.73,.80,.90,1)
    background.inputs['Strength'].default_value = .24
    area('Large window key', center, (-1.5, -2.2, 2.2), 115, 2.4, extent, (1.0,.92,.83))
    area('Cool fill', center, (1.9, -1.2, 1.5), 55, 1.8, extent, (.86,.94,1.0))
    area('Rim softbox', center, (.7, 1.8, 2.2), 140, 1.7, extent, (1.0,.98,.92))

    key = row['key']
    offset = (3.9,-6.0,3.6)
    if key in {'watch','mouse','controller','notebook','pencils'}: offset = (3.3,-4.6,6.7)
    if key in {'headphones','sunglasses','tire'}: offset = (2.6,-6.4,2.7)
    bpy.ops.object.camera_add(location=center + Vector(offset) * extent / 3)
    camera = bpy.context.object
    aim(camera, center)
    camera.data.type = 'ORTHO'
    camera.data.ortho_scale = extent * 1.44
    camera.data.clip_end = 300 * extent
    scene.camera = camera
    scene.render.engine = 'BLENDER_EEVEE_NEXT'
    scene.eevee.taa_render_samples = 20
    scene.view_settings.view_transform = 'AgX'
    scene.view_settings.look = 'AgX - Medium High Contrast'
    scene.view_settings.exposure = -.1
    scene.render.resolution_x = 560
    scene.render.resolution_y = 560
    scene.render.resolution_percentage = 100
    scene.render.image_settings.file_format = 'JPEG'
    scene.render.image_settings.quality = 88
    scene.render.filepath = str(ROOT / 'public' / row['image'].lstrip('/'))
    bpy.ops.render.render(write_still=True)
    print('STUDIO COMPLETE', key, flush=True)

for row in CATALOG:
    if not SUBSET or row['key'] in SUBSET: render(row)
