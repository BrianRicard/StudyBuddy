"""Encode offline Clubhouse clips and derive mouth tracks from the final Opus audio."""
import base64
import io
import json
from pathlib import Path
import subprocess

import numpy as np
import soundfile as sf

ROOT = Path(__file__).resolve().parents[1]


def encode(samples, rate, path):
    command = [
        "ffmpeg", "-loglevel", "error", "-f", "f32le", "-ar", str(rate),
        "-ac", "1", "-i", "-", "-ar", "24000", "-c:a", "libopus", "-b:a", "24k",
        "-application", "voip", "-fflags", "+bitexact", "-flags:a", "+bitexact", "-f", "ogg", "-",
    ]
    # Opus can introduce peaks higher than those in the source. Check the
    # decoded clip and leave extra headroom only when necessary.
    for gain in (1.0, .9, .8):
        encoded = subprocess.run(command, input=(samples * gain).astype("<f4").tobytes(),
                                 check=True, stdout=subprocess.PIPE).stdout
        decoded, _ = sf.read(io.BytesIO(encoded), dtype="float32")
        if np.max(np.abs(decoded)) < .98:
            path.write_bytes(encoded)
            return
    raise ValueError(f"Check audio level of {path}")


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


def write_banks(banks):
    # Keep the other recordings and motion tracks when rebuilding selected buddies.
    motion_path = ROOT / "voices" / "motion.json"
    motion = json.loads(motion_path.read_text()) if motion_path.exists() else {}
    for (species, lang), paths in banks.items():
        bank = {key: base64.b64encode(path.read_bytes()).decode() for key, path in paths.items()}
        output = ROOT / "voices" / species / (lang + ".json")
        output.parent.mkdir(parents=True, exist_ok=True)
        output.write_text(json.dumps(bank, indent=2) + "\n")
        motion.setdefault(species, {})[lang] = {key: mouth_track(path) for key, path in paths.items()}
    motion_path.write_text(json.dumps(motion, indent=2) + "\n")
