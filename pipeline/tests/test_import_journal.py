# Invented data: nothing here comes from a real journal.
import sys
from pathlib import Path

import pytest

sys.path.insert(0, str(Path(__file__).parents[1]))
from import_journal import read_journal  # noqa: E402


@pytest.fixture
def journal(tmp_path):
    files = {
        "logs/acoustic/2026/11-03.md": "## Tags\n#lesson/g-chord #mode/full #status/advance #skill/chords\n",
        "logs/acoustic/2026/11-03-2.md": "No tags today\n",
        "logs/acoustic/2026/11-07-week.md": "#mode/full\n",
        "lessons.txt": "# a comment\n\n2026-11-07 electric,acoustic\n",
        "data/course_steps.csv": "course,position,title,state,done_on\njustin,1,\"One, two\",done,2026-11-03\njustin,2,Next,,\n",
        "data/songs.csv": "lane,title,instrument,state,note\nlearning,Песня,acoustic,active,\n",
        "data/chord_changes.csv": "change,tested_on,clean_min,clean_max,attempts,bpm,verdict\nG to C,2026-11-03,8,9,20,,Slow\n",
        "data/next_steps.csv": "track,note\ntheory,Read the staff.\n",
    }
    for name, text in files.items():
        (tmp_path / name).parent.mkdir(parents=True, exist_ok=True)
        (tmp_path / name).write_text(text, encoding="utf-8")
    return tmp_path


def test_reads_every_part_of_the_journal(journal):
    data = read_journal(journal)

    assert sorted((s["practisedOn"], s["dayPosition"], s["focus"], s["outcome"]) for s in data["sessions"]) == [
        ("2026-11-03", 1, "g-chord", "advance"), ("2026-11-03", 2, None, None)]
    assert data["lessons"] == [{"taughtOn": "2026-11-07", "instrument": "electric"},
                               {"taughtOn": "2026-11-07", "instrument": "acoustic"}]
    assert data["courseSteps"][0] == {"course": "justin", "position": 1, "title": "One, two", "state": "done", "doneOn": "2026-11-03"}
    assert data["courseSteps"][1]["state"] is None
    assert data["songs"][0]["title"] == "Песня"
    assert data["chordChangeTests"][0]["cleanMin"] == 8
    assert data["chordChangeTests"][0]["bpm"] is None
    assert data["nextSteps"] == [{"track": "theory", "note": "Read the staff."}]


def test_refuses_a_log_it_cannot_date(journal):
    (journal / "logs/acoustic/2026/nov-4.md").write_text("", encoding="utf-8")

    with pytest.raises(ValueError, match="nov-4.md"):
        read_journal(journal)
