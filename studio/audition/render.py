"""Generate original auditions with a separate reference voice for each language."""
import argparse
import json
from pathlib import Path

import numpy as np
import soundfile as sf
import torch
from qwen_tts import Qwen3TTSModel

from cast import reference

ROOT = Path(__file__).resolve().parent
SCRIPT = json.loads((ROOT / 'script.json').read_text())
LANGS = {'en': 'English', 'fr': 'French'}


def save(path, wav, sr):
    assert sr == 24000 and len(wav) and np.isfinite(wav).all()
    sf.write(path, wav, sr, subtype='FLOAT')
    print(path.name, round(len(wav) / sr, 2), 's', flush=True)


def load(work, model):
    return Qwen3TTSModel.from_pretrained(
        str(work / model), local_files_only=True, device_map='cpu', dtype=torch.bfloat16,
        attn_implementation='sdpa',
    )


def render(work, phase, seed, lang, crew=False):
    raw = work / 'takes'
    raw.mkdir(exist_ok=True)
    torch.set_num_threads(4)
    roles = json.loads((ROOT / 'crew.json').read_text()) if crew else SCRIPT
    cast = [(buddy, i) for i in range(3) for buddy in roles]

    def take(buddy, index, scene):
        return raw / f'{buddy}-{index}-{lang}-{scene}.wav'

    if phase == 'design':
        directions = json.loads((ROOT / f'direction.{lang}.json').read_text())
        model = load(work, '1.7B-VoiceDesign')
        for col in range(3):
            batch = [(b, i) for b, i in cast if i == col and not take(b, i, 'reading').exists()]
            if not batch:
                continue
            torch.manual_seed(seed + col)
            waves, sr = model.generate_voice_design(
                text=[SCRIPT[b]['reading'][lang] for b, _ in batch],
                instruct=[directions[b][i] for b, i in batch], language=LANGS[lang],
                temperature=.8, subtalker_temperature=.82, max_new_tokens=76,
            )
            for (b, i), wav in zip(batch, waves, strict=True):
                save(take(b, i, 'reading'), wav, sr)
    else:
        # Prefer the reviewed WAVs. The checked-in reading clips also let us
        # generate new lines for an existing cast without recreating its voices.
        refs = [reference(b, i, lang, raw) for b, i in cast]
        model = load(work, '0.6B-Base')
        prompt = model.create_voice_clone_prompt(
            ref_audio=refs, ref_text=[SCRIPT[b]['reading'][lang] for b, _ in cast]
        )
        for k, scene in enumerate(('retry', 'celebrate'), start=1):
            batch = [(b, i, p) for (b, i), p in zip(cast, prompt, strict=True)
                     if not take(b, i, scene).exists()]
            if not batch:
                continue
            torch.manual_seed(seed + 10 + k)
            waves, sr = model.generate_voice_clone(
                text=[SCRIPT[b][scene][lang] for b, _, _ in batch],
                language=LANGS[lang], voice_clone_prompt=[p for _, _, p in batch], max_new_tokens=74,
                non_streaming_mode=True, temperature=.76, subtalker_temperature=.8,
            )
            for (b, i, _), wav in zip(batch, waves, strict=True):
                save(take(b, i, scene), wav, sr)


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('work', type=Path)
    parser.add_argument('phase', choices=('design', 'perform'))
    parser.add_argument('--language', choices=LANGS, required=True)
    parser.add_argument('--seed', type=int, default=572)
    parser.add_argument('--crew', action='store_true', help='Only render the nine buddies listed in crew.json')
    args = parser.parse_args()
    render(args.work, args.phase, args.seed, args.language, args.crew)
