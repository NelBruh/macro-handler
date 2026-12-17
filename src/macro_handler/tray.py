import webbrowser

import pystray
from PIL import Image, ImageDraw


def make_icon() -> Image.Image:
    size = 64
    image = Image.new("RGB", (size, size), "#4F46E5")
    draw = ImageDraw.Draw(image)
    puntos = [(18, 46), (18, 18), (32, 34), (46, 18), (46, 46)]
    draw.line(puntos, fill="white", width=7, joint="curve")
    return image


def run_tray(host: str, port: int, on_quit) -> None:
    def open_docs(icon, item):
        webbrowser.open(f"http://{host}:{port}/docs")

    def quit_app(icon, item):
        on_quit()
        icon.stop()

    menu = pystray.Menu(
        pystray.MenuItem(f"Escuchando en {host}:{port}", None, enabled=False),
        pystray.MenuItem("Abrir documentación", open_docs),
        pystray.MenuItem("Salir", quit_app),
    )
    pystray.Icon("macro-handler", make_icon(), "macro-handler", menu).run()
