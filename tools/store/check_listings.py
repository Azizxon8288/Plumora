#!/usr/bin/env python3
"""Checks the store texts in store/listings against the stores' limits and the naming rules.

Limits (checked on 2026-12-22): Google Play name 30, short description 80, full description
4,000 characters (support.google.com/googleplay/android-developer/answer/9859152); App Store
name 30, subtitle 30, promotional text 170, description 4,000 characters, keywords 100 bytes,
each keyword longer than two characters (developer.apple.com/help/app-store-connect/reference/
app-information). No other game's name, and none of the words the project rules forbid.

Run from the repository root:  python3 tools/store/check_listings.py
"""

import os
import re
import sys

ROOT = os.path.abspath(os.path.join(os.path.dirname(__file__), "..", ".."))
LISTINGS = os.path.join(ROOT, "store", "listings")
LANGUAGES = ("en", "ru", "uz")

CHARACTER_LIMITS = {
    "name": 30,
    "play_short_description": 80,
    "appstore_subtitle": 30,
    "appstore_promotional_text": 170,
    "full_description": 4000,
}
KEYWORD_BYTES = 100
MIN_KEYWORD_LENGTH = 3

# Words the project rules forbid, and names of other match-3 games.
FORBIDDEN = [
    "candy", "crush", "saga", "bejeweled", "homescapes", "gardenscapes", "royal match", "toon blast",
    "toy blast", "fishdom", "cookie jam", "farm heroes", "township", "matchington", "lily's garden",
    "june's journey", "project makeover", "royal kingdom",
]
EMOJI = re.compile("[\U0001F300-\U0001FAFF\u2600-\u27BF]")


def read(language, field):
    with open(os.path.join(LISTINGS, language, field + ".txt"), encoding="utf-8") as source:
        return source.read().strip()


def problems_for(language):
    problems = []
    for field, limit in CHARACTER_LIMITS.items():
        text = read(language, field)
        if not text:
            problems.append(f"{field} is empty")
        if len(text) > limit:
            problems.append(f"{field}: {len(text)} characters, the limit is {limit}")
    short = read(language, "play_short_description")
    if "\n" in short or EMOJI.search(short):
        problems.append("play_short_description must be one line without emoji")
    keywords = read(language, "appstore_keywords")
    size = len(keywords.encode("utf-8"))
    if size > KEYWORD_BYTES:
        problems.append(f"appstore_keywords: {size} bytes, the limit is {KEYWORD_BYTES}")
    for keyword in keywords.split(","):
        if len(keyword.strip()) < MIN_KEYWORD_LENGTH:
            problems.append(f"appstore_keywords: '{keyword}' is shorter than {MIN_KEYWORD_LENGTH} characters")
    everything = " ".join(read(language, field) for field in (*CHARACTER_LIMITS, "appstore_keywords")).lower()
    for word in FORBIDDEN:
        if word in everything:
            problems.append(f"uses '{word}'")
    return problems


def main():
    failed = False
    for language in LANGUAGES:
        problems = problems_for(language)
        sizes = ", ".join(f"{field} {len(read(language, field))}" for field in CHARACTER_LIMITS)
        keyword_bytes = len(read(language, "appstore_keywords").encode("utf-8"))
        print(f"{language}: {sizes}, appstore_keywords {keyword_bytes} bytes")
        for problem in problems:
            print(f"  FAIL {problem}")
        failed = failed or bool(problems)
    print("FAILED" if failed else "OK: all listings are within the limits")
    return 1 if failed else 0


if __name__ == "__main__":
    sys.exit(main())
