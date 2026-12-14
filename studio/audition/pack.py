"""Package reviewed Qwen WAVs and derive the waveform and mouth motion from each final MP3."""
import argparse
import json
import subprocess
from pathlib import Path

import numpy as np
import soundfile as sf

ROOT = Path(__file__).resolve().parent


def envelope(samples, step):
    windows = np.pad(samples, (0, -len(samples) % step)).reshape(-1, step)
    levels = np.sqrt(np.mean(windows**2, axis=1))
    peak = max(.035, np.percentile(levels, 92) - .009)
    values = np.clip(np.rint(9 * (levels - .009) / peak), 0, 9).astype(int)
    return ''.join(map(str, values))


def package(source, dest):
    x, sr = sf.read(source, dtype='float32')
    if sr != 24000 or x.ndim != 1 or not np.isfinite(x).all():
        raise ValueError(source)
    active = np.flatnonzero(np.abs(x) > np.max(np.abs(x)) * .018)
    x = x[max(0, active[0] - 1920):active[-1] + 3360]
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
    work = parser.parse_args().work
    (ROOT / 'clips').mkdir(exist_ok=True)
    timing = {}
    for buddy, lines in json.loads((ROOT / 'script.json').read_text()).items():
        for index in range(3):
            for scene, translations in lines.items():
                for lang in translations:
                    name = f'{buddy}-{index}-{lang}-{scene}'
                    timing[name] = package(work / 'takes' / (name + '.wav'), ROOT / 'clips' / (name + '.mp3'))
    (ROOT / 'timings.json').write_text(json.dumps(timing, indent=2) + '\n')
    print(len(timing), 'auditions packaged')
