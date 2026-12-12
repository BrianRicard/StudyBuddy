# Buddy rigs

The browser creates Bunny and Fox directly from `src/buddy.js`. Each uses a tree of independently animated rigid joints and merged, vertex-colored meshes. The cel bands and rim light are implemented in the browser shader. The glTF and Blender files preserve the palette in a standard vertex-color material, so other viewers can light the models independently.

Open `Buddies.blend` to edit both rigs in Blender. `bunny.glb` and `fox.glb` are standalone exports with six animation clips each (`idle`, `walk`, `wave`, `think`, `happy`, `celebrate`). Both models face positive Z in glTF, with their feet near Y = 0. Blender converts these axes on import.

In the browser, call `setHat(id)` on the object returned by `createBuddy(animal)`. In Blender, select the named parent under Head for `tophat`, `cap`, `crown`, `wizard` or `headphones` and reset its scale to 1 to reveal it. Keep unused hat parents at 0.0001 scale. This keeps them hidden inside the head in viewers without visibility tracks. The browser also shifts and tilts ears automatically for wide hats. The exported animation clips describe the bare-headed poses.

## Regenerate exports

From the studio directory with Node 24 and Blender 4.3 installed, run the commands below. Regeneration overwrites the exports, so save any manual Blender edits under another name first.

```sh
npm ci
node models/export.mjs
blender --background --factory-startup --python-exit-code 1 --python models/blender.py
```
