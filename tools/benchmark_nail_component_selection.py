#!/usr/bin/env python3
"""Offline benchmark of how each finger picks its nail from the TFLite field.

Ports NailPlateCalibration/NailRoiEstimator geometry and the TfliteNailPlateSegmenter
crop/threshold logic to Python so selection strategies can be compared on the
app's own sample photos and the one ground-truth mask (clara_vermelho).
It reports, per photo, how many fingers got a mask, how many finger pairs share
the same plate (double paint) and, where a mask exists, the IoU against it.
Overlays are written to OUT_DIR for visual review (green = mask, magenta = truth,
yellow = ROI, cyan = calibrated plate prior).

Usage (outside the Android build):
    pip install ai-edge-litert mediapipe pillow numpy opencv-python-headless
    python tools/benchmark_nail_component_selection.py \
        app/src/main/assets app/src/main/assets/nail_segmentation_mobilenet_v2.tflite OUT_DIR [DUMP_DIR]

DUMP_DIR (optional) receives each finger's probability crop plus the prototype's
choice, used to check the Kotlin NailComponentSelector against this prototype.
"""
import math
import os
import sys
import json
import numpy as np
from PIL import Image, ImageDraw
import mediapipe as mp
from mediapipe.tasks import python as mpt
from mediapipe.tasks.python import vision
from ai_edge_litert.interpreter import Interpreter

DUMP = [] if len(sys.argv) > 4 else None
ASSETS = sys.argv[1]
MODEL = sys.argv[2]
OUT = sys.argv[3]

FINGERS = {  # name: (mcp, pip, dip, tip), width scale, length scale
    "THUMB": ((2, 3, 3, 4), 0.88, 0.75),  # same indices as Finger.THUMB (MCP, IP, IP, TIP)
    "INDEX": ((5, 6, 7, 8), 0.88, 0.94),
    "MIDDLE": ((9, 10, 11, 12), 0.75, 0.96),
    "RING": ((13, 14, 15, 16), 0.88, 0.94),
    "PINKY": ((17, 18, 19, 20), 0.86, 0.90),
}


# Segmentation search prior (NailPlateCalibration.segmentationPlate): for open fingers and the
# thumb the plate reaches past the TIP landmark and is longer, and the thumb axis starts at the
# IP joint, so long nails are inside the prior that the model crop, the component choice and
# the boundary refiner use. The live overlay keeps the anatomical plate.
# NAIL_PRIOR=anatomical reproduces the numbers from before this prior.
SEARCH = os.environ.get("NAIL_PRIOR", "search") != "anatomical"
SEARCH_TIP_SHIFT = 0.40
SEARCH_LENGTH_SCALE = 1.20
SEARCH_WIDTH_SCALE = 0.90


def plate(finger, tip, dip, pip, mcp, search=None):
    search = SEARCH if search is None else search
    _, ws, ls = FINGERS[finger]
    anatomical = plate(finger, tip, dip, pip, mcp, search=False) if search else None
    if search and finger == "THUMB":
        mcp = dip  # thumb axis from the IP joint instead of the MCP
    d = lambda a, b: math.hypot(a[0] - b[0], a[1] - b[1])
    tip_dip, tip_pip = d(tip, dip), d(tip, pip)
    thumb = finger == "THUMB"
    facing = (not thumb) and tip_dip < max(16 * 0.5, tip_pip * 0.35)
    if thumb:
        start = mcp; raw = d(tip, mcp)
    elif facing:
        start = pip; raw = tip_pip
    else:
        start = (dip[0] + (dip[0] - pip[0]) * 0.22, dip[1] + (dip[1] - pip[1]) * 0.22)
        raw = d(tip, start)
    raw_len = raw * (0.96 if facing else ls)
    length = min(max(raw_len, 14), 160)
    width = min(max(tip_pip * 0.78 if facing else length * ws, 10), 110)
    dx, dy = tip[0] - start[0], tip[1] - start[1]
    n = max(math.hypot(dx, dy), 1)
    ux, uy = dx / n, dy / n
    px, py = -uy, ux
    end = tip
    if search and not facing:
        shift = raw * SEARCH_TIP_SHIFT
        end = (tip[0] + ux * shift, tip[1] + uy * shift)
        length *= SEARCH_LENGTH_SCALE
        width *= SEARCH_LENGTH_SCALE * SEARCH_WIDTH_SCALE
    plen = length * 0.98
    cut = (end[0] - ux * plen, end[1] - uy * plen)
    midt = 0.5 + 0.16 * 0.5
    mid = (cut[0] + (end[0] - cut[0]) * midt, cut[1] + (end[1] - cut[1]) * midt)
    hw = width / 2
    short = length / max(width, 1) < 1.28
    mf = 0.94 if short else 0.96
    off = lambda p, dist: (p[0] + px * dist, p[1] + py * dist)
    poly = [off(end, hw * 0.88), off(mid, hw * mf), off(cut, hw * 0.9),
            off(cut, -hw * 0.9), off(mid, -hw * mf), off(end, -hw * 0.88)]
    usable = math.hypot(tip[0] - start[0], tip[1] - start[1]) >= (14 if thumb else (12 if facing else 10)) and raw_len >= 14 * 0.85
    if anatomical is not None:
        usable = anatomical["usable"]  # which fingers are usable does not change
    return dict(poly=poly, length=length, width=width, start=start, tip=tip, usable=usable)


def roi(pl, w, h):
    pad = max(pl["width"], pl["length"]) * 0.22 + 2
    xs = [p[0] for p in pl["poly"]]; ys = [p[1] for p in pl["poly"]]
    return (int(min(max(min(xs) - pad, 0), w - 1)), int(min(max(min(ys) - pad, 0), h - 1)),
            int(min(max(max(xs) + pad, 1), w)), int(min(max(max(ys) + pad, 1), h)))


class Model:
    def __init__(self, path):
        self.i = Interpreter(model_path=path)
        self.i.allocate_tensors()
        self.inp = self.i.get_input_details()[0]
        self.out = self.i.get_output_details()[0]
        self.size = self.inp["shape"][1]

    def run(self, rgb_uint8, norm="unit"):
        x = rgb_uint8.astype(np.float32)
        x = x / 255.0 if norm == "unit" else x / 127.5 - 1.0
        self.i.set_tensor(self.inp["index"], x[None])
        self.i.invoke()
        p = self.i.get_tensor(self.out["index"])[0, :, :, 0]
        if p.min() < 0 or p.max() > 1:
            p = 1 / (1 + np.exp(-p))
        return p


def resize_prob(p, w, h):
    return np.array(Image.fromarray(p.astype(np.float32), mode="F").resize((w, h), Image.BILINEAR))


def seed_component(prob, seed, thresholds=(0.5, 0.375, 0.25), min_px=12):
    import cv2
    sx = int(round(min(max(seed[0], 0), prob.shape[1] - 1)))
    sy = int(round(min(max(seed[1], 0), prob.shape[0] - 1)))
    for t in thresholds:
        b = (prob >= t).astype(np.uint8)
        n, lab = cv2.connectedComponents(b, connectivity=4)
        if n <= 1:
            continue
        sl = lab[sy, sx]
        if sl == 0:
            sizes = np.bincount(lab.ravel())[1:]
            sl = int(np.argmax(sizes)) + 1
        comp = lab == sl
        if comp.sum() >= min_px:
            return comp
    return None


def poly_mask(poly, W, H):
    im = Image.new("L", (W, H), 0)
    ImageDraw.Draw(im).polygon(poly, fill=1)
    return np.array(im, bool)


def prior_component(prob, origin, pl, thresholds=(0.5, 0.375, 0.25), min_px=12):
    """Proposal: pick the component that matches the plate prior (overlap + distance to the
    distal half of the plate), never 'largest anywhere'. Returns None when nothing matches."""
    import cv2
    left, top = origin
    h, w = prob.shape
    prior = poly_mask([(x - left, y - top) for x, y in pl["poly"]], w, h)
    tipx, tipy = pl["tip"][0] - left, pl["tip"][1] - top
    reach = max(pl["length"], pl["width"]) * 0.9
    for t in thresholds:
        n, lab, stats, cents = cv2.connectedComponentsWithStats((prob >= t).astype(np.uint8), connectivity=4)
        best, best_score = None, 0.0
        for c in range(1, n):
            area = stats[c, cv2.CC_STAT_AREA]
            if area < min_px:
                continue
            comp = lab == c
            overlap = (comp & prior).sum() / max(prior.sum(), 1)
            # nearest component pixel to the fingertip landmark
            ys, xs = np.nonzero(comp)
            dist = np.min(np.hypot(xs - tipx, ys - tipy))
            if dist > reach and overlap < 0.05:
                continue
            score = overlap + max(0.0, 1 - dist / reach)
            if score > best_score:
                best, best_score = comp, score
        if best is not None:
            return best
    return None


def crop_strategy(model, img, rect, seed, factor=1.75, square=False, norm="unit", pl=None):
    """Current app behaviour: ROI expanded by `factor`, stretched to model size."""
    H, W = img.shape[:2]
    l, t, r, b = rect
    bw, bh = r - l, b - t
    cw, ch = max(bw, round(bw * factor)), max(bh, round(bh * factor))
    if square:
        cw = ch = max(cw, ch)
    cw, ch = min(cw, W), min(ch, H)
    cx, cy = (l + r) // 2, (t + b) // 2
    left = min(max(cx - cw // 2, 0), max(0, W - cw)); top = min(max(cy - ch // 2, 0), max(0, H - ch))
    crop = img[top:top + ch, left:left + cw]
    s = model.size
    inp = np.array(Image.fromarray(crop).resize((s, s), Image.BILINEAR))
    p = resize_prob(model.run(inp, norm), crop.shape[1], crop.shape[0])
    full = np.zeros((H, W), np.float32)
    full[top:top + crop.shape[0], left:left + crop.shape[1]] = p
    if pl is not None and DUMP is not None:
        DUMP.append((p, left, top, pl))
    comp = prior_component(p, (left, top), pl) if pl is not None else seed_component(p, (seed[0] - left, seed[1] - top))
    mask = np.zeros((H, W), bool)
    if comp is not None:
        mask[top:top + crop.shape[0], left:left + crop.shape[1]] = comp
    return mask, full


def letterbox_prob(model, img, box, norm="unit"):
    """Run the model once on `box` (l,t,r,b) letterboxed to a square; return full-image prob."""
    H, W = img.shape[:2]
    l, t, r, b = box
    crop = img[t:b, l:r]
    side = max(crop.shape[0], crop.shape[1])
    canvas = np.zeros((side, side, 3), np.uint8)
    oy, ox = (side - crop.shape[0]) // 2, (side - crop.shape[1]) // 2
    canvas[oy:oy + crop.shape[0], ox:ox + crop.shape[1]] = crop
    s = model.size
    p = model.run(np.array(Image.fromarray(canvas).resize((s, s), Image.BILINEAR)), norm)
    p = resize_prob(p, side, side)[oy:oy + crop.shape[0], ox:ox + crop.shape[1]]
    full = np.zeros((H, W), np.float32)
    full[t:b, l:r] = p
    return full


def hand_box(pts, W, H, pad=0.12):
    xs = [p[0] for p in pts]; ys = [p[1] for p in pts]
    w, h = max(xs) - min(xs), max(ys) - min(ys)
    m = max(w, h) * pad
    return (int(max(min(xs) - m, 0)), int(max(min(ys) - m, 0)), int(min(max(xs) + m, W)), int(min(max(ys) + m, H)))


def from_full(full, rect, seed, factor=1.75):
    H, W = full.shape
    l, t, r, b = rect
    bw, bh = r - l, b - t
    cw, ch = round(bw * factor), round(bh * factor)
    cx, cy = (l + r) // 2, (t + b) // 2
    left = max(cx - cw // 2, 0); top = max(cy - ch // 2, 0)
    right = min(left + cw, W); bottom = min(top + ch, H)
    sub = full[top:bottom, left:right]
    comp = seed_component(sub, (seed[0] - left, seed[1] - top))
    mask = np.zeros((H, W), bool)
    if comp is not None:
        mask[top:bottom, left:right] = comp
    return mask


def iou(a, b):
    u = (a | b).sum()
    return float((a & b).sum() / u) if u else float("nan")


def detect_variants(base, img):
    H, W = img.shape[:2]
    def run(a):
        r = base.detect(mp.Image(image_format=mp.ImageFormat.SRGB, data=np.ascontiguousarray(a)))
        return r.hand_landmarks[0] if r.hand_landmarks else None
    gam = (255 * (img / 255.0) ** 0.6).astype(np.uint8)
    for name, a, remap in [
        ("orig", img, lambda x, y: (x * W, y * H)),
        ("gamma", gam, lambda x, y: (x * W, y * H)),
        ("mirror", img[:, ::-1], lambda x, y: ((1 - x) * W, y * H)),
        ("mirror_gamma", gam[:, ::-1], lambda x, y: ((1 - x) * W, y * H)),
        ("rot90", np.rot90(img, 1), lambda x, y: ((1 - y) * W, x * H)),
        ("rot270", np.rot90(img, 3), lambda x, y: (y * W, (1 - x) * H)),
    ]:
        lm = run(a)
        if lm:
            return [remap(p.x, p.y) for p in lm], name
    return None, None


def dedupe(fm, rects):
    """When two fingers claim the same pixels, keep the claim whose fingertip is closest."""
    out = {f: m.copy() for f, m in fm.items()}
    names = list(out)
    for i in range(len(names)):
        for j in range(i + 1, len(names)):
            a, b = out[names[i]], out[names[j]]
            inter = (a & b).sum()
            if inter == 0 or inter < 0.3 * max(min(a.sum(), b.sum()), 1):
                continue
            ys, xs = np.nonzero(a & b)
            cx, cy = xs.mean(), ys.mean()
            da = math.hypot(cx - rects[names[i]][1]["tip"][0], cy - rects[names[i]][1]["tip"][1])
            db = math.hypot(cx - rects[names[j]][1]["tip"][0], cy - rects[names[j]][1]["tip"][1])
            loser = names[j] if da <= db else names[i]
            out[loser] = np.zeros_like(a)
    return out


def main():
    import os
    os.makedirs(OUT, exist_ok=True)
    base = vision.HandLandmarker.create_from_options(vision.HandLandmarkerOptions(
        base_options=mpt.BaseOptions(model_asset_path=f"{ASSETS}/hand_landmarker.task"), num_hands=1,
        min_hand_detection_confidence=0.3, min_hand_presence_confidence=0.3))
    model = Model(MODEL)
    samples = ["clara_vermelho", "media_rosa", "morena_clara_coral", "morena_nude", "retinta_polegar", "retinta_vinho"]
    report = {}
    for sid in samples:
        img = np.array(Image.open(f"{ASSETS}/hand_samples/hand_sample_{sid}.webp").convert("RGB"))
        H, W = img.shape[:2]
        pts, variant = detect_variants(base, img)
        if pts is None:
            report[sid] = "no hand"; continue
        gt = None
        try:
            gt = np.array(Image.open(f"{ASSETS}/hand_nail_masks/{sid}.png").convert("L")) > 127
        except FileNotFoundError:
            pass
        hb = hand_box(pts, W, H)
        strategies = {
            "atual_crop_esticado": lambda rect, seed: crop_strategy(model, img, rect, seed)[0],
            "crop_quadrado": lambda rect, seed: crop_strategy(model, img, rect, seed, square=True)[0],
            "crop_esticado_norm_-1_1": lambda rect, seed: crop_strategy(model, img, rect, seed, norm="sym")[0],
        }
        full_hand = letterbox_prob(model, img, hb)
        full_img = letterbox_prob(model, img, (0, 0, W, H))
        strategies["proposta_componente_por_prior"] = None
        strategies["mao_inteira_letterbox"] = lambda rect, seed: from_full(full_hand, rect, seed)
        strategies["imagem_inteira_letterbox"] = lambda rect, seed: from_full(full_img, rect, seed)
        rows = {}
        masks = {k: np.zeros((H, W), bool) for k in strategies}
        rects = {}
        per_finger = {}
        for f, (idx, _, _) in FINGERS.items():
            mcp, pip, dip, tip = (pts[i] for i in idx)
            pl = plate(f, tip, dip, pip, mcp)
            if not pl["usable"]:
                rows[f] = "geometry_unusable"; continue
            rect = roi(pl, W, H)
            rects[f] = (rect, pl)
            seed = ((pl["start"][0] + tip[0]) / 2, (pl["start"][1] + tip[1]) / 2)
            fr = {}
            gt_f = None
            if gt is not None:
                l, t, r, b = rect
                cw, ch = (r - l) * 0.75, (b - t) * 0.75
                win = np.zeros_like(gt)
                win[int(max(t - ch, 0)):int(b + ch), int(max(l - cw, 0)):int(r + cw)] = True
                gt_f = gt & win
            for name, fn in strategies.items():
                m = crop_strategy(model, img, rect, seed, pl=pl)[0] if fn is None else fn(rect, seed)
                per_finger.setdefault(name, {})[f] = m
                masks[name] |= m
                area = int(m.sum())
                fr[name] = {"area": area, "ratio_vs_prior": round(area / max(pl["length"] * pl["width"] * 0.8, 1), 2)}
                if gt_f is not None:
                    fr[name]["iou"] = round(iou(m, gt_f), 3)
            rows[f] = fr
        dedup = dedupe(per_finger["proposta_componente_por_prior"], rects)
        per_finger["proposta+dedup"] = dedup
        masks["proposta+dedup"] = np.zeros((H, W), bool)
        for m in dedup.values():
            masks["proposta+dedup"] |= m
        rows["_resumo"] = {}
        for name, fm in per_finger.items():
            names = list(fm)
            dup = sum(1 for i in range(len(names)) for j in range(i + 1, len(names))
                      if (fm[names[i]] & fm[names[j]]).sum() > 0.3 * max(min(fm[names[i]].sum(), fm[names[j]].sum()), 1))
            rows["_resumo"][name] = {"dedos_pintados": sum(1 for m in fm.values() if m.sum() > 0), "pares_duplicados": dup}
        if gt is not None:
            rows["_imagem"] = {k: round(iou(v, gt), 3) for k, v in masks.items()}
        report[sid] = rows
        for name, m in masks.items():
            vis = img.copy()
            vis[m] = (0.45 * vis[m] + 0.55 * np.array([0, 255, 0])).astype(np.uint8)
            if gt is not None:
                edge = gt ^ np.roll(gt, 1, 0) | gt ^ np.roll(gt, 1, 1)
                vis[edge] = (255, 0, 255)
            im = Image.fromarray(vis)
            d = ImageDraw.Draw(im)
            for f, (rect, pl) in rects.items():
                d.rectangle(rect, outline=(255, 255, 0))
                d.polygon(pl["poly"], outline=(0, 255, 255))
            im.crop(hb).save(f"{OUT}/{sid}__{name}.png")
    print(json.dumps(report, indent=1, ensure_ascii=False))
    if DUMP is not None:
        import os
        os.makedirs(sys.argv[4], exist_ok=True)
        with open(f"{sys.argv[4]}/index.txt", "w") as idx:
            for n, (p, left, top, pl) in enumerate(DUMP):
                a = np.clip(np.round(p * 255), 0, 255).astype(np.uint8)
                a.tofile(f"{sys.argv[4]}/{n}.bin")
                comp = prior_component(p, (left, top), pl)
                poly = " ".join(f"{x:.3f},{y:.3f}" for x, y in pl["poly"])
                idx.write(f"{n} {a.shape[1]} {a.shape[0]} {left} {top} {pl['tip'][0]:.3f} {pl['tip'][1]:.3f} {pl['length']:.3f} {pl['width']:.3f} {0 if comp is None else int(comp.sum())} {poly}\n")


main()
