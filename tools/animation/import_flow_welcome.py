"""Convert the silent Flow video to transparent Android WebP frames.

Requires imageio-ffmpeg, rembg[cpu], Pillow, numpy and scipy (build tools only).
Run with --preview-only to review the cutout before replacing Android resources.
The segmentation model is cached under the ignored build/ directory.
"""
import argparse
import os
from pathlib import Path
import subprocess

parser = argparse.ArgumentParser(description=__doc__)
parser.add_argument('--preview-only', action='store_true')
parser.add_argument('--export-preview-only', action='store_true')
args = parser.parse_args()
root = Path(__file__).resolve().parents[2]
work = root / 'build/flow-welcome'
work.mkdir(parents=True, exist_ok=True)
os.environ.setdefault('U2NET_HOME', str(work / 'models'))
os.environ.setdefault('OMP_NUM_THREADS', '4')

import imageio_ffmpeg
import numpy as np
from PIL import Image, ImageFilter
from scipy import ndimage

def export_preview():
    subprocess.run([
        imageio_ffmpeg.get_ffmpeg_exe(), '-y', '-hide_banner', '-loglevel', 'error',
        '-framerate', '24', '-start_number', '0', '-i',
        str(root / 'app/src/main/res/drawable-nodpi/petmin_welcome_24_%03d.webp'),
        '-vf', 'tpad=stop_mode=clone:stop_duration=1', '-frames:v', '192', '-c:v', 'libwebp_anim', '-quality', '85',
        '-compression_level', '1', '-loop', '0',
        str(root / 'tools/animation/flow/petmin_welcome_transparent.webp')
    ], check=True)

if args.export_preview_only:
    export_preview()
    raise SystemExit(0)

from rembg import new_session, remove

source = root / 'tools/animation/flow/petmin_welcome_silent.mp4'
count, fps = 192, 24
reader = imageio_ffmpeg.read_frames(str(source), pix_fmt='rgb24')
metadata = next(reader)
total = round(metadata['duration'] * metadata['fps'])
assert metadata['fps'] == fps and 188 <= total <= count, metadata
# Retain every original frame. Hold the final pose for the remaining fraction
# of a second, rather than speeding up or interpolating the greeting.
sequence = [min(i, total - 1) for i in range(count)]
review = [0, total // 3, total * 2 // 3, total - 1]
wanted = set(review if args.preview_only else range(total))
session = new_session('isnet-general-use', providers=['CPUExecutionProvider'])
cutouts = {}
cache = work / 'natural-cutouts-v2'
cache.mkdir(exist_ok=True)
for index, data in enumerate(reader):
    if index not in wanted:
        continue
    cached = cache / f'{index:03}.png'
    if cached.exists():
        cutouts[index] = Image.open(cached).convert('RGBA')
        continue
    image = Image.frombytes('RGB', metadata['size'], data).resize((360, 640), Image.Resampling.LANCZOS)
    cutout = remove(image, session=session)
    alpha = np.asarray(cutout.getchannel('A')).copy()
    # Keep the connected character and exclude the generated decorative border.
    labels, components = ndimage.label(alpha > 100)
    if not components:
        raise ValueError(f'No character detected in source frame {index}')
    sizes = np.bincount(labels.ravel())
    sizes[0] = 0
    character = labels == sizes.argmax()
    nearby = ndimage.binary_dilation(character, iterations=3)
    alpha[~nearby] = 0
    alpha[alpha < 12] = 0
    # Remove the narrow matte fringe, then extend clean interior colors into
    # the feathered edge. This avoids a blue/grey outline against the app UI.
    alpha = np.asarray(Image.fromarray(alpha).filter(ImageFilter.MinFilter(3))
                       .filter(ImageFilter.GaussianBlur(0.45))).copy()
    interior = alpha > 245
    distance, nearest = ndimage.distance_transform_edt(~interior, return_indices=True)
    rgb = np.asarray(image).copy()
    edge = (alpha > 0) & (alpha < 245) & (distance <= 2)
    rgb[edge] = rgb[nearest[0][edge], nearest[1][edge]]
    cutout = Image.fromarray(np.dstack((rgb, alpha)), 'RGBA')
    bbox = cutout.getchannel('A').getbbox()
    if not bbox or np.count_nonzero(alpha > 200) < 5000:
        raise ValueError(f'Incomplete cutout at source frame {index}')
    cutout.save(cached)
    cutouts[index] = cutout
    print(f'Segmented {len(cutouts)}/{len(wanted)}', flush=True)
reader.close()
assert len(cutouts) == len(wanted)

# A single crop for the whole sequence prevents size and position jitter.
boxes = [image.getchannel('A').getbbox() for image in cutouts.values()]
bounds = (min(b[0] for b in boxes), min(b[1] for b in boxes),
          max(b[2] for b in boxes), max(b[3] for b in boxes))
scale = min(352 / (bounds[2] - bounds[0]), 480 / (bounds[3] - bounds[1]))
size = (round((bounds[2] - bounds[0]) * scale), round((bounds[3] - bounds[1]) * scale))
frames = {}
stage = work / 'frames'
stage.mkdir(exist_ok=True)
for index, image in cutouts.items():
    character = image.crop(bounds).resize(size, Image.Resampling.LANCZOS)
    frame = Image.new('RGBA', (384, 512))
    frame.alpha_composite(character, ((384 - size[0]) // 2, 512 - size[1] - 16))
    frame.save(stage / f'petmin_welcome_24_{index:03}.webp', 'WEBP', quality=92, method=4)
    frames[index] = frame

preview = Image.new('RGB', (384 * 4, 512), '#edf8fd')
for column, index in enumerate(review):
    preview.paste(frames[index], (column * 384, 0), frames[index])
preview.save(work / 'preview.jpg', quality=92)
print(f'Preview: {work / "preview.jpg"}', flush=True)
if args.preview_only:
    raise SystemExit(0)

output = root / 'app/src/main/res/drawable-nodpi'
for index in range(total):
    name = f'petmin_welcome_24_{index:03}.webp'
    (output / name).write_bytes((stage / name).read_bytes())
resources = root / 'app/src/main/res/values/petmin_welcome_frames.xml'
resources.write_text(
    '<?xml version="1.0" encoding="utf-8"?>\n<resources>\n'
    '    <!-- Generated by tools/animation/import_flow_welcome.py; transparent, silent. -->\n'
    '    <array name="petmin_welcome_frames">\n' +
    ''.join(f'        <item>@drawable/petmin_welcome_24_{i:03}</item>\n' for i in sequence) +
    '    </array>\n</resources>\n', encoding='utf-8')
export_preview()
assert len(list(output.glob('petmin_welcome_24_*.webp'))) == total
print(f'Installed {count} transparent WebP frames at {fps} FPS; no audio.', flush=True)
