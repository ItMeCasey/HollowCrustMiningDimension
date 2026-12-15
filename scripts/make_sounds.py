"""Turns the takes picked on the listening page (sound-review/choices.json) into the mod's sounds. Needs ffmpeg.

Every sound is mono, so the game can place it in the world. The breathing stages get their tail crossfaded into their head so
they can repeat without a seam, and get louder as the air runs out.
"""
import json
import re
import subprocess
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
REVIEW = ROOT / "sound-review"
ASSETS = ROOT / "common" / "src" / "main" / "resources" / "assets" / "hollowcrust"

# name in game: (choice on the page, peak in dB, seconds to keep or None for all, loops)
SOUNDS = {
    "breathing.light": ("breath_1", -9, None, True),
    "breathing.heavy": ("breath_2", -6, None, True),
    "breathing.ragged": ("breath_3", -3, None, True),
    "breathing.choking": ("breath_4", -3, None, True),
    "breathing.refill": ("refill", -3, None, False),
    "cage.gate": ("gate", -4, 3.0, False),
    "cage.winch": ("winch", -8, 5.5, False),
    "cage.rattle": ("rattle", -9, 5.5, False),
    "cage.creak": ("creak", -10, 4.0, False),
    "cage.arrive": ("arrive", -1, 4.0, False),
}


def run(*args):
    return subprocess.run(["ffmpeg", "-hide_banner", "-y", *args], capture_output=True, text=True, check=True).stderr


def duration(path):
    out = subprocess.run(["ffprobe", "-v", "error", "-show_entries", "format=duration", "-of", "csv=p=0", str(path)],
                         capture_output=True, text=True, check=True).stdout
    return float(out)


def main():
    choices = json.loads((REVIEW / "choices.json").read_text(encoding="utf-8"))
    out_dir = ASSETS / "sounds"
    index = {}
    for name, (key, peak, keep, loops) in SOUNDS.items():
        source = REVIEW / "takes" / f"{key}_{choices[key]['pick']}.mp3"
        work = REVIEW / "takes" / "work.wav"
        target = out_dir / (name.replace(".", "/") + ".ogg")
        target.parent.mkdir(parents=True, exist_ok=True)
        # Cut the silence before the sound starts, then the length.
        chain = "silenceremove=start_periods=1:start_threshold=-55dB"
        if keep:
            chain += f",atrim=0:{keep},afade=t=out:st={keep - 0.8}:d=0.8"
        run("-i", str(source), "-af", chain, "-ac", "1", "-ar", "44100", str(work))
        loudest = float(re.search(r"max_volume: (-?[\d.]+) dB", run("-i", str(work), "-af", "volumedetect", "-f", "null", "-")).group(1))
        gain = f"volume={peak - loudest}dB"
        if loops:
            length, fade = duration(work), 0.6
            graph = (f"[0]{gain},asplit=3[a][b][c];"
                     f"[a]atrim={length - fade}:{length},asetpts=N/SR/TB,afade=t=out:d={fade}[tail];"
                     f"[b]atrim=0:{fade},afade=t=in:d={fade}[head];"
                     f"[tail][head]amix=inputs=2:normalize=0[seam];"
                     f"[c]atrim={fade}:{length - fade},asetpts=N/SR/TB[body];"
                     f"[seam][body]concat=n=2:v=0:a=1[out]")
            run("-i", str(work), "-filter_complex", graph, "-map", "[out]", "-c:a", "libvorbis", "-q:a", "4", str(target))
        else:
            run("-i", str(work), "-af", gain, "-c:a", "libvorbis", "-q:a", "4", str(target))
        work.unlink()
        index[name] = {"subtitle": f"subtitles.hollowcrust.{name}", "sounds": [f"hollowcrust:{name.replace('.', '/')}"]}
        print(f"{name}: take {choices[key]['pick']}, {duration(target):.1f}s")
    (ASSETS / "sounds.json").write_text(json.dumps(index, indent=2) + "\n", encoding="utf-8", newline="\n")


if __name__ == "__main__":
    main()
