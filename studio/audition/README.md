# StudyBuddy Voice studio

This standalone casting tool lets you compare three original Qwen3-TTS voices for each of Bunny, Fox and Panda. It runs offline. It has no account, microphone, speech service or access to a child’s saved room. The auditions are separate from the Android app and its existing voice packs.

## Listen and choose

[Listen to the 24-second sample](https://raw.githubusercontent.com/BrianRicard/StudyBuddy/refs/heads/feature/3d-clubhouse/studio/docs/voice-studio.mp3) or [download the offline studio](https://raw.githubusercontent.com/BrianRicard/StudyBuddy/refs/heads/feature/3d-clubhouse/studio/docs/StudyBuddy-Voice-Studio.zip). Extract the ZIP and open **StudyBuddy-Voice-Studio.html** in Chrome.

![Bunny wearing headphones beside the three voice choices for story time](../docs/voice-studio.png)

1. Choose a buddy, a language and a line. The three voice options use the same words for that scene.
2. Tap a waveform to listen or **Play all** to hear the three takes in order. Tap again to stop. The animated character follows the recording. Switching the language, buddy or line stops playback.
3. Tap a heart to choose a voice for both languages. Try **Reading**, **Try again** and **Celebrate** before deciding. You can change your choice or tap the selected heart to remove it.
4. Open **My picks** to review your choices. Select a buddy to go back to that audition. **Download my picks** exports a JSON file with only the names of the selected voices. Your choices are saved in this browser when local storage is available. Download the file before moving between devices or copies of the demo.

## Build the offline page

From `studio/`, use Node 22.12+ and the locked dependencies. The recordings are already included.

```sh
npm ci
npm run dev:audition
```

`npm run build:audition` creates `dist-audition/index.html`. This one file includes the recordings, captions, 3D rigs, scenes, fonts and license notices. It can be opened directly in a browser. Devices without WebGL can still play the clips and save choices. Reduced motion keeps the buddy still during playback.

`npm run test:audition` builds and checks the captions, audio banks, motion tracks, queue, language switching, phone layout and selection export. It uses Chromium at `/usr/bin/chromium` by default. Set `CHROMIUM_PATH` if needed.

## How the voices are made

The [dialogue](script.json) gives each buddy distinct lines. The [voice directions](direction.json) describe each candidate to [Qwen3-TTS VoiceDesign](https://huggingface.co/Qwen/Qwen3-TTS-12Hz-1.7B-VoiceDesign). [Qwen3-TTS Base](https://huggingface.co/Qwen/Qwen3-TTS-12Hz-0.6B-Base) uses those original synthetic performances as references for the other scenes and language. Both model cards list Apache 2.0. No real speaker recordings or child data are used.

The [54 recordings](clips/) include selected retakes. To reuse a voice for new lines, use its reading clip as a reference with the matching text from the dialogue. Petal and Ember use their French reading clips. The other voices use English. The file names use the buddy, the voice’s position starting at zero, the language and the scene.

To audition new directions, use a new work directory outside the repository. Keep the raw synthetic takes there if you want to use the same voices in future. The generation tools require Python 3.12, FFmpeg with libmp3lame and enough memory for the model. These commands use the CPU versions of PyTorch.

```sh
work=$(mktemp -d)
python3 -m venv "$work/venv"
. "$work/venv/bin/activate"
python -m pip install torch==2.8.0 torchaudio==2.8.0 --index-url https://download.pytorch.org/whl/cpu
python -m pip install qwen-tts==0.1.1 soundfile==0.14.0 numpy==2.5.5
hf download Qwen/Qwen3-TTS-12Hz-1.7B-VoiceDesign --revision 5ecdb67327fd37bb2e042aab12ff7391903235d3 --local-dir "$work/1.7B-VoiceDesign"
hf download Qwen/Qwen3-TTS-12Hz-0.6B-Base --revision 5d83992436eae1d760afd27aff78a71d676296fc --local-dir "$work/0.6B-Base"
python audition/render.py "$work" design
python audition/render.py "$work" perform
```

Review each WAV in `$work/takes` before replacing the audition bank. Model output can vary across machines. Check for pronunciation, changes of speaker, extra syllables and clipped words. To publish the reviewed takes to this tool only, run `python audition/pack.py "$work"` and `npm run test:audition`. The packer matches levels, trims quiet edges, and calculates the waveform and 50 ms mouth movements from the final audio. The regular Clubhouse build has no dependency on these recordings.
