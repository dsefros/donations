# Red Cross design assets

Source: [Figma Donations, “Красный крест”](https://www.figma.com/design/MqmoyePmzkffN7KJskOlwC/Donations?node-id=200-85).

| Screen | Figma node | Source | Android image and design slot |
| --- | --- | --- | --- |
| Main, frame `462:283` | `462:285` | Figma original image | `red_cross_home_photo_v2.png`, 927 × 1697 source fills the scaled 723 × 1323.5 slot at (-3, 0) using `ContentScale.Crop` with top-right alignment, preserving its aspect ratio on every screen. The lower panel backdrop uses the same crop and alignment. |
| Main | `462:287` | Existing `home_glow.svg`, identical ellipse and blur geometry | `red_cross_home_glow.png`, 806 × 542 at (-202, 62). |
| Main | `462:290` | `logo_v2.svg`, rasterized with transparency | `red_cross_logo_v2.png`, 160 × 160 at (32, 64), moved down 32 reference pixels by request. |
| Main footer | `462:300`, `462:302`, `462:304` | `icon_base_v2.svg` plus `heart_v2.svg`, `family_v2.svg`, `shield_v2.svg`, rasterized with transparency and shadows | `red_cross_heart_v2.png`, `red_cross_family_v2.png`, `red_cross_shield_v2.png`: 104 × 104 at (53, 1117), (308, 1117), (552, 1117); visible circles are 96 × 96 at y = 1120. |
| Main quick panel | `447:1095`, `447:1094` in `344:267` | Figma component PNG exports | `red_cross_quick_settings.png`, `red_cross_quick_exit.png`, 96 × 96 at (32, 1152) and (592, 1152); panel 720 × 160 at (0, 1120), black at 50% opacity. |
| Settings, frame `463:1400` | `464:1462`, `464:1467`, `464:1479`, `465:1492` | Native dialog, fields, and gradient cards | Dialog 656 × 1152 at (32, 64); first card at (64, 235), cards 592 × 160, gap 16, gradient #E5453C → #8E2012, radius 30 and shadow. Fields are 56 high with 16-unit card insets. Save button is 592 × 112 at (64, 1088). Buttons retain the requested capsule shape. |
| Settings controls | `464:1449`, `465:1510`, `464:1487` | `settings_close_v2.svg`, `settings_add_v2.svg`, `settings_delete_v2.svg`, rasterized with transparency | `red_cross_settings_close_v2.png`: 56 × 56 at (616, 80); `red_cross_settings_add_v2.png`: 64 × 64 inside the add button; `red_cross_settings_delete_v2.png`: 80 × 82 source displayed at 26.667 × 27.333 inside each preset card's delete button. |
| Payment | `210:586` | `card-figma-original.png` supplied from Figma | `red_cross_card.png`, complete 632 × 636 image at (-123.66, -169.09), displayed at 631.442 × 635.71 without another flip or base rotation |
| Payment | `209:205` | Figma PNG export | `red_cross_cancel.png`, 64 × 64 at (624, 32) |
| Payment (QR + card), frame `462:729` | `462:1040` | Native gradient panel and live payment QR | 604 × 604 at (58, 487), radius 60, padding 24, #E5453C → #8E2012. The existing QR entrance and module pulse are preserved. |
| Payment QR center | `462:1045` | `qr_logo.svg`, rasterized with transparency | `red_cross_qr_logo.png`, 120 × 120 at (300, 729). QR encoding uses correction level H for the logo; the other design retains M. |
| Processing | `417:743` | `processing_*.svg` | `red_cross_processing_*.png`: glow 1096 × 1096 centered, white backing 406 × 406 centered, track 380 × 380 at (170, 450), arc 172.14 × 359.114 at (377.86, 452.28), logo 160 × 160 at (280, 560). Arc rotates around (360, 640). |
| Approved | `210:1208` | `success.svg` | `red_cross_success.png`, 260 × 201 centered in the 400 × 400 result frame |
| Declined | `210:1201` | `failure.svg` | `red_cross_failure.png`, 400 × 400 centered on screen |

The PNGs used by Android are in `app/src/main/res/drawable-nodpi`. SVG layers were rasterized without changing their geometry. `card-export.png`, `logo-export.png`, and `dots.png` are Figma exports retained for comparison; the carousel indicators are drawn dynamically for the enabled page count.

The main logo and footer icons must have transparent exteriors; Figma's PNG node exports flattened them onto white. Their replacement PNGs are rasterized from the original SVG layers. Footer glyph offsets inside each 104 × 104 image are (32, 33), (32, 31), and (31, 27), respectively. The white circular fills and drop shadows are retained.

Main layout uses the 720 × 1280 coordinate system of frame `462:283`: translucent panel at y = 561 (719 high, top radius 60), carousel at y = 577 (343 high), indicators at y = 936, donate button at y = 976 (112 high, capsule shape), footer at y = 1104 (176 high). Footer labels follow their 104 × 104 icon images with a 4-unit gap, scaled with icon width. Cards use the #E5453C → #8E2012 vertical gradient and radius 60. Only the custom-amount card has a white 592 × 100 input field at (32, 179); preset amounts are white text directly on the gradient. Card, custom field, button, panel, and indicators retain shadows. Backdrop blur uses Compose's platform effect, available on Android 12 and later.
