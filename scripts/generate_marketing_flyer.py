# AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
"""
Generates the hand-held A5 (148mm x 210mm = 420 x 595 pt) two-face (Front & Back)
SiteSabi marketing flyer directly into /public/SiteSabi_Marketing_Flyer.pdf
using Ghostscript vector PDF output with embedded DejaVuSans fonts and the
rebranded SiteSabi logo mark.
"""

from pathlib import Path
import subprocess
import tempfile

# Strict A5 hand-held flyer dimensions (148mm x 210mm at 72pt/in = 420 x 595 pt)
PAGE_W = 420.0
PAGE_H = 595.0
MARGIN_X = 20.0
CONTENT_W = PAGE_W - (2.0 * MARGIN_X)

# SiteSabi Emerald & Brass-Gold palette (RGB 0..1)
C_EMERALD    = (0.031, 0.278, 0.196)   # #084732 primary deep emerald
C_EMERALD_DK = (0.020, 0.184, 0.130)   # #052F21 deeper accent
C_EMERALD_MD = (0.075, 0.365, 0.263)   # #135D43 pill on dark
C_BRASS      = (0.961, 0.620, 0.043)   # #F59E0B warm amber-gold
C_INK        = (0.063, 0.137, 0.110)   # #10231C dark text
C_SLATE      = (0.243, 0.322, 0.294)   # #3E524B body slate-green
C_MUTED      = (0.376, 0.459, 0.427)   # #60756D subtle labels
C_BORDER     = (0.788, 0.847, 0.820)   # #C9D8D1 crisp card border
C_BORDER_DK  = (0.482, 0.616, 0.561)   # #7B9D8F accent border
C_BG_TINT    = (0.949, 0.976, 0.965)   # #F2F9F6 soft mint surface fill
C_BG_SUBTLE  = (0.902, 0.945, 0.925)   # #E6F1EC pill / badge fill
C_BG_GOLD    = (0.996, 0.973, 0.910)   # #FEF8E8 featured gold tint
C_WHITE      = (1.0, 1.0, 1.0)


def ps_escape(text: str) -> str:
    clean = (
        text.replace("\u2014", "-")
        .replace("\u2013", "-")
        .replace("\u2022", "*")
        .replace("\u2019", "'")
        .replace("\u2018", "'")
        .replace("\u201c", '"')
        .replace("\u201d", '"')
        .replace("\u2192", "->")
        .replace("[", "(")
        .replace("]", ")")
    )
    out = []
    for ch in clean:
        if ch == "\\":
            out.append("\\\\")
        elif ch == "(":
            out.append("\\(")
        elif ch == ")":
            out.append("\\)")
        elif 32 <= ord(ch) <= 126:
            out.append(ch)
        else:
            out.append(" ")
    return "".join(out)


def approx_text_width(text: str, font_size: float, bold: bool = False) -> float:
    wide = set("MWGOQD@&%mw")
    narrow = set("ilIjtfr1.,:;!'|()/- ")
    factor = 0.70 if bold else 0.65
    total = 0.0
    for ch in text:
        if ch in wide:
            total += font_size * (factor * 1.32)
        elif ch in narrow:
            total += font_size * (factor * 0.54)
        elif ch.isupper():
            total += font_size * (factor * 1.16)
        else:
            total += font_size * factor
    return total


def wrap_lines(text: str, max_width: float, font_size: float, bold: bool = False) -> list[str]:
    words = text.split()
    if not words:
        return [""]
    lines = []
    current = words[0]
    for word in words[1:]:
        candidate = f"{current} {word}"
        if approx_text_width(candidate, font_size, bold=bold) <= max_width:
            current = candidate
        else:
            lines.append(current)
            current = word
    lines.append(current)
    return lines


def load_logo_ps(logo_png: Path, tmp_path: Path) -> tuple[int, int, str]:
    """Convert sitesabi_logo.png to pure ASCII RGB hex for rock-solid PostScript colorimage."""
    if not logo_png.exists():
        return (0, 0, "")
    dim = 120
    raw_file = tmp_path / "logo.rgb"
    subprocess.run(
        [
            "convert",
            str(logo_png),
            "-resize",
            f"{dim}x{dim}!",
            "-background",
            "#084732",
            "-alpha",
            "remove",
            "-alpha",
            "off",
            "-depth",
            "8",
            f"rgb:{raw_file}",
        ],
        check=True,
    )
    hex_data = raw_file.read_bytes().hex().upper()
    wrapped = "\n".join(hex_data[i:i + 72] for i in range(0, len(hex_data), 72))
    return (dim, dim, wrapped)


class PsCanvas:
    def __init__(self) -> None:
        self.cmds: list[str] = []

    def _color(self, rgb: tuple[float, float, float]) -> str:
        return f"{rgb[0]:.3f} {rgb[1]:.3f} {rgb[2]:.3f} setrgbcolor"

    def place_eps(self, logo_data: tuple[int, int, str], x: float, y_top: float, size: float) -> None:
        w, h, hex_str = logo_data
        if not hex_str or w <= 0 or h <= 0:
            return
        y_bot = PAGE_H - y_top - size
        r = size * 0.22
        x0, x1 = x, x + size
        y0, y1 = y_bot, y_bot + size
        self.cmds.extend([
            "gsave",
            "newpath",
            f"{x0 + r:.2f} {y0:.2f} moveto",
            f"{x1:.2f} {y0:.2f} {x1:.2f} {y1:.2f} {r:.2f} arct",
            f"{x1:.2f} {y1:.2f} {x0:.2f} {y1:.2f} {r:.2f} arct",
            f"{x0:.2f} {y1:.2f} {x0:.2f} {y0:.2f} {r:.2f} arct",
            f"{x0:.2f} {y0:.2f} {x1:.2f} {y0:.2f} {r:.2f} arct",
            "closepath clip",
            f"{x:.2f} {y_bot:.2f} translate",
            f"{size:.2f} {size:.2f} scale",
            f"/picstr {w * 3} string def",
            f"{w} {h} 8 [{w} 0 0 -{h} 0 {h}]",
            "{ currentfile picstr readhexstring pop } false 3 colorimage",
            hex_str,
            "grestore",
            "gsave",
            "1.0 1.0 1.0 setrgbcolor",
            "0.75 setlinewidth",
            "newpath",
            f"{x0 + r:.2f} {y0:.2f} moveto",
            f"{x1:.2f} {y0:.2f} {x1:.2f} {y1:.2f} {r:.2f} arct",
            f"{x1:.2f} {y1:.2f} {x0:.2f} {y1:.2f} {r:.2f} arct",
            f"{x0:.2f} {y1:.2f} {x0:.2f} {y0:.2f} {r:.2f} arct",
            f"{x0:.2f} {y0:.2f} {x1:.2f} {y0:.2f} {r:.2f} arct",
            "closepath stroke",
            "grestore",
        ])

    def rounded_rect(
        self,
        x: float,
        y_top: float,
        w: float,
        h: float,
        r: float = 4.0,
        fill: tuple[float, float, float] | None = None,
        stroke: tuple[float, float, float] | None = None,
        line_w: float = 0.75,
    ) -> None:
        y_bot = PAGE_H - y_top - h
        x0, x1 = x, x + w
        y0, y1 = y_bot, y_bot + h
        r = min(r, w / 2.0, h / 2.0)

        path = [
            "newpath",
            f"{x0 + r:.2f} {y0:.2f} moveto",
            f"{x1:.2f} {y0:.2f} {x1:.2f} {y1:.2f} {r:.2f} arct",
            f"{x1:.2f} {y1:.2f} {x0:.2f} {y1:.2f} {r:.2f} arct",
            f"{x0:.2f} {y1:.2f} {x0:.2f} {y0:.2f} {r:.2f} arct",
            f"{x0:.2f} {y0:.2f} {x1:.2f} {y0:.2f} {r:.2f} arct",
            "closepath",
        ]
        if fill is not None:
            self.cmds.append("gsave")
            self.cmds.append(self._color(fill))
            self.cmds.extend(path)
            self.cmds.append("fill")
            self.cmds.append("grestore")
        if stroke is not None:
            self.cmds.append("gsave")
            self.cmds.append(self._color(stroke))
            self.cmds.append(f"{line_w:.2f} setlinewidth")
            self.cmds.extend(path)
            self.cmds.append("stroke")
            self.cmds.append("grestore")

    def hline(
        self,
        x1: float,
        x2: float,
        y_top: float,
        color: tuple[float, float, float] = C_BORDER,
        line_w: float = 0.65,
    ) -> None:
        y = PAGE_H - y_top
        self.cmds.extend([
            "gsave",
            self._color(color),
            f"{line_w:.2f} setlinewidth",
            "newpath",
            f"{x1:.2f} {y:.2f} moveto",
            f"{x2:.2f} {y:.2f} lineto",
            "stroke",
            "grestore",
        ])

    def text(
        self,
        x: float,
        y_top_baseline: float,
        text: str,
        size: float = 8.0,
        bold: bool = False,
        color: tuple[float, float, float] = C_INK,
        align: str = "left",
    ) -> None:
        font = "DejaVuSans-Bold" if bold else "DejaVuSans"
        y = PAGE_H - y_top_baseline
        escaped = ps_escape(text)
        self.cmds.append("gsave")
        self.cmds.append(f"/{font} findfont {size:.2f} scalefont setfont")
        self.cmds.append(self._color(color))
        if align == "right":
            self.cmds.append(f"({escaped}) dup stringwidth pop {x:.2f} exch sub {y:.2f} moveto show")
        elif align == "center":
            self.cmds.append(f"({escaped}) dup stringwidth pop 2 div {x:.2f} exch sub {y:.2f} moveto show")
        else:
            self.cmds.append(f"{x:.2f} {y:.2f} moveto ({escaped}) show")
        self.cmds.append("grestore")

    def wrapped_text(
        self,
        x: float,
        y_top_baseline: float,
        text: str,
        max_w: float,
        size: float = 7.0,
        leading: float = 9.0,
        bold: bool = False,
        color: tuple[float, float, float] = C_SLATE,
        max_lines: int | None = None,
    ) -> float:
        lines = wrap_lines(text, max_w, size, bold=bold)
        if max_lines is not None and len(lines) > max_lines:
            lines = lines[:max_lines]
        y = y_top_baseline
        for line in lines:
            self.text(x, y, line, size=size, bold=bold, color=color)
            y += leading
        return y

    def section_heading(self, title: str, y_top: float, badge: str | None = None) -> float:
        self.rounded_rect(MARGIN_X, y_top, 3.2, 11.0, r=1.2, fill=C_BRASS)
        self.text(MARGIN_X + 7.5, y_top + 8.6, title, size=7.6, bold=True, color=C_EMERALD)
        if badge:
            self.text(PAGE_W - MARGIN_X, y_top + 8.4, badge, size=6.0, bold=True, color=C_MUTED, align="right")
        self.hline(MARGIN_X, PAGE_W - MARGIN_X, y_top + 14.0, color=C_BORDER_DK, line_w=0.6)
        return y_top + 19.5

    def contact_footer(self, y_top: float, right_caption: str) -> None:
        h = 56.0
        self.rounded_rect(MARGIN_X, y_top, CONTENT_W, h, r=5.0, fill=C_EMERALD)
        self.rounded_rect(MARGIN_X, y_top, CONTENT_W, 3.0, r=1.5, fill=C_BRASS)
        self.text(
            MARGIN_X + 11.0,
            y_top + 13.5,
            "CONNECT DIRECTLY ON WHATSAPP OR CALL",
            size=6.1,
            bold=True,
            color=C_BRASS,
        )
        self.text(
            PAGE_W - MARGIN_X - 11.0,
            y_top + 13.5,
            right_caption,
            size=5.9,
            bold=True,
            color=(0.86, 0.93, 0.90),
            align="right",
        )
        self.hline(MARGIN_X + 11.0, PAGE_W - MARGIN_X - 11.0, y_top + 18.5, color=(0.18, 0.44, 0.35), line_w=0.55)

        pill_w = (CONTENT_W - 30.0) / 2.0
        self.rounded_rect(MARGIN_X + 11.0, y_top + 22.8, pill_w, 25.5, r=3.5, fill=C_WHITE)
        self.text(MARGIN_X + 18.0, y_top + 32.0, "WHATSAPP (FAST ONBOARDING)", size=5.3, bold=True, color=C_MUTED)
        self.text(MARGIN_X + 18.0, y_top + 43.5, "07043979846", size=10.5, bold=True, color=C_EMERALD)

        x_call = MARGIN_X + 19.0 + pill_w
        self.rounded_rect(x_call, y_top + 22.8, pill_w, 25.5, r=3.5, fill=C_WHITE)
        self.text(x_call + 7.0, y_top + 32.0, "DIRECT CALL & SUPPORT", size=5.3, bold=True, color=C_MUTED)
        self.text(x_call + 7.0, y_top + 43.5, "07019923947", size=10.5, bold=True, color=C_EMERALD)


def build_front_face(logo_eps: str) -> list[str]:
    c = PsCanvas()
    c.rounded_rect(10.0, 10.0, PAGE_W - 20.0, PAGE_H - 20.0, r=6.0, stroke=C_BORDER, line_w=0.6)

    # 1. Hero Header Card with SiteSabi Logo
    hero_y = 18.0
    hero_h = 94.0
    c.rounded_rect(MARGIN_X, hero_y, CONTENT_W, hero_h, r=6.0, fill=C_EMERALD)
    c.rounded_rect(MARGIN_X, hero_y, CONTENT_W, 4.0, r=2.0, fill=C_BRASS)

    c.place_eps(logo_eps, MARGIN_X + 12.0, hero_y + 14.0, 42.0)

    text_x = MARGIN_X + 62.0 if logo_eps else MARGIN_X + 12.0
    c.rounded_rect(text_x, hero_y + 12.0, 146.0, 12.5, r=2.5, fill=C_EMERALD_MD)
    c.text(text_x + 6.0, hero_y + 20.4, "SITESABI * APP + WEB DIRECTORY", size=5.5, bold=True, color=C_BRASS)
    c.text(PAGE_W - MARGIN_X - 12.0, hero_y + 20.4, "FRONT / A5", size=5.8, bold=True, color=(0.82, 0.90, 0.87), align="right")

    c.text(text_x, hero_y + 39.0, "Quote Faster. Buy Smarter.", size=14.0, bold=True, color=C_WHITE)
    c.text(text_x, hero_y + 53.5, "Service Space & Materials Market", size=9.6, bold=True, color=C_BRASS)

    c.wrapped_text(
        MARGIN_X + 12.0,
        hero_y + 70.5,
        "Find verified Artisans & Site Engineers in Service Space via vertical dropdown or GPS coordinates. Compare building-material shops in Materials Market, post Flash Deals, and contact directly on WhatsApp or Call.",
        max_w=CONTENT_W - 24.0,
        size=6.25,
        leading=8.7,
        color=(0.87, 0.93, 0.90),
        max_lines=2,
    )

    # 2. Why Pros & Sellers Choose SiteSabi
    y = c.section_heading("WHY ARTISANS, ENGINEERS & SELLERS CHOOSE SITESABI", 120.0, badge="ALL-IN-ONE PLATFORM")

    reasons = [
        (
            "01",
            "SERVICE SPACE + VERTICAL DROPDOWN",
            "Browse all 25 trades via instant dropdown or visual cards. Connect with pros directly on WhatsApp or Call.",
        ),
        (
            "02",
            "MATERIALS MARKET & FLASH DEALS",
            "Compare live prices by State, LGA, plaza & category. Featured Shops spotlight Flash Deals at the top.",
        ),
        (
            "03",
            "GPS COORDINATES NEAREST FILTER",
            "Tap Use My Coordinates or enter Lat/Lng in both Service Space & Materials Market to sort nearest first (km).",
        ),
        (
            "04",
            "OFFLINE BOQs & BRANDED PDFs",
            "Draft Auto/Manual quotes in 25 trades, merge saved bills, and export 7 crisp A4 PDF styles with custom logos.",
        ),
        (
            "05",
            "TOOL LEASING & PRICE ALERTS",
            "Browse or list site equipment for lease. Pro users unlock live material price-change alerts & unlimited quotes.",
        ),
        (
            "06",
            "VERIFIED 1-PER-DEVICE RATINGS",
            "Guests & peers rate pros, shops & items once per device/account. Direct WhatsApp & Call only - no clutter.",
        ),
    ]

    gap_x = 8.0
    gap_y = 6.5
    card_w = (CONTENT_W - gap_x) / 2.0
    card_h = 56.0
    for idx, (num, title, body) in enumerate(reasons):
        col = idx % 2
        row = idx // 2
        cx = MARGIN_X + col * (card_w + gap_x)
        cy = y + row * (card_h + gap_y)
        c.rounded_rect(cx, cy, card_w, card_h, r=4.0, fill=C_BG_TINT, stroke=C_BORDER, line_w=0.65)
        c.rounded_rect(cx + 7.0, cy + 7.0, 17.0, 12.0, r=2.0, fill=C_EMERALD)
        c.text(cx + 15.5, cy + 15.4, num, size=6.1, bold=True, color=C_BRASS, align="center")
        c.wrapped_text(cx + 28.0, cy + 12.5, title, max_w=card_w - 35.0, size=5.65, leading=7.3, bold=True, color=C_EMERALD, max_lines=2)
        c.wrapped_text(cx + 7.0, cy + 28.8, body, max_w=card_w - 14.0, size=5.75, leading=7.7, color=C_SLATE, max_lines=3)

    # 3. 6-Step Workflow
    y_guide = y + 3 * (card_h + gap_y) + 6.0
    y_steps = c.section_heading("HOW SITESABI WORKS IN 6 SIMPLE STEPS", y_guide, badge="FAST WORKFLOW")

    steps = [
        ("1. SET UP & PIN GPS", "Create your profile with State, LGA, plaza, WhatsApp #, call # & GPS map pin."),
        ("2. PICK YOUR PLAN", "Start Free (60-day Pro trial or Free Forever shop), upgrade to Pro / Featured Shop."),
        ("3. DRAFT OR LIST ITEMS", "Pros create Auto/Manual BOQs; Sellers update live prices & stock quantities."),
        ("4. FILTER BY NEAREST", "Clients use Vertical dropdown + GPS/Lat-Lng coordinates to find nearest matches."),
        ("5. WHATSAPP OR CALL", "Every listing links straight to WhatsApp & Phone Call - zero middleman delays."),
        ("6. RATE & GROW TRUST", "Collect verified ratings per device/account and rank even higher with Featured/Premium."),
    ]

    step_gap_x = 6.5
    step_gap_y = 6.0
    step_w = (CONTENT_W - 2.0 * step_gap_x) / 3.0
    step_h = 58.0
    for idx, (st_title, st_body) in enumerate(steps):
        col = idx % 3
        row = idx // 3
        sx = MARGIN_X + col * (step_w + step_gap_x)
        sy = y_steps + row * (step_h + step_gap_y)
        c.rounded_rect(sx, sy, step_w, step_h, r=3.5, fill=C_WHITE, stroke=C_BORDER_DK, line_w=0.6)
        c.rounded_rect(sx, sy, step_w, 15.0, r=3.5, fill=C_BG_SUBTLE)
        c.text(sx + 5.5, sy + 10.2, st_title, size=5.4, bold=True, color=C_EMERALD)
        c.wrapped_text(sx + 5.5, sy + 24.0, st_body, max_w=step_w - 11.0, size=5.65, leading=7.5, color=C_SLATE, max_lines=4)

    # 4. Proof Strip
    y_proof = y_steps + 2 * (step_h + step_gap_y) + 4.5
    c.rounded_rect(MARGIN_X, y_proof, CONTENT_W, 18.0, r=3.0, fill=C_BG_GOLD, stroke=C_BRASS, line_w=0.6)
    c.text(
        PAGE_W / 2.0,
        y_proof + 11.4,
        "Service Space  |  Materials Market  |  GPS Nearest (km)  |  WhatsApp & Call Direct  |  Verified Ratings",
        size=5.35,
        bold=True,
        color=C_EMERALD_DK,
        align="center",
    )

    c.contact_footer(521.0, right_caption="TURN OVER: PLANS & 25 VERTICALS ->")
    return c.cmds


def build_back_face(logo_eps: str) -> list[str]:
    c = PsCanvas()
    c.rounded_rect(10.0, 10.0, PAGE_W - 20.0, PAGE_H - 20.0, r=6.0, stroke=C_BORDER, line_w=0.6)

    # 1. Back Header Strip
    hero_y = 18.0
    hero_h = 44.0
    c.rounded_rect(MARGIN_X, hero_y, CONTENT_W, hero_h, r=5.5, fill=C_EMERALD)
    c.rounded_rect(MARGIN_X, hero_y, CONTENT_W, 3.0, r=1.5, fill=C_BRASS)
    c.place_eps(logo_eps, MARGIN_X + 10.0, hero_y + 9.0, 26.0)
    tx = MARGIN_X + 43.0 if logo_eps else MARGIN_X + 12.0
    c.text(tx, hero_y + 16.0, "SITESABI * SUBSCRIPTION PLANS & 25 VERTICALS", size=5.7, bold=True, color=C_BRASS)
    c.text(PAGE_W - MARGIN_X - 12.0, hero_y + 16.0, "BACK / A5", size=5.7, bold=True, color=(0.82, 0.90, 0.87), align="right")
    c.text(tx, hero_y + 29.0, "Built for Artisans, Engineers & Material Shops", size=9.4, bold=True, color=C_WHITE)
    c.text(tx, hero_y + 39.0, "Dual-tier plans + targeted adverts to grow your business visibility.", size=5.8, color=(0.87, 0.93, 0.90))

    # 2. Dual-Tier Subscription Plans
    y = c.section_heading("CLEAR SUBSCRIPTION PLANS FOR EVERY ROLE", 69.0, badge="ENFORCED LIMITS")
    half_w = (CONTENT_W - 8.0) / 2.0
    plan_h = 98.0

    # Artisans & Engineers
    c.rounded_rect(MARGIN_X, y, half_w, plan_h, r=4.0, fill=C_BG_TINT, stroke=C_BORDER_DK, line_w=0.65)
    c.text(MARGIN_X + 8.0, y + 12.0, "ARTISANS & SITE ENGINEERS", size=5.9, bold=True, color=C_EMERALD)
    c.hline(MARGIN_X + 8.0, MARGIN_X + half_w - 8.0, y + 15.5, color=C_BORDER, line_w=0.5)
    pro_lines = [
        ("FREE (after 60-day trial):", True, C_INK),
        (" - Public profile, ratings & browse prices", False, C_SLATE),
        (" - Up to 2 active quotes / month", False, C_SLATE),
        (" - Browse & rent tools from others", False, C_SLATE),
        ("PRO PLAN:", True, C_EMERALD),
        (" - Verified Pro Badge + priority search", False, C_SLATE),
        (" - Unlimited quotes + custom logo PDFs", False, C_SLATE),
        (" - Price-change alerts + list tools for lease", False, C_SLATE),
    ]
    py = y + 25.5
    for txt, is_b, col in pro_lines:
        c.text(MARGIN_X + 8.0, py, txt, size=5.45, bold=is_b, color=col)
        py += 9.1

    # Material Shop Owners
    bx = MARGIN_X + half_w + 8.0
    c.rounded_rect(bx, y, half_w, plan_h, r=4.0, fill=C_BG_GOLD, stroke=C_BRASS, line_w=0.7)
    c.text(bx + 8.0, y + 12.0, "BUILDING-MATERIAL SHOP OWNERS", size=5.9, bold=True, color=C_EMERALD_DK)
    c.hline(bx + 8.0, bx + half_w - 8.0, y + 15.5, color=C_BRASS, line_w=0.5)
    shop_lines = [
        ("FREE FOREVER (Growth Magnet):", True, C_INK),
        (" - Map pin, shop profile & ratings", False, C_SLATE),
        (" - Unlimited live price updates", False, C_SLATE),
        (" - Standard listing sorted by distance", False, C_SLATE),
        ("FEATURED SHOP / PREMIUM:", True, C_EMERALD),
        (" - Highlighted pin + pinned top in search", False, C_SLATE),
        (" - Bulk price import + custom shop images", False, C_SLATE),
        (" - Post Flash Deals (cement/rod promos)", False, C_SLATE),
    ]
    sy = y + 25.5
    for txt, is_b, col in shop_lines:
        c.text(bx + 8.0, sy, txt, size=5.45, bold=is_b, color=col)
        sy += 9.1

    # 3. Tiered Adverts Strip
    ay = y + plan_h + 6.5
    ad_h = 44.0
    c.rounded_rect(MARGIN_X, ay, CONTENT_W, ad_h, r=4.0, fill=C_BG_SUBTLE, stroke=C_BORDER_DK, line_w=0.65)
    c.text(MARGIN_X + 8.0, ay + 12.0, "TIERED & TARGETED ADVERT PLACEMENTS (HOME * SERVICE SPACE * MATERIALS MARKET)", size=5.5, bold=True, color=C_EMERALD)
    c.wrapped_text(
        MARGIN_X + 8.0,
        ay + 22.8,
        "Reach unregistered visitors, a specific trade vertical, or every user on SiteSabi. Target Artisans, Site Engineers, Shop Owners, or narrow banners down to any State, LGA or Market/Plaza. Shop/profile photos stored on Cloudflare R2; advert banners hosted on Cloudinary Free.",
        max_w=CONTENT_W - 16.0,
        size=5.5,
        leading=7.7,
        color=C_SLATE,
        max_lines=3,
    )

    # 4. All 25 Verticals compact grid
    y_vert = c.section_heading("ALL 25 SERVICE SPACE VERTICALS", ay + ad_h + 8.0, badge="100% COVERAGE")

    groups = [
        ("A. DESIGN & SURVEY (3)", ["1. Architecture", "2. Site Engineer", "3. Land Survey & Soil"]),
        ("B. STRUCTURAL & ROOF (4)", ["4. Excavation/Concrete", "5. Blockwork & Digging", "6. Iron Bending", "7. Roofing & Formwork"]),
        ("C. FINISHES & JOINERY (8)", ["8. Aluminum Windows", "9. Welding & Gates", "10. Plastering", "11. Painting/Screed", "12. Cabinetry", "13. Glass/Cubicles", "14. Tiling", "15. P.O.P. Ceilings"]),
        ("D. MEP, WATER & SOLAR (5)", ["16. House Wiring", "17. Plumbing/Water", "18. Borehole", "19. Solar/Inverter", "20. AC & HVAC"]),
        ("E. EXTERIOR & HIRE (5)", ["21. Interlocking", "22. Landscaping", "23. CCTV", "24. Smart Access", "25. Scaffolding Hire"]),
    ]

    # Top row: A + B
    g_h = 56.0
    c.rounded_rect(MARGIN_X, y_vert, half_w, g_h, r=3.5, fill=C_WHITE, stroke=C_BORDER, line_w=0.6)
    c.text(MARGIN_X + 7.0, y_vert + 10.5, groups[0][0], size=5.5, bold=True, color=C_EMERALD)
    gy = y_vert + 21.0
    for item in groups[0][1]:
        c.text(MARGIN_X + 7.0, gy, item, size=5.5, color=C_INK)
        gy += 10.5

    c.rounded_rect(bx, y_vert, half_w, g_h, r=3.5, fill=C_WHITE, stroke=C_BORDER, line_w=0.6)
    c.text(bx + 7.0, y_vert + 10.5, groups[1][0], size=5.5, bold=True, color=C_EMERALD)
    gy = y_vert + 20.0
    for item in groups[1][1]:
        c.text(bx + 7.0, gy, item, size=5.4, color=C_INK)
        gy += 9.0

    # Middle row: C full width 2 cols
    cy = y_vert + g_h + 5.0
    ch = 56.0
    c.rounded_rect(MARGIN_X, cy, CONTENT_W, ch, r=3.5, fill=C_WHITE, stroke=C_BORDER_DK, line_w=0.6)
    c.text(MARGIN_X + 7.0, cy + 10.5, groups[2][0], size=5.5, bold=True, color=C_EMERALD)
    col2_x = MARGIN_X + CONTENT_W / 2.0 + 4.0
    for i in range(4):
        ry = cy + 21.0 + i * 9.0
        c.text(MARGIN_X + 7.0, ry, groups[2][1][i], size=5.4, color=C_INK)
        c.text(col2_x, ry, groups[2][1][i + 4], size=5.4, color=C_INK)

    # Bottom row: D + E
    dy = cy + ch + 5.0
    dh = 64.0
    c.rounded_rect(MARGIN_X, dy, half_w, dh, r=3.5, fill=C_WHITE, stroke=C_BORDER, line_w=0.6)
    c.text(MARGIN_X + 7.0, dy + 10.5, groups[3][0], size=5.5, bold=True, color=C_EMERALD)
    gy = dy + 20.0
    for item in groups[3][1]:
        c.text(MARGIN_X + 7.0, gy, item, size=5.4, color=C_INK)
        gy += 8.8

    c.rounded_rect(bx, dy, half_w, dh, r=3.5, fill=C_WHITE, stroke=C_BORDER, line_w=0.6)
    c.text(bx + 7.0, dy + 10.5, groups[4][0], size=5.5, bold=True, color=C_EMERALD)
    gy = dy + 20.0
    for item in groups[4][1]:
        c.text(bx + 7.0, gy, item, size=5.4, color=C_INK)
        gy += 8.8

    # Trust Note Strip
    ny = dy + dh + 6.0
    c.rounded_rect(MARGIN_X, ny, CONTENT_W, 20.0, r=3.0, fill=C_BG_TINT, stroke=C_BORDER, line_w=0.55)
    c.text(
        PAGE_W / 2.0,
        ny + 12.2,
        "Zero Instant-Reply Clutter  *  Direct WhatsApp & Call Numbers Only  *  Android App + Installable Web PWA",
        size=5.35,
        bold=True,
        color=C_EMERALD_DK,
        align="center",
    )

    c.contact_footer(521.0, right_caption="ARTISANS * ENGINEERS * SELLERS")
    return c.cmds


def generate_pdf(output_pdf: Path, logo_png: Path) -> None:
    output_pdf.parent.mkdir(parents=True, exist_ok=True)
    with tempfile.TemporaryDirectory() as tmp_dir:
        tmp_path = Path(tmp_dir)
        logo_eps = load_logo_ps(logo_png, tmp_path)
        front_cmds = "\n".join(build_front_face(logo_eps))
        back_cmds = "\n".join(build_back_face(logo_eps))

        eps_helpers = """
/BeginEPSF {
  /b4_Inc_state save def
  /dict_count countdictstack def
  /op_count count 1 sub def
  userdict begin
  /showpage { } def
  0 setgray 0 setlinecap
  1 setlinewidth 0 setlinejoin
  10 setmiterlimit [ ] 0 setdash newpath
  /languagelevel where {
    pop languagelevel 1 ne { false setstrokeadjust false setoverprint } if
  } if
} bind def
/EndEPSF {
  count op_count sub { pop } repeat
  countdictstack dict_count sub { end } repeat
  b4_Inc_state restore
} bind def
"""

        ps_content = f"""%!PS-Adobe-3.0
%%BoundingBox: 0 0 {int(PAGE_W)} {int(PAGE_H)}
%%Pages: 2
%%EndComments
{eps_helpers}
%%Page: 1 1
<< /PageSize [{PAGE_W:.1f} {PAGE_H:.1f}] >> setpagedevice
{front_cmds}
showpage

%%Page: 2 2
<< /PageSize [{PAGE_W:.1f} {PAGE_H:.1f}] >> setpagedevice
{back_cmds}
showpage
%%EOF
"""
        tmp_ps = tmp_path / "flyer.ps"
        fontmap = tmp_path / "Fontmap"
        tmp_ps.write_text(ps_content, encoding="latin-1")
        fontmap.write_text(
            "/DejaVuSans (/usr/share/fonts/truetype/dejavu/DejaVuSans.ttf) ;\n"
            "/DejaVuSans-Bold (/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf) ;\n",
            encoding="utf-8",
        )
        subprocess.run(
            [
                "gs",
                "-dBATCH",
                "-dNOPAUSE",
                "-q",
                f"-I{tmp_path}",
                "-sDEVICE=pdfwrite",
                f"-dDEVICEWIDTHPOINTS={int(PAGE_W)}",
                f"-dDEVICEHEIGHTPOINTS={int(PAGE_H)}",
                "-dFIXEDMEDIA",
                f"-sOutputFile={output_pdf}",
                str(tmp_ps),
            ],
            check=True,
        )


if __name__ == "__main__":
    root = Path(__file__).resolve().parent.parent
    logo = root / "app" / "src" / "main" / "res" / "drawable" / "sitesabi_logo.png"
    target = root / "public" / "SiteSabi_Marketing_Flyer.pdf"
    generate_pdf(target, logo)
    print(f"Generated {target} ({target.stat().st_size} bytes)")
