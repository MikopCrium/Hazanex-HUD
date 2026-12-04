import math, os
import numpy as np
from PIL import Image, ImageDraw, ImageFilter
from scipy import ndimage as ndi

OUT = '../src/main/resources/assets/hazanexhud/textures/gui'
os.makedirs(OUT, exist_ok=True)

OUTLINE = (20, 26, 40)

# ------------------------------------------------------------------ helpers
def bez(p0, p1, p2, p3, n=60):
    pts = []
    for i in range(n + 1):
        t = i / n
        mt = 1 - t
        x = mt**3*p0[0] + 3*mt*mt*t*p1[0] + 3*mt*t*t*p2[0] + t**3*p3[0]
        y = mt**3*p0[1] + 3*mt*mt*t*p1[1] + 3*mt*t*t*p2[1] + t**3*p3[1]
        pts.append((x, y))
    return pts

def taper(pts, w0, w1, power=1.0, w_end_min=0.6):
    """Polygon de una curva con ancho que va de w0 a w1 (semi-ancho)."""
    n = len(pts)
    left, right = [], []
    for i, (x, y) in enumerate(pts):
        a = pts[max(0, i - 1)]
        b = pts[min(n - 1, i + 1)]
        tx, ty = b[0] - a[0], b[1] - a[1]
        L = math.hypot(tx, ty) or 1
        tx, ty = tx / L, ty / L
        nx, ny = -ty, tx
        t = i / (n - 1)
        w = max(w_end_min, w0 + (w1 - w0) * (t ** power))
        left.append((x + nx * w, y + ny * w))
        right.append((x - nx * w, y - ny * w))
    return left + right[::-1]

class Canvas:
    """Lienzo en coordenadas finales (px de la textura); se dibuja con supermuestreo."""
    def __init__(self, w, h, ss=3):
        self.w, self.h, self.ss = w, h, ss
        self.mask = Image.new('L', (w * ss, h * ss), 0)
        self.d = ImageDraw.Draw(self.mask)

    def poly(self, pts, value=255):
        s = self.ss
        self.d.polygon([(x * s, y * s) for x, y in pts], fill=value)

    def ellipse(self, cx, cy, rx, ry, value=255):
        s = self.ss
        self.d.ellipse([(cx - rx) * s, (cy - ry) * s, (cx + rx) * s, (cy + ry) * s], fill=value)

    def rrect(self, x0, y0, x1, y1, r, value=255):
        s = self.ss
        self.d.rounded_rectangle([x0 * s, y0 * s, x1 * s, y1 * s], radius=r * s, fill=value)

    def line(self, p0, p1, width, value=255):
        s = self.ss
        self.d.line([(p0[0]*s, p0[1]*s), (p1[0]*s, p1[1]*s)], fill=value, width=int(width * s))

    def array(self):
        return np.asarray(self.mask, dtype=np.uint8) > 127

def gradient(shape, bbox, stops, axis=1):
    """stops: [(t, (r,g,b)), ...]; axis=1 vertical."""
    h, w = shape
    y0, y1, x0, x1 = bbox
    if axis == 1:
        t = (np.arange(h) - y0) / max(1, (y1 - y0))
        t = np.clip(t, 0, 1)[:, None] * np.ones((1, w))
    else:
        t = (np.arange(w) - x0) / max(1, (x1 - x0))
        t = np.clip(t, 0, 1)[None, :] * np.ones((h, 1))
    out = np.zeros((h, w, 3), dtype=np.float32)
    ts = [s[0] for s in stops]
    for c in range(3):
        vals = [s[1][c] for s in stops]
        out[..., c] = np.interp(t, ts, vals)
    return out

SILVER = [(0.0, (250, 252, 255)), (0.35, (206, 213, 227)), (0.7, (140, 149, 168)), (1.0, (84, 92, 110))]

def render(mask, stops=SILVER, outline_px=3.0, ss=3, axis=1, outline=OUTLINE, bbox=None, extra=None):
    """mask (bool alto) -> imagen RGBA reducida por ss, con relleno degradado y contorno."""
    h, w = mask.shape
    ys, xs = np.where(mask)
    if bbox is None:
        bbox = (ys.min(), ys.max(), xs.min(), xs.max())
    fill = gradient((h, w), bbox, stops, axis)
    dist = ndi.distance_transform_edt(~mask)
    out_mask = (dist <= outline_px * ss) & ~mask
    img = np.zeros((h, w, 4), dtype=np.float32)
    img[out_mask] = (*outline, 255)
    img[mask, :3] = fill[mask]
    img[mask, 3] = 255
    # brillo interior fino en el borde superior-izquierdo
    inner = ndi.distance_transform_edt(mask)
    rim = mask & (inner <= 1.6 * ss)
    img[rim, :3] = np.minimum(255, img[rim, :3] * 0.82 + 255 * 0.18)
    if extra is not None:
        extra(img, mask, ss)
    return downscale(img, ss)

def downscale(img, ss):
    h, w = img.shape[:2]
    im = Image.fromarray(np.clip(img, 0, 255).astype(np.uint8), 'RGBA').convert('RGBa')
    im = im.resize((w // ss, h // ss), Image.LANCZOS).convert('RGBA')
    return im

def save(im, name, blur=True):
    path = os.path.join(OUT, name)
    im.save(path)
    with open(path + '.mcmeta', 'w') as f:
        f.write('{"texture": {"blur": true}}' if blur else '{"texture": {"blur": false}}')
    print('saved', name, im.size)

def white_tint(im):
    """Todos los pixeles blancos conservando alfa (para texturas que se tintan)."""
    a = np.asarray(im).copy()
    a[..., :3] = 255
    return Image.fromarray(a, 'RGBA')

# ================================================================== icons.png
def make_icons():
    CELL, N = 64, 4
    SS = 4
    atlas = Image.new('RGBA', (CELL * N, CELL * N), (0, 0, 0, 0))

    def icon(draw_fn, outline_px=2.6, holes=None, fill=(255, 255, 255)):
        c = Canvas(CELL, CELL, SS)
        draw_fn(c)
        mask = c.array()
        if holes:
            hc = Canvas(CELL, CELL, SS)
            holes(hc)
            mask &= ~hc.array()
        h, w = mask.shape
        dist = ndi.distance_transform_edt(~mask)
        out_mask = (dist <= outline_px * SS) & ~mask
        img = np.zeros((h, w, 4), dtype=np.float32)
        img[out_mask] = (*OUTLINE, 255)
        img[mask] = (*fill, 255)
        return downscale(img, SS)

    cells = {}
    # 0 corazon
    def heart(c):
        pts = []
        for i in range(200):
            t = i / 200 * 2 * math.pi
            x = 16 * math.sin(t) ** 3
            y = 13 * math.cos(t) - 5 * math.cos(2*t) - 2 * math.cos(3*t) - math.cos(4*t)
            pts.append((32 + x * 1.5, 30 - y * 1.5))
        c.poly(pts)
    cells[0] = icon(heart)

    # 1 muslo de pollo (comida)
    def drum(c):
        c.ellipse(38, 24, 18, 16)
        c.poly(taper([(30, 34), (24, 42), (18, 50)], 5, 3, w_end_min=3))
        c.ellipse(16, 50, 5.5, 5.5)
        c.ellipse(21, 54, 5.5, 5.5)
    cells[1] = icon(drum)

    # 2 escudo
    def shield(c):
        pts = [(32, 6), (52, 12), (52, 30)]
        pts += bez((52, 30), (52, 44), (42, 54), (32, 60), 20)
        pts += bez((32, 60), (22, 54), (12, 44), (12, 30), 20)
        pts += [(12, 12)]
        c.poly(pts)
    def shield_hole(c):
        pts = [(32, 13), (45, 17), (45, 30)]
        pts += bez((45, 30), (45, 40), (38, 48), (32, 52), 20)
        pts += bez((32, 52), (26, 48), (19, 40), (19, 30), 20)
        pts += [(19, 17)]
        c.poly(pts)
    # escudo con centro mas oscuro: se dibuja como relleno + hueco semitransparente
    def shield_icon():
        base = icon(shield)
        inner = Canvas(CELL, CELL, SS)
        shield_hole(inner)
        m = inner.array()
        arr = np.asarray(base.resize((CELL * SS, CELL * SS), Image.LANCZOS)).astype(np.float32)
        arr[m] = arr[m] * 0.62
        return downscale(np.dstack([arr]).reshape(CELL * SS, CELL * SS, 4), SS)
    cells[2] = shield_icon()

    # 3 burbuja (anillo + brillo)
    def bubble(c):
        c.ellipse(32, 32, 24, 24)
    def bubble_hole(c):
        c.ellipse(32, 32, 18, 18)
    b = icon(bubble, holes=bubble_hole)
    # relleno interior translucido + brillo
    arr = np.asarray(b).astype(np.float32)
    yy, xx = np.mgrid[0:CELL, 0:CELL]
    inside = ((xx - 32) ** 2 + (yy - 32) ** 2) <= 17 ** 2
    arr[inside] = (255, 255, 255, 70)
    hl = ((xx - 24) ** 2 + (yy - 22) ** 2) <= 4.5 ** 2
    arr[hl] = (255, 255, 255, 235)
    cells[3] = Image.fromarray(arr.astype(np.uint8), 'RGBA')

    # 4 punto redondo
    cells[4] = icon(lambda c: c.ellipse(32, 32, 23, 23), outline_px=3.2)

    # 5 rombo
    cells[5] = icon(lambda c: c.poly([(32, 5), (58, 32), (32, 59), (6, 32)]))

    # 6 diana (anillo + centro)
    def target(c):
        c.ellipse(32, 32, 25, 25)
    def target_hole(c):
        c.ellipse(32, 32, 16, 16)
    t = icon(target, holes=target_hole)
    c2 = icon(lambda c: c.ellipse(32, 32, 9, 9), outline_px=2.0)
    t.alpha_composite(c2)
    cells[6] = t

    # 7 chincheta
    def pin(c):
        c.ellipse(32, 24, 19, 19)
        c.poly([(15, 33), (49, 33), (32, 61)])
    def pin_hole(c):
        c.ellipse(32, 24, 7, 7)
    cells[7] = icon(pin, holes=pin_hole)

    # 8 estrella
    def star(c):
        pts = []
        for i in range(10):
            r = 27 if i % 2 == 0 else 11.5
            a = -math.pi / 2 + i * math.pi / 5
            pts.append((32 + r * math.cos(a), 33 + r * math.sin(a)))
        c.poly(pts)
    cells[8] = icon(star)

    # 9 bandera
    def flag(c):
        c.rrect(14, 6, 19.5, 60, 2)
        pts = [(19, 8)]
        pts += bez((19, 8), (30, 4), (38, 14), (52, 10), 20)
        pts += bez((52, 10), (50, 20), (50, 26), (52, 34), 12)
        pts += bez((52, 34), (38, 38), (30, 28), (19, 33), 20)
        c.poly(pts)
    cells[9] = icon(flag)

    # 10 casa
    def house(c):
        c.poly([(32, 6), (58, 30), (50, 30), (50, 56), (14, 56), (14, 30), (6, 30)])
    def house_hole(c):
        c.rrect(26, 38, 38, 56, 2)
    cells[10] = icon(house, holes=house_hole)

    # 11 calavera
    def skull(c):
        c.ellipse(32, 26, 23, 21)
        c.rrect(19, 36, 45, 58, 5)
    def skull_hole(c):
        c.ellipse(23, 28, 6.5, 7)
        c.ellipse(41, 28, 6.5, 7)
        c.poly([(32, 34), (28, 42), (36, 42)])
        for x in (25, 32, 39):
            c.rrect(x - 1.1, 48, x + 1.1, 58, 0.5)
    cells[11] = icon(skull, holes=skull_hole)

    # 12 cruz (X)
    def cross(c):
        c.poly(taper([(10, 10), (54, 54)], 8, 8, w_end_min=8))
        c.poly(taper([(54, 10), (10, 54)], 8, 8, w_end_min=8))
    cells[12] = icon(cross)

    # 13 triangulo
    cells[13] = icon(lambda c: c.poly([(32, 6), (59, 54), (5, 54)]))

    # 14 cuadrado redondeado
    cells[14] = icon(lambda c: c.rrect(9, 9, 55, 55, 9))

    # 15 flecha / cono de direccion (apunta hacia arriba)
    cells[15] = icon(lambda c: c.poly([(32, 3), (50, 40), (32, 31), (14, 40)]), outline_px=2.4)

    for idx, im in cells.items():
        gx, gy = idx % N, idx // N
        atlas.alpha_composite(im, (gx * CELL, gy * CELL))
    save(atlas, 'icons.png')

# ================================================================== Adventure: header (vasija + brazo)
def thorn(c, p0, p1, p2, p3, w0):
    c.poly(taper(bez(p0, p1, p2, p3, 60), w0, 0.5, power=0.85, w_end_min=0.5))

def make_header():
    W, H, SS = 928, 256, 3
    c = Canvas(W, H, SS)
    cx, cy = 128, 128
    R_OUT, R_IN = 94, 72
    # espinas decorativas de la vasija
    thorn(c, (66, 92), (30, 86), (8, 52), (6, 8), 22)
    thorn(c, (100, 50), (80, 24), (86, 8), (116, 2), 17)
    thorn(c, (52, 168), (28, 190), (22, 220), (30, 252), 19)
    thorn(c, (96, 210), (88, 234), (98, 248), (126, 254), 13)
    thorn(c, (176, 204), (196, 228), (224, 238), (258, 238), 14)
    thorn(c, (40, 126), (10, 130), (4, 150), (2, 176), 10)
    # brazo largo
    arm = bez((186, 74), (330, 36), (560, 82), (905, 30), 120)
    c.poly(taper(arm, 22, 1.2, power=0.9, w_end_min=0.8))
    # segundo hilo fino paralelo al brazo (detalle)
    arm2 = bez((210, 104), (340, 78), (560, 112), (760, 78), 100)
    c.poly(taper(arm2, 5.5, 0.6, power=0.9, w_end_min=0.6))
    # anillo
    c.ellipse(cx, cy, R_OUT, R_OUT)
    mask = c.array()
    # hueco interior transparente
    hole = Canvas(W, H, SS)
    hole.ellipse(cx, cy, R_IN, R_IN)
    mask &= ~hole.array()

    def extra(img, m, ss):
        # linea oscura interior del anillo (sombra)
        yy, xx = np.mgrid[0:img.shape[0], 0:img.shape[1]]
        d = np.sqrt((xx - cx * ss) ** 2 + (yy - cy * ss) ** 2)
        band = (d >= (R_IN) * ss) & (d <= (R_IN + 5) * ss) & m
        img[band, :3] = img[band, :3] * 0.55
        band2 = (d >= (R_OUT - 7) * ss) & (d <= (R_OUT - 4) * ss) & m
        img[band2, :3] = np.minimum(255, img[band2, :3] * 1.1 + 12)
    im = render(mask, outline_px=3.0, ss=SS, extra=extra)
    save(im, 'header.png')

# ================================================================== Adventure: brazo de la hotbar
def make_hotbar_arm():
    W, H, SS = 880, 80, 3
    c = Canvas(W, H, SS)
    mid = W / 2
    y = 46
    left = bez((mid - 10, y), (mid - 140, y - 12), (mid - 300, y + 12), (14, y - 26), 90)
    right = [(W - px, py) for px, py in left]
    c.poly(taper(left, 8.5, 1.0, power=0.9, w_end_min=0.8))
    c.poly(taper(right, 8.5, 1.0, power=0.9, w_end_min=0.8))
    # adorno central: rombo
    c.poly([(mid, y - 24), (mid + 22, y), (mid, y + 24), (mid - 22, y)])
    mask = c.array()
    im = render(mask, outline_px=3.0, ss=SS)
    save(im, 'hotbar_arm.png')

# ================================================================== Adventure: slot, slot seleccionado
def make_slots():
    SS = 4
    W = 96
    c = Canvas(W, W, SS)
    c.rrect(6, 6, W - 6, W - 6, 18)
    outer = c.array()
    c2 = Canvas(W, W, SS)
    c2.rrect(13, 13, W - 13, W - 13, 12)
    inner = c2.array()
    h, w = outer.shape
    fill = gradient((h, w), (0, h, 0, w), SILVER)
    dist = ndi.distance_transform_edt(~outer)
    img = np.zeros((h, w, 4), dtype=np.float32)
    img[(dist <= 2.6 * SS) & ~outer] = (*OUTLINE, 255)
    rim = outer & ~inner
    img[rim, :3] = fill[rim]
    img[rim, 3] = 255
    img[inner] = (9, 13, 24, 205)
    save(downscale(img, SS), 'slot.png')

    # seleccionado: aro brillante + resplandor (lienzo 160, aro de 96)
    W2 = 160
    c = Canvas(W2, W2, SS)
    c.rrect(32, 32, W2 - 32, W2 - 32, 18)
    outer = c.array()
    c2 = Canvas(W2, W2, SS)
    c2.rrect(40, 40, W2 - 40, W2 - 40, 12)
    inner = c2.array()
    h, w = outer.shape
    glow = ndi.gaussian_filter(outer.astype(np.float32), 7 * SS)
    img = np.zeros((h, w, 4), dtype=np.float32)
    img[..., :3] = (190, 225, 255)
    img[..., 3] = np.clip(glow * 255 * 1.7, 0, 190)
    rim = outer & ~inner
    img[rim] = (255, 255, 255, 255)
    img[inner] = (150, 190, 235, 70)
    dist = ndi.distance_transform_edt(~outer)
    ol = (dist <= 2.0 * SS) & ~outer
    img[ol] = (60, 90, 140, 255)
    save(downscale(img, SS), 'slot_sel.png')

# ================================================================== Adventure: marco de cabeza
def make_head_frame():
    SS = 4
    W = 96
    c = Canvas(W, W, SS)
    c.rrect(5, 5, W - 5, W - 5, 20)
    outer = c.array()
    c2 = Canvas(W, W, SS)
    c2.rrect(14, 14, W - 14, W - 14, 12)
    inner = c2.array()
    m = outer & ~inner
    im = render(m, outline_px=2.6, ss=SS, bbox=(0, W * SS, 0, W * SS))
    # interior de la mascara: se deja transparente
    save(im, 'head_frame.png')

# ================================================================== Adventure: anillo del mapa
def make_map_ring():
    W, SS = 384, 3
    c = Canvas(W, W, SS)
    cx = cy = W / 2
    R_OUT, R_IN = 164, 142
    thorn(c, (cx - 120, cy - 112), (cx - 160, cy - 118), (cx - 186, cy - 150), (cx - 190, cy - 186), 22)
    thorn(c, (cx - 40, cy - 148), (cx - 56, cy - 172), (cx - 50, cy - 184), (cx - 26, cy - 190), 16)
    thorn(c, (cx - 130, cy + 100), (cx - 160, cy + 126), (cx - 166, cy + 158), (cx - 156, cy + 188), 20)
    thorn(c, (cx - 50, cy + 150), (cx - 56, cy + 174), (cx - 44, cy + 186), (cx - 20, cy + 190), 14)
    thorn(c, (cx + 120, cy + 110), (cx + 146, cy + 140), (cx + 170, cy + 160), (cx + 190, cy + 162), 14)
    c.ellipse(cx, cy, R_OUT, R_OUT)
    mask = c.array()
    hole = Canvas(W, W, SS)
    hole.ellipse(cx, cy, R_IN, R_IN)
    mask &= ~hole.array()

    def extra(img, m, ss):
        yy, xx = np.mgrid[0:img.shape[0], 0:img.shape[1]]
        d = np.sqrt((xx - cx * ss) ** 2 + (yy - cy * ss) ** 2)
        band = (d >= R_IN * ss) & (d <= (R_IN + 5) * ss) & m
        img[band, :3] = img[band, :3] * 0.55
        band2 = (d >= (R_OUT - 8) * ss) & (d <= (R_OUT - 4) * ss) & m
        img[band2, :3] = np.minimum(255, img[band2, :3] * 1.1 + 12)
    im = render(mask, outline_px=3.0, ss=SS, extra=extra)
    save(im, 'map_ring.png')

# ================================================================== utilidades: disco, resplandor, capsula
def make_disc():
    SS, W = 4, 256
    c = Canvas(W, W, SS)
    c.ellipse(W / 2, W / 2, 126, 126)
    m = c.array()
    img = np.zeros(m.shape + (4,), dtype=np.float32)
    img[m] = (255, 255, 255, 255)
    img[~m, :3] = 255
    save(white_tint(downscale(img, SS)), 'disc.png')

def make_glow():
    W = 128
    yy, xx = np.mgrid[0:W, 0:W]
    d = np.sqrt((xx - W / 2 + 0.5) ** 2 + (yy - W / 2 + 0.5) ** 2) / (W / 2)
    a = np.clip(1 - d, 0, 1) ** 2.2
    img = np.zeros((W, W, 4), dtype=np.uint8)
    img[..., :3] = 255
    img[..., 3] = (a * 255).astype(np.uint8)
    save(Image.fromarray(img, 'RGBA'), 'glow.png')

def make_capsule():
    SS, W, H = 4, 128, 32
    c = Canvas(W, H, SS)
    c.rrect(0, 0, W, H, H / 2)
    m = c.array()
    img = np.zeros(m.shape + (4,), dtype=np.float32)
    img[m] = (255, 255, 255, 255)
    img[~m, :3] = 255
    save(white_tint(downscale(img, SS)), 'capsule.png')

if __name__ == '__main__':
    make_icons(); make_header(); make_hotbar_arm(); make_slots(); make_head_frame()
    make_map_ring(); make_disc(); make_glow(); make_capsule()
