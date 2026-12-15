"""Voice choices and offline processing shared by the studio and Clubhouse."""
import json
from pathlib import Path
import subprocess

import numpy as np
import soundfile as sf

ROOT = Path(__file__).resolve().parent
CAST = json.loads((ROOT / 'cast.json').read_text())
CREW = json.loads((ROOT / 'crew.json').read_text())
NEW_BUDDIES = [buddy for buddy in CREW if buddy not in ('bunny', 'fox', 'panda')]


def selected_index(buddy, language):
    return CREW[buddy].index(CAST['picks'][language][buddy])


def reference(buddy, index, language, folder):
    name = f'{buddy}-{index}-{language}-reading'
    # Always synthesize at the original pitch. The reference for a tuned
    # voice is the pre-adjustment take, not the MP3 shown in the studio.
    for path in (folder / (name + '.wav'), ROOT / 'references' / (name + '.mp3'),
                 ROOT / 'clips' / (name + '.mp3')):
        if path.exists():
            return sf.read(path, dtype='float32')
    raise FileNotFoundError(name)


def tune(samples, sr, buddy, index, language):
    name = CREW[buddy][index]
    shift = CAST['semitones'].get(name, {}).get(language, 0)
    if not shift:
        return samples
    ratio = 2 ** (shift / 12)
    # Raise the pitch, then restore the original pace. Pad the unvoiced
    # tail so FFmpeg's final tempo window never clips a consonant.
    data = np.pad(samples, (0, sr // 4)).astype('<f4').tobytes()
    filters = f'asetrate={round(sr * ratio)},aresample={sr},atempo={1 / ratio}'
    wav = subprocess.run([
        'ffmpeg', '-v', 'error', '-f', 'f32le', '-ar', str(sr), '-ac', '1', '-i', '-',
        '-af', filters, '-f', 'f32le', '-',
    ], input=data, stdout=subprocess.PIPE, check=True).stdout
    return np.frombuffer(wav, dtype='<f4').copy()


def shorten_pauses(samples, rate):
    # A long gap makes a two-sentence cheer sound finished mid-line.
    # Cut only sustained silence, leaving at least 200 ms on each side.
    active = np.flatnonzero(np.abs(samples) > np.max(np.abs(samples)) * .008)
    gaps = np.flatnonzero(np.diff(active) > rate)
    margin = rate // 5
    for i in reversed(gaps):
        samples = np.concatenate((samples[:active[i] + margin], samples[active[i + 1] - margin:]))
    return samples
