# Иконка ИК-пульта: тёмный квадрат, белый корпус пульта с кнопками,
# в углу — волны ИК-сигнала. Без надписей, как у KGB Voice.
import os
from PIL import Image, ImageDraw

OUT = r"D:\AI\remote\v2\res\mipmap-xxxhdpi"
os.makedirs(OUT, exist_ok=True)

BG     = (11, 11, 16, 255)
WHITE  = (242, 242, 245, 255)
ACCENT = (77, 163, 255, 255)   # синие волны — чтобы не путать с красной кнопкой у KGB Voice
SIZE   = 192

im = Image.new("RGBA", (SIZE, SIZE), (0, 0, 0, 0))
d = ImageDraw.Draw(im)

# подложка
d.rounded_rectangle([4, 4, SIZE - 5, SIZE - 5], radius=42, fill=BG)

# корпус пульта — вертикальный прямоугольник слева от центра
lw = int(SIZE * 0.045)
bx1, by1 = int(SIZE * 0.24), int(SIZE * 0.15)
bx2, by2 = int(SIZE * 0.60), int(SIZE * 0.86)
d.rounded_rectangle([bx1, by1, bx2, by2], radius=int(SIZE * 0.06), outline=WHITE, width=lw)

# красная кнопка питания сверху
cx = (bx1 + bx2) // 2
pr = int(SIZE * 0.036)
d.ellipse([cx - pr, by1 + int(SIZE * 0.10) - pr, cx + pr, by1 + int(SIZE * 0.10) + pr],
          fill=(200, 16, 46, 255))

# ряды кнопок
for i in range(3):
    y = by1 + int(SIZE * 0.28) + i * int(SIZE * 0.13)
    d.rounded_rectangle([bx1 + int(SIZE * 0.05), y, bx2 - int(SIZE * 0.05), y + int(SIZE * 0.06)],
                        radius=int(SIZE * 0.02), fill=WHITE)

# волны ИК-сигнала справа сверху — три дуги
wcx, wcy = bx2 + int(SIZE * 0.02), by1 + int(SIZE * 0.03)
for k, r in enumerate((int(SIZE * 0.10), int(SIZE * 0.18), int(SIZE * 0.26))):
    d.arc([wcx - r, wcy - r, wcx + r, wcy + r], start=-70, end=45,
          fill=ACCENT, width=max(6, int(SIZE * 0.035) - k))

path = os.path.join(OUT, "ic_launcher.png")
im.save(path, "PNG")
print("готово:", path, im.size)
