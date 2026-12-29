// بند ٣٠: بيولّد فيكستشر هندسة مشغّل اللقطات بتشغيل ملف RN نفسه بـnode.
import { writeFileSync } from "node:fs";
const m = await import("/workspace/rn/components/clip-geometry.ts");

const boxes = [];
for (const [w, h] of [[400, 900], [400, 2000], [1080, 2400], [720, 1280], [390, 844], [320, 640], [1080, 1920], [1440, 3200]]) {
  for (const portrait of [true, false]) {
    boxes.push({ w, h, portrait, ...m.reelBox(w, h, portrait) });
  }
}
const swipes = [];
for (const dy of [-400, -200, -126, -60, -20, 0, 20, 60, 126, 150, 200, 400]) {
  for (const vy of [-1.2, -0.8, -0.55, -0.3, 0, 0.3, 0.55, 0.8, 1.2]) {
    for (const h of [700, 400, 2400]) {
      swipes.push({ dy, vy, h, decision: m.swipeDecision(dy, vy, h) });
    }
  }
}
const releases = [];
for (const h of [700, 400, 2400]) {
  for (const dy of [-700, -600, -300, -60, 0, 60, 300, 600]) {
    for (const vy of [-2, -0.9, -0.6, 0, 0.6, 2]) {
      releases.push({ h, dy, vy, ms: m.releaseDuration(h, dy, vy) });
    }
  }
}
const out = { maxHeightRatio: m.REEL_MAX_HEIGHT_RATIO, boxes, swipes, releases };
const dest = "/workspace/w15/app/src/androidTest/assets/clip_geometry_rn.json";
writeFileSync(dest, JSON.stringify(out), "utf8");
console.log("wrote", dest, "boxes=", boxes.length, "swipes=", swipes.length, "releases=", releases.length);
