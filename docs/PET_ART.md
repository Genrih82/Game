# Furry animal wardrobe

Seven transparent illustrations replace the former slime renderer: cat, dog, mouse,
capybara, rabbit, fox and panda. Assets are in `app/src/main/res/drawable-nodpi`.
They were generated using the built-in image_gen tool, with the user-approved
`design/pets/approved-animal-style.png` as the visual reference. This is a generated
character design, not a guarantee of worldwide uniqueness or trademark clearance.
No named cartoon characters were used in the prompts.

Four transparent clothing sheets cover the existing 26 catalog IDs. The catalog,
purchase keys, stars, pet names and selected colors retain their existing IDs.
Animal-specific body, eye, forehead and bow anchors live in
`design/pets/art-manifest.json`. Regenerate the Kotlin constants with
`python tools/generate_pet_art_geometry.py` after changing the manifest.

`AnimalPet.kt` draws the fur, then clothes. Clothes move with the animal.
Resting, running and jumping use independent motions; blinking and breathing are
small draw-time animations. They stop outside the STARTED lifecycle.
A shared 24 MiB bitmap cache limits repeated decoding across wardrobe cards.
Natural colors are retained by default; chosen colors preserve fur shading.
Dark mode adds a subtle halo for contrast.

`design/pets/fit-review.html` is a static fitting aid, not an Android screenshot.
Geometry contract tests check coverage of every catalog pet and clothing item.
The old renderer is archived as text under `design/pets/legacy` for comparison.
Audio licenses and preparation are documented separately in `AUDIO_SOURCES.md`.

## Fur coloring and greeting (2026-12-01)

`FurColoring` replaces the former whole-picture ColorMatrix. Per-species eye and
nose shapes, pink skin, transparent edges, dark markings and light chest patches
are protected. Source fur luminance retains stripes and texture. White-furred
rabbit/panda use a reduced white-patch protection so their main coat can change.
Processed coat bitmaps are cached separately (12 MiB) and prepared off the UI
thread; clothing is never included in that processing. New natural color IDs
(gray, ginger, brown, cream) supplement existing saved palette IDs.
Names are edited only on the Pets tab; coats are selected only on Wardrobe.

`kitten_greeting_parts.png` contains a body and a separate arm. `GreetingKitten`
animates a 700 ms entrance with a walking bob, raises the arm at its shoulder,
then waves three times. The intro lasts 3 s and stops when the app is not resumed.
The ordinary pet artwork and its purchased accessories are unchanged.
`coat-review.html` and `greeting-review.html` are browser fitting aids, not
screenshots of a running Android device.

## Fitted garments and testing access (2026-12-01)

Body clothes now use a cached 16×16 textured mesh (`FittedClothing`) instead of a
single flat rectangle. Shirt length ends at the waist, outer vertices follow the
downward arms, and garment dimensions vary with the animal's torso. A small
contact shadow and curved edge shading give the cloth depth. The original tinted
head and foreground paws are composited over the garment, before neck ornaments,
glasses and hats. The selected outfit follows the same animated animal transform.
`fitted-clothing-review.html` previews all 8 body garments on all 7 animals using
the same mesh and occlusion math (a fitting aid, not an Android screenshot).
Rendering uses Compose Canvas/Vertices with atlas texture coordinates:
https://developer.android.com/reference/kotlin/androidx/compose/ui/graphics/Vertices

`BuildConfig.WARDROBE_FREE_TESTING` is true for debug APKs, false by default and
for release. All pets, outfits, names and coats can be tried with zero stars.
Existing earned stars and owned sets are retained: free selection only saves the
selected pet / equipped item, and does not grant permanent purchases. Paid
acquisition behavior remains covered by the existing tests. Store reads allow
unowned selections only while the test flag is enabled.

## Shoulder and sleeve correction after Git sync

Greeting arm now draws behind the body with shoulder (665, 565), inside opaque fur;
the bottom of the arm extends below the joint into the body. Alpha sampling of the
actual atlas confirmed overlap for all angles 50–152 degrees. The timeline uses one
Animatable owner, a smooth raise and an eased wave envelope; completion of that
same timeline opens the welcome form (no independent parent delay).

Sleeves now use per-animal shoulder-to-paw axes and per-garment cuff landmarks.
Gaussian influence blends cuff translation, rotation and length scaling into the
body mesh. Short sleeves expose the forearm; hoodie cuffs sit near the wrist.
Foreground fur masks follow those same arm axes. Browser fitting and geometry tests
cover the 7 animals and 8 body garments. These previews do not replace device QA.

Pulled origin/main through 5817a5b while retaining local pet features. Remote DB 10
introduced task_attempt.practice; local DB 10 introduced vibrationEnabled. Unified
schema 11 accepts both via conditional additions in migration 10→11. SQLite smoke
checks cover schema 9, both variants of 10 and a 10 containing both columns.
Android Room migration tests cover schema 9 and both 10 variants; device execution
must be reported separately from compilation and the host SQL checks.

Final sleeve correction uses Gaussian blending with per-arm length scaling as well
as rotation; cuff landmarks sit within ~0.12 virtual pixels of their arm axes in
the fitting preview. Forearm and paw paths are explicitly unioned, avoiding holes
where contours have different winding. JVM tests verify cuff placement and that
all mesh triangles keep their orientation.

## Flexible pet animation (2026-12-01)

All seven animals share a continuous skin mesh with animal-specific shoulders,
elbows, hips, feet, neck and ear joints (`PetSkeleton.kt`). Walking alternates
hind legs and forepaws; dancing bends the elbows and shifts weight between feet.
A shuffled pose bag includes walking, dancing, jumping, sitting and resting.
Correct-answer feedback temporarily selects Dancing without changing saved data.

Body clothes and neck ornaments are composited once with the recolored fur, then
skinned together: a cuff and the paw beneath it use the same deformation. Headwear
follows the head; the ear bow follows its ear. Composite images have a 16 MiB cache
and are prepared off the UI thread. The mesh reuses coordinate buffers and
precomputed per-vertex bone weights. No new image generation or library dependency.
Native rendering API: https://developer.android.com/reference/android/graphics/Canvas#drawBitmapMesh(android.graphics.Bitmap,int,int,float[],int,int[],int,android.graphics.Paint)

Faces blink, glance, tilt and smile; dancing also adds a wink. Eyelids draw below
glasses. Pose weights share one Compose Transition, animation values are read in
Canvas, and the clock/pose loop stop outside RESUMED. Infinite transitions obey
Compose's system motion-duration scale; a neutral/resting frame remains legible.
No FPS or battery improvement is claimed without a device trace.

`flexible-pets-review.html` is a browser fitting aid, not an Android screenshot.
`flexible-rigs.json` mirrors measured anatomy; `flexible-motion-review.js` mirrors
motion math for visual checking. Browser triangle clipping can introduce seams
that are not part of the source PNGs. JVM tests cover neutral identity, loops,
alternating legs, dancing paws, blink closure and mesh orientation for all pets.

## Jump before hello

Welcome now has ordered phases on one timeline: jump up from below, apex,
landing, a brief squash/stretch settling motion, then paw raising and waving.
The hello text stays hidden until the landing/settling phases finish; its space
is reserved so revealing it does not shift the kitten. The canvas clips flight
outside its bounds. Resetting/restarting the greeting immediately hides its text.
The arm root remains embedded under the body throughout the jump and the wave.
