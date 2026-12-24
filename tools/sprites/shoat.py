# The small ones have no crust yet: the Panback's sheet with the salt taken off its back, leaving bristle and a little frost.
import numpy as np, shutil, sys
from PIL import Image
D = '../../web/sprites/' if len(sys.argv) < 2 else sys.argv[1]
a = np.asarray(Image.open(D + 'panback.webp').convert('RGBA')).astype(np.float32); c, al = a[..., :3], a[..., 3:]
l = c.mean(2, keepdims=True); warm = np.clip((c[..., :1] - c[..., 2:3] - 9) / 8, 0, 1)            # tusks are yellow and stay
salt = np.clip((l - 62) / 55, 0, 1) * (1 - warm); frost = np.clip((l - 196) / 60, 0, 1)
fur = np.array([92, 80, 76], np.float32) * (.42 + .75 * np.clip((l - 70) / 170, 0, 1) ** 1.6) + np.array([92, 100, 104], np.float32) * frost ** 1.3
dark = c * np.array([1.1, 1.0, .98], np.float32)
Image.fromarray(np.concatenate([np.clip(fur * salt + (dark * (1 - warm) + c * warm) * (1 - salt), 0, 255), al], 2).astype(np.uint8)).save(D + 'shoat.webp', quality=86, method=6)
shutil.copy(D + 'panback.json', D + 'shoat.json')
