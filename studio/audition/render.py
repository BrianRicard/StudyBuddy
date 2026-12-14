"""Generate original bilingual auditions. See the studio/audition README."""
import argparse
from itertools import product
import json
from pathlib import Path
import time

import numpy as np
import soundfile as sf
import torch
from qwen_tts import Qwen3TTSModel

ROOT = Path(__file__).resolve().parent
SCRIPT = json.loads((ROOT / 'script.json').read_text())
DIRECTION = json.loads((ROOT / 'direction.json').read_text())
LANGS = {'en': 'English', 'fr': 'French'}
CAST = [(buddy, i) for i in range(3) for buddy in DIRECTION]
# The second Bunny and Fox were cast in French for a softer delivery
# and clearer French vowels. Use that same voice for the English lines.
FRENCH_FIRST = {('bunny', 1), ('fox', 1)}


def language(buddy, index):
    return 'fr' if (buddy, index) in FRENCH_FIRST else 'en'


def save(path, wav, sr):
    assert sr == 24000 and len(wav) and np.isfinite(wav).all()
    sf.write(path, wav, sr, subtype='FLOAT')
    print(path.name, round(len(wav) / sr, 2), 's', flush=True)


def load(work, model):
    return Qwen3TTSModel.from_pretrained(
        str(work / model), local_files_only=True, device_map='cpu', dtype=torch.bfloat16,
        attn_implementation='sdpa',
    )


def render(work, phase, seed):
    raw = work / 'takes'
    raw.mkdir(exist_ok=True)
    torch.set_num_threads(4)
    start = time.monotonic()
    design = phase == 'design'
    model = load(work, '1.7B-VoiceDesign' if design else '0.6B-Base')
    print('Loaded', phase, round(time.monotonic() - start, 1), flush=True)
    if design:
        for col in range(3):
            batch = [(b, i) for b, i in CAST if i == col
                     and not (raw / f'{b}-{i}-{language(b, i)}-reading.wav').exists()]
            if not batch:
                continue
            paths = [raw / f'{b}-{i}-{language(b, i)}-reading.wav' for b, i in batch]
            torch.manual_seed(seed + col)
            waves, sr = model.generate_voice_design(
                text=[SCRIPT[b]['reading'][language(b, i)] for b, i in batch],
                instruct=[DIRECTION[b][i] for b, i in batch],
                language=[LANGS[language(b, i)] for b, i in batch], max_new_tokens=76,
            )
            for path, wav in zip(paths, waves, strict=True):
                save(path, wav, sr)
            print(round(time.monotonic() - start, 1), 's elapsed', flush=True)
    else:
        # Only our original synthetic audition clips serve as references.
        refs = [str(raw / f'{b}-{i}-{language(b, i)}-reading.wav') for b, i in CAST]
        prompt = model.create_voice_clone_prompt(
            ref_audio=refs, ref_text=[SCRIPT[b]['reading'][language(b, i)] for b, i in CAST]
        )
        for k, (scene, lang) in enumerate(product(SCRIPT['bunny'], LANGS)):
            batch = [(b, i, p) for (b, i), p in zip(CAST, prompt, strict=True)
                     if not (raw / f'{b}-{i}-{lang}-{scene}.wav').exists()]
            if not batch:
                continue
            paths = [raw / f'{b}-{i}-{lang}-{scene}.wav' for b, i, _ in batch]
            torch.manual_seed(seed + 10 + k)
            waves, sr = model.generate_voice_clone(
                text=[SCRIPT[b][scene][lang] for b, _, _ in batch],
                language=LANGS[lang], voice_clone_prompt=[item[2] for item in batch], max_new_tokens=74,
                non_streaming_mode=True, temperature=.76, subtalker_temperature=.8,
            )
            for path, wav in zip(paths, waves, strict=True):
                save(path, wav, sr)
            print(round(time.monotonic() - start, 1), 's elapsed', flush=True)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('work', type=Path)
    parser.add_argument('phase', choices=('design', 'perform'))
    parser.add_argument('--seed', type=int, default=572)
    args = parser.parse_args()
    render(args.work, args.phase, args.seed)
