# AGENT PROTOCOL: Read /AGENTS.md and mapped module-*.md knowledge files before making any fix or modification.
"""
Generates printable, copy-paste-ready A4 PDF deployment guides into /docs/:
  1. docs/SiteSabi_Cloudflare_Deployment_Guide.pdf
  2. docs/SiteSabi_PlayStore_Deployment_Guide.pdf

Uses pure Ghostscript vector PostScript output with DejaVuSans & DejaVuSansMono
fonts and the embedded SiteSabi logo mark. Zero external Python packages required.
"""

from pathlib import Path
import subprocess
import tempfile

# A4 dimensions (210mm x 297mm = 595 x 842 pt)
PAGE_W = 595.0
PAGE_H = 842.0
MARGIN_X = 38.0
CONTENT_W = PAGE_W - 2.0 * MARGIN_X
TOP_Y = PAGE_H - 42.0
BOTTOM_Y = 42.0

# SiteSabi Emerald & Brass palette (RGB 0..1)
C_EMERALD    = (0.031, 0.278, 0.196)   # #084732
C_EMERALD_DK = (0.020, 0.165, 0.118)   # #052A1E
C_EMERALD_LT = (0.075, 0.380, 0.275)   # #136146
C_BRASS      = (0.961, 0.620, 0.043)   # #F59E0B
C_BRASS_DK   = (0.706, 0.392, 0.020)   # #B46405
C_INK        = (0.063, 0.137, 0.110)   # #10231C
C_SLATE      = (0.220, 0.295, 0.268)   # #384B44
C_MUTED      = (0.400, 0.478, 0.448)   # #667A72
C_BORDER     = (0.796, 0.855, 0.827)   # #CBDAD3
C_BG_TINT    = (0.949, 0.976, 0.965)   # #F2F9F6
C_BG_WARN    = (1.000, 0.973, 0.902)   # #FFF8E6
C_WARN_BDR   = (0.920, 0.660, 0.150)   # #EBA826
C_CODE_BG    = (0.055, 0.118, 0.098)   # #0E1E19
C_CODE_HDR   = (0.086, 0.173, 0.141)   # #162C24
C_CODE_TXT   = (0.910, 0.965, 0.940)   # #E8F6F0
C_CODE_CMT   = (0.560, 0.720, 0.655)   # #8FB8A7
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
        .replace("\u2264", "<=")
        .replace("\u2265", ">=")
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


def approx_width(text: str, size: float, bold: bool = False, mono: bool = False) -> float:
    if mono:
        return len(text) * size * 0.61
    wide = set("MWGOQD@&%mw")
    narrow = set("ilIjtfr1.,:;!'|()/- []")
    factor = 0.64 if bold else 0.59
    total = 0.0
    for ch in text:
        if ch in wide:
            total += size * factor * 1.42
        elif ch in narrow:
            total += size * factor * 0.58
        elif ch.isupper():
            total += size * factor * 1.24
        else:
            total += size * factor * 1.03
    return total


def wrap_text(text: str, max_w: float, size: float, bold: bool = False, mono: bool = False) -> list[str]:
    if not text:
        return [""]
    if mono:
        max_chars = max(12, int(max_w / (size * 0.61)))
        if len(text) <= max_chars:
            return [text]
        out = []
        cur = text
        while len(cur) > max_chars:
            cut = cur.rfind(" ", 0, max_chars)
            if cut < max_chars // 2:
                cut = max_chars
            out.append(cur[:cut].rstrip())
            cur = "  " + cur[cut:].lstrip()
        out.append(cur)
        return out
    words = text.split()
    if not words:
        return [""]
    lines = []
    cur = words[0]
    for w in words[1:]:
        cand = f"{cur} {w}"
        if approx_width(cand, size, bold=bold) <= max_w:
            cur = cand
        else:
            lines.append(cur)
            cur = w
    lines.append(cur)
    return lines


def load_rgb_hex(img_path: Path, w: int, h: int, tmp_path: Path, tag: str) -> str:
    if not img_path.exists():
        return ""
    raw_file = tmp_path / f"{tag}.rgb"
    subprocess.run(
        [
            "convert",
            str(img_path),
            "-resize", f"{w}x{h}^",
            "-gravity", "center",
            "-extent", f"{w}x{h}",
            "-background", "#084732",
            "-alpha", "remove",
            "-alpha", "off",
            "-depth", "8",
            f"rgb:{raw_file}",
        ],
        check=True,
    )
    data = raw_file.read_bytes().hex().upper()
    return "\n".join(data[i:i + 120] for i in range(0, len(data), 120))


PS_PREAMBLE = """%!PS-Adobe-3.0
/F_REG { /DejaVuSans findfont exch scalefont setfont } bind def
/F_BOLD { /DejaVuSans-Bold findfont exch scalefont setfont } bind def
/F_MONO { /DejaVuSansMono findfont exch scalefont setfont } bind def
/F_MONO_B { /DejaVuSansMono-Bold findfont exch scalefont setfont } bind def

/setrgb { setrgbcolor } bind def

/rect_path {
  % x y w h
  4 dict begin
  /h exch def /w exch def /y exch def /x exch def
  newpath x y moveto w 0 rlineto 0 h rlineto w neg 0 rlineto closepath
  end
} bind def

/rrect_path {
  % x y w h r
  5 dict begin
  /r exch def /h exch def /w exch def /y exch def /x exch def
  newpath
  x r add y moveto
  x w add y x w add y h add r arct
  x w add y h add x y h add r arct
  x y h add x y r arct
  x y x w add y r arct
  closepath
  end
} bind def

/fill_rrect { rrect_path fill } bind def
/stroke_rrect { rrect_path stroke } bind def

/show_left { % x y str
  3 1 roll moveto show
} bind def

/show_right { % rightX y str
  3 dict begin
  /s exch def /y exch def /rx exch def
  rx s stringwidth pop sub y moveto s show
  end
} bind def

/draw_image_rgb {
  % x y drawW drawH pxW pxH hexstr
  7 dict begin
  /hex exch def /ph exch def /pw exch def
  /dh exch def /dw exch def /y exch def /x exch def
  gsave
  x y translate
  dw dh scale
  pw ph 8 [pw 0 0 ph neg 0 ph] { hex } false 3 colorimage
  grestore
  end
} bind def
"""


class DocBuilder:
    def __init__(self, doc_title: str, subtitle: str, badge: str, meta_line: str, logo_hex: str, logo_dim: int = 96):
        self.doc_title = doc_title
        self.subtitle = subtitle
        self.badge = badge
        self.meta_line = meta_line
        self.logo_hex = logo_hex
        self.logo_dim = logo_dim
        self.pages: list[list[str]] = []
        self.cur: list[str] = []
        self.y = TOP_Y
        self._start_page(first=True)

    def _rgb(self, c):
        return f"{c[0]:.3f} {c[1]:.3f} {c[2]:.3f} setrgb"

    def _start_page(self, first: bool = False):
        self.cur = []
        # Subtle white background
        self.cur.append(f"{self._rgb(C_WHITE)} 0 0 {PAGE_W:.1f} {PAGE_H:.1f} rect_path fill")
        if first:
            # Premium cover banner at top of page 1
            bh = 132.0
            by = PAGE_H - bh
            self.cur.append(f"{self._rgb(C_EMERALD)} 0 {by:.1f} {PAGE_W:.1f} {bh:.1f} rect_path fill")
            # Brass accent stripe along bottom of banner
            self.cur.append(f"{self._rgb(C_BRASS)} 0 {by:.1f} {PAGE_W:.1f} 4.5 rect_path fill")
            # Subtle decorative block right side
            self.cur.append(f"{self._rgb(C_EMERALD_DK)} {PAGE_W - 140:.1f} {by + 4.5:.1f} 140 {bh - 4.5:.1f} rect_path fill")
            # Logo rounded tile
            lx, ly, ld = MARGIN_X, by + 34.0, 56.0
            if self.logo_hex:
                self.cur.append(f"gsave {lx:.1f} {ly:.1f} {ld:.1f} {ld:.1f} 10 rrect_path clip")
                self.cur.append(f"hexlogo {self.logo_dim} {self.logo_dim} {lx:.1f} {ly:.1f} {ld:.1f} {ld:.1f} draw_logo grestore")
                self.cur.append(f"1.0 setlinewidth {self._rgb(C_BRASS)} {lx:.1f} {ly:.1f} {ld:.1f} {ld:.1f} 10 stroke_rrect")
            tx = lx + 70.0
            # Badge pill
            bw = approx_width(self.badge, 7.2, bold=True) + 16.0
            self.cur.append(f"{self._rgb(C_BRASS)} {tx:.1f} {by + 92:.1f} {bw:.1f} 16 8 fill_rrect")
            self.cur.append(f"7.2 F_BOLD {self._rgb(C_EMERALD_DK)} {tx + 8:.1f} {by + 97.5:.1f} ({ps_escape(self.badge)}) show_left")
            # Title
            self.cur.append(f"18.5 F_BOLD {self._rgb(C_WHITE)} {tx:.1f} {by + 65:.1f} ({ps_escape(self.doc_title)}) show_left")
            # Subtitle
            for idx, ln in enumerate(wrap_text(self.subtitle, CONTENT_W - 76.0, 9.2)[:2]):
                self.cur.append(f"9.2 F_REG {self._rgb((0.84, 0.92, 0.89))} {tx:.1f} {by + 45 - idx * 12.5:.1f} ({ps_escape(ln)}) show_left")
            # Meta line
            self.cur.append(f"7.5 F_MONO {self._rgb(C_BRASS)} {MARGIN_X:.1f} {by + 14:.1f} ({ps_escape(self.meta_line)}) show_left")
            self.y = by - 18.0
        else:
            # Clean running header
            self.cur.append(f"{self._rgb(C_EMERALD)} 0 {PAGE_H - 6:.1f} {PAGE_W:.1f} 6 rect_path fill")
            self.cur.append(f"7.6 F_BOLD {self._rgb(C_EMERALD)} {MARGIN_X:.1f} {PAGE_H - 22:.1f} ({ps_escape('SITESABI  |  ' + self.doc_title)}) show_left")
            self.cur.append(f"7.4 F_REG {self._rgb(C_MUTED)} {PAGE_W - MARGIN_X:.1f} {PAGE_H - 22:.1f} ({ps_escape(self.badge)}) show_right")
            self.cur.append(f"0.6 setlinewidth {self._rgb(C_BORDER)} newpath {MARGIN_X:.1f} {PAGE_H - 29:.1f} moveto {PAGE_W - MARGIN_X:.1f} {PAGE_H - 29:.1f} lineto stroke")
            self.y = PAGE_H - 44.0

    def page_break(self):
        self.pages.append(self.cur)
        self._start_page(first=False)

    def ensure_space(self, needed: float):
        if self.y - needed < BOTTOM_Y:
            self.page_break()

    def spacer(self, h: float):
        self.y -= h

    def section(self, num: str, title: str):
        self.ensure_space(46.0)
        self.y -= 8.0
        # Emerald number badge
        self.cur.append(f"{self._rgb(C_EMERALD)} {MARGIN_X:.1f} {self.y - 16:.1f} 22 18 4 fill_rrect")
        self.cur.append(f"8.5 F_BOLD {self._rgb(C_WHITE)} {MARGIN_X + 6:.1f} {self.y - 10:.1f} ({ps_escape(num)}) show_left")
        # Section heading
        self.cur.append(f"12.0 F_BOLD {self._rgb(C_INK)} {MARGIN_X + 30:.1f} {self.y - 11.5:.1f} ({ps_escape(title)}) show_left")
        self.cur.append(f"1.1 setlinewidth {self._rgb(C_BRASS)} newpath {MARGIN_X:.1f} {self.y - 21:.1f} moveto {MARGIN_X + 120:.1f} {self.y - 21:.1f} lineto stroke")
        self.cur.append(f"0.6 setlinewidth {self._rgb(C_BORDER)} newpath {MARGIN_X + 120:.1f} {self.y - 21:.1f} moveto {PAGE_W - MARGIN_X:.1f} {self.y - 21:.1f} lineto stroke")
        self.y -= 30.0

    def subheading(self, title: str):
        self.ensure_space(24.0)
        self.cur.append(f"9.6 F_BOLD {self._rgb(C_EMERALD_LT)} {MARGIN_X:.1f} {self.y - 10:.1f} ({ps_escape(title)}) show_left")
        self.y -= 16.0

    def paragraph(self, text: str, size: float = 8.4, bold: bool = False):
        lines = wrap_text(text, CONTENT_W, size, bold=bold)
        lh = size * 1.42
        self.ensure_space(len(lines) * lh + 4.0)
        font = "F_BOLD" if bold else "F_REG"
        for ln in lines:
            self.cur.append(f"{size:.1f} {font} {self._rgb(C_SLATE)} {MARGIN_X:.1f} {self.y - size:.1f} ({ps_escape(ln)}) show_left")
            self.y -= lh
        self.y -= 3.5

    def bullets(self, items: list[str], size: float = 8.2):
        lh = size * 1.38
        for item in items:
            lines = wrap_text(item, CONTENT_W - 14.0, size)
            self.ensure_space(len(lines) * lh + 3.0)
            self.cur.append(f"{self._rgb(C_BRASS_DK)} newpath {MARGIN_X + 4.0:.1f} {self.y - size + 2.8:.1f} 2.0 0 360 arc fill")
            for idx, ln in enumerate(lines):
                self.cur.append(f"{size:.1f} F_REG {self._rgb(C_SLATE)} {MARGIN_X + 12.0:.1f} {self.y - size:.1f} ({ps_escape(ln)}) show_left")
                self.y -= lh
            self.y -= 2.0
        self.y -= 2.0

    def code_block(self, label: str, code_lines: list[str], size: float = 7.2):
        wrapped: list[tuple[str, bool]] = []
        for raw in code_lines:
            is_cmt = raw.strip().startswith("#")
            for part in wrap_text(raw, CONTENT_W - 22.0, size, mono=True):
                wrapped.append((part, is_cmt))
        lh = size * 1.48
        hdr_h = 15.0
        box_h = hdr_h + len(wrapped) * lh + 11.0
        self.ensure_space(box_h + 6.0)
        top = self.y
        bot = top - box_h
        # Outer dark terminal card
        self.cur.append(f"{self._rgb(C_CODE_BG)} {MARGIN_X:.1f} {bot:.1f} {CONTENT_W:.1f} {box_h:.1f} 5 fill_rrect")
        # Header bar
        self.cur.append(f"{self._rgb(C_CODE_HDR)} {MARGIN_X:.1f} {top - hdr_h:.1f} {CONTENT_W:.1f} {hdr_h:.1f} 5 fill_rrect")
        self.cur.append(f"{self._rgb(C_CODE_HDR)} {MARGIN_X:.1f} {top - hdr_h:.1f} {CONTENT_W:.1f} 5 rect_path fill")
        # Tiny terminal dots
        for i, col in enumerate([(0.92, 0.34, 0.31), (0.96, 0.72, 0.14), (0.19, 0.74, 0.48)]):
            self.cur.append(f"{self._rgb(col)} newpath {MARGIN_X + 9 + i * 9:.1f} {top - 7.5:.1f} 2.2 0 360 arc fill")
        self.cur.append(f"6.7 F_MONO_B {self._rgb(C_BRASS)} {MARGIN_X + 36:.1f} {top - 10.0:.1f} ({ps_escape(label)}) show_left")
        # Code lines
        cy = top - hdr_h - 6.0
        for ln, is_cmt in wrapped:
            col = C_CODE_CMT if is_cmt else C_CODE_TXT
            self.cur.append(f"{size:.1f} F_MONO {self._rgb(col)} {MARGIN_X + 10:.1f} {cy - size:.1f} ({ps_escape(ln)}) show_left")
            cy -= lh
        self.y = bot - 7.0

    def callout(self, title: str, body: str, warn: bool = True):
        size = 7.9
        lines = wrap_text(body, CONTENT_W - 22.0, size)
        lh = size * 1.38
        h = 16.0 + len(lines) * lh + 8.0
        self.ensure_space(h + 5.0)
        top = self.y
        bot = top - h
        bg = C_BG_WARN if warn else C_BG_TINT
        bdr = C_WARN_BDR if warn else C_EMERALD
        tcol = C_BRASS_DK if warn else C_EMERALD
        self.cur.append(f"{self._rgb(bg)} {MARGIN_X:.1f} {bot:.1f} {CONTENT_W:.1f} {h:.1f} 4 fill_rrect")
        self.cur.append(f"{self._rgb(bdr)} {MARGIN_X:.1f} {bot:.1f} 3.5 {h:.1f} rect_path fill")
        self.cur.append(f"0.6 setlinewidth {self._rgb(bdr)} {MARGIN_X:.1f} {bot:.1f} {CONTENT_W:.1f} {h:.1f} 4 stroke_rrect")
        self.cur.append(f"8.0 F_BOLD {self._rgb(tcol)} {MARGIN_X + 10:.1f} {top - 12.0:.1f} ({ps_escape(title)}) show_left")
        cy = top - 16.0
        for ln in lines:
            self.cur.append(f"{size:.1f} F_REG {self._rgb(C_INK)} {MARGIN_X + 10:.1f} {cy - size:.1f} ({ps_escape(ln)}) show_left")
            cy -= lh
        self.y = bot - 6.0

    def table(self, headers: list[str], rows: list[list[str]], col_fracs: list[float], size: float = 7.3):
        widths = [CONTENT_W * f for f in col_fracs]
        lh = size * 1.35
        hdr_h = 18.0

        def calc_row_h(row):
            max_lines = 1
            for val, w in zip(row, widths):
                max_lines = max(max_lines, len(wrap_text(val, w - 10.0, size)))
            return max_lines * lh + 8.0

        # Draw header + rows, splitting cleanly across pages if needed
        def draw_header():
            self.cur.append(f"{self._rgb(C_EMERALD)} {MARGIN_X:.1f} {self.y - hdr_h:.1f} {CONTENT_W:.1f} {hdr_h:.1f} rect_path fill")
            cx = MARGIN_X
            for h, w in zip(headers, widths):
                self.cur.append(f"7.3 F_BOLD {self._rgb(C_WHITE)} {cx + 5:.1f} {self.y - 12.2:.1f} ({ps_escape(h)}) show_left")
                cx += w
            self.y -= hdr_h

        self.ensure_space(hdr_h + calc_row_h(rows[0]) + 4.0)
        draw_header()
        for r_idx, row in enumerate(rows):
            rh = calc_row_h(row)
            if self.y - rh < BOTTOM_Y:
                self.page_break()
                draw_header()
            bg = C_BG_TINT if r_idx % 2 == 1 else C_WHITE
            self.cur.append(f"{self._rgb(bg)} {MARGIN_X:.1f} {self.y - rh:.1f} {CONTENT_W:.1f} {rh:.1f} rect_path fill")
            self.cur.append(f"0.4 setlinewidth {self._rgb(C_BORDER)} {MARGIN_X:.1f} {self.y - rh:.1f} {CONTENT_W:.1f} {rh:.1f} rect_path stroke")
            cx = MARGIN_X
            for c_idx, (val, w) in enumerate(zip(row, widths)):
                font = "F_MONO_B" if c_idx == 0 else "F_REG"
                is_mono = (c_idx == 0)
                wrapped = wrap_text(val, w - 10.0, size, mono=is_mono)
                ty = self.y - 4.0
                for ln in wrapped:
                    self.cur.append(f"{size:.1f} {font} {self._rgb(C_INK if c_idx == 0 else C_SLATE)} {cx + 5:.1f} {ty - size:.1f} ({ps_escape(ln)}) show_left")
                    ty -= lh
                cx += w
            self.y -= rh
        self.y -= 7.0

    def render_pdf(self, out_pdf: Path, tmp_path: Path):
        if self.cur:
            self.pages.append(self.cur)
        total = len(self.pages)
        ps_lines = [PS_PREAMBLE]
        if self.logo_hex:
            ps_lines.append("/hexlogo <\n" + self.logo_hex + "\n> def")
            ps_lines.append(
                """/draw_logo {
  6 dict begin
  /dh exch def /dw exch def /y exch def /x exch def /ph exch def /pw exch def
  /hex exch def
  gsave
  x y translate
  dw dh scale
  pw ph 8 [pw 0 0 ph neg 0 ph] hex false 3 colorimage
  grestore
  end
} bind def"""
            )
        for pno, cmds in enumerate(self.pages, 1):
            ps_lines.append(f"%%Page: {pno} {pno}")
            ps_lines.extend(cmds)
            # Footer on every page
            ps_lines.append(f"0.5 setlinewidth {self._rgb(C_BORDER)} newpath {MARGIN_X:.1f} 28 moveto {PAGE_W - MARGIN_X:.1f} 28 lineto stroke")
            ps_lines.append(f"7.0 F_REG {self._rgb(C_MUTED)} {MARGIN_X:.1f} 16 ({ps_escape('SiteSabi Deployment Handbook  *  Generated for local repo /docs/ reference')}) show_left")
            ps_lines.append(f"7.0 F_BOLD {self._rgb(C_EMERALD)} {PAGE_W - MARGIN_X:.1f} 16 ({ps_escape(f'Page {pno} of {total}')}) show_right")
            ps_lines.append("showpage")
        ps_lines.append("%%EOF\n")
        ps_file = tmp_path / f"{out_pdf.stem}.ps"
        ps_file.write_text("\n".join(ps_lines), encoding="ascii")
        out_pdf.parent.mkdir(parents=True, exist_ok=True)
        subprocess.run(
            [
                "gs",
                "-dBATCH",
                "-dNOPAUSE",
                "-dSAFER",
                "-sDEVICE=pdfwrite",
                "-dCompatibilityLevel=1.5",
                "-dPDFSETTINGS=/prepress",
                "-dEmbedAllFonts=true",
                "-dSubsetFonts=true",
                f"-sOutputFile={out_pdf}",
                str(ps_file),
            ],
            check=True,
        )
        return total


def build_cloudflare_guide(out_pdf: Path, logo_hex: str, tmp_path: Path):
    doc = DocBuilder(
        doc_title="Cloudflare Deployment Guide",
        subtitle="Complete terminal-first runbook for deploying the SiteSabi Web PWA, R2 Media Worker, Turso DB Gateway Worker, Supabase PostgreSQL, and Cloudinary Free.",
        badge="WEB & EDGE INFRA",
        meta_line="STACK: Workers Static Assets | Cloudflare R2 | Turso libSQL | Supabase Auth/RLS | Cloudinary",
        logo_hex=logo_hex,
    )

    doc.callout(
        "Free-Tier Architecture Overview (Zero Egress & Minimal Spend)",
        "Supabase Free handles Auth, Accounts, Devices, Subscriptions, Tool Leasing, Flash Deals, Advert Targeting & Quota RPCs. Turso DB Free handles Materials (seller_products), Directory Ratings & Price-Change Events via /cloudflare-turso-worker/. Cloudflare R2 (10 GB free, zero egress) stores Shop/Seller/Artisan/Engineer/Product/Tool/Flash-Deal images via /cloudflare-r2-worker/. Advert Banner images go to Cloudinary Free ONLY.",
        warn=False,
    )

    doc.section("01", "Prerequisites & Global Tooling")
    doc.paragraph("Run these checks once on your local machine before deploying any SiteSabi service.")
    doc.code_block("TERMINAL — VERIFY NODE, WRANGLER & TURSO CLI", [
        "node -v                      # Requires Node.js 18+ (20+ recommended)",
        "npm -v",
        "npm install -g wrangler      # Cloudflare CLI (or use npx wrangler)",
        "npx wrangler login           # Opens browser to authorize Cloudflare account",
        "npx wrangler whoami          # Confirm account ID & email",
        "",
        "# Optional: Install Turso CLI for Materials & Ratings DB",
        "curl -sSfL https://get.tur.so/install.sh | bash",
        "turso auth login",
    ])
    doc.table(
        ["Repository Folder", "Cloudflare Name", "Purpose"],
        [
            ["website/", "sitesabi", "Installable SiteSabi Web PWA (Static Assets via ./dist)"],
            ["cloudflare-r2-worker/", "sitesabi-r2-media", "R2 image upload/serve gateway (subscription-gated)"],
            ["cloudflare-turso-worker/", "sitesabi-turso-api", "Turso DB gateway for materials, ratings & price changes"],
            ["supabase/schema.sql", "Supabase SQL Editor", "Core auth, RBAC, RPCs, adverts, tools & flash deals"],
            ["turso/schema.sql", "sitesabi-market", "Turso libSQL schema for materials & ratings"],
        ],
        [0.27, 0.25, 0.48],
    )

    doc.section("02", "Step 1 — Prepare Supabase PostgreSQL (Auth & Core RPCs)")
    doc.bullets([
        "Create a free project at https://supabase.com/dashboard and choose the closest region (e.g. EU West / Frankfurt).",
        "Open SQL Editor -> New Query, paste the entire contents of supabase/schema.sql, and click Run.",
        "The script is idempotent: it creates/updates all 12 tables, RLS policies, and all 46 exposed SECURITY DEFINER RPCs, then executes NOTIFY pgrst, 'reload schema'.",
        "Go to Project Settings -> API and copy ONLY the Project URL and the public anon (publishable) key.",
    ])
    doc.callout(
        "SECURITY RULE — NEVER USE service_role IN CLIENTS OR WORKERS",
        "Never put the Supabase service_role JWT inside website/, Android .env, or Cloudflare Workers. SiteSabi's build-config.mjs script actively scans and aborts the build if a service_role JWT is accidentally supplied.",
        warn=True,
    )

    doc.section("03", "Step 2 — Provision Turso DB & Deploy Turso Gateway Worker")
    doc.paragraph("Optional but recommended: keeps high-volume material listings, price-change history, and peer ratings on Turso's generous free tier while keeping auth and subscriptions on Supabase.")
    doc.code_block("TERMINAL — CREATE TURSO DATABASE & APPLY SCHEMA", [
        "# Run from repository root",
        "turso db create sitesabi-market",
        "turso db shell sitesabi-market < turso/schema.sql",
        "",
        "# Copy the HTTPS URL (replace libsql:// with https:// for Workers)",
        "turso db show sitesabi-market --url",
        "# Create a read/write auth token (save securely, never commit!)",
        "turso db tokens create sitesabi-market",
    ])
    doc.code_block("TERMINAL — DEPLOY sitesabi-turso-api WORKER", [
        "cd cloudflare-turso-worker",
        "npx wrangler secret put TURSO_DATABASE_URL   # Paste https://... URL",
        "npx wrangler secret put TURSO_AUTH_TOKEN     # Paste Turso token",
        "npx wrangler secret put SUPABASE_URL         # Paste https://YOUR_REF.supabase.co",
        "npx wrangler secret put SUPABASE_ANON_KEY    # Paste public anon key only",
        "npx wrangler deploy",
        "",
        "# Copy the output URL, e.g.: https://sitesabi-turso-api.<subdomain>.workers.dev",
        "cd ..",
    ])
    doc.paragraph("Verify the Turso gateway is live (you should receive JSON with ok: true):")
    doc.code_block("TERMINAL — SMOKE TEST TURSO WORKER", [
        "curl -s https://sitesabi-turso-api.<subdomain>.workers.dev/health",
        "curl -s 'https://sitesabi-turso-api.<subdomain>.workers.dev/materials?limit=5'",
    ])
    doc.paragraph("Note: If TURSO_API_ENDPOINT is left blank, both Android and Web automatically fall back to Supabase RPCs with zero downtime.")

    doc.section("04", "Step 3 — Provision Cloudflare R2 & Deploy Media Worker")
    doc.paragraph("Cloudflare R2 stores shop logos, seller/artisan/engineer portraits, product photos, tool photos, and flash deal photos with 10 GB free storage and zero egress fees. Advert banners are automatically rejected here and routed to Cloudinary Free.")
    doc.code_block("TERMINAL — CREATE R2 BUCKET & DEPLOY sitesabi-r2-media", [
        "cd cloudflare-r2-worker",
        "# Bucket name matches wrangler.toml: sitesabi-media",
        "npx wrangler r2 bucket create sitesabi-media",
        "",
        "# Store Supabase public config as Worker secrets (recommended over wrangler.toml)",
        "npx wrangler secret put SUPABASE_URL",
        "npx wrangler secret put SUPABASE_ANON_KEY",
        "",
        "# Optional: set custom public R2 domain (leave blank to serve via Worker URL)",
        "# In Cloudflare Dashboard -> R2 -> sitesabi-media -> Settings -> Custom Domains",
        "# e.g. https://media.sitesabi.com  (then put into PUBLIC_BASE_URL)",
        "npx wrangler secret put PUBLIC_BASE_URL",
        "",
        "npx wrangler deploy",
        "# Output URL: https://sitesabi-r2-media.<subdomain>.workers.dev",
        "# R2_UPLOAD_ENDPOINT = https://sitesabi-r2-media.<subdomain>.workers.dev/upload",
        "cd ..",
    ])
    doc.paragraph("The R2 Worker verifies every upload via Supabase refresh_my_profile RPC so expired or Free-locked accounts cannot bypass subscription limits.")

    doc.section("05", "Step 4 — Configure Cloudinary Free (Advert Banners Only)")
    doc.bullets([
        "Create a free Cloudinary account at https://cloudinary.com and note your Cloud Name.",
        "Open Settings -> Upload -> Upload presets -> Add upload preset.",
        "Set Signing Mode to Unsigned (so browser/Android can upload without embedding any API Secret).",
        "Set Folder to sitesabi/adverts and enable auto quality/format delivery (f_auto,q_auto).",
        "Save the preset name — you will enter CLOUDINARY_CLOUD_NAME and CLOUDINARY_UPLOAD_PRESET.",
    ])

    doc.section("06", "Step 5 — Deploy the SiteSabi Web PWA on Cloudflare")
    doc.paragraph("You have two supported Cloudflare options. Option A (Workers Static Assets) matches website/wrangler.jsonc and is Cloudflare's recommended modern path. Option B (Cloudflare Pages) is great for automatic GitHub branch previews.")
    doc.subheading("Option A — Cloudflare Workers Static Assets (Recommended)")
    doc.code_block("TERMINAL — BUILD & DEPLOY WEBSITE VIA WRANGLER", [
        "cd website",
        "",
        "# Pass ONLY public variables when generating config.js & website/dist/",
        "SUPABASE_URL='https://YOUR_REF.supabase.co' \\",
        "SUPABASE_ANON_KEY='YOUR_PUBLIC_ANON_KEY' \\",
        "TURSO_API_ENDPOINT='https://sitesabi-turso-api.<subdomain>.workers.dev' \\",
        "R2_UPLOAD_ENDPOINT='https://sitesabi-r2-media.<subdomain>.workers.dev/upload' \\",
        "R2_PUBLIC_BASE_URL='https://media.sitesabi.com' \\",
        "CLOUDINARY_CLOUD_NAME='YOUR_CLOUD_NAME' \\",
        "CLOUDINARY_UPLOAD_PRESET='YOUR_UNSIGNED_PRESET' \\",
        "DEFAULT_COUNTRY_CALL_PREFIX='+234' \\",
        "npm run build",
        "",
        "# Quick syntax verification before deploying",
        "node --check app.js && node --check portal.js && node --check sw.js",
        "",
        "# Deploy website/dist/ using website/wrangler.jsonc (name = \"sitesabi\")",
        "npx wrangler deploy",
        "cd ..",
    ])
    doc.subheading("Option B — Cloudflare Pages (GitHub CI/CD Auto-Deploys)")
    doc.bullets([
        "Go to Cloudflare Dashboard -> Workers & Pages -> Create -> Pages -> Connect to Git.",
        "Select your SiteSabi repository and configure: Root directory = website, Build command = npm run build, Build output directory = dist.",
        "Under Settings -> Environment variables (Production & Preview), add the exact public variables listed in the table below, then trigger a redeploy.",
        "Alternatively deploy straight from terminal: cd website && npx wrangler pages deploy dist --project-name=sitesabi",
    ])

    doc.section("07", "Environment Variables Reference (Web & Android)")
    doc.table(
        ["Variable Name", "Required", "Where to Set & Safe Scope"],
        [
            ["SUPABASE_URL", "YES", "Web env, Android .env / Secrets, R2 & Turso Workers"],
            ["SUPABASE_ANON_KEY", "YES", "Public anon key ONLY (never service_role!)"],
            ["TURSO_API_ENDPOINT", "Optional", "Deployed https://sitesabi-turso-api...workers.dev URL"],
            ["R2_UPLOAD_ENDPOINT", "Optional", "Deployed .../upload endpoint on sitesabi-r2-media"],
            ["R2_PUBLIC_BASE_URL", "Optional", "https://media.sitesabi.com or R2 Worker base URL"],
            ["CLOUDINARY_CLOUD_NAME", "Optional", "Cloudinary free cloud name (advert banners only)"],
            ["CLOUDINARY_UPLOAD_PRESET", "Optional", "UNSIGNED preset name (never API secret!)"],
            ["ADMIN_PHONE", "Optional", "Fallback contact phone before RPC loads"],
            ["ADMIN_WHATSAPP", "Optional", "Fallback WhatsApp digits e.g. 2348012345678"],
            ["DEFAULT_COUNTRY_CALL_PREFIX", "Optional", "Defaults to +234"],
        ],
        [0.34, 0.13, 0.53],
    )
    doc.callout(
        "REMEMBER: ALWAYS REBUILD AFTER CHANGING WEB ENV VARS",
        "website/build-config.mjs bakes public environment variables into website/dist/config.js at build time. Changing variables in the Cloudflare dashboard only takes effect after running npm run build and redeploying.",
        warn=False,
    )

    doc.section("08", "Step 6 — Custom Domain, CORS Hardening & SSL")
    doc.bullets([
        "In Cloudflare Dashboard -> Workers & Pages -> sitesabi -> Settings -> Domains & Routes, add sitesabi.com and www.sitesabi.com (DNS + SSL auto-provisioned).",
        "Attach media.sitesabi.com to your R2 bucket (sitesabi-media) and set PUBLIC_BASE_URL accordingly.",
        "Once your custom domain is live, tighten ALLOWED_ORIGINS on BOTH sitesabi-r2-media and sitesabi-turso-api from '*' to 'https://sitesabi.com,https://www.sitesabi.com'.",
        "Confirm Security Headers in website/_headers are served cleanly (CSP, X-Content-Type-Options, Referrer-Policy, Permissions-Policy).",
    ])
    doc.code_block("TERMINAL — TIGHTEN CORS & VIEW LIVE LOGS", [
        "cd cloudflare-r2-worker",
        "npx wrangler secret put ALLOWED_ORIGINS   # https://sitesabi.com,https://www.sitesabi.com",
        "npx wrangler deploy",
        "npx wrangler tail                         # Stream live logs for debugging",
        "",
        "cd ../cloudflare-turso-worker",
        "npx wrangler secret put ALLOWED_ORIGINS",
        "npx wrangler deploy",
        "npx wrangler tail",
    ])

    doc.section("09", "Step 7 — Updating, Rollback & Troubleshooting")
    doc.code_block("TERMINAL — FAST REDEPLOY & ROLLBACK COMMANDS", [
        "# Check recent Cloudflare deployments",
        "cd website && npx wrangler deployments list",
        "",
        "# Roll back immediately to a previous version ID",
        "npx wrangler rollback <VERSION_ID>",
        "",
        "# Verify clean static bundle contains icons, hero assets & no secrets",
        "ls -la dist/ dist/assets/ dist/icons/",
        "grep -rn 'service_role' dist/ || echo 'CLEAN: zero service_role keys'",
    ])
    doc.table(
        ["Symptom", "Likely Cause", "Quick Fix"],
        [
            ["Blank directory / 'Not configured'", "config.js built without env vars", "Export SUPABASE_URL & ANON_KEY, run npm run build & deploy"],
            ["Stale UI or old hero images", "Service worker cache active", "Bump CACHE_NAME in website/sw.js (currently sitesabi-pwa-v3)"],
            ["PGRST202 RPC not found", "supabase/schema.sql not re-run", "Re-run schema.sql in Supabase SQL Editor to reload schema"],
            ["403 on R2 image upload", "Subscription expired or free lock", "Renew plan or check refresh_my_profile in wrangler tail"],
            ["CORS blocked in browser", "ALLOWED_ORIGINS mismatch", "Include exact https:// domain in Worker secret & redeploy"],
        ],
        [0.30, 0.30, 0.40],
    )
    doc.paragraph("First-Run Owner Account: Open your deployed SiteSabi site (or Android app). When 0 ADMIN accounts exist in Supabase, the app exclusively displays First-Run App Owner Setup. Complete that once to lock the platform to Sign-In only.")

    return doc.render_pdf(out_pdf, tmp_path)


def build_playstore_guide(out_pdf: Path, logo_hex: str, tmp_path: Path):
    doc = DocBuilder(
        doc_title="Google Play Store Guide",
        subtitle="Complete release engineering, signing, compliance, and Play Console rollout guide for publishing the SiteSabi Android app (AAB) safely.",
        badge="ANDROID RELEASE",
        meta_line="PKG: com.aistudio.naijaquote.qtzmwp | minSdk 24 | targetSdk 36 | Kotlin + Compose",
        logo_hex=logo_hex,
    )

    doc.callout(
        "Current App Identity (DO NOT CHANGE applicationId)",
        "Application ID: com.aistudio.naijaquote.qtzmwp  |  Namespace: com.example  |  Launcher Label: SiteSabi (8 chars, compliant with <= 30-char Play rule)  |  minSdk: 24  |  targetSdk: 36  |  Current versionCode: 1 / versionName: 1.0.0  |  Database: Room v23 + Supabase + optional Turso.",
        warn=False,
    )

    doc.section("01", "Pre-Release Prerequisites & Machine Setup")
    doc.bullets([
        "Active Google Play Developer Account ($25 one-time fee) with verified identity & phone number.",
        "Java 17 JDK installed (check with java -version) and Android SDK Build-Tools/Platform 36 installed (via Android Studio SDK Manager).",
        "Live HTTPS Privacy Policy URL hosted on your website (e.g. https://sitesabi.com/privacy) detailing Supabase, Turso, Cloudflare R2, Cloudinary & foreground GPS.",
        "Account Deletion Request URL (required by Play policy whenever users can create accounts — e.g. mailto or web form linked to Admin WhatsApp/email).",
        "Production Secrets ready in .env (SUPABASE_URL, SUPABASE_ANON_KEY, TURSO_API_ENDPOINT, R2_UPLOAD_ENDPOINT, R2_PUBLIC_BASE_URL, CLOUDINARY_CLOUD_NAME, CLOUDINARY_UPLOAD_PRESET).",
    ])
    doc.code_block("TERMINAL — VERIFY JAVA, ANDROID PROJECT & TESTS", [
        "java -version                # JDK 17 recommended",
        "keytool -help | head -n 2    # Comes with JDK; needed for upload keystore",
        "",
        "# Configure public runtime env in local .env (NEVER commit .env!)",
        "cp .env.example .env",
        "# Edit .env with your live public Supabase/Turso/R2/Cloudinary values",
        "",
        "# Run pure-JVM unit tests before building your release bundle",
        "./gradlew :app:testDebugUnitTest",
    ])

    doc.section("02", "Step 1 — Generate & Protect Your Upload Keystore")
    doc.paragraph("app/build.gradle.kts is pre-configured to read KEYSTORE_PATH, STORE_PASSWORD, and KEY_PASSWORD from environment variables with alias 'upload'. Never commit your .jks keystore to Git.")
    doc.code_block("TERMINAL — CREATE UPLOAD KEYSTORE (ONE TIME ONLY)", [
        "# Run OUTSIDE your git repo or keep strictly gitignored!",
        "keytool -genkeypair -v \\",
        "  -keystore ~/sitesabi-keys/my-upload-key.jks \\",
        "  -alias upload \\",
        "  -keyalg RSA \\",
        "  -keysize 2048 \\",
        "  -validity 10000 \\",
        "  -storetype JKS",
        "",
        "# Inspect SHA-1 & SHA-256 fingerprints (save in password manager)",
        "keytool -list -v -keystore ~/sitesabi-keys/my-upload-key.jks -alias upload",
    ])
    doc.callout(
        "CRITICAL — BACK UP YOUR UPLOAD KEYSTORE IN TWO SAFE PLACES",
        "Store my-upload-key.jks + passwords in an encrypted password manager and an offline backup. Also enroll in Google Play App Signing so Google holds the final app signing key and can reset a lost upload key if needed. Never overwrite or delete debug.keystore.",
        warn=True,
    )

    doc.section("03", "Step 2 — Verify Version Numbers & Build Signed AAB")
    doc.paragraph("For your very first Play Console upload, keep versionCode = 1 and versionName = \"1.0.0\" in app/build.gradle.kts. For EVERY subsequent upload, increment versionCode by +1 (2, 3, 4...).")
    doc.code_block("TERMINAL — BUILD SIGNED RELEASE APP BUNDLE (.aab)", [
        "# Export signing variables in current shell (never hardcode in build.gradle.kts)",
        "export KEYSTORE_PATH=\"$HOME/sitesabi-keys/my-upload-key.jks\"",
        "export STORE_PASSWORD='YOUR_STORE_PASSWORD'",
        "export KEY_PASSWORD='YOUR_KEY_PASSWORD'",
        "",
        "# Build the Google Play Android App Bundle",
        "./gradlew :app:bundleRelease",
        "",
        "# Output file location:",
        "ls -lh app/build/outputs/bundle/release/app-release.aab",
        "",
        "# Verify bundle signature & integrity",
        "jarsigner -verify -verbose -certs app/build/outputs/bundle/release/app-release.aab | tail -n 12",
    ])
    doc.paragraph("Tip: Do NOT run ./gradlew clean unless debugging a corrupted cache. Also double-check that you are NOT building with a blank .env — otherwise the APK/AAB ships without Supabase credentials.")
    doc.code_block("TERMINAL — OPTIONAL: BUILD SIGNED APK FOR LOCAL SIDELOAD TEST", [
        "./gradlew :app:assembleRelease",
        "ls -lh app/build/outputs/apk/release/app-release.apk",
        "# Check exact applicationId, versionCode, permissions & targetSdk (needs aapt2)",
        "aapt2 dump badging app/build/outputs/apk/release/app-release.apk | head -n 20",
    ])

    doc.section("04", "Step 3 — Google Play Policy & Permission Audit")
    doc.paragraph("SiteSabi is intentionally engineered for minimal permissions and clean Play Store review. Confirm your manifest matches the table below before uploading.")
    doc.table(
        ["Permission / Capability", "Status in SiteSabi", "Play Console Declaration"],
        [
            ["INTERNET", "Declared (install-time)", "No runtime prompt; core API sync"],
            ["ACCESS_NETWORK_STATE", "Declared (install-time)", "Offline/online sync indicator"],
            ["ACCESS_COARSE_LOCATION", "Declared (runtime)", "Optional nearest-shop GPS filter"],
            ["ACCESS_FINE_LOCATION", "Declared (runtime)", "Optional precise GPS pin capture"],
            ["ACCESS_BACKGROUND_LOCATION", "NOT DECLARED", "Compliant — foreground use only"],
            ["READ_MEDIA_IMAGES / STORAGE", "NOT DECLARED", "Uses zero-permission Photo Picker"],
            ["AdMob / 3P Ad SDKs", "NONE", "First-party advert banners only"],
            ["Dynamic Code Loading (.dex/.so)", "NONE", "100% static Kotlin/Compose bundle"],
        ],
        [0.34, 0.25, 0.41],
    )
    doc.callout(
        "NOTE ON GOOGLE PLAY CREATOR PROGRAM & IN-APP ADVERT BANNERS",
        "SiteSabi includes NO third-party advertising SDKs (no AdMob, no mediation, no display ad trackers). It displays first-party featured sponsor banners managed by the App Owner. Standard Google Play Store accounts permit this freely; confirm 'No third-party ad SDKs' in App Content -> Ads.",
        warn=False,
    )

    doc.section("05", "Step 4 — Create App & Complete Play Console Setup")
    doc.bullets([
        "1. Open https://play.google.com/console -> Create app. App name: SiteSabi (8 chars). Default language: English. Type: App. Free or Paid: Free.",
        "2. App Content -> Privacy Policy: paste your live HTTPS URL (e.g. https://sitesabi.com/privacy).",
        "3. App Content -> App Access: provide a test reviewer account (non-admin Artisan/Engineer or Seller credentials created in your live Admin Console) so Google reviewers can sign in!",
        "4. App Content -> Ads: select No (no third-party ad SDKs) or declare accurately if you consider first-party paid banner placements 'contains ads'.",
        "5. App Content -> Content Rating (IARC): complete questionnaire honestly (Business/Productivity tool, no violence/gambling).",
        "6. App Content -> Target Audience: 18+ (construction contractors, artisans, engineers, material shop owners).",
        "7. App Content -> Data Safety: declare collected data accurately using the checklist table below.",
        "8. App Content -> Account Deletion: link to your web deletion request page / admin contact.",
    ])

    doc.section("06", "Step 5 — Data Safety Form Reference")
    doc.table(
        ["Data Type", "Collected", "Purpose & Encryption", "Optional / User Action"],
        [
            ["Name, Email, Phone, WhatsApp", "Yes", "Account auth & direct contact (TLS)", "Required to create account"],
            ["Approximate / Precise Location", "Yes", "Nearest shops & shop pin (TLS)", "Optional (runtime prompt / skip)"],
            ["Photos (Logos, Products, Tools)", "Yes", "Cloudflare R2 / Cloudinary (TLS)", "Optional via Photo Picker"],
            ["User Content (Quotes, Ratings)", "Yes", "BOQ quotes & peer ratings (TLS)", "App core functionality"],
            ["Device ID (anonymous UUID)", "Yes", "Multi-device quota & 1-rating lock", "Required for account security"],
            ["Financial / Card Data", "No", "Direct bank/WhatsApp renewal only", "Never processed in-app"],
        ],
        [0.29, 0.11, 0.34, 0.26],
    )

    doc.section("07", "Step 6 — Store Listing Assets & Copy (Compliant)")
    doc.table(
        ["Asset / Field", "Exact Spec", "Recommended SiteSabi Value / Note"],
        [
            ["App Title (<= 30 chars)", "Max 30 chars, no emojis", "SiteSabi"],
            ["Short Description (<= 80)", "Max 80 chars, factual", "Find verified artisans, live material prices & instant site BOQ quotes."],
            ["Full Description (<= 4000)", "Clear, no buzzwords/#1", "Service Space, Materials Market, 25 trade verticals, PDF quotes & tools."],
            ["App Icon", "512x512 PNG (32-bit)", "Export from app/src/main/res/drawable/sitesabi_logo.png"],
            ["Feature Graphic", "1024x500 PNG/JPG", "Crop from public/flyers/SiteSabi_Flyer_Banner_1200x628.png"],
            ["Phone Screenshots", "2 to 8 (16:9 or 9:16)", "Home Carousel, Service Space, Materials Market, Quote Builder, PDF"],
            ["Category", "Business / Productivity", "Business (Secondary tag: Construction / Tools)"],
        ],
        [0.27, 0.25, 0.48],
    )

    doc.section("08", "Step 7 — Track Rollout: Internal -> Closed -> Production")
    doc.bullets([
        "1. Internal Testing: Upload app-release.aab, add up to 100 tester emails, verify login, offline quote sync, GPS nearest filter, WhatsApp/Call deep links, Photo Picker upload, and PDF export on real devices.",
        "2. Closed Testing (Mandatory for NEW personal developer accounts): Recruit at least 12 opted-in testers continuously for 14 full days before applying for Production access.",
        "3. Pre-Launch Report: Inspect Play Console -> Testing -> Pre-launch report for crashes, ANRs, contrast warnings, or layout clipping across screen sizes.",
        "4. Production Release: Start with a staged rollout (e.g. 20% -> 50% -> 100%) and monitor Android Vitals (Crash rate < 1.09%, ANR rate < 0.47%).",
    ])
    doc.code_block("TERMINAL — SHIPPING AN APP UPDATE (v1.0.1)", [
        "# 1. Edit app/build.gradle.kts: increment versionCode (1 -> 2), versionName (\"1.0.0\" -> \"1.0.1\")",
        "# 2. Confirm all tests pass",
        "./gradlew :app:testDebugUnitTest",
        "",
        "# 3. Rebuild signed release bundle with your SAME upload keystore",
        "export KEYSTORE_PATH=\"$HOME/sitesabi-keys/my-upload-key.jks\"",
        "export STORE_PASSWORD='YOUR_STORE_PASSWORD'",
        "export KEY_PASSWORD='YOUR_KEY_PASSWORD'",
        "./gradlew :app:bundleRelease",
        "",
        "# 4. Upload app/build/outputs/bundle/release/app-release.aab in Play Console",
    ])

    doc.section("09", "Troubleshooting Play Console Rejections")
    doc.table(
        ["Error / Rejection", "Cause", "Exact Resolution"],
        [
            ["Version code already used", "Same versionCode re-uploaded", "Increment versionCode in app/build.gradle.kts & rebuild"],
            ["Wrong signing key", "Built with debug/wrong keystore", "Set KEYSTORE_PATH to original my-upload-key.jks"],
            ["Reviewer cannot log in", "Missing App Access credentials", "Create active non-admin test account in Admin Console"],
            ["Location policy warning", "Missing privacy explanation", "Show in-app prompt & list foreground GPS in Privacy Policy"],
            ["Data Safety mismatch", "Missing Photo/Location disclosure", "Update Data Safety table to match Section 05 above"],
        ],
        [0.27, 0.28, 0.45],
    )

    return doc.render_pdf(out_pdf, tmp_path)


def main():
    root = Path(__file__).resolve().parent.parent
    docs_dir = root / "docs"
    logo_png = root / "app/src/main/res/drawable/sitesabi_logo.png"

    with tempfile.TemporaryDirectory() as tmp:
        tmp_path = Path(tmp)
        logo_hex = load_rgb_hex(logo_png, 96, 96, tmp_path, "logo")
        p1 = build_cloudflare_guide(docs_dir / "SiteSabi_Cloudflare_Deployment_Guide.pdf", logo_hex, tmp_path)
        p2 = build_playstore_guide(docs_dir / "SiteSabi_PlayStore_Deployment_Guide.pdf", logo_hex, tmp_path)
        print(f"Generated docs/SiteSabi_Cloudflare_Deployment_Guide.pdf ({p1} pages)")
        print(f"Generated docs/SiteSabi_PlayStore_Deployment_Guide.pdf ({p2} pages)")


if __name__ == "__main__":
    main()
