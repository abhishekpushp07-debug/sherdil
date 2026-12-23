# Sherdil · Batch 02 delivery

All **200 renders** are inside [21 ZIP parts](Handoffs/). Each image is a 1280 × 720 RGB PNG. The 47 [review sheets](Sheets/) include comparisons and lane overviews.

[View the four pilots](Sheets/Pilot.jpg) · [Compare with the originals](Sheets/Pilot-comparison.jpg) · [Find a shot by ID](Review/Inventory.csv) · [Read every review](Review/Sherdil-review-b02full.csv)

| Lane | Range | Overview | Full notes |
|---|---|---|---|
| Player and equipment | A051–A100 | [50 renders](Sheets/A-50.jpg) | [Notes](return/A/notes.csv) |
| Sentry drills | B051–B100 | [50 renders](Sheets/B-50.jpg) | [Notes](return/B/notes.csv) |
| Kashmir valley | C051–C100 | [50 renders](Sheets/C-50.jpg) | [Notes](return/C/notes.csv) |
| Buildings and cover | D051–D100 | [50 renders](Sheets/D-50.jpg) | [Notes](return/D/notes.csv) |

## Download the images

The pilot package contains A054, B071, C086 and D052. The ten numbered groups omit these four IDs. Download both parts of each group plus the pilot package for the complete set. Each part is under 23.5 MB.

| Group | ZIP file | Images | Size |
|---|---|---:|---:|
| Pilot | [Sherdil-return-b02pilot-part-001-of-001.zip](Handoffs/Sherdil-return-b02pilot-part-001-of-001.zip) | 4 | 5.69 MB |
| 01 | [Sherdil-return-b02g01-part-001-of-002.zip](Handoffs/Sherdil-return-b02g01-part-001-of-002.zip) | 14 | 22.52 MB |
| 01 | [Sherdil-return-b02g01-part-002-of-002.zip](Handoffs/Sherdil-return-b02g01-part-002-of-002.zip) | 4 | 5.62 MB |
| 02 | [Sherdil-return-b02g02-part-001-of-002.zip](Handoffs/Sherdil-return-b02g02-part-001-of-002.zip) | 14 | 22.83 MB |
| 02 | [Sherdil-return-b02g02-part-002-of-002.zip](Handoffs/Sherdil-return-b02g02-part-002-of-002.zip) | 6 | 9.94 MB |
| 03 | [Sherdil-return-b02g03-part-001-of-002.zip](Handoffs/Sherdil-return-b02g03-part-001-of-002.zip) | 14 | 21.94 MB |
| 03 | [Sherdil-return-b02g03-part-002-of-002.zip](Handoffs/Sherdil-return-b02g03-part-002-of-002.zip) | 6 | 8.49 MB |
| 04 | [Sherdil-return-b02g04-part-001-of-002.zip](Handoffs/Sherdil-return-b02g04-part-001-of-002.zip) | 14 | 21.80 MB |
| 04 | [Sherdil-return-b02g04-part-002-of-002.zip](Handoffs/Sherdil-return-b02g04-part-002-of-002.zip) | 6 | 9.62 MB |
| 05 | [Sherdil-return-b02g05-part-001-of-002.zip](Handoffs/Sherdil-return-b02g05-part-001-of-002.zip) | 15 | 22.47 MB |
| 05 | [Sherdil-return-b02g05-part-002-of-002.zip](Handoffs/Sherdil-return-b02g05-part-002-of-002.zip) | 4 | 5.70 MB |
| 06 | [Sherdil-return-b02g06-part-001-of-002.zip](Handoffs/Sherdil-return-b02g06-part-001-of-002.zip) | 15 | 21.90 MB |
| 06 | [Sherdil-return-b02g06-part-002-of-002.zip](Handoffs/Sherdil-return-b02g06-part-002-of-002.zip) | 5 | 8.46 MB |
| 07 | [Sherdil-return-b02g07-part-001-of-002.zip](Handoffs/Sherdil-return-b02g07-part-001-of-002.zip) | 14 | 22.28 MB |
| 07 | [Sherdil-return-b02g07-part-002-of-002.zip](Handoffs/Sherdil-return-b02g07-part-002-of-002.zip) | 6 | 10.30 MB |
| 08 | [Sherdil-return-b02g08-part-001-of-002.zip](Handoffs/Sherdil-return-b02g08-part-001-of-002.zip) | 15 | 23.00 MB |
| 08 | [Sherdil-return-b02g08-part-002-of-002.zip](Handoffs/Sherdil-return-b02g08-part-002-of-002.zip) | 4 | 6.72 MB |
| 09 | [Sherdil-return-b02g09-part-001-of-002.zip](Handoffs/Sherdil-return-b02g09-part-001-of-002.zip) | 17 | 22.69 MB |
| 09 | [Sherdil-return-b02g09-part-002-of-002.zip](Handoffs/Sherdil-return-b02g09-part-002-of-002.zip) | 3 | 4.23 MB |
| 10 | [Sherdil-return-b02g10-part-001-of-002.zip](Handoffs/Sherdil-return-b02g10-part-001-of-002.zip) | 14 | 22.88 MB |
| 10 | [Sherdil-return-b02g10-part-002-of-002.zip](Handoffs/Sherdil-return-b02g10-part-002-of-002.zip) | 6 | 8.97 MB |

## Restore and check

Extract only the PNGs into the same folder. The partial notes and review files use repeated filenames inside the ZIPs. Keep the four complete notes tables in this folder. On Linux, run these commands from batch-02 after downloading the directory.

```sh
sha256sum -c SHA256SUMS.txt
for part in Handoffs/*.zip
do
  unzip -n "$part" "return/*/*.png"
done
```

[Transfer manifest](Review/Transfers.csv) lists the IDs, byte count and SHA-256 of every part. [Reproduction checks](Review/Reproduction.csv) compare every PNG with a clean rebuild. The [geometry audit](Review/Geometry-Batch-02.md) records the camera and pose checks. The original checker marks candidates for visual review. Its correlation values measure image similarity.
