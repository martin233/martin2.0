#!/usr/bin/env python3
"""
Builds Martin 2.0's offline normalized exercise catalog from RepDB Free
(https://github.com/RepDB/exercise-dataset — 708 exercises, metadata only).

Usage:
    python scripts/build_exercise_catalog.py
    python scripts/build_exercise_catalog.py --input path/to/exercises.json --skip-head-check
"""

from __future__ import annotations

import argparse
import json
import re
import sys
import urllib.error
import urllib.request
from pathlib import Path
from typing import Any

REPDB_RAW_BASE = "https://raw.githubusercontent.com/RepDB/exercise-dataset/main/"
REPDB_JSON_URL = REPDB_RAW_BASE + "exercises.json"

VALID_MUSCLES = {
    "CHEST",
    "LATS",
    "UPPER_MID_BACK",
    "FRONT_DELTS",
    "SIDE_DELTS",
    "REAR_DELTS",
    "BICEPS",
    "TRICEPS",
    "FOREARMS",
    "QUADS",
    "HAMSTRINGS",
    "GLUTES",
    "ADDUCTORS",
    "CALVES",
    "ABS_CORE",
}

# Deterministic 100% mapping from all 32 RepDB Free muscles -> Martin 2.0 15-muscle keys
MUSCLE_MAP: dict[str, str] = {
    "pectoralis_major": "CHEST",
    "latissimus_dorsi": "LATS",
    "rhomboids": "UPPER_MID_BACK",
    "trapezius": "UPPER_MID_BACK",
    "erector_spinae": "UPPER_MID_BACK",
    "infraspinatus_teres_minor": "UPPER_MID_BACK",
    "supraspinatus": "UPPER_MID_BACK",
    "anterior_deltoid": "FRONT_DELTS",
    "lateral_deltoid": "SIDE_DELTS",
    "posterior_deltoid": "REAR_DELTS",
    "biceps_brachii": "BICEPS",
    "brachialis": "BICEPS",
    "triceps_brachii": "TRICEPS",
    "brachioradialis": "FOREARMS",
    "forearms": "FOREARMS",
    "forearm_flexors": "FOREARMS",
    "forearm_extensors": "FOREARMS",
    "quadriceps": "QUADS",
    "hip_flexors": "QUADS",  # Overridden to ABS_CORE when body_part == "core"
    "hamstrings": "HAMSTRINGS",
    "gluteus_maximus": "GLUTES",
    "gluteus_medius": "GLUTES",
    "abductors": "GLUTES",
    "adductors": "ADDUCTORS",
    "gastrocnemius": "CALVES",
    "soleus": "CALVES",
    "tibialis_anterior": "CALVES",
    "rectus_abdominis": "ABS_CORE",
    "obliques": "ABS_CORE",
    "transverse_abdominis": "ABS_CORE",
    "quadratus_lumborum": "ABS_CORE",
    "serratus_anterior": "ABS_CORE",
}

MACHINE_EQUIP = {
    "ab_crunch_machine",
    "assisted_pullup_machine",
    "back_extension_machine",
    "bicep_curl_machine",
    "chest_fly_machine",
    "chest_press_machine",
    "dip_machine",
    "donkey_calf_raise_machine",
    "glute_ham_developer",
    "hack_squat",
    "hip_abduction_machine",
    "hip_adduction_machine",
    "hip_thrust_machine",
    "lat_pulldown_machine",
    "leg_curl",
    "leg_extension",
    "leg_press",
    "pec_deck",
    "plate_loaded_dip_machine",
    "plate_loaded_lateral_raise_machine",
    "preacher_curl_machine",
    "reverse_fly_machine",
    "seated_calf_raise_machine",
    "seated_row_machine",
    "shoulder_press_machine",
    "shrug_machine",
    "standing_calf_raise_machine",
    "tricep_extension_machine",
}

BARBELL_EQUIP = {"barbell", "ez_bar", "trap_bar"}
DUMBBELL_EQUIP = {"dumbbell", "kettlebell"}
BODYWEIGHT_EQUIP = {"pull_up_bar", "dip_station", "rings", "flat_bench"}


def map_muscle(raw: str, body_part: str) -> str:
    key = raw.strip().lower()
    if key == "hip_flexors" and body_part == "core":
        return "ABS_CORE"
    if key not in MUSCLE_MAP:
        raise ValueError(f"Unmapped RepDB muscle: {raw!r}")
    return MUSCLE_MAP[key]


def map_muscles(raw_list: list[str] | None, body_part: str) -> list[str]:
    seen: list[str] = []
    for raw in raw_list or []:
        mapped = map_muscle(raw, body_part)
        if mapped not in seen:
            seen.append(mapped)
    return seen


def map_equipment(raw_equip: Any, is_bodyweight: bool, name: str) -> str:
    tokens: list[str] = []
    if isinstance(raw_equip, list):
        tokens = [str(e).strip().lower() for e in raw_equip if e]
    elif isinstance(raw_equip, str) and raw_equip.strip():
        tokens = [raw_equip.strip().lower()]

    lower_name = name.lower()
    if "smith_machine" in tokens or "smith" in lower_name:
        return "Smith"
    if any(t in MACHINE_EQUIP for t in tokens):
        return "Machine"
    if "cable" in tokens or "cable" in lower_name:
        return "Cable"
    if any(t in DUMBBELL_EQUIP for t in tokens):
        return "Dumbbell"
    if any(t in BARBELL_EQUIP for t in tokens):
        return "Barbell"
    if is_bodyweight or not tokens or all(t in BODYWEIGHT_EQUIP for t in tokens):
        return "Bodyweight"
    if "plates" in tokens:
        return "Machine" if "machine" in lower_name else "Other"
    return "Other"


def classify_movement_pattern(
    name: str,
    category: str,
    force_type: str,
    mechanic: str,
    body_part: str,
    primary: list[str],
) -> str:
    n = name.lower()
    cat = (category or "").lower()
    p0 = primary[0] if primary else ""

    if cat == "stretching":
        return "mobility"
    if cat == "plyometrics" or "box jump" in n or "depth jump" in n or "jump" in n and p0 in {"QUADS", "GLUTES", "CALVES"} and cat != "strength":
        return "plyo"
    if cat == "cardio":
        return "cardio"

    # Chest patterns
    if p0 == "CHEST":
        if any(k in n for k in ("fly", "flye", "pec deck", "crossover", "pullover")):
            return "chest_fly"
        if "incline" in n:
            return "incline_push"
        if "dip" in n or "decline" in n or "press" in n or "push-up" in n or "push up" in n:
            return "flat_push"
        return "flat_push"

    # Shoulders
    if p0 == "FRONT_DELTS":
        if any(k in n for k in ("press", "arnold", "handstand", "push press")):
            return "vertical_push"
        return "front_raise"
    if p0 == "SIDE_DELTS":
        if "upright row" in n:
            return "lateral_raise"
        return "lateral_raise"
    if p0 == "REAR_DELTS":
        return "rear_delt"

    # Back
    if p0 == "LATS":
        if any(k in n for k in ("pulldown", "pull-up", "pull up", "chin-up", "chin up", "pullover")):
            return "vertical_pull"
        return "horizontal_row"
    if p0 == "UPPER_MID_BACK":
        if any(k in n for k in ("row", "t-bar", "seal")):
            return "horizontal_row"
        if any(k in n for k in ("pulldown", "pull-up", "chin-up")):
            return "vertical_pull"
        if any(k in n for k in ("face pull", "reverse fly", "pull-apart", "pull apart")):
            return "rear_delt"
        if any(k in n for k in ("deadlift", "good morning", "back extension", "hyperextension")):
            return "hip_hinge"
        if "shrug" in n:
            return "shrug"
        return "horizontal_row"

    # Arms
    if p0 == "BICEPS":
        return "biceps"
    if p0 == "TRICEPS":
        return "triceps"
    if p0 == "FOREARMS":
        return "forearms"

    # Lower body
    if p0 == "QUADS":
        if "extension" in n or "sissy" in n:
            return "quad_isolation"
        return "quad_compound"
    if p0 == "HAMSTRINGS":
        if any(k in n for k in ("curl", "nordic", "glute-ham", "glute ham")):
            return "hamstring_curl"
        return "hip_hinge"
    if p0 == "GLUTES":
        if any(k in n for k in ("rdl", "romanian", "deadlift", "good morning", "pull-through", "pull through", "swing")):
            return "hip_hinge"
        if any(k in n for k in ("squat", "lunge", "split squat", "step-up", "step up", "leg press")):
            return "quad_compound"
        return "glute_isolation"
    if p0 == "ADDUCTORS":
        return "adductor"
    if p0 == "CALVES":
        return "calves"
    if p0 == "ABS_CORE":
        return "core"

    return "other"


def derive_media_url(rel_path: str | None) -> str | None:
    if not rel_path or not isinstance(rel_path, str):
        return None
    cleaned = rel_path.strip().lstrip("/")
    if not cleaned:
        return None
    return REPDB_RAW_BASE + cleaned


def generate_aliases(name: str, existing_id: str) -> list[str]:
    aliases: list[str] = []
    # Strip parentheticals as a helpful search alias
    stripped = re.sub(r"\s*\([^)]*\)", "", name).strip()
    if stripped and stripped.lower() != name.lower():
        aliases.append(stripped)
    if "romanian deadlift" in name.lower():
        aliases.append(re.sub(r"romanian deadlift", "RDL", name, flags=re.I))
    if "t-bar" in name.lower():
        aliases.append(name.replace("T-Bar", "T Bar"))
    return aliases


# Exact RepDB IDs verified against exercises.json so every Martin 2.0 split lift
# resolves cleanly without colliding with its own Best Match swap alternatives.
SPLIT_PARITY_ALIAS_TARGETS: dict[str, list[str]] = {
    # Push
    "seated-smith-machine-shoulder-press": ["65° Smith Machine Shoulder Press", "High-Incline Shoulder Press 65° (Machine)"],
    "cable-fly": ["Dual-Cable Chest Fly", "Seated Cable Chest Fly"],
    "cable-lateral-raise": ["Cuffed One-Arm Cable Lateral Raise", "Single-Arm Cable Lateral Raise"],
    "single-arm-tricep-pushdown": ["Cross-Body Single-Arm Triceps Ext (Cable)", "Cross-Body Single-Arm Triceps Extension"],
    "cable-overhead-tricep-extension": ["Katana Overhead Dual-Cable Ext", "Katana Overhead Triceps Extension"],
    # Pull
    "one-arm-lat-pulldown": ["Single-Arm Kneeling Iliac Lat Pulldown", "Kneeling Single-Arm Lat Pulldown"],
    "t-bar-row": ["Chest-Supported Wide T-Bar Row (Machine)", "Wide T-Bar Row"],
    "chest-supported-machine-row": ["Chest-Supported Neutral Close Row (Machine)", "Neutral Close Row"],
    "cable-reverse-fly": ["Cross-Body Dual-Cable Rear Delt Fly", "Dual-Cable Rear Delt Fly"],
    "machine-preacher-curl": ["Preacher Curl (Machine/Cable)", "Preacher Curl"],
    "ez-bar-reverse-curl": ["Reverse EZ-Bar Curl (Cable)", "Reverse Cable Curl"],
    # Legs A
    "seated-leg-curl": ["Seated Leg Curl (Machine)"],
    "hack-squat": ["Hack / Pendulum Squat (Alt: Smith)", "Hack / Pendulum", "Pendulum Squat"],
    "leg-press": ["45° Leg Press Low & Narrow", "45° Leg Press"],
    "leg-extension": ["Leg Extension (Machine)"],
    "standing-calf-raise": ["Standing / Leg Press Calf Raise", "Leg Press Calf Raise"],
    "machine-seated-crunch": ["Panatta Dual-Axis Ab Crunch", "Dual-Axis Ab Crunch"],
    # Upper
    "chest-press-machine": ["Flat Converging Chest Press (Machine)", "Flat Press"],
    "lat-pulldown": ["Wide Neutral-Grip Lat Pulldown"],
    "wide-grip-seated-cable-row": ["Wide Pronated Seated Cable Row"],
    "plate-loaded-lateral-raise": ["Machine Lateral Raise"],
    "cable-hammer-curl": ["Rope Hammer Curl (Cable)"],
    "face-pull": ["High-to-Forehead Rope Face Pull"],
    # Legs B
    "lying-leg-curl": ["Lying Leg Curl (Machine)"],
    "smith-machine-rdl": ["Smith Machine RDL", "Smith Machine RDL (Alt: DB RDL)", "Smith RDL"],
    "smith-machine-bulgarian-split": ["Smith Bulgarian Split Squat"],
    "hip-thrust": ["Hip Thrust / Glute Drive Machine", "Glute Drive Machine"],
    "hip-adduction": ["Hip Adduction Machine"],
    "cable-crunch": ["Kneeling Cable Crunch"],
}

# Minimal custom entries for Martin 2.0 split lifts whose exact machine/cable variant
# is not in RepDB Free, keeping RepDB's closest twins available as Best Matches.
CUSTOM_SPLIT_ENTRIES: list[dict[str, Any]] = [
    {
        "id": "martin-incline-converging-chest-press",
        "name": "Incline Converging Chest Press 30°",
        "aliases": ["Incline Converging Chest Press", "Incline Machine Chest Press", "Incline Press"],
        "equipment": "Machine",
        "movementPattern": "incline_push",
        "primaryMuscles": ["CHEST"],
        "secondaryMuscles": ["FRONT_DELTS", "TRICEPS"],
        "isUnilateral": False,
        "isBodyweight": False,
        "instructions": [
            "Set the seat so the handles align with your upper-mid chest at roughly a 30° angle.",
            "Retract and depress your shoulder blades into the back pad and plant both feet firmly.",
            "Press smoothly along the converging arc without letting your shoulders roll forward.",
            "Lower under 2–3s control into a deep, comfortable chest stretch before driving the next rep.",
        ],
        "mediaStartUrl": None,
        "mediaPeakUrl": None,
    },
    {
        "id": "martin-incline-behind-back-cable-curl",
        "name": "60° Incline Behind-the-Back Cable Curl",
        "aliases": ["Behind-the-Back Cable Curl", "Bayesian Cable Curl"],
        "equipment": "Cable",
        "movementPattern": "biceps",
        "primaryMuscles": ["BICEPS"],
        "secondaryMuscles": ["FOREARMS"],
        "isUnilateral": True,
        "isBodyweight": False,
        "instructions": [
            "Set a single low pulley and step slightly forward (or lean against a 60° incline bench) so your upper arm trails behind your torso.",
            "Pin your elbow behind your midline and curl the handle up with a supinated grip.",
            "Squeeze the biceps at the top without letting the elbow drift forward.",
            "Lower slowly back into a full stretched position.",
        ],
        "mediaStartUrl": None,
        "mediaPeakUrl": None,
    },
    {
        "id": "martin-low-to-high-seated-cable-fly",
        "name": "30° Low-to-High Seated Cable Fly",
        "aliases": ["Low-to-High Cable Fly", "Incline Cable Fly"],
        "equipment": "Cable",
        "movementPattern": "chest_fly",
        "primaryMuscles": ["CHEST"],
        "secondaryMuscles": ["FRONT_DELTS"],
        "isUnilateral": False,
        "isBodyweight": False,
        "instructions": [
            "Set a bench to 30° centered between two low cable pulleys.",
            "Hold the handles with a soft, fixed bend in the elbows and open wide into an upper-chest stretch.",
            "Sweep both arms upward and inward until your hands meet over your upper chest.",
            "Return under control without shrugging the shoulders.",
        ],
        "mediaStartUrl": None,
        "mediaPeakUrl": None,
    },
    {
        "id": "martin-incline-rope-skull-crusher",
        "name": "Incline Rope Skull Crushers 45°",
        "aliases": ["Incline Cable Skull Crusher", "Rope Skull Crushers"],
        "equipment": "Cable",
        "movementPattern": "triceps",
        "primaryMuscles": ["TRICEPS"],
        "secondaryMuscles": [],
        "isUnilateral": False,
        "isBodyweight": False,
        "instructions": [
            "Set a bench to 45° facing away from a low or mid cable stack with a rope attachment.",
            "Lock your upper arms overhead at a slight backward angle to load the long head of the triceps.",
            "Bend at the elbows to lower the rope behind your head into a deep stretch.",
            "Extend cleanly to full lockout while keeping elbows stationary.",
        ],
        "mediaStartUrl": None,
        "mediaPeakUrl": None,
    },
]


def verify_sample_media_urls(entries: list[dict[str, Any]], sample_count: int = 5) -> None:
    candidates = [e for e in entries if e.get("mediaStartUrl") and e.get("mediaPeakUrl")]
    step = max(1, len(candidates) // sample_count)
    checked = 0
    for item in candidates[::step][:sample_count]:
        for key in ("mediaStartUrl", "mediaPeakUrl"):
            url = item[key]
            req = urllib.request.Request(url, method="HEAD", headers={"User-Agent": "Martin2-CatalogBuilder/1.0"})
            try:
                with urllib.request.urlopen(req, timeout=10) as resp:
                    if resp.status != 200:
                        raise RuntimeError(f"HEAD {url} returned HTTP {resp.status}")
                    checked += 1
            except urllib.error.URLError as exc:
                raise RuntimeError(f"Failed HTTP HEAD check for {url}: {exc}") from exc
    print(f"Verified {checked} sample RepDB media URLs via HTTP HEAD (all 200 OK).")


def find_fuzzy_id(by_id: dict[str, dict[str, Any]], wanted_id: str, aliases: list[str]) -> str | None:
    if wanted_id in by_id:
        return wanted_id
    # Fallback: match by normalized tokens against RepDB names/ids
    wanted_tokens = set(re.findall(r"[a-z0-9]+", wanted_id.lower()))
    best_id: str | None = None
    best_score = 0
    for eid, entry in by_id.items():
        etokens = set(re.findall(r"[a-z0-9]+", f"{eid} {entry['name']}".lower()))
        overlap = len(wanted_tokens & etokens)
        if overlap > best_score:
            best_score = overlap
            best_id = eid
    if best_score >= max(2, len(wanted_tokens) - 1):
        return best_id
    return None


def main() -> int:
    parser = argparse.ArgumentParser(description="Build Martin 2.0 offline RepDB exercise catalog.")
    parser.add_argument("--input", type=Path, default=None, help="Optional local path to RepDB exercises.json")
    parser.add_argument(
        "--output",
        type=Path,
        default=Path("app/src/main/assets/exercises_catalog.json"),
        help="Destination JSON asset path",
    )
    parser.add_argument("--skip-head-check", action="store_true", help="Skip live HTTP HEAD verification")
    args = parser.parse_args()

    if args.input:
        raw_payload = json.loads(args.input.read_text(encoding="utf-8"))
    else:
        req = urllib.request.Request(REPDB_JSON_URL, headers={"User-Agent": "Martin2-CatalogBuilder/1.0"})
        with urllib.request.urlopen(req, timeout=30) as resp:
            raw_payload = json.loads(resp.read().decode("utf-8"))

    raw_exercises = raw_payload["exercises"] if isinstance(raw_payload, dict) else raw_payload
    entries: list[dict[str, Any]] = []
    by_id: dict[str, dict[str, Any]] = {}

    for ex in raw_exercises:
        eid = str(ex["id"]).strip()
        if eid in by_id:
            raise ValueError(f"Duplicate RepDB id: {eid}")
        name = str(ex.get("name_en") or ex.get("name") or "").strip()
        if not name:
            raise ValueError(f"Missing name_en for id: {eid}")

        body_part = str(ex.get("body_part") or "").strip().lower()
        primary = map_muscles(ex.get("primary_muscles"), body_part)
        secondary = [m for m in map_muscles(ex.get("secondary_muscles"), body_part) if m not in primary]
        if not primary:
            # Safety fallback if an upstream entry ever lacks primary_muscles
            primary = ["ABS_CORE" if body_part == "core" else "QUADS"]

        # RepDB sorts primary_muscles alphabetically (e.g. ["biceps", "lats"], ["front_delts", "chest"],
        # ["glutes", "quadriceps"], ["upper_mid_back", "glutes", "quads"]). Reorder to put the
        # biomechanically dominant prime mover FIRST before classifying movementPattern.
        lower_name = name.lower()
        if "CHEST" in primary and any(k in lower_name for k in ("bench", "chest press", "fly", "flye", "pec deck", "dip", "push-up", "push up")):
            primary = ["CHEST"] + [m for m in primary if m != "CHEST"]
        elif any(k in lower_name for k in ("pulldown", "pull-up", "pull up", "chin-up", "chin up")) and "LATS" in primary:
            primary = ["LATS"] + [m for m in primary if m != "LATS"]
        elif any(k in lower_name for k in ("row", "t-bar", "seal")) and ("LATS" in primary or "UPPER_MID_BACK" in primary):
            lead = "UPPER_MID_BACK" if ("UPPER_MID_BACK" in primary and any(k in lower_name for k in ("wide", "t-bar", "chest-supported", "seal", "bent-over", "bent over", "barbell", "smith"))) else ("LATS" if "LATS" in primary else "UPPER_MID_BACK")
            primary = [lead] + [m for m in primary if m != lead]
        elif any(k in lower_name for k in ("squat", "leg press", "lunge", "step-up", "step up", "sissy")) and "QUADS" in primary:
            primary = ["QUADS"] + [m for m in primary if m != "QUADS"]
        elif any(k in lower_name for k in ("deadlift", "rdl", "romanian", "good morning")) and ("HAMSTRINGS" in primary or "GLUTES" in primary or "QUADS" in primary):
            if "hex" in lower_name or "trap bar" in lower_name or "sumo" in lower_name:
                lead = "QUADS" if "QUADS" in primary else ("GLUTES" if "GLUTES" in primary else "HAMSTRINGS")
            else:
                lead = "HAMSTRINGS" if "HAMSTRINGS" in primary else ("GLUTES" if "GLUTES" in primary else "QUADS")
            primary = [lead] + [m for m in primary if m != lead]

        is_bw = bool(ex.get("is_bodyweight", False))
        equipment = map_equipment(ex.get("equipment"), is_bw, name)
        pattern = classify_movement_pattern(
            name=name,
            category=str(ex.get("category") or ""),
            force_type=str(ex.get("force_type") or ""),
            mechanic=str(ex.get("mechanic") or ""),
            body_part=body_part,
            primary=primary,
        )

        # Final pattern-aligned primary muscle guarantee
        if pattern in {"quad_compound", "quad_isolation"} and "QUADS" in primary:
            primary = ["QUADS"] + [m for m in primary if m != "QUADS"]
        elif (
            pattern in {"hip_hinge", "hamstring_curl"}
            and "HAMSTRINGS" in primary
            and not any(k in lower_name for k in ("hip thrust", "glute bridge", "hyperextension", "back extension"))
        ):
            primary = ["HAMSTRINGS"] + [m for m in primary if m != "HAMSTRINGS"]

        flat_imgs = (ex.get("images") or {}).get("flat") or {}
        media_start = derive_media_url(flat_imgs.get("start"))
        media_peak = derive_media_url(flat_imgs.get("peak"))

        instructions = [str(s).strip() for s in (ex.get("instructions_en") or []) if str(s).strip()]

        entry = {
            "id": eid,
            "name": name,
            "aliases": generate_aliases(name, eid),
            "equipment": equipment,
            "movementPattern": pattern,
            "primaryMuscles": primary,
            "secondaryMuscles": secondary,
            "isUnilateral": bool(ex.get("is_unilateral", False)),
            "isBodyweight": is_bw,
            "instructions": instructions,
            "mediaStartUrl": media_start,
            "mediaPeakUrl": media_peak,
        }
        entries.append(entry)
        by_id[eid] = entry

    # Append minimal custom Martin 2.0 split-parity entries
    for custom in CUSTOM_SPLIT_ENTRIES:
        if custom["id"] not in by_id:
            entries.append(custom)
            by_id[custom["id"]] = custom

    # Attach Martin 2.0 split-seed aliases for 100% parity
    unmatched_targets: list[tuple[str, list[str]]] = []
    for wanted_id, aliases in SPLIT_PARITY_ALIAS_TARGETS.items():
        matched_id = find_fuzzy_id(by_id, wanted_id, aliases)
        if matched_id is None:
            unmatched_targets.append((wanted_id, aliases))
            continue
        target = by_id[matched_id]
        existing_lower = {target["name"].lower(), *(a.lower() for a in target["aliases"])}
        for alias in aliases:
            if alias.lower() not in existing_lower:
                target["aliases"].append(alias)
                existing_lower.add(alias.lower())

    if unmatched_targets:
        raise RuntimeError(f"Unmatched split alias target(s): {[t[0] for t in unmatched_targets]}")

    # Validate invariants
    seen_ids: set[str] = set()
    for e in entries:
        assert e["id"] not in seen_ids, f"Duplicate id: {e['id']}"
        seen_ids.add(e["id"])
        assert e["primaryMuscles"], f"Empty primaryMuscles on {e['id']}"
        for m in e["primaryMuscles"] + e["secondaryMuscles"]:
            assert m in VALID_MUSCLES, f"Invalid muscle {m} on {e['id']}"

    if not args.skip_head_check:
        verify_sample_media_urls(entries, sample_count=5)

    args.output.parent.mkdir(parents=True, exist_ok=True)
    minified = json.dumps(entries, ensure_ascii=False, separators=(",", ":"))
    args.output.write_text(minified, encoding="utf-8")
    size_kb = args.output.stat().st_size / 1024.0
    print(f"Wrote {len(entries)} exercises to {args.output} ({size_kb:.1f} KB).")
    return 0


if __name__ == "__main__":
    sys.exit(main())
