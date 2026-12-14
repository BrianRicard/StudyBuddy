# StudyBuddy Voice studio

This standalone casting tool lets you compare three original Qwen3-TTS voices per language for Bunny, Fox and Panda. It runs offline. It has no account, microphone, speech service or access to a child’s saved room. Changing a heart here affects the audition page only.

## Listen and choose

The [Clubhouse cast](cast.json) is **Clover** for Bunny, **Finn** for Fox and **Mochi** for Panda in both languages. A fresh studio starts with these six picks. Saved choices on an existing device take priority. [Listen to French Finn before and after tuning](https://raw.githubusercontent.com/BrianRicard/StudyBuddy/refs/heads/feature/3d-clubhouse/studio/docs/finn-fr.mp3). His original take plays first in each pair, followed by the same line 1½ semitones higher at the original pace.

[Compare the original and new French voices](https://raw.githubusercontent.com/BrianRicard/StudyBuddy/refs/heads/feature/3d-clubhouse/studio/docs/voice-studio-fr-comparison.mp3) (original first for each buddy), [listen to the bilingual sample](https://raw.githubusercontent.com/BrianRicard/StudyBuddy/refs/heads/feature/3d-clubhouse/studio/docs/voice-studio.mp3) or [download the offline studio](https://raw.githubusercontent.com/BrianRicard/StudyBuddy/refs/heads/feature/3d-clubhouse/studio/docs/StudyBuddy-Voice-Studio.zip). Extract the ZIP and open **StudyBuddy-Voice-Studio.html** in Chrome.

![Bunny wearing headphones beside three French voice choices for story time](../docs/voice-studio.png)

1. Choose a buddy, a language and a line. The three voice options use the same words for that scene.
2. Tap a waveform to listen or **Play all** to hear the three takes in order. Tap again to stop. The animated character follows the recording. Switching the language, buddy or line stops playback.
3. Tap a heart to choose a voice for the current language. Switch between **EN** and **FR** to make independent choices. A name such as Clover refers to a different voice in each language. Try **Reading**, **Try again** and **Celebrate** before deciding. You can change your choice or tap the selected heart to remove it.
4. Open **My picks** to review your choices. Tap a voice in the English or French column to return to that audition. If the browser can still read choices from the first edition, the studio keeps them for English and leaves French open for a new choice. **Download my picks** exports a JSON file with the selected names grouped by language. Your choices are saved in this browser when local storage is available. Download the file before moving between devices or copies of the demo.

## Build the offline page

From `studio/`, use Node 22.12+ and the locked dependencies. The recordings are already included.

```sh
npm ci
npm run dev:audition
```

`npm run build:audition` creates `dist-audition/index.html`. This one file includes the recordings, captions, 3D rigs, scenes, fonts and license notices. It can be opened directly in a browser. Devices without WebGL can still play the clips and save choices. Reduced motion keeps the buddy still during playback.

`npm run test:audition` builds and checks the captions, audio banks, motion tracks, queue, language switching, phone layout and selection export. It uses Chromium at `/usr/bin/chromium` by default. Set `CHROMIUM_PATH` if needed.

## How the voices are made

The [dialogue](script.json) gives each buddy distinct lines. Separate [English](direction.en.json) and [French](direction.fr.json) directions describe each candidate to [Qwen3-TTS VoiceDesign](https://huggingface.co/Qwen/Qwen3-TTS-12Hz-1.7B-VoiceDesign). [Qwen3-TTS Base](https://huggingface.co/Qwen/Qwen3-TTS-12Hz-0.6B-Base) uses synthetic reading performances in the target language as references for the other scenes. All 27 English clips are unchanged from the first edition. The new French voices aim for conversational Québec French. The strength of the regional accent varies by voice. Both model cards list Apache 2.0. No real speaker recordings or child data are used.

The [54 recordings](clips/) include selected retakes. To reuse a voice for new lines, use its reading clip as a reference with the matching text from the dialogue. Always match the reference language to the new dialogue. For French Finn, the [untuned reference](references/fox-2-fr-reading.mp3) feeds the synthesizer. The packer applies the shift once before deriving animation timing. Feed it original WAVs. The audition clips are already tuned. The file names use the buddy, the voice’s position starting at zero, the language and the scene.

To audition new directions, use a new work directory outside the repository. Keep the raw synthetic takes there if you want to use the same voices in future. The generation tools require Python 3.12, FFmpeg with libmp3lame and enough memory for the model. These commands use the CPU versions of PyTorch.

```sh
work=$(mktemp -d)
python3 -m venv "$work/venv"
. "$work/venv/bin/activate"
python -m pip install torch==2.8.0 torchaudio==2.8.0 --index-url https://download.pytorch.org/whl/cpu
python -m pip install qwen-tts==0.1.1 soundfile==0.14.0 numpy==2.5.5
hf download Qwen/Qwen3-TTS-12Hz-1.7B-VoiceDesign --revision 5ecdb67327fd37bb2e042aab12ff7391903235d3 --local-dir "$work/1.7B-VoiceDesign"
hf download Qwen/Qwen3-TTS-12Hz-0.6B-Base --revision 5d83992436eae1d760afd27aff78a71d676296fc --local-dir "$work/0.6B-Base"
python audition/render.py "$work" design --language fr
# Listen to each French reading take before generating the other scenes.
python audition/render.py "$work" perform --language fr
```

To reuse the current voices, skip the design step in a fresh work directory. The performance step uses the matching reading MP3 for each missing reference and preserves existing WAVs. To work on English instead, use `--language en` throughout.

Review each WAV in `$work/takes` before replacing the audition bank. Model output can vary across machines. Check for pronunciation, changes of speaker, extra syllables and clipped words. To publish the reviewed takes to this tool only, run `python audition/pack.py "$work" --language fr` and `npm run test:audition`. The packer matches levels, trims quiet edges, and calculates the waveform and 50 ms mouth movements from the final audio. The regular Clubhouse build has no dependency on these recordings.
