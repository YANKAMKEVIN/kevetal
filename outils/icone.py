#!/usr/bin/env python3
"""Icône, écran de démarrage et visuels de Paniers du marché, dessinés en SVG puis rendus par Chromium.

    python3 outils/icone.py     # régénère les icônes Android et iOS (déterministe)

L'icône est le visage de Tantie Afi, la marchande pangoline mascotte (le même dessin que dans le jeu, voir
ui/components/Mascot.kt) : pas de texte, lisible à 48 px. `--saison` ajoute la variante de fin d'année.
"""
import json
import pathlib
import subprocess
import sys
import tempfile

from PIL import Image

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "androidApp/src/main/res"
IOS = ROOT / "iosApp/iosApp/Assets.xcassets"
VITRINE = ROOT / "vitrine"

INK = "#3E2414"
SCALE = "#B8773F"
SCALE_DARK = "#7A4524"
SKIN = "#EBC9A4"
NOSE = "#5A3020"
GOLD = "#F4B53A"
INDIGO = "#2E4A9E"
INDIGO_DEEP = "#1E3170"
BG_LIGHT = "#F8CF6A"
BG = "#D9822B"
ACTION = BG


def afi(saison: bool = False) -> str:
    """Le visage de Tantie Afi, la marchande pangoline (mêmes cotes que la tête de Mascot.kt, humeur joyeuse),
    agrandi pour remplir le repère de 100 x 100."""
    scarf, deep, dots = (INDIGO, INDIGO_DEEP, GOLD) if not saison else ("#AE1D24", "#7A1018", "#FFF3C4")
    scales = "".join(
        f'<path d="M{x} {y}a4.5 3.5 0 0 1 9 0" stroke="{SCALE_DARK}" stroke-width="1.2" fill="none"/>'
        for y, xs in ((22, (31, 40, 51, 60)), (27, (29, 63)))
        for x in xs
    )
    dots_svg = "".join(
        f'<circle cx="{x}" cy="{y}" r="1.3" fill="{dots}"/>'
        for x, y in ((34, 17), (42, 13), (50, 15), (58, 13), (66, 17), (39, 21), (61, 21))
    )
    knot = f'<circle cx="50" cy="9" r="4" fill="{deep}"/>'
    if saison:
        knot += f'<path d="M50 3.5l1.3 2.8 3 .3-2.3 2 .7 3-2.7-1.6-2.7 1.6.7-3-2.3-2 3-.3z" fill="{GOLD}"/>'
    head = (
        f'<ellipse cx="50" cy="32" rx="22" ry="18" fill="{SCALE_DARK}"/>'
        f'<ellipse cx="50" cy="32" rx="20" ry="16" fill="{SCALE}"/>'
        + scales
        + f'<path d="M33 30Q50 24 67 30C67 44 57 52 50 57C43 52 33 44 33 30Z" fill="{SKIN}"/>'
        f'<ellipse cx="50" cy="55.5" rx="3" ry="2" fill="{NOSE}"/>'
        '<ellipse cx="37.5" cy="43" rx="3.5" ry="2" fill="#E8705A" opacity=".33"/>'
        '<ellipse cx="62.5" cy="43" rx="3.5" ry="2" fill="#E8705A" opacity=".33"/>'
        + "".join(
            f'<circle cx="{x}" cy="37" r="3.3" fill="{INK}"/><circle cx="{x - 1}" cy="35.8" r="1.1" fill="#fff"/>'
            for x in (42, 58)
        )
        + f'<path d="M45.7 46.2Q50 50.5 54.3 46.2" stroke="{INK}" stroke-width="1.8" fill="none" stroke-linecap="round"/>'
        f'<ellipse cx="43" cy="8.5" rx="7" ry="5.5" fill="{deep}"/><ellipse cx="57" cy="8.5" rx="7" ry="5.5" fill="{deep}"/>'
        f'<path d="M27 27Q28 7 50 8Q72 7 73 27Q50 20 27 27Z" fill="{scarf}" stroke="{deep}" stroke-width="1.2"/>'
        + knot
        + dots_svg
        + "".join(f'<circle cx="{x}" cy="38" r="3.2" stroke="{GOLD}" stroke-width="1.5" fill="none"/>' for x in (30.5, 69.5))
    )
    return (
        '<ellipse cx="50" cy="95" rx="30" ry="3.5" fill="#301808" opacity=".18"/>'
        f'<g transform="translate(50 50) scale(1.55) translate(-50 -30)">{head}</g>'
    )


def fond(shape: str) -> str:
    """Fond d'or chaud en dégradé, avec un halo clair derrière Tantie Afi."""
    return (
        '<defs><radialGradient id="g" cx="50%" cy="42%" r="70%">'
        f'<stop offset="0" stop-color="{BG_LIGHT}"/><stop offset="1" stop-color="{BG}"/></radialGradient></defs>'
        + shape
    )


def svg(inner: str) -> str:
    return f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 100 100">{inner}</svg>'


def pose(scale: float, saison: bool = False, dy: float = 0.0) -> str:
    """Tantie Afi centrée, à l'échelle [scale] du canevas."""
    off = 50 * (1 - scale)
    return f'<g transform="translate({off} {off + dy}) scale({scale})">{afi(saison)}</g>'


def icone(saison: bool = False) -> str:
    return svg(fond('<rect width="100" height="100" rx="22" fill="url(#g)"/>') + pose(0.86, saison, 1.5))


def premier_plan() -> str:
    """Icône adaptative : Tantie Afi dans la zone sûre (66 % du canevas), fond fourni par le système."""
    return svg(pose(0.56, dy=0.8))


def arriere_plan() -> str:
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>'))


def demarrage() -> str:
    """Écran de démarrage du système : Tantie Afi seule, dans le disque central du canevas."""
    return svg(pose(0.5, dy=0.8))


def plein(inner_scale: float = 0.78) -> str:
    """Icône iOS : carré plein (le système arrondit les coins)."""
    return svg(fond('<rect width="100" height="100" fill="url(#g)"/>') + pose(inner_scale, dy=1.5))


def rendre(jobs: list[tuple[str, int, pathlib.Path]]) -> None:
    with tempfile.TemporaryDirectory() as tmp:
        plan = []
        for i, (markup, size, out) in enumerate(jobs):
            plan.append({"svg": markup, "taille": size, "sortie": f"{tmp}/{i}.png"})
        spec = pathlib.Path(tmp) / "travaux.json"
        spec.write_text(json.dumps(plan))
        subprocess.run(["node", str(ROOT / "outils/rendre.js"), str(spec)], check=True)
        for i, (_, _, out) in enumerate(jobs):
            out.parent.mkdir(parents=True, exist_ok=True)
            image = Image.open(f"{tmp}/{i}.png").convert("RGBA")
            if out.suffix == ".webp":
                image.save(out, "WEBP", quality=92, method=6)
            elif out.name.startswith("AppIcon"):
                flat = Image.new("RGB", image.size, ACTION)
                flat.paste(image, mask=image.split()[3])
                flat.save(out, "PNG", optimize=True)
            else:
                image.save(out, "PNG", optimize=True)


DENSITIES = {"mdpi": 1, "hdpi": 1.5, "xhdpi": 2, "xxhdpi": 3, "xxxhdpi": 4}

LOGO = ROOT / "outils/icone-vitrine.webp"


def logo_vitrine() -> None:
    """L'icône du lanceur (Android, iOS, vitrine) : le logo peint choisi pour la vitrine, en pleine icône.

    Sur Android, il remplit tout le premier plan adaptatif (108 dp) : le lanceur n'en montre que le centre.
    """
    logo = Image.open(LOGO).convert("RGB")
    for name, k in DENSITIES.items():
        out = RES / f"mipmap-{name}/ic_launcher_foreground.webp"
        logo.resize((round(108 * k),) * 2, Image.LANCZOS).save(out, "WEBP", quality=92, method=6)
    logo.resize((1024, 1024), Image.LANCZOS).save(IOS / "AppIcon.appiconset/AppIcon-512@2x.png", "PNG", optimize=True)
    for size in (512, 48):
        logo.resize((size, size), Image.LANCZOS).save(VITRINE / f"icone-{size}.png", "PNG", optimize=True)


if __name__ == "__main__":
    jobs = []
    for name, k in DENSITIES.items():
        jobs.append((demarrage(), round(288 * k), RES / f"drawable-{name}/splash_icon.webp"))
    for i, size in enumerate((200, 400, 600), start=1):
        jobs.append((svg(pose(0.9)), size, IOS / f"Splash.imageset/splash-{i}x.png"))
    rendre(jobs)
    logo_vitrine()
    print(f"{len(jobs)} images écrites")
