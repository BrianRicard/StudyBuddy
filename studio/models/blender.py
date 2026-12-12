"""Build an editable Blender scene from the two self-contained binary glTF rigs."""
from pathlib import Path

import bpy

folder = Path(__file__).parent
bpy.ops.wm.read_factory_settings(use_empty=True)
scene = bpy.context.scene
scene.render.fps = 30
scene.frame_end = 114
scene.view_settings.view_transform = "Standard"
bpy.context.preferences.filepaths.save_version = 0
for name, x in [('bunny', -.86), ('fox', .86)]:
    before = set(scene.objects)
    bpy.ops.import_scene.gltf(filepath=str(folder / (name + '.glb')))
    imported = set(scene.objects) - before
    root = next(obj for obj in imported if not obj.parent)
    root.location.x = x
    for obj in imported:
        obj.name = f'{name}.{obj.name}'
    print(name, len(imported), 'nodes')
    assert len(imported) >= 35
for screen in bpy.data.screens:
    for area in screen.areas:
        if area.type == 'VIEW_3D':
            space = area.spaces.active
            space.overlay.show_overlays = False
            space.shading.color_type = 'VERTEX'
            space.region_3d.view_distance = 4.5
            space.region_3d.view_location = (0,0,.9)
            space.region_3d.view_rotation = (.73,.68345,0,0)
            space.region_3d.view_perspective = 'ORTHO'
assert len(bpy.data.actions) > 6
bpy.ops.wm.save_as_mainfile(filepath=str(folder / 'Buddies.blend'), compress=True)
