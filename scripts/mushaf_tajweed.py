#!/usr/bin/env python3
"""Builds the Mushaf: the 604 colour page fonts and the words on each of
their 15 lines.

Each Madani page has its own font (QCF v4, COLR colour layers), in which
every word of the page is one glyph. A page is drawn by setting its words
line by line in that font.

Writes:
  app/src/main/assets/mushaf/pages.json
      Where each page and surah starts, as this Mushaf breaks its pages.
      Juz and hizb starts are kept from the file as it is.
  app/src/main/assets/mushaf/tajweed-lines.json
      The lines of every page: a surah title, a bismillah, or words, each
      word as its glyph and the ayah it belongs to.
  app/src/main/assets/mushaf/tajweed/
      One file per page font, raw deflate. All of them ship with the app.

The same files as the iOS app's (its copy of this script writes them into
its asset catalogue), so both apps draw the same pages.

Usage:
  python3 scripts/mushaf_tajweed.py --cache /path/to/cache

Downloads are kept in the cache folder, so a second run is offline.
"""

import argparse
import concurrent.futures
import json
import os
import sys
import time
import urllib.request
import zlib

ROOT = os.path.dirname(os.path.dirname(os.path.abspath(__file__)))
MUSHAF = os.path.join(ROOT, "app", "src", "main", "assets", "mushaf")
PAGES_JSON = os.path.join(MUSHAF, "pages.json")
LINES_JSON = os.path.join(MUSHAF, "tajweed-lines.json")
FONTS = os.path.join(MUSHAF, "tajweed")

PAGE_COUNT = 604
LINES_PER_PAGE = 15
WORDS_URL = (
    "https://api.quran.com/api/v4/verses/by_page/{page}"
    "?words=true&word_fields=code_v2,v2_page,line_v2&per_page=50"
)
FONT_URL = "https://verses.quran.foundation/fonts/quran/hafs/v4/colrv1/ttf/p{page}.ttf"
USER_AGENT = "mushaf-tajweed-build/1.0"


def fetch(url, path):
    if os.path.exists(path):
        return
    for attempt in range(4):
        try:
            request = urllib.request.Request(url, headers={"User-Agent": USER_AGENT})
            with urllib.request.urlopen(request, timeout=60) as response:
                data = response.read()
            with open(path + ".part", "wb") as handle:
                handle.write(data)
            os.replace(path + ".part", path)
            return
        except Exception as error:  # noqa: BLE001 - retried, then raised
            if attempt == 3:
                raise RuntimeError(f"{url}: {error}") from error
            time.sleep(2 * (attempt + 1))


def download(cache):
    os.makedirs(os.path.join(cache, "words-v2"), exist_ok=True)
    os.makedirs(os.path.join(cache, "fonts"), exist_ok=True)
    jobs = []
    for page in range(1, PAGE_COUNT + 1):
        jobs.append((WORDS_URL.format(page=page), os.path.join(cache, "words-v2", f"{page}.json")))
        jobs.append((FONT_URL.format(page=page), os.path.join(cache, "fonts", f"p{page}.ttf")))
    with concurrent.futures.ThreadPoolExecutor(max_workers=6) as pool:
        for future in concurrent.futures.as_completed(
            [pool.submit(fetch, url, path) for url, path in jobs]
        ):
            future.result()


def collect_words(cache):
    """Every word, by the page and line it is printed on. The API lists a
    page by its ayahs, so an ayah running over to the next page brings
    words from there: each word goes where its own page and line say."""
    words = {}
    for page in range(1, PAGE_COUNT + 1):
        with open(os.path.join(cache, "words-v2", f"{page}.json"), encoding="utf-8") as handle:
            data = json.load(handle)
        if data.get("pagination", {}).get("total_pages", 1) != 1:
            raise ValueError(f"page {page}: more than one page of verses")
        for verse in data["verses"]:
            surah, ayah = (int(part) for part in verse["verse_key"].split(":"))
            for word in verse["words"]:
                words[word["id"]] = (
                    word["v2_page"], word["line_v2"], word["position"],
                    surah, ayah, word["code_v2"],
                )

    first_words = {}
    for page, line, position, surah, ayah, code in words.values():
        first = first_words.get(page)
        if first is None or (surah, ayah, position) < first:
            first_words[page] = (surah, ayah, position)
    for page, (surah, ayah, position) in first_words.items():
        if position != 1:
            raise ValueError(f"page {page}: starts inside {surah}:{ayah}")

    pages = {}
    for page, line, position, surah, ayah, code in sorted(
        words.values(), key=lambda word: (word[3], word[4], word[2])
    ):
        pages.setdefault(page, {}).setdefault(line, []).append([code, surah, ayah])
    return pages


def page_lines(page, page_words, layout):
    """The page's lines, top to bottom. A line with no words holds a surah
    title or a bismillah."""
    result = [None] * LINES_PER_PAGE
    for line, words in page_words.items():
        result[line - 1] = {"t": "a", "w": words}
    return result


def fill_headers(pages):
    """Puts each surah's title and bismillah on the blank lines right above
    its first ayah, which can start on the page before. Al-Fatiha (whose
    first ayah is the bismillah) and At-Tawbah have no bismillah line."""
    def previous(page, index):
        return (page, index - 1) if index > 0 else (page - 1, LINES_PER_PAGE - 1)

    for page in range(1, PAGE_COUNT + 1):
        for index, line in enumerate(pages[page]):
            if not line or line["t"] != "a":
                continue
            first = line["w"][0]
            if first[2] != 1 or any(
                word[1] == first[1] and word[2] == 1
                for other in pages[page][:index] if other and other["t"] == "a"
                for word in other["w"]
            ):
                continue
            surah = first[1]
            headers = [{"t": "b"}] if surah not in (1, 9) else []
            headers.append({"t": "s", "s": surah})
            spot = (page, index)
            for header in headers:
                spot = previous(*spot)
                if pages[spot[0]][spot[1]] is not None:
                    raise ValueError(f"page {page}: no room for surah {surah} header")
                pages[spot[0]][spot[1]] = header


def trim(page, lines, layout):
    used = [index for index, line in enumerate(lines) if line is not None]
    if page > 2 and len(used) != LINES_PER_PAGE:
        blank = sorted(set(range(LINES_PER_PAGE)) - set(used))
        raise ValueError(f"page {page}: lines {[index + 1 for index in blank]} blank")
    trimmed = lines[used[0]: used[-1] + 1]
    if any(line is None for line in trimmed):
        raise ValueError(f"page {page}: gap between lines")

    return trimmed


def page_start(lines):
    first = next(line for line in lines if line["t"] == "a")["w"][0]
    return [first[1], first[2]]


def write_layout(layout, pages):
    """Rewrites the page and surah starts by this Mushaf's own pages."""
    starts = [page_start(lines) for lines in pages]
    surah_starts = []
    for surah in range(1, 115):
        page = max(index for index, start in enumerate(starts) if start <= [surah, 1]) + 1
        surah_starts.append(page)
    layout = dict(layout, pageStarts=starts, surahStartPages=surah_starts)
    with open(PAGES_JSON, "w", encoding="utf-8") as handle:
        json.dump(layout, handle, separators=(",", ":"))
        handle.write("\n")


def write_fonts(cache):
    if os.path.isdir(FONTS):
        for name in os.listdir(FONTS):
            if name.endswith(".deflate"):
                os.remove(os.path.join(FONTS, name))
    os.makedirs(FONTS, exist_ok=True)

    total = 0
    for page in range(1, PAGE_COUNT + 1):
        with open(os.path.join(cache, "fonts", f"p{page}.ttf"), "rb") as handle:
            font = handle.read()
        if font[:4] != b"\x00\x01\x00\x00":
            raise ValueError(f"page {page}: not a TrueType font")
        # Raw deflate, which java.util.zip.Inflater(nowrap = true) reads.
        compressor = zlib.compressobj(9, zlib.DEFLATED, -15)
        packed = compressor.compress(font) + compressor.flush()
        total += len(packed)
        with open(os.path.join(FONTS, f"tajweed-page{page:03d}.ttf.deflate"), "wb") as handle:
            handle.write(packed)
    return total


def main():
    parser = argparse.ArgumentParser()
    parser.add_argument("--cache", required=True)
    args = parser.parse_args()

    with open(PAGES_JSON, encoding="utf-8") as handle:
        layout = json.load(handle)

    download(args.cache)

    words = collect_words(args.cache)
    if sorted(words) != list(range(1, PAGE_COUNT + 1)):
        raise ValueError("words missing from some pages")
    lines = {page: page_lines(page, words[page], layout) for page in words}
    fill_headers(lines)
    pages = [trim(page, lines[page], layout) for page in range(1, PAGE_COUNT + 1)]
    with open(LINES_JSON, "w", encoding="utf-8") as handle:
        json.dump({"pageCount": PAGE_COUNT, "pages": pages}, handle, ensure_ascii=False, separators=(",", ":"))
        handle.write("\n")

    write_layout(layout, pages)
    total = write_fonts(args.cache)
    print(f"lines: {os.path.getsize(LINES_JSON) / 1024:.0f} KB, fonts: {total / 1048576:.1f} MB deflated")


if __name__ == "__main__":
    sys.exit(main())
