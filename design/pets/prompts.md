# Image generation record

Tool: built-in `image_gen.imagegen`, referenced-image generation, transparent_background=true.
Reference: `approved-animal-style.png` (user-approved furry animal concept).
All final PNGs were copied intact; no programmatic image editing/background removal.

## Animal prompt recipe

Create a production-ready transparent cutout for a children's dress-up Android app,
matching the supplied reference: soft detailed fur, friendly expressive eyes,
rounded child-friendly proportions, upright front view, full body, visible paws,
arms resting slightly away from the torso. Distinct head/body, not slime or jelly.
One unclothed animal only; no props, text, other animals, scenery, ground shadow
or external glow. Square canvas, true transparent background, generous margins.
Keep the face and torso unobstructed so clothes can be drawn over them.

Species variants: gray tabby kitten; golden puppy; gray mouse with round ears;
tan capybara; cream rabbit with tall ears; orange fox with white chest and tail;
black-and-white giant panda. Intended initial landmarks were eyes around 34%,
neck 52–55%, torso to 80%, feet around 90–92%; actual anchors were measured
separately per result in art-manifest.json.

Outputs: pet_cat_art.png, pet_dog_art.png, pet_mouse_art.png,
pet_capybara_art.png, pet_rabbit_art.png, pet_fox_art.png, pet_panda_art.png.

## Clothing prompt recipe

Production clothing atlas matching the reference animals' soft storybook shading.
Only standalone front-facing clothes, no animals, people, mannequin/body parts,
labels, text, grid lines or background. True alpha outside and in openings.
Exact grid, generous transparent padding (~12% per cell); fit upright small animal
bodies with separate heads and paws. Rich fabric details and soft rounded edges.

Row-major atlases:
- outfits_body.png, 4×2: blue T-shirt, pink T-shirt, blue hoodie, pink hoodie,
  dress, overalls, traveler jacket, laboratory coat.
- outfits_hats.png, 4×2: party hat, crown, baseball cap, beanie, flower crown,
  hair bow, astronaut helmet, wizard hat.
- outfits_glasses.png, 3×2: round glasses, star glasses, sunglasses, heart glasses,
  aviator goggles, empty final cell.
- outfits_neck.png, 3×2: bow tie, star pendant, scarf, tie, medal, empty final cell.

Tool outputs were generated in the current Codex conversation on 2026-11-30.
Source rectangles retain transparent padding and are stored in art-manifest.json.

## Articulated welcome kitten — 2026-12-01

Built-in image_gen, identity-preserve edit, transparent_background=true.
Reference / identity: `app/src/main/res/drawable-nodpi/pet_cat_art.png`.
Saved unchanged as `app/src/main/res/drawable-nodpi/kitten_greeting_parts.png`.
Tool output: exec-eac4c65c-6544-42e6-a795-f11d1ceffa8e.png.

Prompt: Two equal-width transparent atlas cells. Left: same gray tabby kitten,
green eyes, pink nose, cream muzzle/chest/paws, full upright body, feet/tail and
viewer-left arm; remove only viewer-right arm, leaving a clean furry body edge.
Right: detached matching gray tabby arm, vertically raised with palm facing us,
cream paw with small pink pads and rounded shoulder/base at bottom. Match fur,
proportions, lighting and style to reference; keep generous padding and true alpha.
No scenery, text, lines, shadows, glows, props, additional body parts or animals.
