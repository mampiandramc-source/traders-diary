from pathlib import Path
from PIL import Image

source = Path("assets/icon-only.png")
target = Path("app/src/main/res/drawable-nodpi/traders_diary_logo.png")
target.parent.mkdir(parents=True, exist_ok=True)

with Image.open(source) as original:
    original.load()
    resized = original.convert("RGBA")
    resized.thumbnail((1024, 1024), Image.Resampling.LANCZOS)
    if resized.size != (1024, 1024):
        canvas = Image.new("RGBA", (1024, 1024), (0, 0, 0, 0))
        x = (1024 - resized.width) // 2
        y = (1024 - resized.height) // 2
        canvas.alpha_composite(resized, (x, y))
        resized = canvas
    resized.save(target, format="PNG", optimize=True)

print(f"Logo optimisé : {target} ({resized.width}x{resized.height})")
