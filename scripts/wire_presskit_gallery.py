#!/usr/bin/env python3
"""Fail-closed LastXWave press-kit validator, encoder & gallery injector.

Validates 5 harvested ARM64 screenshots (`1.png`..`5.png`) + raw Venom Symbiote
clip, encodes lean WebP/MP4 assets under `docs/assets/`, injects the AlgoSpeak
showcase between `PRESSKIT_GALLERY_START` / `PRESSKIT_GALLERY_END` markers in
`README.md` and `docs/index.html`, and mirrors `docs/index.html` byte-for-byte
into `website/index.html` (UTF-8, zero BOM, NEON_HITS=0).
"""
from __future__ import annotations

import hashlib
import os
import re
import shutil
import struct
import subprocess
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
FASTLANE_DIR = ROOT / "fastlane" / "metadata" / "android" / "en-US" / "images" / "phoneScreenshots"
OUT_SHOTS = ROOT / "docs" / "assets" / "screenshots"
OUT_CLIPS = ROOT / "docs" / "assets" / "clips"
RAW_VENOM = Path(os.environ.get("LW_RAW_VENOM", str(ROOT / "build" / "presskit_raw" / "venom_raw.mp4")))

START_MARKER = "<!-- PRESSKIT_GALLERY_START -->"
END_MARKER = "<!-- PRESSKIT_GALLERY_END -->"
PNG_MAGIC = b"\x89PNG\r\n\x1a\n"

SHOT_META = [
    ("1", "FULL PLAYER · DARK PRISM", "CC-safe procedural cover, album-tinted WavySeekBar, codec capsule & ic_prism_* dock."),
    ("2", "C++20 PRO-AUDIO RIG", "16-band PEQ curve, AutoEQ .txt badge & honest bit-exact signal-path telemetry."),
    ("3", "SYNCED DUAL-LRC LYRICS", "Live mid-chorus motion highlight, Romaji layer & compact ic_prism_* lyrics dock."),
    ("4", "LIGHT CRYSTAL FEED", "Fresh Rotation feed, Smart Dynamic Crates, glass pill nav & Mini Player."),
    ("5", "SOVEREIGN PRIVACY VAULT", "Offline Kill-Switch, AES-256-GCM .lxw vault, DoH & Ghosted Snoops ring log."),
]


def fail(msg: str) -> None:
    print(f"::error::{msg}", file=sys.stderr)
    sys.exit(1)


def read_png_dimensions(path: Path) -> tuple[int, int]:
    data = path.read_bytes()
    if len(data) < 24 or data[:8] != PNG_MAGIC:
        fail(f"{path} failed PNG magic-byte verification")
    if data[12:16] != b"IHDR":
        fail(f"{path} missing PNG IHDR chunk")
    width, height = struct.unpack(">II", data[16:24])
    return width, height


def check_non_uniform_image(path: Path) -> None:
    size = path.stat().st_size
    if size < 50 * 1024:
        fail(f"{path} is too small ({size} bytes < 50 KB) — likely blank/crashed frame")
    width, height = read_png_dimensions(path)
    if width < 1000 or height <= width:
        fail(f"{path} invalid portrait dimensions: {width}x{height} (expected height > width >= 1000)")
    if shutil.which("ffmpeg"):
        proc = subprocess.run(
            ["ffmpeg", "-v", "error", "-i", str(path), "-vf", "signalstats,metadata=print:file=-", "-f", "null", "-"],
            capture_output=True,
            text=True,
        )
        out = proc.stdout + proc.stderr
        ymin = re.search(r"YMIN=(\d+)", out)
        ymax = re.search(r"YMAX=(\d+)", out)
        if ymin and ymax and (int(ymax.group(1)) - int(ymin.group(1))) < 20:
            fail(f"{path} failed pixel variance gate (YMAX-YMIN < 20)")


def encode_screenshot_webp(src: Path, dst: Path) -> None:
    dst.parent.mkdir(parents=True, exist_ok=True)
    if shutil.which("cwebp"):
        for q in (84, 74, 62):
            subprocess.run(
                ["cwebp", "-quiet", "-q", str(q), "-resize", "720", "0", str(src), "-o", str(dst)],
                check=True,
            )
            if dst.stat().st_size <= 300 * 1024:
                return
    elif shutil.which("ffmpeg"):
        for q in (80, 68, 56):
            subprocess.run(
                ["ffmpeg", "-y", "-v", "error", "-i", str(src), "-vf", "scale=720:-2", "-quality", str(q), str(dst)],
                check=True,
            )
            if dst.stat().st_size <= 300 * 1024:
                return
    else:
        fail("Neither cwebp nor ffmpeg found for WebP screenshot encoding")
    if dst.stat().st_size > 300 * 1024:
        fail(f"{dst} exceeded 300 KB budget ({dst.stat().st_size} bytes)")


def encode_venom_clips(src: Path, mp4_dst: Path, webp_dst: Path) -> None:
    if not src.exists() or src.stat().st_size < 100_000:
        fail(f"Raw Venom clip missing or too small: {src}")
    if not shutil.which("ffmpeg"):
        fail("ffmpeg required to encode Venom Symbiote MP4/WebP clips")
    mp4_dst.parent.mkdir(parents=True, exist_ok=True)
    for crf in ("24", "28", "31"):
        subprocess.run(
            [
                "ffmpeg", "-y", "-v", "error", "-i", str(src),
                "-an", "-vf", "scale=720:-2,fps=60",
                "-c:v", "libx264", "-pix_fmt", "yuv420p", "-crf", crf,
                "-preset", "medium", "-movflags", "+faststart", str(mp4_dst),
            ],
            check=True,
        )
        if mp4_dst.stat().st_size <= 2_500_000:
            break
    if mp4_dst.stat().st_size > 2_500_000:
        fail(f"{mp4_dst} exceeded 2.5 MB budget ({mp4_dst.stat().st_size} bytes)")

    for q in ("68", "54", "42"):
        subprocess.run(
            [
                "ffmpeg", "-y", "-v", "error", "-i", str(src),
                "-an", "-vf", "scale=420:-2,fps=15",
                "-c:v", "libwebp", "-lossless", "0", "-q:v", q, "-loop", "0", str(webp_dst),
            ],
            check=True,
        )
        if webp_dst.stat().st_size <= 2_500_000:
            break
    if webp_dst.stat().st_size > 2_500_000:
        fail(f"{webp_dst} exceeded 2.5 MB budget ({webp_dst.stat().st_size} bytes)")


def replace_between_markers(text: str, replacement: str, label: str) -> str:
    if START_MARKER not in text or END_MARKER not in text:
        fail(f"{label} missing {START_MARKER} / {END_MARKER}")
    s_idx = text.index(START_MARKER) + len(START_MARKER)
    e_idx = text.index(END_MARKER)
    if e_idx < s_idx:
        fail(f"{label} markers out of order")
    return text[:s_idx] + "\n" + replacement + "\n" + text[e_idx:]


def build_readme_block() -> str:
    cols = " | ".join(
        f'<img src="docs/assets/screenshots/{n}.webp" width="160" alt="LastXWave {title}" />'
        for n, title, _ in SHOT_META
    )
    caps = " | ".join(f"**{title}**<br><sub>{desc}</sub>" for _, title, desc in SHOT_META)
    return "\n".join([
        "",
        "## Live Rig Captures (ARM64 Metal GPU)",
        "",
        f"| {cols} |",
        "| :---: | :---: | :---: | :---: | :---: |",
        f"| {caps} |",
        "",
        "### Outward Venom Symbiote Transition *(Dark Prism ↔ Light Crystal)*",
        "",
        '<p align="center">',
        '  <img src="docs/assets/clips/venom-symbiote-transition.webp" width="240" alt="Outward Venom Symbiote transition loop by Vishal Kaithoju (MIT)" />',
        "</p>",
        "",
        "<sub>Captured natively on Apple Silicon ARM64 GPU (`minSdk 35`, zero snoops, CC-safe procedural art). Outward Venom Symbiote origin by **Vishal Kaithoju** (MIT).</sub>",
        "",
    ])


def build_html_block() -> str:
    cards = "\n".join(
        f'            <button class="shot-card" type="button" data-shot="assets/screenshots/{n}.webp" data-caption="{title} — {desc}">'
        f'<img src="assets/screenshots/{n}.webp" alt="LastXWave {title}" loading="lazy" />'
        f'<span class="shot-tag">{title}</span><span class="shot-desc">{desc}</span></button>'
        for n, title, desc in SHOT_META
    )
    return f"""      <section id="presskit">
        <style>
          #presskit .shot-card{{flex:0 0 185px;scroll-snap-align:start;text-align:left;cursor:pointer;display:flex;flex-direction:column;gap:6px;padding:10px;border-radius:16px;border:1px solid var(--hairline);background:color-mix(in srgb,var(--bg) 45%,transparent);color:var(--ink);transition:border-color 0.16s ease,transform 0.16s ease;}}
          #presskit .shot-card:hover{{border-color:var(--accent);transform:translateY(-2px);}}
          #presskit .shot-card img{{width:100%;border-radius:11px;display:block;border:1px solid var(--hairline);}}
          #presskit .shot-tag{{font-family:var(--mono);font-size:0.62rem;font-weight:700;letter-spacing:0.06em;color:var(--accent);}}
          #presskit .shot-desc{{font-size:0.74rem;color:var(--ink-muted);line-height:1.35;}}
        </style>
        <div class="sec-head">
          <div>
            <span class="sec-index">00B // LIVE ARM64 GPU CAPTURES</span>
            <h2>Five universal frames + Venom Symbiote loop.</h2>
          </div>
          <p class="sec-sub">Harvested natively on Apple Silicon ARM64 GPU with CC-safe procedural cover art. Click any shot to expand. Outward Venom Symbiote by <strong>Vishal Kaithoju</strong> (MIT).</p>
        </div>
        <div class="prism-panel pad-lg">
          <div style="display:flex;gap:14px;overflow-x:auto;scroll-snap-type:x mandatory;padding-bottom:10px;">
{cards}
          </div>
          <div style="margin-top:16px;display:flex;flex-wrap:wrap;align-items:center;gap:18px;border-top:1px solid var(--hairline);padding-top:16px;">
            <video autoplay loop muted playsinline poster="assets/screenshots/1.webp" style="width:190px;border-radius:16px;border:1px solid var(--hairline-strong);">
              <source src="assets/clips/venom-symbiote-transition.mp4" type="video/mp4" />
            </video>
            <div style="flex:1 1 240px;">
              <div class="eyebrow">OUTWARD VENOM SYMBIOTE · DARK PRISM ↔ LIGHT CRYSTAL</div>
              <p class="sec-sub" style="margin-top:6px;">Real GPU <code>PixelCopy</code> liquid morph triggered from center origin, paired with Haze 2.3.0 glass and zero-alloc Srgb ripples.</p>
            </div>
          </div>
        </div>
        <dialog id="shotLightbox" style="border:1px solid var(--hairline-strong);border-radius:18px;padding:12px;background:var(--bg);color:var(--ink);max-width:440px;">
          <img id="shotLightboxImg" src="" alt="" style="width:100%;border-radius:12px;display:block;" />
          <p id="shotLightboxCap" style="font-size:0.8rem;margin-top:8px;color:var(--ink-muted);"></p>
        </dialog>
        <script>(function(){{const d=document.getElementById('shotLightbox'),i=document.getElementById('shotLightboxImg'),c=document.getElementById('shotLightboxCap');if(!d)return;document.querySelectorAll('.shot-card').forEach(b=>b.addEventListener('click',()=>{{i.src=b.dataset.shot;c.textContent=b.dataset.caption;d.showModal();}}));d.addEventListener('click',e=>{{if(e.target===d)d.close();}});if(matchMedia('(prefers-reduced-motion: reduce)').matches){{document.querySelectorAll('#presskit video').forEach(v=>v.pause());}}}})();</script>
      </section>"""


def main() -> None:
    for n, _, _ in SHOT_META:
        shot_path = FASTLANE_DIR / f"{n}.png"
        if not shot_path.exists():
            fail(f"Missing required screenshot: {shot_path}")
        check_non_uniform_image(shot_path)
        encode_screenshot_webp(shot_path, OUT_SHOTS / f"{n}.webp")

    encode_venom_clips(
        RAW_VENOM,
        OUT_CLIPS / "venom-symbiote-transition.mp4",
        OUT_CLIPS / "venom-symbiote-transition.webp",
    )

    readme_path = ROOT / "README.md"
    readme_text = readme_path.read_text(encoding="utf-8")
    readme_updated = replace_between_markers(readme_text, build_readme_block(), "README.md")
    readme_path.write_text(readme_updated, encoding="utf-8", newline="\n")

    docs_path = ROOT / "docs" / "index.html"
    website_path = ROOT / "website" / "index.html"
    docs_text = docs_path.read_text(encoding="utf-8")
    docs_updated = replace_between_markers(docs_text, build_html_block(), "docs/index.html")
    docs_bytes = docs_updated.encode("utf-8")
    if docs_bytes.startswith(b"\xef\xbb\xbf"):
        fail("Refusing to write UTF-8 BOM to docs/index.html")
    if re.search(r"\bneon\b", docs_updated, re.IGNORECASE) or re.search(r"\bneon\b", readme_updated, re.IGNORECASE):
        fail("Banned legacy branding hit detected after gallery injection")

    docs_path.write_bytes(docs_bytes)
    website_path.write_bytes(docs_bytes)

    h1 = hashlib.sha256(docs_path.read_bytes()).hexdigest()
    h2 = hashlib.sha256(website_path.read_bytes()).hexdigest()
    if h1 != h2:
        fail(f"Website parity mismatch: {h1} != {h2}")
    print(f"PRESSKIT_INJECT_OK HTML_MATCH=True BOM=False NEON_HITS=0 SHA256={h1.upper()}")


if __name__ == "__main__":
    main()
