# Generates the monochrome module icons used in the menu.
# Usage: python3 tools/gen_module_icons.py src/main/resources/assets/monolith/textures/gui/module
import math, os, sys
from PIL import Image, ImageDraw
OUT = sys.argv[1]
os.makedirs(OUT, exist_ok=True)
S = 512          # supersampled canvas; final 128
W = 34           # stroke width at S
C = S / 2

def new():
    im = Image.new("L", (S, S), 0)
    return im, ImageDraw.Draw(im)

def line(d, pts, w=W):
    d.line(pts, fill=255, width=int(w), joint="curve")
    for p in (pts[0], pts[-1]):
        d.ellipse([p[0]-w/2, p[1]-w/2, p[0]+w/2, p[1]+w/2], fill=255)

def circle(d, cx, cy, r, w=W, fill=False):
    if fill: d.ellipse([cx-r, cy-r, cx+r, cy+r], fill=255)
    else: d.ellipse([cx-r, cy-r, cx+r, cy+r], outline=255, width=int(w))

def rrect(d, x0, y0, x1, y1, r, w=W, fill=False):
    if fill: d.rounded_rectangle([x0, y0, x1, y1], r, fill=255)
    else: d.rounded_rectangle([x0, y0, x1, y1], r, outline=255, width=int(w))

def arc(d, cx, cy, r, a0, a1, w=W):
    d.arc([cx-r, cy-r, cx+r, cy+r], a0, a1, fill=255, width=int(w))
    for a in (a0, a1):
        x, y = cx + (r - w/2) * math.cos(math.radians(a)), cy + (r - w/2) * math.sin(math.radians(a))
        d.ellipse([x-w/2, y-w/2, x+w/2, y+w/2], fill=255)

def poly(d, pts, fill=True, w=W):
    if fill: d.polygon(pts, fill=255)
    else: line(d, pts + [pts[0]], w)

def erase(d, shape, *a):
    getattr(d, shape)(*a, fill=0)

icons = {}
def icon(name):
    def deco(f): icons[name] = f; return f
    return deco

@icon("fps")
def _(d):
    arc(d, C, 300, 180, 180, 360)
    arc(d, C, 300, 120, 200, 340, W*0.6)
    line(d, [(C, 300), (C + 110*math.cos(math.radians(-50)), 300 + 110*math.sin(math.radians(-50)))])
    circle(d, C, 300, 30, fill=True)
    line(d, [(96, 380), (416, 380)])

@icon("cps")
def _(d):
    rrect(d, 166, 150, 346, 420, 90)
    line(d, [(256, 150), (256, 250)])
    line(d, [(166, 250), (346, 250)])
    for a in (-150, -90, -30):
        r0, r1 = 40, 90
        x, y = 256, 112
        line(d, [(x + r0*math.cos(math.radians(a)), y + r0*math.sin(math.radians(a))),
                 (x + r1*math.cos(math.radians(a)), y + r1*math.sin(math.radians(a)))], W*0.8)

@icon("coords")
def _(d):
    d.pieslice([136, 86, 376, 326], 150, 390, fill=255)
    poly(d, [(146, 236), (366, 236), (256, 440)])
    d.ellipse([206, 156, 306, 256], fill=0)

@icon("direction")
def _(d):
    circle(d, C, C, 190)
    poly(d, [(256, 110), (306, 256), (206, 256)])
    poly(d, [(306, 256), (256, 402), (206, 256)], fill=False, w=W*0.7)

@icon("ping")
def _(d):
    for i, h in enumerate((90, 160, 230, 300)):
        x = 110 + i * 90
        rrect(d, x, 400 - h, x + 56, 400, 18, fill=True)

@icon("speed")
def _(d):
    line(d, [(80, 180), (230, 180)], W*0.8)
    line(d, [(120, 256), (380, 256)])
    line(d, [(80, 332), (230, 332)], W*0.8)
    line(d, [(300, 160), (400, 256), (300, 352)])

@icon("clock")
def _(d):
    circle(d, C, C, 190)
    line(d, [(256, 256), (256, 140)])
    line(d, [(256, 256), (340, 300)])
    circle(d, C, C, 22, fill=True)

@icon("memory")
def _(d):
    rrect(d, 100, 150, 412, 362, 30)
    for i in range(4):
        x = 140 + i * 66
        rrect(d, x, 200, x + 36, 312, 8, fill=True)
    for i in range(6):
        x = 130 + i * 50
        line(d, [(x, 362), (x, 412)], W*0.6)

@icon("renderer")
def _(d):
    poly(d, [(256, 90), (430, 180), (256, 270), (82, 180)])
    line(d, [(82, 256), (256, 346), (430, 256)])
    line(d, [(82, 332), (256, 422), (430, 332)])

@icon("potions")
def _(d):
    rrect(d, 206, 80, 306, 110, 12, fill=True)
    line(d, [(220, 120), (220, 210)])
    line(d, [(292, 120), (292, 210)])
    circle(d, 256, 316, 130)
    d.chord([146, 206, 366, 426], 10, 170, fill=255)

@icon("reach")
def _(d):
    line(d, [(110, 256), (402, 256)])
    line(d, [(170, 196), (110, 256), (170, 316)])
    line(d, [(342, 196), (402, 256), (342, 316)])
    line(d, [(90, 150), (90, 362)], W*0.7)
    line(d, [(422, 150), (422, 362)], W*0.7)

@icon("combo")
def _(d):
    poly(d, [(290, 70), (140, 290), (250, 290), (220, 442), (372, 210), (262, 210)])

@icon("server")
def _(d):
    rrect(d, 100, 110, 412, 230, 28)
    rrect(d, 100, 282, 412, 402, 28)
    for y in (170, 342):
        circle(d, 160, y, 18, fill=True)
        line(d, [(240, y), (350, y)], W*0.7)

@icon("keystrokes")
def _(d):
    k = 110; g = 22
    x0 = (S - 3*k - 2*g) / 2; y0 = 120
    rrect(d, x0 + k + g, y0, x0 + 2*k + g, y0 + k, 22)
    for i in range(3):
        rrect(d, x0 + i*(k+g), y0 + k + g, x0 + i*(k+g) + k, y0 + 2*k + g, 22)
    rrect(d, x0 + k + g + 10, y0 + 10, x0 + 2*k + g - 10, y0 + k - 10, 14, fill=True)

@icon("armor")
def _(d):
    pts = [(256, 80), (410, 140), (400, 270)]
    d.line([(256, 80), (410, 140)], fill=255, width=W)
    poly(d, [(256, 80), (406, 138), (396, 270), (256, 432), (116, 270), (106, 138)], fill=False)
    poly(d, [(256, 150), (340, 184), (334, 266), (256, 356)])

@icon("motionblur")
def _(d):
    circle(d, 330, 256, 96, fill=True)
    line(d, [(90, 190), (210, 190)], W*0.8)
    line(d, [(60, 256), (200, 256)], W*0.8)
    line(d, [(90, 322), (210, 322)], W*0.8)

@icon("crosshair")
def _(d):
    circle(d, C, C, 150)
    for a, b in (((256, 70), (256, 170)), ((256, 342), (256, 442)), ((70, 256), (170, 256)), ((342, 256), (442, 256))):
        line(d, [a, b])
    circle(d, C, C, 22, fill=True)

@icon("blockoutline")
def _(d):
    top = [(256, 90), (420, 175), (256, 260), (92, 175)]
    poly(d, top, fill=False)
    line(d, [(92, 175), (92, 340), (256, 425), (420, 340), (420, 175)])
    line(d, [(256, 260), (256, 425)])

@icon("fullbright")
def _(d):
    circle(d, C, C, 80, fill=True)
    for i in range(8):
        a = math.radians(i * 45)
        line(d, [(C + 130*math.cos(a), C + 130*math.sin(a)), (C + 180*math.cos(a), C + 180*math.sin(a))])

def flame(d, s=1.0, cx=256, cy=270, fill=True):
    pts = []
    for t in range(0, 361, 4):
        a = math.radians(t)
        r = 130 * s
        x = cx + r * math.sin(a) * 0.9
        y = cy - r * math.cos(a) * (1.35 if math.cos(a) > 0 else 1.0)
        if math.cos(a) > 0: x = cx + (x - cx) * (1 - 0.55 * math.cos(a)**3)
        pts.append((x, y))
    if fill: d.polygon(pts, fill=255)
    else: line(d, pts, W)

@icon("lowfire")
def _(d):
    flame(d, 1.0, 256, 280, fill=False)
    flame(d, 0.45, 256, 340, fill=True)
    line(d, [(110, 440), (402, 440)], W*0.7)

@icon("nohurtcam")
def _(d):
    rrect(d, 80, 160, 432, 400, 40)
    rrect(d, 190, 112, 322, 170, 16, fill=True)
    circle(d, 256, 280, 72)
    d.line([(110, 450), (420, 90)], fill=0, width=80)
    line(d, [(110, 450), (420, 90)])

@icon("nopumpkin")
def _(d):
    d.ellipse([90, 140, 422, 430], outline=255, width=W)
    line(d, [(256, 140), (270, 80)])
    poly(d, [(170, 250), (220, 250), (195, 210)])
    poly(d, [(292, 250), (342, 250), (317, 210)])
    poly(d, [(170, 320), (342, 320), (300, 370), (212, 370)])

@icon("clearweather")
def _(d):
    circle(d, 320, 190, 70, W*0.8)
    for i in range(5):
        a = math.radians(-160 + i * 45)
        line(d, [(320 + 100*math.cos(a), 190 + 100*math.sin(a)), (320 + 130*math.cos(a), 190 + 130*math.sin(a))], W*0.6)
    d.rounded_rectangle([80, 230, 400, 410], 90, fill=0)
    erase(d, "ellipse", [140, 160, 320, 340])
    d.rounded_rectangle([100, 250, 380, 390], 70, outline=255, width=W)
    d.arc([160, 180, 300, 320], 190, 330, fill=255, width=W)

@icon("entityculling")
def _(d):
    pts = []
    for i in range(0, 41):
        t = -1 + i / 20
        pts.append((256 + 180 * t, 256 - 120 * (1 - t * t)))
    for i in range(1, 40):
        t = 1 - i / 20
        pts.append((256 + 180 * t, 256 + 120 * (1 - t * t)))
    line(d, pts + [pts[0]])
    circle(d, 256, 256, 56, fill=True)
    d.line([(100, 430), (412, 82)], fill=0, width=80)
    line(d, [(100, 430), (412, 82)])

@icon("beculling")
def _(d):
    rrect(d, 90, 140, 422, 410, 28)
    line(d, [(90, 230), (422, 230)])
    rrect(d, 226, 200, 286, 280, 12, fill=True)

@icon("particles")
def _(d):
    def star(cx, cy, r):
        pts = []
        for i in range(8):
            a = math.radians(i * 45 - 90)
            rr = r if i % 2 == 0 else r * 0.3
            pts.append((cx + rr*math.cos(a), cy + rr*math.sin(a)))
        d.polygon(pts, fill=255)
    star(220, 280, 150)
    star(380, 140, 70)
    circle(d, 390, 380, 26, fill=True)

@icon("dynamicfps")
def _(d):
    d.ellipse([90, 90, 422, 422], fill=255)
    d.ellipse([170, 50, 470, 350], fill=0)
    for (x, y, r) in ((360, 330, 18), (400, 220, 12)):
        circle(d, x, y, r, fill=True)

@icon("zoom")
def _(d):
    circle(d, 220, 220, 130)
    line(d, [(316, 316), (420, 420)], W*1.4)
    line(d, [(220, 160), (220, 280)])
    line(d, [(160, 220), (280, 220)])

@icon("togglesprint")
def _(d):
    poly(d, [(110, 130), (260, 256), (110, 382)])
    poly(d, [(262, 130), (412, 256), (262, 382)])

@icon("togglesneak")
def _(d):
    line(d, [(256, 90), (256, 330)])
    line(d, [(160, 240), (256, 336), (352, 240)])
    line(d, [(110, 420), (402, 420)])

for name, f in icons.items():
    im, d = new()
    f(d)
    small = im.resize((128, 128), Image.LANCZOS)
    rgba = Image.new("RGBA", (128, 128), (255, 255, 255, 0))
    rgba.putalpha(small)
    rgba.save(os.path.join(OUT, name + ".png"))
print(len(icons))
