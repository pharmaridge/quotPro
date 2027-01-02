# AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
"""
Generates the complete SiteSabi multi-format, multi-size marketing flyer suite:
  - public/SiteSabi_Marketing_Flyer.pdf            (A5 2-sided primary handout)
  - public/flyers/SiteSabi_Flyer_A4_Master.pdf     (A4 2-page master poster/brochure)
  - public/flyers/SiteSabi_Flyer_A5_TwoSided.pdf   (A5 2-sided handout copy)
  - public/flyers/SiteSabi_Flyer_A6_Pocket.pdf     (A6 2-sided pocket/counter card)
  - public/flyers/SiteSabi_Flyer_Square_1080x1080.{pdf,png}
  - public/flyers/SiteSabi_Flyer_Story_9x16.{pdf,png}
  - public/flyers/SiteSabi_Flyer_Banner_1200x628.{pdf,png}

Embeds only the SiteSabi logo mark and human-free architectural hero images
(hero_service_space.jpg, hero_materials_market.jpg, hero_site_tools.jpg).
"""

from pathlib import Path
import shutil
import subprocess
import tempfile

# SiteSabi Emerald & Brass palette (RGB 0..1) — exact app/PWA tokens
C_EMERALD    = (0.047, 0.349, 0.224)   # #0C5939
C_EMERALD_DK = (0.027, 0.224, 0.141)   # #073924
C_EMERALD_MD = (0.075, 0.420, 0.275)   # #136B46
C_EMERALD_LT = (0.145, 0.490, 0.360)   # #257D5C
C_BRASS      = (0.898, 0.663, 0.235)   # #E5A93C
C_BRASS_LT   = (0.996, 0.960, 0.865)   # #FEF5DD
C_BRASS_DK   = (0.588, 0.388, 0.055)   # #96630E
C_INK        = (0.086, 0.133, 0.106)   # #16221B
C_SLATE      = (0.215, 0.295, 0.268)   # #374B44
C_MUTED      = (0.380, 0.460, 0.430)   # #61756E
C_BORDER     = (0.780, 0.842, 0.815)   # #C7D7D0
C_MINT       = (0.957, 0.949, 0.925)   # #F4F2EC warm limestone surface
C_MINT_2     = (0.910, 0.945, 0.925)   # #E8F1EC soft emerald mist
C_WHITE      = (1.0, 1.0, 1.0)

VERTICALS_25 = [
    "Aluminum", "Welding", "Blockwork", "Iron Bending", "Roofing & Wood",
    "Electrical", "Plumbing", "Solar & Inverter", "Tiling", "P.O.P. Ceiling",
    "Painting", "Interlock", "HVAC / AC", "Security / CCTV", "Carpentry",
    "Glass & Shower", "Borehole", "Waterproofing", "Scaffolding", "Excavation",
    "Concrete Slab", "Fence & Gate", "Architecture", "Site Engineering", "Survey & Geotech",
]

ARTISAN_ROWS = [
    ("Public Profile & DP", "DP kept + Ratings", "Verified Pro Badge"),
    ("Live Material Price Map", "Browse live prices", "Browse + Price Alerts"),
    ("BOQ Quotes (3 Modes)", "2 quotes/mo (Free)", "Unlimited + Logo PDF"),
    ("Work Sample Photos", "Blurred on Free", "HD Unblurred Portfolio"),
    ("Tool & Equipment Lease", "Browse & rent", "List tools for lease"),
]

SHOP_ROWS = [
    ("Map Pin & Shop Profile", "Included Forever", "Highlighted Pin"),
    ("Price Lists & Discounts", "Item/%/N + 7.5% VAT", "PDF + WhatsApp Share"),
    ("Live Price Updates", "Unlimited updates", "Unlimited + Bulk CSV"),
    ("Local Search Priority", "By distance / GPS", "Pinned Top of Category"),
    ("Flash Deals & Promos", "Standard listing", "Post Flash Deals"),
]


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
        .replace("\u2605", "*")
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


def approx_w(text: str, size: float, bold: bool = False) -> float:
    wide = set("MWGOQD@&%mw")
    narrow = set("ilIjtfr1.,:;!'|()/- ")
    f = 0.65 if bold else 0.59
    total = 0.0
    for ch in text:
        if ch in wide:
            total += size * f * 1.40
        elif ch in narrow:
            total += size * f * 0.58
        elif ch.isupper():
            total += size * f * 1.24
        else:
            total += size * f * 1.02
    return total


def wrap(text: str, max_w: float, size: float, bold: bool = False) -> list[str]:
    words = text.split()
    if not words:
        return [""]
    lines, cur = [], words[0]
    for w in words[1:]:
        cand = f"{cur} {w}"
        if approx_w(cand, size, bold) <= max_w:
            cur = cand
        else:
            lines.append(cur)
            cur = w
    lines.append(cur)
    return lines


def rgb(c) -> str:
    return f"{c[0]:.3f} {c[1]:.3f} {c[2]:.3f} setrgbcolor"


def img_to_hex(img_path: Path, pw: int, ph: int, tmp: Path, tag: str) -> str:
    raw = tmp / f"{tag}.rgb"
    subprocess.run(
        [
            "convert", str(img_path),
            "-resize", f"{pw}x{ph}^",
            "-gravity", "center",
            "-extent", f"{pw}x{ph}",
            "-background", "#0C5939",
            "-alpha", "remove", "-alpha", "off",
            "-depth", "8", f"rgb:{raw}",
        ],
        check=True,
    )
    h = raw.read_bytes().hex().upper()
    return "\n".join(h[i:i + 120] for i in range(0, len(h), 120))


PREAMBLE = """%!PS-Adobe-3.0
/F_R { /DejaVuSans findfont exch scalefont setfont } bind def
/F_B { /DejaVuSans-Bold findfont exch scalefont setfont } bind def
/rect {
  4 dict begin /h exch def /w exch def /y exch def /x exch def
  newpath x y moveto w 0 rlineto 0 h rlineto w neg 0 rlineto closepath end
} bind def
/rrect {
  5 dict begin /r exch def /h exch def /w exch def /y exch def /x exch def
  newpath x r add y moveto
  x w add y x w add y h add r arct
  x w add y h add x y h add r arct
  x y h add x y r arct
  x y x w add y r arct closepath end
} bind def
/showL { 3 1 roll moveto show } bind def
/showC {
  3 dict begin /s exch def /y exch def /cx exch def
  cx s stringwidth pop 2 div sub y moveto s show end
} bind def
/showR {
  3 dict begin /s exch def /y exch def /rx exch def
  rx s stringwidth pop sub y moveto s show end
} bind def
/draw_img {
  7 dict begin
  /hex exch def /ph exch def /pw exch def
  /dh exch def /dw exch def /y exch def /x exch def
  gsave x y translate dw dh scale
  pw ph 8 [pw 0 0 ph neg 0 ph] hex false 3 colorimage
  grestore end
} bind def
"""


def write_pdf(out_pdf: Path, page_w: float, page_h: float, images: dict, pages: list[list[str]], tmp: Path, png_out: Path | None = None, png_px: tuple[int, int] | None = None):
    lines = [PREAMBLE, f"<< /PageSize [{page_w:.1f} {page_h:.1f}] >> setpagedevice"]
    for name, (pw, ph, hx) in images.items():
        lines.append(f"/IMG_{name} <\n{hx}\n> def")
    for idx, cmds in enumerate(pages, 1):
        lines.append(f"%%Page: {idx} {idx}")
        lines.extend(cmds)
        lines.append("showpage")
    lines.append("%%EOF\n")
    ps_file = tmp / f"{out_pdf.stem}.ps"
    ps_file.write_text("\n".join(lines), encoding="ascii")
    out_pdf.parent.mkdir(parents=True, exist_ok=True)
    subprocess.run(
        [
            "gs", "-dBATCH", "-dNOPAUSE", "-dSAFER",
            "-sDEVICE=pdfwrite", "-dCompatibilityLevel=1.5",
            "-dPDFSETTINGS=/prepress", "-dEmbedAllFonts=true", "-dSubsetFonts=true",
            f"-sOutputFile={out_pdf}", str(ps_file),
        ],
        check=True,
    )
    if png_out and png_px:
        rx = png_px[0] / (page_w / 72.0)
        ry = png_px[1] / (page_h / 72.0)
        subprocess.run(
            [
                "gs", "-dBATCH", "-dNOPAUSE", "-dSAFER",
                "-sDEVICE=png16m", f"-r{rx:.2f}x{ry:.2f}",
                "-dFirstPage=1", "-dLastPage=1",
                f"-sOutputFile={png_out}", str(out_pdf),
            ],
            check=True,
        )


def img_cmd(name: str, images: dict, x: float, y: float, w: float, h: float, radius: float = 0.0) -> str:
    pw, ph, _ = images[name]
    if radius > 0:
        return f"gsave {x:.1f} {y:.1f} {w:.1f} {h:.1f} {radius:.1f} rrect clip {x:.1f} {y:.1f} {w:.1f} {h:.1f} {pw} {ph} IMG_{name} draw_img grestore"
    return f"{x:.1f} {y:.1f} {w:.1f} {h:.1f} {pw} {ph} IMG_{name} draw_img"


def draw_text_block(out: list[str], text: str, x: float, y_top: float, max_w: float, size: float, col, bold: bool = False, lh_mult: float = 1.32) -> float:
    font = "F_B" if bold else "F_R"
    lh = size * lh_mult
    y = y_top
    for para in text.split("\n"):
        lines = wrap(para, max_w, size, bold) if para.strip() else [""]
        for ln in lines:
            out.append(f"{size:.1f} {font} {rgb(col)} {x:.1f} {y - size:.1f} ({ps_escape(ln)}) showL")
            y -= lh
    return y


def draw_plan_table(out: list[str], title: str, badge: str, rows: list[tuple[str, str, str]], x: float, y_top: float, w: float, row_h: float, font_sz: float, col_headers: tuple[str, str, str]) -> float:
    hdr_h = row_h + 4.0
    total_h = 20.0 + hdr_h + len(rows) * row_h
    bot = y_top - total_h
    # Card shell
    out.append(f"{rgb(C_WHITE)} {x:.1f} {bot:.1f} {w:.1f} {total_h:.1f} 6 rrect fill")
    out.append(f"0.7 setlinewidth {rgb(C_BORDER)} {x:.1f} {bot:.1f} {w:.1f} {total_h:.1f} 6 rrect stroke")
    # Title bar
    out.append(f"{rgb(C_EMERALD)} {x:.1f} {y_top - 20:.1f} {w:.1f} 20 6 rrect fill")
    out.append(f"{rgb(C_EMERALD)} {x:.1f} {y_top - 20:.1f} {w:.1f} 7 rect fill")
    out.append(f"{font_sz + 0.9:.1f} F_B {rgb(C_WHITE)} {x + 8:.1f} {y_top - 13.5:.1f} ({ps_escape(title)}) showL")
    bw = approx_w(badge, font_sz - 0.8, True) + 12
    out.append(f"{rgb(C_BRASS)} {x + w - bw - 6:.1f} {y_top - 16.5:.1f} {bw:.1f} 13 6.5 rrect fill")
    out.append(f"{font_sz - 0.8:.1f} F_B {rgb(C_EMERALD_DK)} {x + w - bw/2 - 6:.1f} {y_top - 12.0:.1f} ({ps_escape(badge)}) showC")
    # Column headers
    hy = y_top - 20.0
    c1, c2, c3 = w * 0.40, w * 0.28, w * 0.32
    out.append(f"{rgb(C_MINT_2)} {x:.1f} {hy - hdr_h:.1f} {w:.1f} {hdr_h:.1f} rect fill")
    out.append(f"{font_sz - 0.4:.1f} F_B {rgb(C_EMERALD_DK)} {x + 7:.1f} {hy - hdr_h + 5.5:.1f} ({ps_escape(col_headers[0])}) showL")
    out.append(f"{font_sz - 0.4:.1f} F_B {rgb(C_EMERALD_DK)} {x + c1 + 5:.1f} {hy - hdr_h + 5.5:.1f} ({ps_escape(col_headers[1])}) showL")
    out.append(f"{font_sz - 0.4:.1f} F_B {rgb(C_BRASS_DK)} {x + c1 + c2 + 5:.1f} {hy - hdr_h + 5.5:.1f} ({ps_escape(col_headers[2])}) showL")
    cy = hy - hdr_h
    for i, (feat, free_v, pro_v) in enumerate(rows):
        if i % 2 == 1:
            out.append(f"{rgb(C_MINT)} {x + 0.5:.1f} {cy - row_h:.1f} {w - 1:.1f} {row_h:.1f} rect fill")
        out.append(f"0.4 setlinewidth {rgb(C_BORDER)} newpath {x:.1f} {cy - row_h:.1f} moveto {x + w:.1f} {cy - row_h:.1f} lineto stroke")
        ty = cy - row_h / 2 - font_sz / 2 + 1.2
        out.append(f"{font_sz - 0.2:.1f} F_B {rgb(C_INK)} {x + 7:.1f} {ty:.1f} ({ps_escape(feat)}) showL")
        out.append(f"{font_sz - 0.4:.1f} F_R {rgb(C_SLATE)} {x + c1 + 5:.1f} {ty:.1f} ({ps_escape(free_v)}) showL")
        out.append(f"{font_sz - 0.4:.1f} F_B {rgb(C_EMERALD)} {x + c1 + c2 + 5:.1f} {ty:.1f} ({ps_escape(pro_v)}) showL")
        cy -= row_h
    return bot


# ------------------------------------------------------------------
# 1. A4 MASTER BROCHURE / POSTER (595 x 842 pt, 2 pages)
# ------------------------------------------------------------------
def build_a4_master(out_pdf: Path, images: dict, tmp: Path):
    W, H, MX = 595.0, 842.0, 28.0
    CW = W - 2 * MX

    # PAGE 1: Hero + Value Props + Portals + Highlights
    p1 = [f"{rgb(C_MINT)} 0 0 {W:.1f} {H:.1f} rect fill"]
    # Full-bleed emerald hero panel with architectural photo on right
    hero_h = 266.0
    hy = H - hero_h
    p1.append(f"{rgb(C_EMERALD_DK)} 0 {hy:.1f} {W:.1f} {hero_h:.1f} rect fill")
    p1.append(img_cmd("service", images, 0, hy, W, hero_h))
    # Dark left/bottom overlay strips emulated with clean solid emerald card + border
    p1.append(f"{rgb(C_EMERALD_DK)} 0 {hy:.1f} 360 {hero_h:.1f} rect fill")
    p1.append(f"{rgb(C_BRASS)} 356 {hy:.1f} 4 {hero_h:.1f} rect fill")
    p1.append(f"{rgb(C_BRASS)} 0 {hy:.1f} {W:.1f} 5 rect fill")
    # Logo + Brand
    p1.append(img_cmd("logo", images, MX, H - 72, 42, 42, 9))
    p1.append(f"1.0 setlinewidth {rgb(C_BRASS)} {MX:.1f} {H - 72:.1f} 42 42 9 rrect stroke")
    p1.append(f"18.0 F_B {rgb(C_WHITE)} {MX + 52:.1f} {H - 52:.1f} (SiteSabi) showL")
    p1.append(f"7.5 F_B {rgb(C_BRASS)} {MX + 52:.1f} {H - 65:.1f} (NIGERIA CONSTRUCTION MARKETPLACE) showL")
    # Eyebrow pill
    p1.append(f"{rgb(C_EMERALD_MD)} {MX:.1f} {H - 104:.1f} 198 18 9 rrect fill")
    p1.append(f"7.2 F_B {rgb(C_BRASS)} {MX + 10:.1f} {H - 98:.1f} (SERVICE SPACE  *  MATERIALS MARKET) showL")
    # Big headline
    draw_text_block(p1, "Build Smarter. Quote Faster. Buy Closer.", MX, H - 116, 315, 25.0, C_WHITE, bold=True, lh_mult=1.12)
    draw_text_block(
        p1,
        "Connect directly with verified Artisans, Engineers, and Building-Material Shops across Nigeria. Filter by vertical or GPS coordinates, draft branded PDF quotes, and call or WhatsApp directly.",
        MX, H - 178, 314, 8.8, (0.85, 0.93, 0.90), bold=False, lh_mult=1.34
    )
    # CTA pill row
    p1.append(f"{rgb(C_BRASS)} {MX:.1f} {hy + 18:.1f} 145 22 11 rrect fill")
    p1.append(f"8.0 F_B {rgb(C_EMERALD_DK)} {MX + 72.5:.1f} {hy + 26:.1f} (ANDROID APP & WEB PWA) showC")
    p1.append(f"{rgb(C_EMERALD_MD)} {MX + 153:.1f} {hy + 18:.1f} 130 22 11 rrect fill")
    p1.append(f"8.0 F_B {rgb(C_WHITE)} {MX + 218:.1f} {hy + 26:.1f} (DIRECT WHATSAPP & CALL) showC")

    # 3 Stat KPI Pills
    y = hy - 18.0
    gap = 10.0
    kw = (CW - 2 * gap) / 3.0
    stats = [
        ("25 Trades", "Building & engineering verticals"),
        ("GPS Nearest", "Filter shops & pros by distance"),
        ("Zero Fees", "Direct WhatsApp & Call deals"),
    ]
    for i, (num, sub) in enumerate(stats):
        sx = MX + i * (kw + gap)
        p1.append(f"{rgb(C_WHITE)} {sx:.1f} {y - 50:.1f} {kw:.1f} 50 8 rrect fill")
        p1.append(f"0.8 setlinewidth {rgb(C_BORDER)} {sx:.1f} {y - 50:.1f} {kw:.1f} 50 8 rrect stroke")
        p1.append(f"{rgb(C_BRASS)} {sx + 10:.1f} {y - 10:.1f} 24 3 1.5 rrect fill")
        p1.append(f"14.5 F_B {rgb(C_EMERALD)} {sx + 10:.1f} {y - 29:.1f} ({ps_escape(num)}) showL")
        p1.append(f"8.0 F_R {rgb(C_SLATE)} {sx + 10:.1f} {y - 42:.1f} ({ps_escape(sub)}) showL")

    y -= 66.0
    # Two-Column Feature Image Cards (Service Space & Materials Market)
    cw2 = (CW - 14.0) / 2.0
    card_h = 212.0
    cards = [
        (
            "service", "SERVICE SPACE", "Verified Artisans & Engineers",
            [
                "Dropdown filter for all 25 trade verticals",
                "Use GPS coordinates to sort nearest pros",
                "Instant WhatsApp & Call contact buttons",
                "Verified peer ratings (1 per user/device)",
                "Fast mobile BOQ & branded PDF quotes",
            ],
            MX,
        ),
        (
            "materials", "MATERIALS MARKET", "Live Building-Material Shops",
            [
                "Compare live cement, rod, tile & pipe prices",
                "Itemized Price Lists with discounts & 7.5% VAT",
                "Filter by State, LGA, Plaza or nearest GPS",
                "Highlighted pins & verified Flash Deals",
                "Bulk CSV price updates & A4 PDF export",
            ],
            MX + cw2 + 14.0,
        ),
    ]
    for img_k, eyebrow, title, pts, cx in cards:
        p1.append(f"{rgb(C_WHITE)} {cx:.1f} {y - card_h:.1f} {cw2:.1f} {card_h:.1f} 10 rrect fill")
        p1.append(f"0.8 setlinewidth {rgb(C_BORDER)} {cx:.1f} {y - card_h:.1f} {cw2:.1f} {card_h:.1f} 10 rrect stroke")
        p1.append(img_cmd(img_k, images, cx + 6, y - 96, cw2 - 12, 90, 6))
        p1.append(f"7.0 F_B {rgb(C_BRASS_DK)} {cx + 12:.1f} {y - 110:.1f} ({ps_escape(eyebrow)}) showL")
        p1.append(f"12.0 F_B {rgb(C_INK)} {cx + 12:.1f} {y - 125:.1f} ({ps_escape(title)}) showL")
        py = y - 140.0
        for pt in pts:
            p1.append(f"{rgb(C_EMERALD)} newpath {cx + 15:.1f} {py + 2.4:.1f} 2.0 0 360 arc fill")
            p1.append(f"8.0 F_R {rgb(C_SLATE)} {cx + 22:.1f} {py:.1f} ({ps_escape(pt)}) showL")
            py -= 13.5

    y -= card_h + 16.0
    # Wide Tool Exchange + Quote Engine Feature Strip
    strip_h = 128.0
    p1.append(f"{rgb(C_WHITE)} {MX:.1f} {y - strip_h:.1f} {CW:.1f} {strip_h:.1f} 10 rrect fill")
    p1.append(f"0.8 setlinewidth {rgb(C_BORDER)} {MX:.1f} {y - strip_h:.1f} {CW:.1f} {strip_h:.1f} 10 rrect stroke")
    p1.append(img_cmd("tools", images, MX + 8, y - strip_h + 8, 198, strip_h - 16, 7))
    tx = MX + 222.0
    p1.append(f"7.2 F_B {rgb(C_BRASS_DK)} {tx:.1f} {y - 20:.1f} (QUOTING, TOOL EXCHANGE & OFFLINE SYNC) showL")
    p1.append(f"13.5 F_B {rgb(C_EMERALD)} {tx:.1f} {y - 36:.1f} (Everything a Nigerian Site Needs) showL")
    draw_text_block(
        p1,
        "Pros build 3-mode BOQs (Full, Labor-Only, Materials-Only) offline. Shop owners issue itemized Price Lists with %/N discounts, optional 7.5% VAT & clean A4 PDFs. Rent or list gear in Peer Tool Leasing and connect via WhatsApp.",
        tx, y - 46, CW - 234, 8.0, C_SLATE, lh_mult=1.34
    )
    p1.append(f"{rgb(C_MINT_2)} {tx:.1f} {y - strip_h + 14:.1f} 96 17 8.5 rrect fill")
    p1.append(f"6.9 F_B {rgb(C_EMERALD_DK)} {tx + 48:.1f} {y - strip_h + 20:.1f} (OFFLINE-FIRST) showC")
    p1.append(f"{rgb(C_BRASS_LT)} {tx + 104:.1f} {y - strip_h + 14:.1f} 100 17 8.5 rrect fill")
    p1.append(f"6.9 F_B {rgb(C_BRASS_DK)} {tx + 154:.1f} {y - strip_h + 20:.1f} (BRANDED A4 PDFs) showC")
    p1.append(f"{rgb(C_MINT_2)} {tx + 212:.1f} {y - strip_h + 14:.1f} 96 17 8.5 rrect fill")
    p1.append(f"6.9 F_B {rgb(C_EMERALD_DK)} {tx + 260:.1f} {y - strip_h + 20:.1f} (DISCOUNT STUDIO) showC")

    y -= strip_h + 16.0
    # Bottom banner page 1
    p1.append(f"{rgb(C_EMERALD)} {MX:.1f} {26:.1f} {CW:.1f} 54 9 rrect fill")
    p1.append(f"11.0 F_B {rgb(C_WHITE)} {MX + 16:.1f} {56:.1f} (See Plans, Advert Tiers & All 25 Verticals on Page 2 ->) showL")
    p1.append(f"7.5 F_R {rgb(C_BRASS)} {MX + 16:.1f} {40:.1f} (30-Day Free Trial -> Forever Free  *  sitesabi.com  *  WA: 07043979846) showL")
    p1.append(f"7.0 F_R {rgb((0.78, 0.88, 0.84))} {W - MX - 14:.1f} {48:.1f} (SiteSabi  |  Page 1 of 2) showR")

    # PAGE 2: Plans + Advert Tiers + 25 Verticals + Direct Contact CTA
    p2 = [f"{rgb(C_MINT)} 0 0 {W:.1f} {H:.1f} rect fill"]
    p2.append(f"{rgb(C_EMERALD)} 0 {H - 68:.1f} {W:.1f} 68 rect fill")
    p2.append(f"{rgb(C_BRASS)} 0 {H - 72:.1f} {W:.1f} 4 rect fill")
    p2.append(img_cmd("logo", images, MX, H - 56, 36, 36, 7))
    p2.append(f"16.5 F_B {rgb(C_WHITE)} {MX + 46:.1f} {H - 36:.1f} (Plans, Growth & Advert Tiers) showL")
    p2.append(f"8.2 F_R {rgb(C_BRASS)} {MX + 46:.1f} {H - 50:.1f} (Transparent, flexible subscriptions engineered to grow with Nigerian contractors and shops.) showL")

    y = H - 88.0
    y = draw_plan_table(
        p2, "1. Artisans & Site Engineers (Mobile App + Web PWA)", "1-MONTH TRIAL",
        ARTISAN_ROWS, MX, y, CW, row_h=24.0, font_sz=8.4,
        col_headers=("Feature", "Free (After Trial)", "Pro Plan"),
    ) - 16.0

    y = draw_plan_table(
        p2, "2. Building-Material Shop Owners (Supply Side)", "GROWTH MAGNET",
        SHOP_ROWS, MX, y, CW, row_h=24.0, font_sz=8.4,
        col_headers=("Feature", "Free Forever", "Featured Shop"),
    ) - 16.0

    # Tiered Advert Subscriptions card
    adv_h = 114.0
    p2.append(f"{rgb(C_BRASS_LT)} {MX:.1f} {y - adv_h:.1f} {CW:.1f} {adv_h:.1f} 8 rrect fill")
    p2.append(f"0.9 setlinewidth {rgb(C_BRASS)} {MX:.1f} {y - adv_h:.1f} {CW:.1f} {adv_h:.1f} 8 rrect stroke")
    p2.append(f"10.5 F_B {rgb(C_EMERALD_DK)} {MX + 12:.1f} {y - 20:.1f} (3. Tiered Advert Subscriptions - Reach Active Buyers) showL")
    tiers = [
        ("Starter Vertical", "Target unregistered browsers inside one trade vertical (e.g. Cement, Solar, Roofing)."),
        ("All-Verticals Reach", "Display banners across Home Hero, Service Space, Materials Market & Tool Exchange."),
        ("Role-Targeted Ads", "Reach verified Artisans, Engineers, Material Shop Owners, or active Clients directly."),
        ("Geo-Targeted Campaigns", "Pin promotions to a specific State, LGA, Market or Plaza near your warehouse."),
    ]
    tw = (CW - 32.0) / 2.0
    for i, (tname, tdesc) in enumerate(tiers):
        col = i % 2
        row = i // 2
        tx = MX + 12 + col * (tw + 8)
        ty = y - 34 - row * 38
        p2.append(f"{rgb(C_WHITE)} {tx:.1f} {ty - 32:.1f} {tw:.1f} 32 5 rrect fill")
        p2.append(f"8.0 F_B {rgb(C_EMERALD)} {tx + 7:.1f} {ty - 12:.1f} ({ps_escape(tname)}) showL")
        draw_text_block(p2, tdesc, tx + 7, ty - 14, tw - 14, 6.9, C_SLATE, lh_mult=1.24)
    y -= adv_h + 16.0

    # All 25 Trade Verticals chip grid
    v_h = 152.0
    p2.append(f"{rgb(C_WHITE)} {MX:.1f} {y - v_h:.1f} {CW:.1f} {v_h:.1f} 8 rrect fill")
    p2.append(f"0.8 setlinewidth {rgb(C_BORDER)} {MX:.1f} {y - v_h:.1f} {CW:.1f} {v_h:.1f} 8 rrect stroke")
    p2.append(f"10.5 F_B {rgb(C_EMERALD)} {MX + 12:.1f} {y - 20:.1f} (All 25 Supported Building & Engineering Verticals) showL")
    cols, rows_n = 5, 5
    cw_v = (CW - 24.0 - (cols - 1) * 6.0) / cols
    for idx, vname in enumerate(VERTICALS_25):
        c, r = idx % cols, idx // cols
        vx = MX + 12 + c * (cw_v + 6.0)
        vy = y - 32 - r * 22.0
        p2.append(f"{rgb(C_MINT_2 if r % 2 == 0 else C_MINT)} {vx:.1f} {vy - 17:.1f} {cw_v:.1f} 17 4 rrect fill")
        p2.append(f"6.8 F_B {rgb(C_INK)} {vx + cw_v/2:.1f} {vy - 11.2:.1f} ({ps_escape(vname)}) showC")
    y -= v_h + 16.0

    # Tech trust strip (R2 + Cloudinary + Direct Contact)
    p2.append(f"{rgb(C_WHITE)} {MX:.1f} {y - 38:.1f} {CW:.1f} 38 7 rrect fill")
    p2.append(f"0.7 setlinewidth {rgb(C_BORDER)} {MX:.1f} {y - 38:.1f} {CW:.1f} 38 7 rrect stroke")
    p2.append(f"7.8 F_B {rgb(C_EMERALD)} {MX + 12:.1f} {y - 16:.1f} (BUILT FOR SPEED & RELIABILITY:) showL")
    p2.append(f"7.4 F_R {rgb(C_SLATE)} {MX + 12:.1f} {y - 29:.1f} (sitesabi.com  *  Offline Android App  *  Installable Web PWA  *  Zero-Egress R2 Media  *  Cloudinary Ad Banners) showL")
    y -= 52.0

    # Big CTA Footer Box
    cta_h = max(78.0, y - 24.0)
    p2.append(f"{rgb(C_EMERALD_DK)} {MX:.1f} {24:.1f} {CW:.1f} {cta_h:.1f} 10 rrect fill")
    p2.append(f"{rgb(C_BRASS)} {MX:.1f} {24:.1f} 6 {cta_h:.1f} rect fill")
    p2.append(f"14.0 F_B {rgb(C_WHITE)} {MX + 20:.1f} {24 + cta_h - 24:.1f} (Ready to List Your Shop, Skill or Advert on SiteSabi?) showL")
    p2.append(f"7.6 F_R {rgb((0.86, 0.93, 0.90))} {MX + 20:.1f} {24 + cta_h - 40:.1f} (Visit sitesabi.com or open the Android App and tap Contact Admin via WhatsApp or Call to activate.) showL")
    p2.append(f"{rgb(C_BRASS)} {MX + 20:.1f} {36:.1f} 188 22 11 rrect fill")
    p2.append(f"8.0 F_B {rgb(C_EMERALD_DK)} {MX + 114:.1f} {44:.1f} (WHATSAPP: 07043979846) showC")
    p2.append(f"{rgb(C_EMERALD_MD)} {MX + 216:.1f} {36:.1f} 165 22 11 rrect fill")
    p2.append(f"8.0 F_B {rgb(C_WHITE)} {MX + 298.5:.1f} {44:.1f} (CALL: 07019923947) showC")
    p2.append(f"7.0 F_R {rgb((0.76, 0.87, 0.83))} {W - MX - 14:.1f} {44:.1f} (sitesabi.com  |  Page 2 of 2) showR")

    write_pdf(out_pdf, W, H, images, [p1, p2], tmp)


# ------------------------------------------------------------------
# 2. A5 TWO-SIDED HANDOUT (420 x 595 pt, 2 pages)
# ------------------------------------------------------------------
def build_a5_handout(out_pdf: Path, images: dict, tmp: Path):
    W, H, MX = 420.0, 595.0, 18.0
    CW = W - 2 * MX

    p1 = [f"{rgb(C_MINT)} 0 0 {W:.1f} {H:.1f} rect fill"]
    hh = 196.0
    hy = H - hh
    p1.append(img_cmd("service", images, 0, hy, W, hh))
    p1.append(f"{rgb(C_EMERALD_DK)} 0 {hy:.1f} 274 {hh:.1f} rect fill")
    p1.append(f"{rgb(C_BRASS)} 270 {hy:.1f} 3.5 {hh:.1f} rect fill")
    p1.append(f"{rgb(C_BRASS)} 0 {hy:.1f} {W:.1f} 4 rect fill")
    p1.append(img_cmd("logo", images, MX, H - 56, 36, 36, 8))
    p1.append(f"15.5 F_B {rgb(C_WHITE)} {MX + 44:.1f} {H - 36:.1f} (SiteSabi) showL")
    p1.append(f"6.5 F_B {rgb(C_BRASS)} {MX + 44:.1f} {H - 48:.1f} (SERVICE SPACE  *  MATERIALS MARKET) showL")
    draw_text_block(p1, "Build Smarter.\nQuote Faster.\nBuy Closer.", MX, H - 68, 240, 20.0, C_WHITE, True, 1.12)
    draw_text_block(p1, "Nigeria's unified construction marketplace linking Clients, Artisans, Engineers & Material Shops with GPS nearest search.", MX, H - 140, 236, 7.8, (0.85, 0.93, 0.90), False, 1.32)

    y = hy - 14.0
    # Mini image pair
    cw2 = (CW - 10.0) / 2.0
    p1.append(f"{rgb(C_WHITE)} {MX:.1f} {y - 146:.1f} {cw2:.1f} 146 8 rrect fill")
    p1.append(f"0.6 setlinewidth {rgb(C_BORDER)} {MX:.1f} {y - 146:.1f} {cw2:.1f} 146 8 rrect stroke")
    p1.append(img_cmd("service", images, MX + 5, y - 70, cw2 - 10, 65, 5))
    p1.append(f"9.5 F_B {rgb(C_EMERALD)} {MX + 9:.1f} {y - 84:.1f} (Service Space) showL")
    draw_text_block(p1, "Dropdown filter across 25 trade verticals. Find rated pros nearest your GPS coordinates. Direct WhatsApp & Call.", MX + 9, y - 89, cw2 - 18, 7.2, C_SLATE, False, 1.32)

    rx = MX + cw2 + 10.0
    p1.append(f"{rgb(C_WHITE)} {rx:.1f} {y - 146:.1f} {cw2:.1f} 146 8 rrect fill")
    p1.append(f"0.6 setlinewidth {rgb(C_BORDER)} {rx:.1f} {y - 146:.1f} {cw2:.1f} 146 8 rrect stroke")
    p1.append(img_cmd("materials", images, rx + 5, y - 70, cw2 - 10, 65, 5))
    p1.append(f"9.5 F_B {rgb(C_EMERALD)} {rx + 9:.1f} {y - 84:.1f} (Materials Market) showL")
    draw_text_block(p1, "Live cement, rod, tile & electrical prices. Filter by State, LGA, Plaza or GPS nearest. Flash deals & bulk CSV.", rx + 9, y - 89, cw2 - 18, 7.2, C_SLATE, False, 1.32)

    y -= 158.0
    p1.append(f"{rgb(C_WHITE)} {MX:.1f} {y - 98:.1f} {CW:.1f} 98 8 rrect fill")
    p1.append(f"0.6 setlinewidth {rgb(C_BORDER)} {MX:.1f} {y - 98:.1f} {CW:.1f} 98 8 rrect stroke")
    p1.append(img_cmd("tools", images, MX + 6, y - 92, 134, 86, 5))
    p1.append(f"9.5 F_B {rgb(C_EMERALD)} {MX + 148:.1f} {y - 22:.1f} (BOQ Quotes, Price Lists & Tools) showL")
    draw_text_block(p1, "Pros build 3-mode BOQs offline. Sellers issue Price Lists with %/N discounts, 7.5% VAT & A4 PDFs. Rent or list tools peer-to-peer.", MX + 148, y - 28, CW - 156, 7.2, C_SLATE, False, 1.32)
    p1.append(f"{rgb(C_BRASS_LT)} {MX + 148:.1f} {y - 86:.1f} 126 16 8 rrect fill")
    p1.append(f"6.4 F_B {rgb(C_BRASS_DK)} {MX + 211:.1f} {y - 80.5:.1f} (ZERO FEES * SITESABI.COM) showC")

    y -= 110.0
    p1.append(f"{rgb(C_WHITE)} {MX:.1f} {y - 54:.1f} {CW:.1f} 54 7 rrect fill")
    p1.append(f"0.6 setlinewidth {rgb(C_BORDER)} {MX:.1f} {y - 54:.1f} {CW:.1f} 54 7 rrect stroke")
    pills = ["25 Verticals", "Discount Lists", "Tool Leasing", "GPS Nearest", "Flash Deals", "Web PWA"]
    pw_p = (CW - 16 - 5 * 5) / 6.0
    p1.append(f"7.0 F_B {rgb(C_EMERALD)} {MX + 8:.1f} {y - 15:.1f} (WHY BUILDERS CHOOSE SITESABI) showL")
    for i, lbl in enumerate(pills):
        px = MX + 8 + i * (pw_p + 5)
        p1.append(f"{rgb(C_MINT_2)} {px:.1f} {y - 44:.1f} {pw_p:.1f} 20 5 rrect fill")
        p1.append(f"5.6 F_B {rgb(C_EMERALD_DK)} {px + pw_p/2:.1f} {y - 36:.1f} ({ps_escape(lbl)}) showC")

    p1.append(f"{rgb(C_EMERALD)} {MX:.1f} 18 {CW:.1f} 42 8 rrect fill")
    p1.append(f"8.8 F_B {rgb(C_WHITE)} {MX + 12:.1f} 42 (Flip Over for Plans, Advert Tiers & Verticals ->) showL")
    p1.append(f"6.6 F_R {rgb(C_BRASS)} {MX + 12:.1f} 28 (sitesabi.com  *  Android App & Installable Web PWA  *  Page 1 of 2) showL")

    # PAGE 2
    p2 = [f"{rgb(C_MINT)} 0 0 {W:.1f} {H:.1f} rect fill"]
    p2.append(f"{rgb(C_EMERALD)} 0 {H - 52:.1f} {W:.1f} 52 rect fill")
    p2.append(f"{rgb(C_BRASS)} 0 {H - 55:.1f} {W:.1f} 3 rect fill")
    p2.append(img_cmd("logo", images, MX, H - 42, 28, 28, 6))
    p2.append(f"13.0 F_B {rgb(C_WHITE)} {MX + 36:.1f} {H - 27:.1f} (SiteSabi Plans & Advert Tiers) showL")
    p2.append(f"6.8 F_R {rgb(C_BRASS)} {MX + 36:.1f} {H - 39:.1f} (Free to start for everyone. Upgrade when you are ready to lead search.) showL")

    y = H - 66.0
    y = draw_plan_table(
        p2, "Artisans & Site Engineers", "1-MONTH TRIAL",
        ARTISAN_ROWS, MX, y, CW, row_h=20.0, font_sz=7.0,
        col_headers=("Feature", "Free (After Trial)", "Pro"),
    ) - 10.0

    y = draw_plan_table(
        p2, "Building-Material Shop Owners", "FREE FOREVER",
        SHOP_ROWS, MX, y, CW, row_h=20.0, font_sz=7.0,
        col_headers=("Feature", "Free Forever", "Featured Shop"),
    ) - 10.0

    # Advert box
    p2.append(f"{rgb(C_BRASS_LT)} {MX:.1f} {y - 72:.1f} {CW:.1f} 72 6 rrect fill")
    p2.append(f"0.7 setlinewidth {rgb(C_BRASS)} {MX:.1f} {y - 72:.1f} {CW:.1f} 72 6 rrect stroke")
    p2.append(f"8.2 F_B {rgb(C_EMERALD_DK)} {MX + 9:.1f} {y - 16:.1f} (Tiered Advert Subscriptions) showL")
    draw_text_block(
        p2,
        "* Vertical Ads: Target unregistered browsers in a single vertical or all verticals.\n"
        "* Role Targeting: Reach Artisans, Engineers, Material Shop Owners, or active Clients.\n"
        "* Location Targeting: Focus banners on a specific State, LGA, Market, or Plaza.",
        MX + 9, y - 22, CW - 18, 6.7, C_INK, False, 1.48
    )
    y -= 82.0

    # 25 verticals compact grid
    p2.append(f"{rgb(C_WHITE)} {MX:.1f} {y - 110:.1f} {CW:.1f} 110 6 rrect fill")
    p2.append(f"0.6 setlinewidth {rgb(C_BORDER)} {MX:.1f} {y - 110:.1f} {CW:.1f} 110 6 rrect stroke")
    p2.append(f"8.2 F_B {rgb(C_EMERALD)} {MX + 9:.1f} {y - 16:.1f} (All 25 Trade Verticals Supported) showL")
    cols = 5
    cv = (CW - 18 - (cols - 1) * 4) / cols
    for idx, v in enumerate(VERTICALS_25):
        c, r = idx % cols, idx // cols
        vx = MX + 9 + c * (cv + 4)
        vy = y - 24 - r * 16.5
        p2.append(f"{rgb(C_MINT_2 if r % 2 == 0 else C_MINT)} {vx:.1f} {vy - 13:.1f} {cv:.1f} 13 3 rrect fill")
        p2.append(f"5.3 F_B {rgb(C_INK)} {vx + cv/2:.1f} {vy - 8.5:.1f} ({ps_escape(v)}) showC")

    # CTA
    p2.append(f"{rgb(C_EMERALD_DK)} {MX:.1f} 18 {CW:.1f} 66 8 rrect fill")
    p2.append(f"{rgb(C_BRASS)} {MX:.1f} 18 4.5 66 rect fill")
    p2.append(f"10.0 F_B {rgb(C_WHITE)} {MX + 14:.1f} 66 (Activate Your Shop, Skill or Advert Today) showL")
    p2.append(f"6.9 F_R {rgb((0.84, 0.92, 0.89))} {MX + 14:.1f} 53 (Direct contact inside SiteSabi via WhatsApp or Phone Call - zero instant-reply clutter.) showL")
    p2.append(f"{rgb(C_BRASS)} {MX + 14:.1f} 27 148 18 9 rrect fill")
    p2.append(f"6.7 F_B {rgb(C_EMERALD_DK)} {MX + 88:.1f} 33.5 (WA: 07043979846) showC")
    p2.append(f"{rgb(C_EMERALD_MD)} {MX + 170:.1f} 27 132 18 9 rrect fill")
    p2.append(f"6.7 F_B {rgb(C_WHITE)} {MX + 236:.1f} 33.5 (CALL: 07019923947) showC")
    p2.append(f"6.2 F_R {rgb((0.76, 0.86, 0.82))} {W - MX - 10:.1f} 33.5 (Page 2 of 2) showR")

    write_pdf(out_pdf, W, H, images, [p1, p2], tmp)


# ------------------------------------------------------------------
# 3. A6 POCKET / COUNTER CARD (298 x 420 pt, 2 pages)
# ------------------------------------------------------------------
def build_a6_pocket(out_pdf: Path, images: dict, tmp: Path):
    W, H, MX = 298.0, 420.0, 14.0
    CW = W - 2 * MX

    p1 = [f"{rgb(C_EMERALD_DK)} 0 0 {W:.1f} {H:.1f} rect fill"]
    p1.append(img_cmd("service", images, 0, H - 178, W, 178))
    p1.append(f"{rgb(C_EMERALD_DK)} 0 {H - 178:.1f} {W:.1f} 44 rect fill")
    p1.append(f"{rgb(C_BRASS)} 0 {H - 181:.1f} {W:.1f} 3 rect fill")
    p1.append(img_cmd("logo", images, MX, H - 171, 30, 30, 6))
    p1.append(f"13.5 F_B {rgb(C_WHITE)} {MX + 38:.1f} {H - 155:.1f} (SiteSabi) showL")
    p1.append(f"6.0 F_B {rgb(C_BRASS)} {MX + 38:.1f} {H - 166:.1f} (SERVICE SPACE  *  MATERIALS MARKET) showL")

    draw_text_block(p1, "Find Pros & Materials\nNearest Your Site.", MX, H - 196, CW, 17.5, C_WHITE, True, 1.15)
    draw_text_block(p1, "25 Building Trades  *  Live Shop Prices  *  GPS Nearest Search  *  Branded PDF Quotes  *  Direct WhatsApp & Call", MX, H - 248, CW, 8.2, C_BRASS, True, 1.38)

    y = 132.0
    p1.append(f"{rgb(C_EMERALD_MD)} {MX:.1f} {y - 70:.1f} {CW:.1f} 70 8 rrect fill")
    pts = [
        "Filter Service Space by trade vertical dropdown",
        "Compare live material prices by State, LGA & Plaza",
        "Free Forever for Building-Material Shops",
        "30-Day Free Trial -> Forever Free (DP kept)",
    ]
    py = y - 16
    for pt in pts:
        p1.append(f"{rgb(C_BRASS)} newpath {MX + 10:.1f} {py + 2.2:.1f} 1.8 0 360 arc fill")
        p1.append(f"7.0 F_R {rgb(C_WHITE)} {MX + 16:.1f} {py:.1f} ({ps_escape(pt)}) showL")
        py -= 14.5

    p1.append(f"{rgb(C_BRASS)} {MX:.1f} 20 {CW:.1f} 26 13 rrect fill")
    p1.append(f"7.8 F_B {rgb(C_EMERALD_DK)} {W/2:.1f} 30.5 (FLIP FOR PLANS & CONTACT ->) showC")

    # Back
    p2 = [f"{rgb(C_MINT)} 0 0 {W:.1f} {H:.1f} rect fill"]
    p2.append(f"{rgb(C_EMERALD)} 0 {H - 40:.1f} {W:.1f} 40 rect fill")
    p2.append(f"{rgb(C_BRASS)} 0 {H - 43:.1f} {W:.1f} 3 rect fill")
    p2.append(f"11.0 F_B {rgb(C_WHITE)} {MX:.1f} {H - 25:.1f} (Join SiteSabi Today) showL")
    p2.append(f"6.5 F_B {rgb(C_BRASS)} {W - MX:.1f} {H - 24:.1f} (SITESABI.COM) showR")

    y = H - 56.0
    cards = [
        ("ARTISANS & ENGINEERS", "30-Day Free Trial -> Forever Free/Pro", "All paid features unlocked for 30 days. Auto falls back to Forever Free (DP kept) or renew Pro for unlimited BOQs & HD samples."),
        ("MATERIAL SHOP OWNERS", "Free Forever -> Featured", "Map pin, live price updates & Discount Price Lists (%/N + 7.5% VAT + PDF). Upgrade for Top-of-Search pin & Flash Deals."),
        ("ADVERTISERS & BRANDS", "Tiered Ad Campaigns", "Target unregistered browsers, specific trade verticals, roles (Artisans/Engineers/Shops/Clients), or exact State, LGA & Plaza."),
    ]
    for title, tag, desc in cards:
        ch = 84.0
        p2.append(f"{rgb(C_WHITE)} {MX:.1f} {y - ch:.1f} {CW:.1f} {ch:.1f} 7 rrect fill")
        p2.append(f"0.6 setlinewidth {rgb(C_BORDER)} {MX:.1f} {y - ch:.1f} {CW:.1f} {ch:.1f} 7 rrect stroke")
        p2.append(f"{rgb(C_BRASS)} {MX + 8:.1f} {y - 10:.1f} 18 2.5 rect fill")
        p2.append(f"8.0 F_B {rgb(C_EMERALD)} {MX + 8:.1f} {y - 23:.1f} ({ps_escape(title)}) showL")
        p2.append(f"6.8 F_B {rgb(C_BRASS_DK)} {MX + 8:.1f} {y - 34:.1f} ({ps_escape(tag)}) showL")
        draw_text_block(p2, desc, MX + 8, y - 40, CW - 16, 6.9, C_SLATE, False, 1.32)
        y -= ch + 10.0

    p2.append(img_cmd("materials", images, MX, 66, CW, 48, 6))
    p2.append(f"{rgb(C_EMERALD_DK)} {MX:.1f} 14 {CW:.1f} 44 7 rrect fill")
    p2.append(f"8.2 F_B {rgb(C_BRASS)} {W/2:.1f} 42 (WHATSAPP / CALL TO ACTIVATE) showC")
    p2.append(f"6.6 F_R {rgb(C_WHITE)} {W/2:.1f} 27 (WA: 07043979846  *  Call: 07019923947  *  sitesabi.com) showC")

    write_pdf(out_pdf, W, H, images, [p1, p2], tmp)


# ------------------------------------------------------------------
# 4. SQUARE SOCIAL PROMO (540 x 540 pt -> 1080 x 1080 px PNG)
# ------------------------------------------------------------------
def build_square(out_pdf: Path, out_png: Path, images: dict, tmp: Path):
    W = H = 540.0
    MX = 30.0
    CW = W - 2 * MX

    p = [f"{rgb(C_EMERALD_DK)} 0 0 {W:.1f} {H:.1f} rect fill"]
    p.append(img_cmd("materials", images, 0, 260, W, 280))
    p.append(f"{rgb(C_BRASS)} 0 256 {W:.1f} 4 rect fill")
    # Floating logo badge top-left
    p.append(f"{rgb(C_EMERALD_DK)} {MX:.1f} {H - 78:.1f} 166 50 25 rrect fill")
    p.append(f"1.0 setlinewidth {rgb(C_BRASS)} {MX:.1f} {H - 78:.1f} 166 50 25 rrect stroke")
    p.append(img_cmd("logo", images, MX + 6, H - 72, 38, 38, 19))
    p.append(f"16.5 F_B {rgb(C_WHITE)} {MX + 52:.1f} {H - 52:.1f} (SiteSabi) showL")
    p.append(f"6.8 F_B {rgb(C_BRASS)} {MX + 52:.1f} {H - 64:.1f} (BUILD & QUOTE) showL")

    # Right top pill
    p.append(f"{rgb(C_BRASS)} {W - MX - 144:.1f} {H - 64:.1f} 144 26 13 rrect fill")
    p.append(f"8.0 F_B {rgb(C_EMERALD_DK)} {W - MX - 72:.1f} {H - 54:.1f} (25 TRADE VERTICALS) showC")

    # Bottom typography zone
    draw_text_block(p, "One App for Pros,\nShops & Live Prices.", MX, 238, CW, 30.0, C_WHITE, True, 1.12)
    draw_text_block(p, "Service Space  *  Materials Market  *  Price Lists & Discounts  *  Tool Leasing", MX, 154, CW, 9.8, C_BRASS, True, 1.3)
    draw_text_block(p, "Filter by State, LGA, Vertical or GPS. Issue discounted A4 PDF price lists & connect on WhatsApp - sitesabi.com", MX, 128, CW - 12, 10.0, (0.85, 0.93, 0.90), False, 1.38)

    p.append(f"{rgb(C_BRASS)} {MX:.1f} 32 232 38 19 rrect fill")
    p.append(f"10.5 F_B {rgb(C_EMERALD_DK)} {MX + 116:.1f} 47 (FREE FOREVER FOR SHOPS) showC")
    p.append(f"{rgb(C_EMERALD_MD)} {MX + 244:.1f} 32 236 38 19 rrect fill")
    p.append(f"9.6 F_B {rgb(C_WHITE)} {MX + 362:.1f} 47 (WA: 07043979846 * 30-DAY TRIAL) showC")

    write_pdf(out_pdf, W, H, images, [p], tmp, png_out=out_png, png_px=(1080, 1080))


# ------------------------------------------------------------------
# 5. STORY / WHATSAPP STATUS 9:16 (405 x 720 pt -> 1080 x 1920 px PNG)
# ------------------------------------------------------------------
def build_story(out_pdf: Path, out_png: Path, images: dict, tmp: Path):
    W, H, MX = 405.0, 720.0, 26.0
    CW = W - 2 * MX

    p = [f"{rgb(C_EMERALD_DK)} 0 0 {W:.1f} {H:.1f} rect fill"]
    p.append(img_cmd("service", images, 0, H - 290, W, 290))
    p.append(f"{rgb(C_BRASS)} 0 {H - 294:.1f} {W:.1f} 4 rect fill")

    # Top logo pill
    p.append(f"{rgb(C_EMERALD_DK)} {W/2 - 90:.1f} {H - 72:.1f} 180 46 23 rrect fill")
    p.append(f"1.0 setlinewidth {rgb(C_BRASS)} {W/2 - 90:.1f} {H - 72:.1f} 180 46 23 rrect stroke")
    p.append(img_cmd("logo", images, W/2 - 83, H - 67, 36, 36, 18))
    p.append(f"16.0 F_B {rgb(C_WHITE)} {W/2 - 38:.1f} {H - 49:.1f} (SiteSabi) showL")
    p.append(f"6.4 F_B {rgb(C_BRASS)} {W/2 - 38:.1f} {H - 60:.1f} (NIGERIA MARKET) showL")

    draw_text_block(p, "Build Smarter.\nQuote Faster.\nBuy Closer.", MX, 404, CW, 27.5, C_WHITE, True, 1.12)
    draw_text_block(p, "SERVICE SPACE  *  MATERIALS MARKET", MX, 294, CW, 9.5, C_BRASS, True)

    feats = [
        ("25 Trade Verticals", "Dropdown & shortcut filters in Service Space"),
        ("Discount Price Lists", "Item/%/N reductions, 7.5% VAT & A4 PDF"),
        ("Peer Tool Leasing", "Rent or buy site gear from fellow pros"),
        ("Direct WhatsApp & Call", "Instant connection, zero middlemen"),
    ]
    fy = 266.0
    for t, s in feats:
        p.append(f"{rgb(C_EMERALD_MD)} {MX:.1f} {fy - 36:.1f} {CW:.1f} 36 8 rrect fill")
        p.append(f"{rgb(C_BRASS)} {MX + 10:.1f} {fy - 24:.1f} 4 12 2 rrect fill")
        p.append(f"9.6 F_B {rgb(C_WHITE)} {MX + 22:.1f} {fy - 16:.1f} ({ps_escape(t)}) showL")
        p.append(f"7.5 F_R {rgb((0.83, 0.92, 0.88))} {MX + 22:.1f} {fy - 28:.1f} ({ps_escape(s)}) showL")
        fy -= 44.0

    p.append(f"{rgb(C_BRASS)} {MX:.1f} 38 {CW:.1f} 36 18 rrect fill")
    p.append(f"9.6 F_B {rgb(C_EMERALD_DK)} {W/2:.1f} 52 (OPEN SITESABI.COM  *  ANDROID & WEB PWA) showC")
    p.append(f"6.7 F_R {rgb((0.76, 0.87, 0.82))} {W/2:.1f} 20 (30-Day Trial -> Forever Free  *  WA: 07043979846  *  Call: 07019923947) showC")

    write_pdf(out_pdf, W, H, images, [p], tmp, png_out=out_png, png_px=(1080, 1920))


# ------------------------------------------------------------------
# 6. LANDSCAPE BANNER (600 x 314 pt -> 1200 x 628 px PNG)
# ------------------------------------------------------------------
def build_banner(out_pdf: Path, out_png: Path, images: dict, tmp: Path):
    W, H, MX = 600.0, 314.0, 28.0
    p = [f"{rgb(C_EMERALD_DK)} 0 0 {W:.1f} {H:.1f} rect fill"]
    p.append(img_cmd("service", images, 300, 0, 300, H))
    p.append(f"{rgb(C_BRASS)} 296 0 4 {H:.1f} rect fill")
    p.append(f"{rgb(C_BRASS)} 0 0 {W:.1f} 4 rect fill")

    # Secondary inset photo badge on right side
    p.append(img_cmd("tools", images, 412, 22, 166, 94, 8))
    p.append(f"1.2 setlinewidth {rgb(C_BRASS)} 412 22 166 94 8 rrect stroke")

    p.append(img_cmd("logo", images, MX, H - 68, 42, 42, 9))
    p.append(f"1.0 setlinewidth {rgb(C_BRASS)} {MX:.1f} {H - 68:.1f} 42 42 9 rrect stroke")
    p.append(f"19.0 F_B {rgb(C_WHITE)} {MX + 52:.1f} {H - 47:.1f} (SiteSabi) showL")
    p.append(f"7.0 F_B {rgb(C_BRASS)} {MX + 52:.1f} {H - 60:.1f} (SERVICE SPACE  *  MATERIALS MARKET) showL")

    draw_text_block(p, "Build Smarter.\nQuote Faster.\nBuy Closer.", MX, H - 90, 250, 24.0, C_WHITE, True, 1.12)
    draw_text_block(p, "25 Trade Verticals  *  Discount Price Lists\nPeer Tool Leasing  *  Branded A4 PDF Quotes", MX, H - 190, 244, 8.8, C_BRASS, True, 1.38)

    p.append(f"{rgb(C_BRASS)} {MX:.1f} 32 162 28 14 rrect fill")
    p.append(f"7.6 F_B {rgb(C_EMERALD_DK)} {MX + 81:.1f} 43 (WA: 07043979846) showC")
    p.append(f"{rgb(C_EMERALD_MD)} {MX + 168:.1f} 32 118 28 14 rrect fill")
    p.append(f"7.6 F_B {rgb(C_WHITE)} {MX + 227:.1f} 43 (sitesabi.com) showC")

    write_pdf(out_pdf, W, H, images, [p], tmp, png_out=out_png, png_px=(1200, 628))


def main():
    root = Path(__file__).resolve().parent.parent
    dr = root / "app/src/main/res/drawable"
    out_dir = root / "public/flyers"
    out_dir.mkdir(parents=True, exist_ok=True)

    with tempfile.TemporaryDirectory() as tmp_s:
        tmp = Path(tmp_s)
        images = {
            "logo": (128, 128, img_to_hex(dr / "sitesabi_logo.png", 128, 128, tmp, "logo")),
            "service": (480, 270, img_to_hex(dr / "hero_service_space.jpg", 480, 270, tmp, "service")),
            "materials": (480, 270, img_to_hex(dr / "hero_materials_market.jpg", 480, 270, tmp, "materials")),
            "tools": (420, 236, img_to_hex(dr / "hero_site_tools.jpg", 420, 236, tmp, "tools")),
        }

        build_a4_master(out_dir / "SiteSabi_Flyer_A4_Master.pdf", images, tmp)
        a5_path = out_dir / "SiteSabi_Flyer_A5_TwoSided.pdf"
        build_a5_handout(a5_path, images, tmp)
        shutil.copy2(a5_path, root / "public/SiteSabi_Marketing_Flyer.pdf")
        build_a6_pocket(out_dir / "SiteSabi_Flyer_A6_Pocket.pdf", images, tmp)
        build_square(out_dir / "SiteSabi_Flyer_Square_1080x1080.pdf", out_dir / "SiteSabi_Flyer_Square_1080x1080.png", images, tmp)
        build_story(out_dir / "SiteSabi_Flyer_Story_9x16.pdf", out_dir / "SiteSabi_Flyer_Story_9x16.png", images, tmp)
        build_banner(out_dir / "SiteSabi_Flyer_Banner_1200x628.pdf", out_dir / "SiteSabi_Flyer_Banner_1200x628.png", images, tmp)

    print("Generated SiteSabi marketing flyer suite in public/flyers/ and updated public/SiteSabi_Marketing_Flyer.pdf")


if __name__ == "__main__":
    main()
