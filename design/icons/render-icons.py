from PIL import Image, ImageDraw, ImageFilter
import numpy as np

SS, D, OUT = 4, 1024, 2048
S = D * SS


def sc(v):
    return int(round(v * SS))


def box(x0, y0, x1, y1):
    return [sc(x0), sc(y0), sc(x1), sc(y1)]


def bez(p0, p1, p2, p3, n=24):
    out = []
    for i in range(n):
        t = i / n
        mt = 1 - t
        out.append((mt**3 * p0[0] + 3 * mt * mt * t * p1[0] + 3 * mt * t * t * p2[0] + t**3 * p3[0],
                    mt**3 * p0[1] + 3 * mt * mt * t * p1[1] + 3 * mt * t * t * p2[1] + t**3 * p3[1]))
    return out


def shield_pts(cx, cy, w, h):
    pts = []
    pts += bez((cx - w * .30, cy - h * .47), (cx - w * .12, cy - h * .50), (cx + w * .12, cy - h * .50), (cx + w * .30, cy - h * .47))
    pts += bez((cx + w * .30, cy - h * .47), (cx + w * .42, cy - h * .45), (cx + w * .47, cy - h * .41), (cx + w / 2, cy - h * .36))
    pts += bez((cx + w / 2, cy - h * .36), (cx + w * .46, cy - h * .15), (cx + w * .40, cy + h * .10), (cx + w * .22, cy + h * .32))
    pts += bez((cx + w * .22, cy + h * .32), (cx + w * .12, cy + h * .42), (cx + w * .04, cy + h * .47), (cx, cy + h * .50))
    pts += bez((cx, cy + h * .50), (cx - w * .04, cy + h * .47), (cx - w * .12, cy + h * .42), (cx - w * .22, cy + h * .32))
    pts += bez((cx - w * .22, cy + h * .32), (cx - w * .40, cy + h * .10), (cx - w * .46, cy - h * .15), (cx - w / 2, cy - h * .36))
    pts.append((cx - w / 2, cy - h * .36))
    return [(sc(x), sc(y)) for x, y in pts]


def make_shield(cx, cy, w, h, fem):
    outer = Image.new('L', (S, S), 0)
    pts = shield_pts(cx, cy, w, h)
    ImageDraw.Draw(outer).polygon(pts, fill=255)

    wins_m = Image.new('L', (S, S), 0)
    wd = ImageDraw.Draw(wins_m)
    gx, gy = w * .09, h * .085
    wins = [
        (cx - w * .295, cy - h * .30, cx - gx, cy - gy),
        (cx + gx, cy - h * .30, cx + w * .295, cy - gy),
        (cx - w * .17, cy + gy, cx - gx, cy + h * .225),
        (cx + gx, cy + gy, cx + w * .17, cy + h * .225),
    ]
    for x0, y0, x1, y1 in wins:
        wd.rounded_rectangle(box(x0, y0, x1, y1), radius=sc(w * .05), fill=255)

    kh = Image.new('L', (S, S), 0)
    kd = ImageDraw.Draw(kh)
    kr = w * .028
    kc_y = cy - w * .022
    kd.ellipse(box(cx - kr, kc_y - kr, cx + kr, kc_y + kr), fill=255)
    kd.polygon([(sc(cx - kr * .8), sc(kc_y + kr * .4)), (sc(cx + kr * .8), sc(kc_y + kr * .4)),
                (sc(cx + kr * 1.25), sc(cy + w * .075)), (sc(cx - kr * 1.25), sc(cy + w * .075))], fill=255)

    m = np.clip(np.array(outer) / 255.0 - np.array(wins_m) / 255.0 - np.array(kh) / 255.0, 0, 1)
    mask = Image.fromarray((m * 255).astype('uint8'))
    x0, y0, x1, y1 = box(cx - w / 2, cy - h / 2, cx + w / 2, cy + h / 2)
    gw, gh = x1 - x0, y1 - y0
    grad = Image.new('RGBA', (gw, gh), (0, 0, 0, 0))
    gd = ImageDraw.Draw(grad)
    c0, c1 = ((255, 255, 255), (132, 172, 226)) if fem == 'silver' else ((255, 242, 205), (158, 114, 52))
    for y in range(gh):
        t = y / max(1, gh - 1)
        c = tuple(int(c0[i] + (c1[i] - c0[i]) * t) for i in range(3))
        gd.line([(0, y), (gw, y)], fill=c + (255,))
    full = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    full.paste(grad, (x0, y0))
    full.putalpha(mask)

    edge = Image.new('L', (S, S), 0)
    ImageDraw.Draw(edge).line(pts, fill=255, width=sc(3), joint='curve')
    stroke = Image.new('RGBA', (S, S), (255, 255, 255, 210) if fem == 'silver' else (255, 240, 198, 220))
    stroke.putalpha(Image.fromarray(np.minimum(np.array(edge.filter(ImageFilter.GaussianBlur(sc(.5)))), np.array(outer)).astype('uint8')))
    full = Image.alpha_composite(full, stroke)

    sh = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(sh).polygon([(x + sc(9), y + sc(14)) for x, y in pts], fill=(0, 0, 0, 110))
    sh = sh.filter(ImageFilter.GaussianBlur(sc(11)))
    arr = np.array(sh)
    arr[..., 3] = (arr[..., 3] * np.clip(1 - np.array(outer) / 255.0, 0, 1)).astype('uint8')
    return Image.alpha_composite(Image.fromarray(arr), full)


def grad_round_rect(img, x0, y0, x1, y1, r, c_top, c_mid, c_bot, mid_pos=0.45):
    bx0, by0, bx1, by1 = box(x0, y0, x1, y1)
    w, h = bx1 - bx0, by1 - by0
    grad = Image.new('RGBA', (w, h))
    gd = ImageDraw.Draw(grad)
    for yy in range(h):
        t = yy / max(1, h - 1)
        if t < mid_pos:
            k = t / mid_pos
            c = tuple(int(c_top[i] + (c_mid[i] - c_top[i]) * k) for i in range(3))
        else:
            k = (t - mid_pos) / (1 - mid_pos)
            c = tuple(int(c_mid[i] + (c_bot[i] - c_mid[i]) * k) for i in range(3))
        gd.line([(0, yy), (w, yy)], fill=c + (255,))
    mask = Image.new('L', (w, h), 0)
    ImageDraw.Draw(mask).rounded_rectangle([0, 0, w - 1, h - 1], radius=r, fill=255)
    grad.putalpha(mask)
    img.alpha_composite(grad, dest=(bx0, by0))


def draw_bubbles(img, bx, by, bw, bh):
    d = ImageDraw.Draw(img)
    sx0, sx1 = bx + .585 * bw, bx + .812 * bw
    sy0, sy1 = by + .305 * bh, by + .688 * bh
    sr = .045 * bw
    line = (194, 211, 235, 255)
    bx0, bx1 = bx + .218 * bw, bx + .638 * bw
    by0, by1 = by + .24 * bh, by + .688 * bh
    br = .068 * bw

    # 柔和底部投影
    sh = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    sd = ImageDraw.Draw(sh)
    sd.rounded_rectangle(box(bx0 + 6, by0 + 11, bx1 + 6, by1 + 11), radius=sc(br), fill=(18, 48, 92, 40))
    sd.polygon([(sc(bx1 - .14 * bw), sc(by1 - 10)), (sc(bx1 - .004 * bw), sc(by1 + .093 * bh)), (sc(bx1 + .002 * bw), sc(by1 - 50))], fill=(18, 48, 92, 40))
    img.alpha_composite(sh.filter(ImageFilter.GaussianBlur(sc(12))))

    # 轻微白色外发光，还原参考图的柔光边
    glow = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    gd = ImageDraw.Draw(glow)
    gd.rounded_rectangle(box(bx0 - 2, by0 - 2, bx1 + 2, by1 + 2), radius=sc(br + 2), fill=(235, 244, 255, 85))
    gd.rounded_rectangle(box(sx0 - 1, sy0 - 1, sx1 + 1, sy1 + 1), radius=sc(sr + 1), fill=(220, 235, 252, 55))
    img.alpha_composite(glow.filter(ImageFilter.GaussianBlur(sc(5))))

    # 小气泡（浅蓝渐变）
    grad_round_rect(img, sx0, sy0, sx1, sy1, sc(sr), (226, 238, 252), (218, 232, 250), (211, 227, 247))
    d = ImageDraw.Draw(img)
    lx0, lx1 = bx + .648 * bw, bx + .732 * bw
    for fy in (.397, .50, .594):
        ly = by + fy * bh
        d.rounded_rectangle(box(lx0, ly - 7, lx1, ly + 7), radius=sc(7), fill=line)

    # 大气泡（近白微渐变）
    grad_round_rect(img, bx0, by0, bx1, by1, sc(br), (238, 245, 255), (251, 253, 255), (255, 255, 255), mid_pos=.42)
    d = ImageDraw.Draw(img)
    # 尾巴：底边约左 1/7 处起笔，右侧垂直收尖，与参考图一致
    tail = [(bx1 - .14 * bw, by1 - 14), (bx1 - .004 * bw, by1 + .093 * bh), (bx1 + .002 * bw, by1 - 60)]
    d.polygon([(sc(x), sc(y)) for x, y in tail], fill=(252, 254, 255, 255))
    d.rounded_rectangle(box(bx1 - .02 * bw, by1 - 18, bx1 + .002 * bw, by1 + 2), radius=sc(10), fill=(253, 254, 255, 255))


def render(mode):
    img = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    d = ImageDraw.Draw(img)
    if mode == 'pure':
        d.rectangle([0, 0, S, S], fill=(74, 138, 221, 255))
        draw_bubbles(img, 0, 0, D, D)
        return img.resize((OUT, OUT), Image.LANCZOS)

    bx, by, bw, bh = 70, 70, 830, 830
    sh = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    ImageDraw.Draw(sh).rounded_rectangle(box(bx + 8, by + 18, bx + bw + 8, by + bh + 18), radius=sc(100), fill=(0, 0, 0, 100))
    img.alpha_composite(sh.filter(ImageFilter.GaussianBlur(sc(16))))

    grad = Image.new('RGBA', (S, S), (0, 0, 0, 0))
    gd = ImageDraw.Draw(grad)
    for y in range(sc(by), sc(by + bh) + 1):
        t = (y - sc(by)) / sc(bh)
        c = (int(78 - 6 * t), int(143 - 9 * t), int(226 - 9 * t)) if mode == 'silver' else (int(38 - 16 * t), int(64 - 28 * t), int(108 - 46 * t))
        gd.line([(sc(bx), y), (sc(bx + bw), y)], fill=c + (255,))
    mask = Image.new('L', (S, S), 0)
    ImageDraw.Draw(mask).rounded_rectangle(box(bx, by, bx + bw, by + bh), radius=sc(100), fill=255)
    grad.putalpha(mask)
    img.alpha_composite(grad)

    draw_bubbles(img, bx, by, bw, bh)
    img.alpha_composite(make_shield(825, 805, 245, 285, 'silver' if mode == 'silver' else 'gold'))
    return img.resize((OUT, OUT), Image.LANCZOS)


if __name__ == '__main__':
    for mode, name in [('pure', 'mychat-icon-copy-pure.png'), ('silver', 'mychat-icon-copy-shield.png'), ('gold', 'mychat-icon-copy-shield-gold.png')]:
        render(mode).save(name)
        print('saved', name)