# Clubhouse voices

[Listen to all twelve buddies](../docs/buddy-voices.mp3). In order you’ll hear Bunny, Fox, Cat, Panda, Dog, Owl, Axolotl, Hero Gecko, Thunder Ram, Royal Unicorn, Moon Wolf and Crystal Dragon. The sample alternates English and French. Every buddy can speak both languages.

The buddies speak from the [shared script](../src/voiceLines.js) and [character lines](../audition/script.json). The shipped app can play these clips offline without a speech service or recording permission. Profile names, homework lists and answers are never part of a buddy clip. Lesson narration, dictée and recording a poem have their own audio controls and take priority.

## Build and playback

Normal builds use the checked-in recordings directly. Each language file maps a cue to base64 Ogg Opus audio. The portable HTML includes the packs. Gradle uses Vite’s Android mode to extract them into individual uncompressed assets so MediaPlayer can open one clip at a time. The WebView receives the same captions and mouth movements without loading the audio banks into JavaScript. The digits in `motion.json` represent the mouth opening every 50 ms, derived from each finished clip. Reduced motion disables this animation.

## Clover, Finn and Mochi

[Hear the buddies during homework](../docs/clubhouse-homework.mp3). Clover asks for help with dictée, Finn suggests times tables and Mochi celebrates finishing homework. Each buddy speaks in English, then in French.

The [cast](../audition/cast.json) selects Clover for Bunny, Finn for Fox and Mochi for Panda in English and French. Each buddy has 49 lines in each language. Reading, retry and high five reuse the selected audition takes with character-specific captions. The other 46 lines use the selected reading voice as a reference in the matching language. The packer applies a 1½-semitone lift to French Finn once, with tempo compensation. The [comparison](../docs/finn-fr.mp3) plays the original first in each pair.

Use Node 22+, Python 3.12, FFmpeg with libopus, and the [Qwen3-TTS setup](../audition/README.md#how-the-voices-are-made) up to and including the 0.6B Base model download. Only the Base model is required to reuse these voices. From the repository root with that virtual environment active, run

```sh
python studio/tools/renderCast.py "$work" perform
# Review the generated WAVs in "$work/takes" before packaging.
python studio/tools/renderCast.py "$work" pack
```

The renderer uses the checked-in reading clips by default. You can supply original, untuned synthetic reading WAVs in `$work/references` using the audition file names. French Finn has a dedicated [unshifted source](../audition/references/fox-2-fr-reading.mp3). The studio MP3s already include any pitch adjustment. The three shared audition scenes go directly from those MP3s to Opus.

The renderer skips existing WAVs. For a retake, use a fresh directory with `--models "$work" --seed 4102 --only fox-fr-hello` and copy only the reviewed replacement into the original takes directory before packaging. Check words, intonation, volume, pauses and stray sounds at the beginning and end. If necessary, `$work/trims.json` maps WAV filenames to seconds to trim from the start. Keep these edits specific to the reviewed render. The local model can produce different results across runs. Only the packed files are needed at runtime.

## Other nine buddies

These voices were generated locally using [Kokoro-82M v1.0](https://huggingface.co/hexgrad/Kokoro-82M) (Apache 2.0) with [kokoro-onnx model files](https://github.com/thewh1teagle/kokoro-onnx/releases/tag/model-files-v1.0). The renderer verifies the model files by SHA-256. The cast table in [renderVoices.py](../tools/renderVoices.py) sets each buddy’s English voice, pitch, pace and French blend. French blends share a French base to preserve pronunciation.

From the repository root, use Node 22+, Python 3.12 and FFmpeg with libopus. Keep the model, virtual environment and audio cache outside the repository.

```sh
work=$(mktemp -d)
python3 -m venv "$work/venv"
"$work/venv/bin/pip" install kokoro-onnx==0.6.1 onnxruntime==1.32.0 numpy==2.5.5 soundfile==0.14.0
base=https://github.com/thewh1teagle/kokoro-onnx/releases/download/model-files-v1.0
for file in kokoro-v1.0.int8.onnx voices-v1.0.bin; do
    curl -fL "$base/$file" -o "$work/$file"
done
"$work/venv/bin/python" studio/tools/renderVoices.py "$work" --jobs 3
cd studio
npm ci
npm test
npm run build
node tests/buddyTalk.mjs
```

Reuse the same work directory to render only changed lines or presets. Use a new directory after changing the audio processing code. Listen to edited lines in both languages before shipping. When changing the Reading script, check the end trims on Cat and Royal Unicorn. Keep the Android encouragement strings in sync with the script.
