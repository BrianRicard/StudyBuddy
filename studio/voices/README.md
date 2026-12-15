# Clubhouse voices

[Listen to all twelve buddies](../docs/buddy-voices.mp3). In order you’ll hear Bunny, Fox, Cat, Panda, Dog, Owl, Axolotl, Hero Gecko, Thunder Ram, Royal Unicorn, Moon Wolf and Crystal Dragon. Each buddy speaks English first, then French. Every buddy can speak both languages.

The buddies speak from the [shared script](../src/voiceLines.js) and [character lines](../audition/script.json). The shipped app can play these clips offline without a speech service or recording permission. Profile names, homework lists and answers are never part of a buddy clip. Lesson narration, dictée and recording a poem have their own audio controls and take priority.

## Build and playback

Normal builds use the checked-in recordings directly. Each language file maps a cue to base64 Ogg Opus audio. The portable HTML includes the packs. Gradle uses Vite’s Android mode to extract them into individual uncompressed assets so MediaPlayer can open one clip at a time. The WebView receives the same captions and mouth movements without loading the audio banks into JavaScript. The digits in `motion.json` represent the mouth opening every 50 ms, derived from each finished clip. Reduced motion disables this animation.

## Selected cast

[Hear the buddies during homework](../docs/clubhouse-homework.mp3). Clover asks for help with dictée, Finn suggests times tables and Mochi celebrates finishing homework. Each buddy speaks in English, then in French.

These are the [selected voices](../audition/cast.json) in sample order.

| Buddy | English | French |
| --- | --- | --- |
| Bunny | Clover | Clover |
| Fox | Finn | Finn |
| Cat | Miso | Miso |
| Panda | Mochi | Mochi |
| Dog | Biscuit | Sunny |
| Owl | Olive | Olive |
| Axolotl | Bubbles | Bubbles |
| Hero Gecko | Dash | Dash |
| Thunder Ram | Boom | Boom |
| Royal Unicorn | Pearl | Pearl |
| Moon Wolf | Luna | Luna |
| Crystal Dragon | Opal | Spark |

Each buddy has 49 lines per language. Reading, retry and high five reuse the chosen audition takes with character-specific captions. Qwen3-TTS Base generates the remaining 46 lines from the reading voice in the matching language. The packer raises French Finn by 1½ semitones once, preserving the pace. The [comparison](../docs/finn-fr.mp3) plays the original first in each pair.

## Regenerate the Clubhouse recordings

The `picks` field in [cast.json](../audition/cast.json) has the same shape as a complete **Download my picks** export from the [voice studio](../audition/README.md). Copy the two language maps into that field and leave the tuning and cue settings intact. Each name maps to a recording index through [crew.json](../audition/crew.json). The renderer checks every selection before synthesis.

Use Node 22+, Python 3.12, FFmpeg with libopus, and the [Qwen3-TTS setup](../audition/README.md#how-the-voices-are-made) up to and including the 0.6B Base model download. Only the Base model is required to reuse these voices. From the repository root with that virtual environment active, run

```sh
python studio/tools/renderCast.py "$work" perform
# Review the generated WAVs in "$work/takes" before packaging.
python studio/tools/renderCast.py "$work" pack
```

The renderer uses the checked-in reading clips by default. You can supply original, untuned synthetic reading WAVs in `$work/references` using the audition file names. French Finn has a dedicated [unshifted source](../audition/references/fox-2-fr-reading.mp3). The studio MP3s already include any pitch adjustment. The three shared audition scenes go directly from those MP3s to Opus.

The renderer stores WAVs under `$work/takes/<voice name>` and skips existing files. Use a fresh work directory after editing dialogue or replacing a reference. To rebuild just Dog and Crystal Dragon, add `--buddies dog crystal_dragon` to both commands. Other characters keep their recordings and animation data.

For a retake, use a fresh directory with `--models "$work" --seed 4102 --only dog-fr-hello` and copy the reviewed replacement into the corresponding voice folder. Check pronunciation, intonation, volume, pauses and stray sounds. If needed, `$work/trims.json` maps WAV filenames to seconds to trim from the start. Keep edits specific to the reviewed render. Only the packed files are needed at runtime.

After packaging, run the following checks from `studio/`.

```sh
npm test
npm run build
node tests/buddyTalk.mjs
npm run test:audition
```

When editing retry or high five dialogue, update the Android captions in `core/core-ui/src/main/res/values{,-fr}/practice_buddy.xml` too. The voice tests compare those captions with the script.
