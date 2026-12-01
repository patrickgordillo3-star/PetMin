"""Check the packaged animation's frame references, dimensions and transparency."""
from pathlib import Path
import re
import xml.etree.ElementTree as ET
from PIL import Image

root = Path(__file__).resolve().parents[2]
timing = (root / 'app/src/main/java/com/tecsup/petmin/ui/components/WelcomeAnimationTiming.kt').read_text()
expected = int(re.search(r'const val FRAME_COUNT = (\d+)', timing).group(1))
array = ET.parse(root / 'app/src/main/res/values/petmin_welcome_frames.xml').getroot().find('array')
names = [item.text.removeprefix('@drawable/') for item in array]
assert len(names) == expected, 'The UI timing and resource array have different lengths'
for name in names:
    with Image.open(root / f'app/src/main/res/drawable-nodpi/{name}.webp') as image:
        assert image.size == (384, 512), (name, image.size)
        assert image.mode == 'RGBA', (name, 'Missing alpha channel')
        alpha = image.getchannel('A')
        assert alpha.getextrema() == (0, 255), (name, 'Missing transparent background or opaque character')
        bounds = alpha.getbbox()
        assert bounds and bounds[0] > 0 and bounds[1] > 0 and bounds[2] < 384 and bounds[3] < 512, (name, 'Character touches canvas edge')
print(f'{len(names)} valid transparent frames; resource references and playback duration agree.')
