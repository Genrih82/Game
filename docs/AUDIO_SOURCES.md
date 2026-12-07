# Audio sources

## Cat — original app voice restored

`pet_cat.wav` uses the original procedural voice requested by the user.
Recreate with `python tools/generate_pet_sounds.py --restore-cat`.
The previously tried Kerzoven meow is no longer used or regenerated into the app.

## Dog bark — `app/src/main/res/raw/pet_dog.wav`

- Recording: **Single Dog Bark**, by **kwahmah_02**.
- Source: https://freesound.org/people/kwahmah_02/sounds/277058/
- Downloaded CC0 preview: https://cdn.freesound.org/previews/277/277058_4486188-hq.mp3
- License: **CC0 1.0**, https://creativecommons.org/publicdomain/zero/1.0/
- The complete bark is repeated twice with a 140 ms silent gap («гав-гав»),
  converted to PCM16 mono at 22,050 Hz, with balanced volume and 3 ms edge fades.
  No denoising or pitch change.
- Recreate with `python tools/prepare_dog_bark.py /path/to/dog-single.mp3 --ffmpeg /path/to/ffmpeg`.
- Source SHA-256 and preparation options are in `tools/pet_audio_sources.json`.

## Other pet voices

All files are bundled with the app; no network request is needed during playback.

| Pet | Recording / author | License | Adaptation |
| --- | --- | --- | --- |

| mouse | [Mouse Squeaks.wav](https://freesound.org/people/shyguy014/sounds/463789/) / shyguy014 | CC0 1.0 | Recorded rodent squeaks, without pitch change; short, softened excerpt |
| panda | [Giant panda twittering](https://commons.wikimedia.org/wiki/File:Giant_panda_twittering.ogg) / Mizunoryu | Public domain (PD-self) | Real giant panda call |
| rabbit | [Rabbit oinks and squeaks](https://commons.wikimedia.org/wiki/File:Rabbit_oinks_and_squeaks.wav) / kessir | CC0 1.0 | Real pet rabbit vocalization |
| fox | [foxBark2.wav](https://freesound.org/people/Setzilla/sounds/173208/) / Setzilla | CC0 1.0 | Real fox bark; CC0 preview from the original uploader |
| capybara | [Squeaking Guinea Pigs](https://freesound.org/people/Breviceps/sounds/583078/) / Breviceps | CC0 1.0 | Approximation made from a lower-pitched guinea pig recording; not an actual capybara recording |

Recordings are excerpted, converted to mono PCM16 at 22,050 Hz, gently denoised,
DC corrected, level balanced (RMS target 0.09, peak limit 0.55), and given 10 ms edge fades.
Capybara uses a natural rodent recording pitched down to 80%; it is an approximation,
not a documentary capybara vocalization. Mouse now uses recorded rodent squeaks,
with a quieter RMS target of 0.07; the former human imitation is no longer bundled.

Exact source URLs, original SHA-256 checksums, crop positions and pitch factors are in
`tools/pet_audio_sources.json`. After downloading those originals into a folder, run:

```
python tools/prepare_pet_recordings.py --sources /path/to/originals --ffmpeg /path/to/ffmpeg
```

To update only the mouse while keeping approved cat/dog files intact:

```
python tools/prepare_pet_recordings.py --sources /path/to/originals --ffmpeg /path/to/ffmpeg --pet mouse
```

Verified on 2026-11-30: all seven bundled WAVs are mono PCM16 / 22,050 Hz,
last 0.65–1.20 seconds, and have sample peaks below 0.56 (no clipping).
The approved original cat and double dog bark remain byte-for-byte unchanged:
- cat SHA-256: `cf639beb470d3868c54995127e3121da09fa38abea1d2b072fb9d5a18229dabf`
- dog SHA-256: `eef9289cd21615ed8aa5742b6f9ef210f4bd383bbca65ba43f5316255125fb99`

`tools/generate_pet_sounds.py` now writes only to `build/pet-sound-prototypes` and cannot
replace the curated app voices. The original cat voice is restored only with the explicit `--restore-cat` option.
