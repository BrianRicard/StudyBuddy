"""Package reviewed Qwen WAVs and derive the waveform and mouth motion from each final MP3."""
import argparse
import json
import subprocess
from pathlib import Path

import numpy as np
import soundfile as sf

from cast import shorten_pauses, tune

ROOT = Path(__file__).resolve().parent


def envelope(samples, step):
    windows = np.pad(samples, (0, -len(samples) % step)).reshape(-1, step)
    levels = np.sqrt(np.mean(windows**2, axis=1))
    peak = max(.035, np.percentile(levels, 92) - .009)
    values = np.clip(np.rint(9 * (levels - .009) / peak), 0, 9).astype(int)
    return ''.join(map(str, values))


def package(source, dest, buddy, index, language):
    x, sr = sf.read(source, dtype='float32')
    if (sr != 24000 or x.ndim != 1 or not x.size or not np.isfinite(x).all()
            or np.max(np.abs(x)) < .01):
        raise ValueError(source)
    x = tune(x, sr, buddy, index, language)
    active = np.flatnonzero(np.abs(x) > np.max(np.abs(x)) * .018)
    x = x[max(0, active[0] - 1920):active[-1] + 3360]
    x = shorten_pauses(x, sr)
    # A short fade removes edge clicks. Preserve consonants and internal pauses.
    fade = np.linspace(0, 1, 240)
    x[:240] *= fade
    x[-240:] *= fade[::-1]
    x *= min(.88 / np.max(np.abs(x)), .102 / np.sqrt(np.mean(x**2)))
    x = np.pad(x, (480, 2400))
    if not 0.6 < len(x) / sr < 6.1:
        raise ValueError(f'Check duration of {source}')
    subprocess.run([
        'ffmpeg', '-v', 'error', '-y', '-f', 'f32le', '-ar', str(sr), '-ac', '1', '-i', '-',
        '-c:a', 'libmp3lame', '-b:a', '80k', '-fflags', '+bitexact', '-flags:a', '+bitexact',
        str(dest),
    ], input=x.astype('<f4').tobytes(), check=True)
    clip, rate = sf.read(dest, dtype='float32')
    return {
        'ms': round(1000 * len(clip) / rate),
        'levels': envelope(clip, rate // 20) + '0',
        'peaks': envelope(clip, int(np.ceil(len(clip) / 49))),
    }


if __name__ == '__main__':
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument('work', type=Path)
    parser.add_argument('--buddy', help='Only update this species')
    parser.add_argument('--crew', action='store_true', help='Only update the nine buddies listed in crew.json')
    parser.add_argument('--index', type=int, choices=range(3), help='Only update this audition slot')
    parser.add_argument('--language', choices=('en', 'fr'), required=True)
    args = parser.parse_args()
    (ROOT / 'clips').mkdir(exist_ok=True)
    timing_file = ROOT / 'timings.json'
    timing = json.loads(timing_file.read_text())
    crew = json.loads((ROOT / 'crew.json').read_text())
    count = 0
    for buddy, lines in json.loads((ROOT / 'script.json').read_text()).items():
        if args.crew and buddy not in crew:
            continue
        for index in range(3):
            if args.buddy and buddy != args.buddy:
                continue
            if args.index is not None and args.index != index:
                continue
            for scene in lines:
                name = f'{buddy}-{index}-{args.language}-{scene}'
                source = args.work / 'takes' / (name + '.wav')
                if scene == 'reading' and not source.exists():
                    continue  # The existing reading clip was used as a reference.
                timing[name] = package(source, ROOT / 'clips' / (name + '.mp3'), buddy, index, args.language)
                count += 1
    timing_file.write_text(json.dumps(timing, indent=2) + '\n')
    print(count, args.language, 'auditions packaged')
