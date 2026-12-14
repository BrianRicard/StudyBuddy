"""Rebuild the optional Clubhouse recordings locally. See studio/voices/README.md."""
import argparse
import base64
import hashlib
import json
import os
from concurrent.futures import ProcessPoolExecutor
from pathlib import Path
import subprocess

os.environ["OPENBLAS_NUM_THREADS"] = "1"
import numpy as np
import soundfile as sf

ROOT = Path(__file__).resolve().parents[1]
# Base English style, relative pitch, target pace, French blend strength.
# A small shift moves the formants too, like changing the size of the speaker.
CAST = {
    "cat": ("bf_emma", 1.12, 1.02, .36),
    "dog": ("am_eric", 1.15, 1.06, .38),
    "owl": ("bm_george", .97, .94, .50),
    "axolotl": ("af_bella", 1.27, 1.11, .46),
    "hero_gecko": ("bm_fable", 1.24, 1.10, .48),
    "thunder_ram": ("am_fenrir", .94, 1.0, .57),
    "royal_unicorn": ("bf_alice", 1.09, .97, .29),
    "moon_wolf": ("am_echo", 1.03, .97, .54),
    "crystal_dragon": ("af_kore", 1.02, 1.06, .42),
}
MODEL = "kokoro-v1.0.int8.onnx"
STYLES = "voices-v1.0.bin"
# These two takes have a stray sibilant after the final "ng".
TRIM_END = {("cat", "en", "read"): .20, ("royal_unicorn", "en", "read"): .235}


def setup(folder):
    import onnxruntime as ort
    from kokoro_onnx import Kokoro

    global engine, styles
    options = ort.SessionOptions()
    options.intra_op_num_threads = options.inter_op_num_threads = 1
    session = ort.InferenceSession(str(folder / MODEL), options, providers=["CPUExecutionProvider"])
    engine = Kokoro.from_session(session, str(folder / STYLES))
    styles = {}
    for species, (style, _, _, weight) in CAST.items():
        styles[species, "en"] = engine.voices[style]
        styles[species, "fr"] = (1 - weight) * engine.voices["ff_siwis"] + weight * engine.voices[style]


def render(job):
    species, language, key, text, path = job
    if path.is_file():
        return
    style, pitch, pace, _ = CAST[species]
    lang = "fr-fr" if language == "fr" else ("en-gb" if style.startswith("b") else "en-us")
    line = text.replace("’", "'").replace("…", ",").replace(" !", "!").replace(" ?", "?")
    if language == "en":
        line = line.replace("dictée", "dic-tay")
    samples, rate = engine.create(line, styles[species, language], speed=pace / pitch, lang=lang)
    # Trim excessive leading/trailing quiet, keep consonants intact, and give
    # different voices similar loudness without clipping peaks.
    active = np.flatnonzero(np.abs(samples) > 0.008)
    samples = samples[max(0, active[0] - rate // 20):active[-1] + rate // 12]
    trim = TRIM_END.get((species, language, key))
    if trim:
        samples = samples[:-round(trim * rate * pitch)]
        fade = round(.038 * rate * pitch)
        samples[-fade:] *= np.linspace(1, 0, fade)
        samples = np.pad(samples, (0, 2 * fade))
    samples *= min(.84 / np.max(np.abs(samples)), .10 / np.sqrt(np.mean(samples**2)))
    assert .35 < len(samples) / (rate * pitch) < 7.5, (species, language, key)
    encode(samples, round(rate * pitch), path)


def encode(samples, rate, path):
    encoded = subprocess.run([
        "ffmpeg", "-loglevel", "error", "-f", "f32le", "-ar", str(rate),
        "-ac", "1", "-i", "-", "-ar", "24000", "-c:a", "libopus", "-b:a", "24k",
        "-application", "voip", "-fflags", "+bitexact", "-flags:a", "+bitexact", "-f", "ogg", "-",
    ], input=samples.astype("<f4").tobytes(), check=True, stdout=subprocess.PIPE).stdout
    path.write_bytes(encoded)


def mouth_track(path):
    # Measure the final recording in 50 ms windows. One digit per frame
    # keeps motion cheap in the WebView and avoids capturing device audio.
    samples, rate = sf.read(path, dtype="float32")
    step = rate // 20
    frames = np.pad(samples, (0, -len(samples) % step)).reshape(-1, step)
    rms = np.sqrt(np.mean(frames**2, axis=1))
    peak = max(.045, np.percentile(rms, 90) - .012)
    levels = np.clip(np.rint(9 * (rms - .012) / peak), 0, 9).astype(int)
    return "".join(map(str, levels)) + "0"


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("folder", type=Path, help="Model files and local cache directory")
    parser.add_argument("--jobs", type=int, default=3)
    args = parser.parse_args()
    for name, expected in [
        (MODEL, "6e742170d309016e5891a994e1ce1559c702a2ccd0075e67ef7157974f6406cb"),
        (STYLES, "bca610b8308e8d99f32e6fe4197e7ec01679264efed0cac9140fe9c29f1fbf7d"),
    ]:
        if hashlib.sha256((args.folder / name).read_bytes()).hexdigest() != expected:
            raise ValueError("Unexpected model file " + name)
    custom = json.loads((ROOT / "audition" / "cast.json").read_text())["buddies"]
    if set(custom).intersection(CAST):
        raise ValueError("A selected voice must not be overwritten by a Kokoro preset")
    script = "import {voiceLines} from './src/voiceLines.js'; console.log(JSON.stringify(voiceLines))"
    lines = json.loads(subprocess.check_output(["node", "--input-type=module", "-e", script], cwd=ROOT))
    jobs, banks = [], {}
    cache = args.folder / "rendered"
    cache.mkdir(exist_ok=True)
    for key, texts in lines.items():
        for species, preset in CAST.items():
            for lang, text in zip(("en", "fr"), texts, strict=True):
                trim = TRIM_END.get((species, lang, key))
                settings = (preset, text, trim) if trim else (preset, text)
                digest = hashlib.sha256(str(settings).encode()).hexdigest()[:12]
                path = cache / f"{species}-{lang}-{key}-{digest}.ogg"
                banks.setdefault((species, lang), {})[key] = path
                jobs.append((species, lang, key, text, path))
    with ProcessPoolExecutor(args.jobs, initializer=setup, initargs=(args.folder,)) as pool:
        for n, _ in enumerate(pool.map(render, jobs), 1):
            if n % 24 == 0:
                print(n, "/", len(jobs), flush=True)
    write_banks(banks)


def write_banks(banks):
    # Each engine owns a subset of the cast. Preserve the other recordings
    # and their motion data when rebuilding one subset.
    motion_path = ROOT / "voices" / "motion.json"
    motion = json.loads(motion_path.read_text()) if motion_path.exists() else {}
    for (species, lang), paths in banks.items():
        bank = {key: base64.b64encode(path.read_bytes()).decode() for key, path in paths.items()}
        output = ROOT / "voices" / species / (lang + ".json")
        output.parent.mkdir(parents=True, exist_ok=True)
        output.write_text(json.dumps(bank, indent=2) + "\n")
        motion.setdefault(species, {})[lang] = {key: mouth_track(path) for key, path in paths.items()}
    motion_path.write_text(json.dumps(motion, indent=2) + "\n")


if __name__ == "__main__":
    main()
