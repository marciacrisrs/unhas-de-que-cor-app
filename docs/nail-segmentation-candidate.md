# Nail segmentation candidate — YOLOv8

## Decision

The current MobileNetV2/DeepLab-style TFLite model remains the production baseline.
A nail-specific YOLOv8 segmentation checkpoint is the first research candidate,
but it is **not wired into Android** yet.

Candidate: `mnemic/nails_seg_yolov8`

- Model: `nails_seg_s_yolov8_v1.pt`
- License declared by the model card: CC-BY-4.0
- SHA-256: `99b7d1c6ceb4bde32d80fe7ae8c8eb809c27d99b55cf9db54b6692afe68f4070`
- Source: https://huggingface.co/mnemic/nails_seg_yolov8

The checkpoint is a YOLOv8 instance-segmentation model, not a drop-in replacement
for the current semantic TFLite decoder. Its mask output therefore needs a
separate decoder/adapter and an explicit mobile export benchmark.

## Why this candidate

The current production model already produces useful nail coverage, but the live
screenshots show a recurring boundary-shape error across fingers. A nail-specific
instance segmentation model is a materially different source of evidence and is
therefore a better experiment than adding another contour heuristic.

A public project also demonstrates the YOLOv8-segmentation → TFLite deployment
path for nail segmentation, but that repository does not declare a license, so
its model is **not** adopted as an application dependency.

## Benchmark protocol

For every candidate, compare against the current baseline using the same fixtures:

1. IoU — region overlap.
2. Precision — resistance to skin spill.
3. Recall — preserved nail plate.
4. Symmetric boundary error in pixels.
5. False-positive ratio.
6. Per-finger results, especially thumb.
7. Inference latency on the target device.

Acceptance gate:

- IoU >= 0.85
- mean boundary error <= 3 px
- false-positive ratio <= 2%
- no regression on thumb
- no material latency regression without a compensating accuracy gain

The Android pipeline must not switch models solely because the new mask looks
smoother. The candidate must beat the baseline on the benchmark fixtures.

## First comparison (2026-12-19, master at 1.0.25)

Offline only: the `.pt` ran in a sandbox with `ultralytics` 8.4 (conf 0.25,
masks at full resolution, union of all instances). Nothing changed in the app.
The SHA-256 above matched the download.

Stress set (53 photos with ground truth × 7 conditions = 371 images). "Out" is
the share of painted pixels outside the nail. The app column is the full
production pipeline (hand landmarks, guards, concavity fill); YOLOv8 is the raw
model with no hand gate.

| Condition | App IoU | App out | YOLOv8 IoU | YOLOv8 out |
|---|---|---|---|---|
| normal | 0.60 | 14.8% | 0.89 | 8.8% |
| dark | 0.55 | 24.6% | 0.90 | 8.1% |
| overexposed | 0.44 | 21.7% | 0.67 | 13.5% |
| warm | 0.56 | 15.2% | 0.90 | 7.7% |
| small | 0.57 | 19.8% | 0.89 | 9.5% |
| rotated | 0.58 | 17.6% | 0.90 | 8.2% |
| JPEG | 0.51 | 26.7% | 0.87 | 10.3% |
| **total** | **0.54** | **20.1%** | **0.86** | **9.4%** |

Caveat: 52 of the 53 stress photos come from the public
`vpapenko/nails-segmentation-dataset`. The candidate was trained on a Roboflow
nail dataset; we could not check whether the two overlap, so these numbers may
be optimistic for YOLOv8.

App samples with masks (`assets/hand_nail_masks`, not part of any public set):

| Sample | App IoU / out | YOLOv8 IoU / out |
|---|---|---|
| clara | 0.85 / 3.5% | 0.92 / 1.6% |
| média | 0.88 / 1.7% | 0.91 / 4.7% |
| morena clara | 0.92 / 0.6% | 0.92 / 5.2% |
| retinta | 0.89 / 1.6% | 0.92 / 8.0% |

On these, YOLOv8 covers more of the nail but spills more onto skin, and the spill
grows with darker skin. Without a hand gate it also found "nails" in 4 of 23
images with no hands.

Not yet measured: boundary error in pixels, per-finger and thumb results, and
on-device latency (the checkpoint is 23.9 MB, larger than the current model).

### License

- Weights: CC-BY-4.0 per the model card (commercial use allowed with credit).
- The `ultralytics` package is AGPL-3.0. Ultralytics also says that models
  trained with it fall under AGPL-3.0 unless an Enterprise license is bought;
  this was not re-checked on their site on 2026-12-19 (the site was not
  reachable). Shipping this model in a closed-source app needs that question
  settled first.

### Next step

Run YOLOv8 inside the production pipeline (hand gate + guards) on the same set,
measure per-finger results and latency on a phone, and settle the license before
any Android work.
