#!/usr/bin/env python3
"""Send the practice journal to the dashboard, which replaces what it had.

Usage: GUITAR_COACH_URL=https://... APP_PASSWORD=... python3 import_journal.py <journal-dir>

Standard library only, so it runs anywhere Python 3.11+ does.
"""
import csv
import json
import os
import re
import sys
import urllib.error
import urllib.request
from pathlib import Path

LOG_NAME = re.compile(r"(\d{2}-\d{2})(?:-(\d+))?\.md")


def tag(text, name):
    found = re.search(rf"#{name}/(\S+)", text)
    return found[1] if found else None


def read_sessions(journal):
    sessions = []
    for log in sorted(journal.glob("logs/*/*/*.md")):
        name = LOG_NAME.fullmatch(log.name)
        if name is None:
            if "week" in log.name:
                continue
            raise ValueError(f"Unexpected log file name: {log}")
        text = log.read_text(encoding="utf-8")
        sessions.append({
            "practisedOn": f"{log.parent.name}-{name[1]}",
            "instrument": log.parent.parent.name,
            "dayPosition": int(name[2] or 1),
            "mode": tag(text, "mode"),
            "outcome": tag(text, "status"),
            "focus": tag(text, "lesson"),
            "sourcePath": log.relative_to(journal).as_posix(),
        })
    return sessions


def read_lessons(journal):
    lessons = []
    for line in (journal / "lessons.txt").read_text(encoding="utf-8").splitlines():
        if line.strip() and not line.startswith("#"):
            taught_on, instruments = line.split(maxsplit=1)
            lessons += [{"taughtOn": taught_on, "instrument": instrument.strip()}
                        for instrument in instruments.split(",")]
    return lessons


def read_csv(journal, name, columns):
    """columns: the CSV column -> (the API field, its type). An empty cell is null."""
    with open(journal / "data" / name, encoding="utf-8", newline="") as file:
        return [{field: convert(row[column]) if row[column] else None
                 for column, (field, convert) in columns.items()} for row in csv.DictReader(file)]


def read_journal(journal):
    return {
        "sessions": read_sessions(journal),
        "lessons": read_lessons(journal),
        "courseSteps": read_csv(journal, "course_steps.csv", {
            "course": ("course", str), "position": ("position", int), "title": ("title", str),
            "state": ("state", str), "done_on": ("doneOn", str)}),
        "songs": read_csv(journal, "songs.csv", {
            "title": ("title", str), "instrument": ("instrument", str), "lane": ("lane", str),
            "state": ("state", str), "note": ("note", str)}),
        "chordChangeTests": read_csv(journal, "chord_changes.csv", {
            "change": ("chordChange", str), "tested_on": ("testedOn", str), "clean_min": ("cleanMin", int),
            "clean_max": ("cleanMax", int), "attempts": ("attempts", int), "bpm": ("bpm", int),
            "verdict": ("verdict", str)}),
        "nextSteps": read_csv(journal, "next_steps.csv", {"track": ("track", str), "note": ("note", str)}),
    }


def send(method, url, body, cookie=None):
    headers = {"Content-Type": "application/json"} | ({"Cookie": cookie} if cookie else {})
    request = urllib.request.Request(url, json.dumps(body).encode(), headers, method=method)
    try:
        return urllib.request.urlopen(request, timeout=60)
    except urllib.error.HTTPError as error:
        sys.exit(f"{method} {url} answered {error.code}: {error.read().decode(errors='replace')}")


def main():
    journal = read_journal(Path(sys.argv[1]))
    app_url = os.environ["GUITAR_COACH_URL"].rstrip("/")
    login = send("POST", f"{app_url}/api/login", {"password": os.environ["APP_PASSWORD"]})
    send("PUT", f"{app_url}/api/journal", journal, cookie=login.headers["Set-Cookie"].split(";")[0])
    print("Imported " + ", ".join(f"{len(rows)} {name}" for name, rows in journal.items()))


if __name__ == "__main__":
    main()
