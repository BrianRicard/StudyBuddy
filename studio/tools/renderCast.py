"""Render and package the selected Qwen voices. See voices/README.md."""
import argparse
import json
from pathlib import Path
import subprocess
import sys

import numpy as np
import soundfile as sf

from renderVoices import ROOT, encode, write_banks

sys.path.insert(0, str(ROOT / 'audition'))
from cast import CAST, CREW, reference, selected_index, shorten_pauses, tune

SCENES = CAST['cues']
LANGS = {'en': 'English', 'fr': 'French'}


def load_script():
    script = "import {voiceLines} from './src/voiceLines.js'; console.log(JSON.stringify(voiceLines))"
    lines = json.loads(subprocess.check_output(['node', '--input-type=module', '-e', script], cwd=ROOT))
    if not SCENES.keys() <= lines.keys():
        raise ValueError('Unknown audition cue')
    for lang in LANGS:
        if CAST['picks'][lang].keys() != CREW.keys():
            raise ValueError(f'Incomplete {lang} cast')
        for buddy in CREW:
            selected_index(buddy, lang)  # Fail before generation on an unknown voice.
    return lines


def perform(args, lines):
    from render import SCRIPT, load, save
    import torch

    jobs, refs, texts = [], [], []
    for column, lang in enumerate(LANGS):
        for buddy in args.buddies:
            # Changing the pick in one language must never reuse a different voice's WAVs.
            out = args.work / 'takes' / CAST['picks'][lang][buddy]
            out.mkdir(parents=True, exist_ok=True)
            index = len(refs)
            refs.append(reference(buddy, selected_index(buddy, lang), lang, args.work / 'references'))
            texts.append(SCRIPT[buddy]['reading'][lang])
            for key, pair in lines.items():
                if key in SCENES:
                    continue
                path = out / f'{buddy}-{lang}-{key}.wav'
                if path.exists() or (args.only and path.stem not in args.only):
                    continue
                text = pair[column].replace('’', "'").replace('…', ',').replace(' !', '!').replace(' ?', '?')
                if lang == 'en':
                    text = text.replace('dictée', 'dic-tay')
                jobs.append((path, lang, text, index))
    if not jobs:
        print('No missing takes')
        return
    torch.set_num_threads(4)
    model = load(args.models or args.work, '0.6B-Base')
    prompts = model.create_voice_clone_prompt(ref_audio=refs, ref_text=texts)
    # Batch similar lengths so a long saying does not slow every short cue.
    jobs.sort(key=lambda job: len(job[2]))
    for offset in range(0, len(jobs), args.batch):
        batch = jobs[offset:offset + args.batch]
        torch.manual_seed(args.seed + offset)
        waves, rate = model.generate_voice_clone(
            text=[job[2] for job in batch],
            language=[LANGS[job[1]] for job in batch],
            voice_clone_prompt=[prompts[job[3]] for job in batch],
            non_streaming_mode=True, temperature=.69, subtalker_temperature=.78,
            max_new_tokens=96,
        )
        for job, wav in zip(batch, waves, strict=True):
            save(job[0], wav, rate)


def samples_for(work, trims, buddy, lang, key):
    index = selected_index(buddy, lang)
    if key in SCENES:
        # The audition clips already have their final tuning and fades.
        path = ROOT / 'audition' / 'clips' / f'{buddy}-{index}-{lang}-{SCENES[key]}.mp3'
        samples, rate = sf.read(path, dtype='float32')
    else:
        path = work / 'takes' / CAST['picks'][lang][buddy] / f'{buddy}-{lang}-{key}.wav'
        samples, rate = sf.read(path, dtype='float32')
        samples = samples[round(rate * trims.get(path.name, 0)):]
        # A failed render can be seconds of very quiet noise. Reject before
        # level matching, which would turn that noise into loud static.
        if not samples.size or np.max(np.abs(samples)) < .01:
            raise ValueError(f'No speech in {path}')
        samples = tune(samples, rate, buddy, index, lang)
        active = np.flatnonzero(np.abs(samples) > np.max(np.abs(samples)) * .018)
        if not active.size:
            raise ValueError(f'Empty take {path}')
        samples = samples[max(0, active[0] - round(rate * .08)):active[-1] + round(rate * .14)]
        samples = shorten_pauses(samples, rate)
        fade = np.linspace(0, 1, rate // 100)
        samples[:len(fade)] *= fade
        samples[-len(fade):] *= fade[::-1]
        samples = np.pad(samples, (rate // 50, rate // 10))
    if (rate != 24000 or samples.ndim != 1 or not .35 < len(samples) / rate < 7.5
            or not np.isfinite(samples).all() or np.max(np.abs(samples)) < .01):
        raise ValueError(f'Check take {path}')
    samples *= min(.84 / np.max(np.abs(samples)), .1 / np.sqrt(np.mean(samples**2)))
    return samples, rate


def package(work, lines, buddies):
    folder = work / 'opus'
    folder.mkdir(exist_ok=True)
    trims = json.loads((work / 'trims.json').read_text()) if (work / 'trims.json').exists() else {}
    banks = {}
    for buddy in buddies:
        for lang in LANGS:
            bank = banks[buddy, lang] = {}
            for key in lines:
                samples, rate = samples_for(work, trims, buddy, lang, key)
                bank[key] = folder / f'{buddy}-{lang}-{key}.ogg'
                encode(samples, rate, bank[key])
    write_banks(banks)
    print(sum(map(len, banks.values())), 'Clubhouse clips packaged')


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('work', type=Path)
    parser.add_argument('phase', choices=('perform', 'pack'))
    parser.add_argument('--models', type=Path)
    parser.add_argument('--seed', type=int, default=2501)
    parser.add_argument('--batch', type=int, default=24)
    parser.add_argument('--buddies', nargs='+', choices=list(CREW), default=list(CREW),
                        help='Only render or replace the listed buddies')
    parser.add_argument('--only', nargs='+', help='Only synthesize the given basenames without .wav')
    args = parser.parse_args()
    if args.batch < 1:
        parser.error('--batch must be at least 1')
    if args.phase == 'perform':
        perform(args, load_script())
    else:
        package(args.work, load_script(), args.buddies)
