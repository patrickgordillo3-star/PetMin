"""Convert the exact supplied logo's symbol mask to an Android monochrome vector.

No raster image is changed. This vector is for notification/themed icon masks;
all color branding uses the original PNG byte for byte.
"""
from pathlib import Path
import math
import sys


def simplify(points, tolerance=1.25):
    if len(points) < 3:
        return points
    a, b = points[0], points[-1]
    dx, dy = b[0] - a[0], b[1] - a[1]
    length = math.hypot(dx, dy)
    distances = [abs(dy * (p[0] - a[0]) - dx * (p[1] - a[1])) / length
                 if length else math.dist(p, a) for p in points]
    index = max(range(len(points)), key=distances.__getitem__)
    if distances[index] <= tolerance:
        return [a, b]
    return simplify(points[:index + 1], tolerance)[:-1] + simplify(points[index:], tolerance)


def trace(mask, width, height):
    edges = {}
    def add(a, b):
        edges.setdefault(a, []).append(b)
    def filled(x, y):
        return 0 <= x < width and 0 <= y < height and mask[y * width + x]
    for y in range(height):
        for x in range(width):
            if not filled(x, y):
                continue
            if not filled(x, y - 1): add((x, y), (x + 1, y))
            if not filled(x + 1, y): add((x + 1, y), (x + 1, y + 1))
            if not filled(x, y + 1): add((x + 1, y + 1), (x, y + 1))
            if not filled(x - 1, y): add((x, y + 1), (x, y))
    paths = []
    while edges:
        start = current = next(iter(edges))
        loop = [start]
        while True:
            targets = edges[current]
            following = targets.pop()
            if not targets: del edges[current]
            current = following
            loop.append(current)
            if current == start: break
        area = abs(sum(a[0] * b[1] - b[0] * a[1] for a, b in zip(loop, loop[1:]))) / 2
        if area < 200: continue  # Discard isolated anti-aliasing specks, not actual symbol regions.
        # Split the closed loop to avoid the degenerate start=end simplification segment.
        middle = len(loop) // 2
        paths.append(simplify(loop[:middle + 1])[:-1] + simplify(loop[middle:]))
    if not paths: raise ValueError('No logo symbol found')
    return paths


if __name__ == '__main__':
    source, w, h, destination = sys.argv[1:]
    width, height = int(w), int(h)
    mask = Path(source).read_bytes()
    assert len(mask) == width * height
    side = max(width, height) + 48
    x_offset, y_offset = (side - width) / 2, (side - height) / 2
    paths = trace(mask, width, height)
    data = ' '.join('M' + ' L'.join(f'{x + x_offset:g},{y + y_offset:g}' for x, y in loop) + ' Z' for loop in paths)
    Path(destination).write_text(f'''<?xml version="1.0" encoding="utf-8"?>
<!-- Derived from the supplied PetMin symbol; Android supplies notification/themed-icon tint. -->
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp" android:height="24dp"
    android:viewportWidth="{side}" android:viewportHeight="{side}">
    <path android:fillColor="#FFFFFFFF" android:fillType="evenOdd" android:pathData="{data}" />
</vector>
''', encoding='utf-8')
    print(f'Vector del simbolo: {len(paths)} contornos; PNG original sin modificar.')
