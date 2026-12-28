# AGENT PROTOCOL: Read /agent.md and mapped module-*.md knowledge files before making any fix or modification.
"""
Generates the hand-held A5 (148mm x 210mm = 420 x 595 pt) two-face (Front & Back)
Quote Ridge marketing flyer directly into /public/Quote_Ridge_Marketing_Flyer.pdf
using Ghostscript vector PDF output with embedded DejaVuSans fonts.
"""

from pathlib import Path
import subprocess
import tempfile

# Strict A5 hand-held flyer dimensions (148mm x 210mm at 72pt/in = 420 x 595 pt)
PAGE_W = 420.0
PAGE_H = 595.0
MARGIN_X = 20.0
CONTENT_W = PAGE_W - (2.0 * MARGIN_X)

# Minimal monochrome-slate executive palette (RGB 0..1)
C_NAVY_SLATE = (0.082, 0.133, 0.192)   # #152231 primary dark banner / headings
C_INK        = (0.118, 0.161, 0.231)   # #1E293B dark text
C_SLATE      = (0.278, 0.333, 0.412)   # #475569 body slate
C_MUTED      = (0.392, 0.455, 0.545)   # #64748B subtle labels
C_BORDER     = (0.800, 0.835, 0.882)   # #CCD5E1 crisp card border
C_BORDER_DK  = (0.580, 0.639, 0.722)   # #94A3B8 accent border
C_BG_TINT    = (0.965, 0.976, 0.988)   # #F6F9FC soft surface fill
C_BG_SUBTLE  = (0.929, 0.945, 0.965)   # #EDF1F6 pill / badge fill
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
    # Tuned conservatively to DejaVuSans glyph metrics so wrapped text never overflows cards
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


class PsCanvas:
    def __init__(self) -> None:
        self.cmds: list[str] = []

    def _color(self, rgb: tuple[float, float, float]) -> str:
        return f"{rgb[0]:.3f} {rgb[1]:.3f} {rgb[2]:.3f} setrgbcolor"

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
        self.rounded_rect(MARGIN_X, y_top, 3.2, 11.0, r=1.2, fill=C_NAVY_SLATE)
        self.text(MARGIN_X + 7.5, y_top + 8.6, title, size=7.8, bold=True, color=C_NAVY_SLATE)
        if badge:
            self.text(PAGE_W - MARGIN_X, y_top + 8.4, badge, size=6.2, bold=True, color=C_MUTED, align="right")
        self.hline(MARGIN_X, PAGE_W - MARGIN_X, y_top + 14.0, color=C_BORDER_DK, line_w=0.6)
        return y_top + 19.5

    def contact_footer(self, y_top: float, right_caption: str) -> None:
        h = 56.0
        self.rounded_rect(MARGIN_X, y_top, CONTENT_W, h, r=5.0, fill=C_NAVY_SLATE)
        self.text(
            MARGIN_X + 11.0,
            y_top + 13.0,
            "ACTIVATE YOUR SUBSCRIPTION TODAY",
            size=6.3,
            bold=True,
            color=(0.79, 0.85, 0.92),
        )
        self.text(
            PAGE_W - MARGIN_X - 11.0,
            y_top + 13.0,
            right_caption,
            size=6.1,
            bold=True,
            color=(0.86, 0.90, 0.95),
            align="right",
        )
        self.hline(MARGIN_X + 11.0, PAGE_W - MARGIN_X - 11.0, y_top + 18.0, color=(0.28, 0.37, 0.48), line_w=0.55)

        pill_w = (CONTENT_W - 30.0) / 2.0
        self.rounded_rect(MARGIN_X + 11.0, y_top + 22.5, pill_w, 25.5, r=3.5, fill=C_WHITE)
        self.text(MARGIN_X + 18.0, y_top + 32.0, "WHATSAPP (FAST ONBOARDING)", size=5.4, bold=True, color=C_MUTED)
        self.text(MARGIN_X + 18.0, y_top + 43.5, "07043979846", size=10.5, bold=True, color=C_NAVY_SLATE)

        x_call = MARGIN_X + 19.0 + pill_w
        self.rounded_rect(x_call, y_top + 22.5, pill_w, 25.5, r=3.5, fill=C_WHITE)
        self.text(x_call + 7.0, y_top + 32.0, "DIRECT CALL & SUPPORT", size=5.4, bold=True, color=C_MUTED)
        self.text(x_call + 7.0, y_top + 43.5, "07019923947", size=10.5, bold=True, color=C_NAVY_SLATE)


def build_front_face() -> list[str]:
    c = PsCanvas()

    # Subtle outer frame inside A5 page
    c.rounded_rect(10.0, 10.0, PAGE_W - 20.0, PAGE_H - 20.0, r=6.0, stroke=C_BORDER, line_w=0.6)

    # 1. Hero Header Card
    hero_y = 18.0
    hero_h = 92.0
    c.rounded_rect(MARGIN_X, hero_y, CONTENT_W, hero_h, r=5.5, fill=C_NAVY_SLATE)
    c.rounded_rect(MARGIN_X + 12.0, hero_y + 10.0, 162.0, 13.5, r=2.5, fill=(0.18, 0.27, 0.37))
    c.text(MARGIN_X + 18.0, hero_y + 19.0, "QUOTE RIDGE * APP + WEB DIRECTORY", size=5.7, bold=True, color=C_WHITE)
    c.text(PAGE_W - MARGIN_X - 12.0, hero_y + 19.0, "FRONT / FACE 1 (A5)", size=6.0, bold=True, color=(0.76, 0.83, 0.90), align="right")

    c.text(MARGIN_X + 12.0, hero_y + 39.0, "Quote Faster. Buy Smarter.", size=15.0, bold=True, color=C_WHITE)
    c.text(MARGIN_X + 12.0, hero_y + 55.0, "Win More Projects & Customers.", size=11.6, bold=True, color=(0.86, 0.91, 0.96))
    c.wrapped_text(
        MARGIN_X + 12.0,
        hero_y + 69.0,
        "Built for Artisans, Site Engineers & Material Sellers. Quote offline in 25 trades, pick top-rated cheapest materials, and get discovered on a free GPS map directory.",
        max_w=CONTENT_W - 26.0,
        size=6.5,
        leading=9.0,
        color=(0.82, 0.87, 0.93),
        max_lines=2,
    )

    # 2. Persuasive Marketing Pitch: WHY SUBSCRIBE
    y = c.section_heading("WHY PROS & SELLERS SUBSCRIBE", 118.0, badge="BEST MARKET ENTRY")

    reasons = [
        (
            "01",
            "SIMPLE AUTO & MANUAL BOQs",
            "Add combined lengths in Auto Calculate or build custom Manual quotes in guided step-by-step cards.",
        ),
        (
            "02",
            "SMART MATERIAL PICKER",
            "Search Market Place ranked BEST (highest rating + cheapest price). Shows Seller & Negotiable on quote & PDF.",
        ),
        (
            "03",
            "7 PDF STYLES & 9 APP THEMES",
            "Export branded A4 PDFs in 7 crisp layouts with your logo details and 9 selectable app color themes.",
        ),
        (
            "04",
            "MERGE QUOTES INTO ONE BILL",
            "Select saved trade quotes in order (1, 2, 3...) and combine them into one Consolidated Final Bill PDF.",
        ),
        (
            "05",
            "LIVE WEB DIRECTORY & GPS MAP",
            "Clients filter Service Place & Market Place by State, LGA & Plaza with free OpenStreetMap pins & directions.",
        ),
        (
            "06",
            "DEVICE-ID & PEER RATINGS",
            "Guests rate pros, shops & materials with no account. Artisans & Engineers also rate each other fairly.",
        ),
    ]

    gap_x = 8.0
    gap_y = 6.5
    card_w = (CONTENT_W - gap_x) / 2.0
    card_h = 56.5
    for idx, (num, title, body) in enumerate(reasons):
        col = idx % 2
        row = idx // 2
        cx = MARGIN_X + col * (card_w + gap_x)
        cy = y + row * (card_h + gap_y)
        c.rounded_rect(cx, cy, card_w, card_h, r=4.0, fill=C_BG_TINT, stroke=C_BORDER, line_w=0.65)
        c.rounded_rect(cx + 7.0, cy + 7.0, 17.0, 12.0, r=2.0, fill=C_NAVY_SLATE)
        c.text(cx + 15.5, cy + 15.4, num, size=6.2, bold=True, color=C_WHITE, align="center")
        c.wrapped_text(cx + 28.0, cy + 12.5, title, max_w=card_w - 36.0, size=5.9, leading=7.6, bold=True, color=C_NAVY_SLATE, max_lines=2)
        c.wrapped_text(cx + 7.0, cy + 28.5, body, max_w=card_w - 15.0, size=5.9, leading=7.9, bold=False, color=C_SLATE, max_lines=3)

    # 3. 6-Step Quick Usage Guide
    y_guide = y + 3 * (card_h + gap_y) + 6.0
    y_steps = c.section_heading("HOW TO USE QUOTE RIDGE IN 6 STEPS", y_guide, badge="SIMPLE WORKFLOW")

    steps = [
        ("1. SET UP & PIN GPS", "Sign in once, add State/LGA/Plaza, shop # & free GPS map pin. Works offline anytime."),
        ("2. PICK TRADE OR SHOP", "Pros draft quotes in their subscribed verticals; Sellers list stock, price & negotiable status."),
        ("3. AUTO OR MANUAL QUOTE", "Enter combined lengths (Auto) or add custom items step-by-step with labor-only options."),
        ("4. PICK TOP MATERIALS", "Search Market Place sorted by highest rating & cheapest price; seller badge attaches automatically."),
        ("5. EXPORT 7 PDF STYLES", "Choose from 7 branded A4 PDF formats or combine saved bills inside Merge Quotations."),
        ("6. GET RATED & HIRED", "Clients browse Service/Market Place on the web, navigate by map & post device-ID reviews."),
    ]

    step_gap_x = 6.5
    step_gap_y = 6.0
    step_w = (CONTENT_W - 2.0 * step_gap_x) / 3.0
    step_h = 59.0
    for idx, (st_title, st_body) in enumerate(steps):
        col = idx % 3
        row = idx // 3
        sx = MARGIN_X + col * (step_w + step_gap_x)
        sy = y_steps + row * (step_h + step_gap_y)
        c.rounded_rect(sx, sy, step_w, step_h, r=3.5, fill=C_WHITE, stroke=C_BORDER_DK, line_w=0.6)
        c.rounded_rect(sx, sy, step_w, 15.0, r=3.5, fill=C_BG_SUBTLE)
        c.text(sx + 5.5, sy + 10.2, st_title, size=5.55, bold=True, color=C_NAVY_SLATE)
        c.wrapped_text(sx + 5.5, sy + 24.0, st_body, max_w=step_w - 11.5, size=5.75, leading=7.7, color=C_SLATE, max_lines=4)

    # 4. Proof Strip
    y_proof = y_steps + 2 * (step_h + step_gap_y) + 4.5
    c.rounded_rect(MARGIN_X, y_proof, CONTENT_W, 18.0, r=3.0, fill=C_BG_TINT, stroke=C_BORDER, line_w=0.55)
    c.text(
        PAGE_W / 2.0,
        y_proof + 11.4,
        "100% Offline Quoting  |  Free OpenStreetMap Pins  |  Verified Guest & Peer Reviews  |  Live Naira Rates",
        size=5.45,
        bold=True,
        color=C_INK,
        align="center",
    )

    # 5. Footer CTA Banner
    c.contact_footer(521.0, right_caption="TURN OVER: 25 VERTICALS & PLANS ->")
    return c.cmds


def build_back_face() -> list[str]:
    c = PsCanvas()

    # Outer frame
    c.rounded_rect(10.0, 10.0, PAGE_W - 20.0, PAGE_H - 20.0, r=6.0, stroke=C_BORDER, line_w=0.6)

    # 1. Back Header Strip
    hero_y = 18.0
    hero_h = 44.0
    c.rounded_rect(MARGIN_X, hero_y, CONTENT_W, hero_h, r=5.5, fill=C_NAVY_SLATE)
    c.text(MARGIN_X + 12.0, hero_y + 13.5, "QUOTE RIDGE * 25 VERTICALS, SELLERS & PLANS", size=5.9, bold=True, color=(0.76, 0.83, 0.90))
    c.text(PAGE_W - MARGIN_X - 12.0, hero_y + 13.5, "BACK / FACE 2 (A5)", size=5.9, bold=True, color=(0.76, 0.83, 0.90), align="right")
    c.text(MARGIN_X + 12.0, hero_y + 28.5, "Every Trade, Engineering Discipline & Material Shop", size=9.9, bold=True, color=C_WHITE)
    c.text(MARGIN_X + 12.0, hero_y + 39.0, "Subscribe to your exact vertical(s) or list your building-material shop in Market Place.", size=6.0, color=(0.84, 0.89, 0.94))

    # 2. All 25 Verticals in 5 grouped cards
    y = c.section_heading("ALL 25 SUPPORTED TRADE & ENGINEERING VERTICALS", 69.0, badge="100% COVERAGE")

    top_row_h = 68.0
    half_w = (CONTENT_W - 8.0) / 2.0

    # Card A: Design, Engineering & Survey (3)
    c.rounded_rect(MARGIN_X, y, half_w, top_row_h, r=4.0, fill=C_BG_TINT, stroke=C_BORDER, line_w=0.65)
    c.text(MARGIN_X + 8.0, y + 11.5, "A. DESIGN & ENGINEERING (3)", size=6.0, bold=True, color=C_NAVY_SLATE)
    c.hline(MARGIN_X + 8.0, MARGIN_X + half_w - 8.0, y + 15.0, color=C_BORDER, line_w=0.5)
    group_a = [
        "1. Architecture & Building Design",
        "2. Site Engineer & Supervision",
        "3. Land Survey & Soil Testing",
    ]
    ay = y + 26.5
    for item in group_a:
        c.text(MARGIN_X + 8.0, ay, item, size=5.8, color=C_INK)
        ay += 12.8

    # Card B: Structural, Concrete & Framing (4)
    bx = MARGIN_X + half_w + 8.0
    c.rounded_rect(bx, y, half_w, top_row_h, r=4.0, fill=C_BG_TINT, stroke=C_BORDER, line_w=0.65)
    c.text(bx + 8.0, y + 11.5, "B. STRUCTURAL & ROOFING (4)", size=6.0, bold=True, color=C_NAVY_SLATE)
    c.hline(bx + 8.0, bx + half_w - 8.0, y + 15.0, color=C_BORDER, line_w=0.5)
    group_b = [
        "4. Excavation & Concrete Casting",
        "5. Blockwork, Digging & Plaster Prep",
        "6. Iron Bending & Rebar (Y8-Y20)",
        "7. Roofing, Carcass & Formwork",
    ]
    by = y + 25.0
    for item in group_b:
        c.text(bx + 8.0, by, item, size=5.8, color=C_INK)
        by += 11.0

    # Card C: Finishes, Fabrication & Joinery (8) full width 2-column grid
    cy = y + top_row_h + 5.5
    card_c_h = 68.0
    c.rounded_rect(MARGIN_X, cy, CONTENT_W, card_c_h, r=4.0, fill=C_WHITE, stroke=C_BORDER_DK, line_w=0.65)
    c.text(MARGIN_X + 8.0, cy + 11.5, "C. BUILDING FINISHES, FABRICATION & JOINERY (8)", size=6.0, bold=True, color=C_NAVY_SLATE)
    c.hline(MARGIN_X + 8.0, PAGE_W - MARGIN_X - 8.0, cy + 15.0, color=C_BORDER, line_w=0.5)
    group_c_left = [
        "8. Aluminum Windows & Doors",
        "9. Welding, Gates & Steel Works",
        "10. Plastering & Wall Rendering",
        "11. Painting, Screeding & Coat",
    ]
    group_c_right = [
        "12. Furniture & Kitchen Cabinetry",
        "13. Glass & Shower Cubicles",
        "14. Tiling & Floor Screeding",
        "15. P.O.P. & Suspended Ceilings",
    ]
    col2_x = MARGIN_X + (CONTENT_W / 2.0) + 4.0
    for row_idx in range(4):
        ry = cy + 25.5 + row_idx * 11.0
        c.text(MARGIN_X + 8.0, ry, group_c_left[row_idx], size=5.8, color=C_INK)
        c.text(col2_x, ry, group_c_right[row_idx], size=5.8, color=C_INK)

    # Card D (MEP & Power 5) & Card E (Exterior, Security & Equipment 5)
    dy = cy + card_c_h + 5.5
    bot_row_h = 80.0

    c.rounded_rect(MARGIN_X, dy, half_w, bot_row_h, r=4.0, fill=C_BG_TINT, stroke=C_BORDER, line_w=0.65)
    c.text(MARGIN_X + 8.0, dy + 11.5, "D. MEP, WATER & SOLAR (5)", size=6.0, bold=True, color=C_NAVY_SLATE)
    c.hline(MARGIN_X + 8.0, MARGIN_X + half_w - 8.0, dy + 15.0, color=C_BORDER, line_w=0.5)
    group_d = [
        "16. House Wiring & Electrical",
        "17. Plumbing & Water Systems",
        "18. Borehole Drilling & Treatment",
        "19. Solar & Inverter Power",
        "20. Air Conditioning & HVAC",
    ]
    ddy = dy + 25.0
    for item in group_d:
        c.text(MARGIN_X + 8.0, ddy, item, size=5.8, color=C_INK)
        ddy += 11.4

    ex = MARGIN_X + half_w + 8.0
    c.rounded_rect(ex, dy, half_w, bot_row_h, r=4.0, fill=C_BG_TINT, stroke=C_BORDER, line_w=0.65)
    c.text(ex + 8.0, dy + 11.5, "E. EXTERIOR, SECURITY & HIRE (5)", size=6.0, bold=True, color=C_NAVY_SLATE)
    c.hline(ex + 8.0, ex + half_w - 8.0, dy + 15.0, color=C_BORDER, line_w=0.5)
    group_e = [
        "21. Interlocking & Precast Kerbs",
        "22. Landscaping & Horticulture",
        "23. CCTV & Video Surveillance",
        "24. Smart Home & Access Fence",
        "25. Scaffolding & Equipment Hire",
    ]
    eey = dy + 25.0
    for item in group_e:
        c.text(ex + 8.0, eey, item, size=5.8, color=C_INK)
        eey += 11.4

    # 3. Seller Shops & Public Directory Spotlight Strip
    sy = dy + bot_row_h + 6.5
    s_h = 44.0
    c.rounded_rect(MARGIN_X, sy, CONTENT_W, s_h, r=4.0, fill=C_BG_SUBTLE, stroke=C_BORDER_DK, line_w=0.65)
    c.text(MARGIN_X + 8.0, sy + 12.0, "FOR BUILDING-MATERIAL SELLERS & PUBLIC BUYERS (MARKET PLACE + SERVICE PLACE)", size=5.65, bold=True, color=C_NAVY_SLATE)
    c.wrapped_text(
        MARGIN_X + 8.0,
        sy + 23.0,
        "Sellers list shop name, alphanumeric shop #, attendant, phones, email, GPS map pin, categories, live stock qty & negotiable price status. Top-rated cheapest items surface first in pros' quotations with Seller & Negotiable tags printed right on the PDF.",
        max_w=CONTENT_W - 16.0,
        size=5.65,
        leading=7.8,
        color=C_SLATE,
        max_lines=3,
    )

    # 4. Flexible Subscription Plans & Controls Section
    y_flex_start = sy + s_h + 7.5
    y_flex = c.section_heading("FLEXIBLE SUBSCRIPTIONS FOR YOUR BUDGET", y_flex_start, badge="PAY FOR WHAT YOU USE")

    flex_items = [
        (
            "CUSTOM DURATIONS",
            "Pick Weeks, Months, Years, or stack combined access windows (e.g. 1 Yr + 2 Mos + 2 Wks).",
        ),
        (
            "FLEXIBLE QUOTA CYCLES",
            "Set quote caps Per Week, Per Month, Per Year, Custom Days, or Unlimited volume.",
        ),
        (
            "PRO, ENGINEER OR SELLER",
            "Activate 1 trade, a bundle, all 25 verticals, or a full Seller shop & inventory storefront.",
        ),
        (
            "TRUST & TEAM ACCESS",
            "Seat 1 phone or multi-device teams. Build trust via verified device-ID & peer ratings.",
        ),
    ]

    fx_gap_x = 8.0
    fx_gap_y = 5.5
    fx_w = (CONTENT_W - fx_gap_x) / 2.0
    fx_h = 46.5
    for idx, (ftitle, fbody) in enumerate(flex_items):
        col = idx % 2
        row = idx // 2
        fx = MARGIN_X + col * (fx_w + fx_gap_x)
        fy = y_flex + row * (fx_h + fx_gap_y)
        c.rounded_rect(fx, fy, fx_w, fx_h, r=3.5, fill=C_WHITE, stroke=C_BORDER, line_w=0.65)
        c.rounded_rect(fx + 6.0, fy + 6.0, 4.5, 9.0, r=1.0, fill=C_NAVY_SLATE)
        c.text(fx + 14.0, fy + 12.6, ftitle, size=5.95, bold=True, color=C_NAVY_SLATE)
        c.wrapped_text(fx + 7.0, fy + 22.8, fbody, max_w=fx_w - 15.0, size=5.7, leading=7.7, color=C_SLATE, max_lines=3)

    # 5. Bottom Marketing CTA Footer
    c.contact_footer(521.0, right_caption="ARTISANS * ENGINEERS * SELLERS")
    return c.cmds


def generate_pdf(output_pdf: Path) -> None:
    output_pdf.parent.mkdir(parents=True, exist_ok=True)
    front_cmds = "\n".join(build_front_face())
    back_cmds = "\n".join(build_back_face())

    ps_content = f"""%!PS-Adobe-3.0
%%BoundingBox: 0 0 {int(PAGE_W)} {int(PAGE_H)}
%%Pages: 2
%%EndComments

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

    with tempfile.TemporaryDirectory() as tmp_dir:
        tmp_path = Path(tmp_dir)
        tmp_ps = tmp_path / "flyer.ps"
        fontmap = tmp_path / "Fontmap"
        tmp_ps.write_text(ps_content, encoding="utf-8")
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
    target = root / "public" / "Quote_Ridge_Marketing_Flyer.pdf"
    generate_pdf(target)
    print(f"Generated {target} ({target.stat().st_size} bytes)")
