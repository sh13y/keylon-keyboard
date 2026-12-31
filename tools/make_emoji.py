"""Makes app/src/main/assets/emoji.txt from Unicode's emoji-test.txt. Only needed to rebuild that file.

    curl -LO https://unicode.org/Public/emoji/16.0/emoji-test.txt
    python tools/make_emoji.py emoji-test.txt app/src/main/assets/emoji.txt

Every group starts with a "#" line. Then one emoji a line: emoji <tab> name <tab> its man and woman versions.
A name that ends in "*" has skin tones. Data (c) Unicode, Inc., used under the Unicode License v3.
"""
import re
import sys

TONES = range(0x1F3FB, 0x1F400)
GROUPS = ["Smileys & Emotion", "People & Body", "Animals & Nature", "Food & Drink", "Travel & Places", "Activities",
          "Objects", "Symbols", "Flags"]


def tone(emoji, colour=0x1F3FB):
    """The skin tone goes after the first character, in place of the emoji mark."""
    rest = emoji[1:]
    return emoji[0] + chr(colour) + (rest[1:] if rest[:1] == "\ufe0f" else rest)


groups, every, group = {g: [] for g in GROUPS}, set(), None
for line in open(sys.argv[1], encoding="utf-8"):
    if line.startswith("# group: "):
        group = line[9:].strip()
    match = re.match(r"([0-9A-F ]+?)\s*; fully-qualified\s*# \S+ E[\d.]+ (.+)", line)
    if not match or group not in groups:
        continue
    emoji, name = "".join(chr(int(c, 16)) for c in match[1].split()), match[2].strip()
    every.add(emoji)
    if not any(ord(c) in TONES for c in emoji) and "facing right" not in name:
        groups[group].append((emoji, name))

out, total = [], 0
for group in GROUPS:
    names = {name: emoji for emoji, name in groups[group]}
    out.append("# " + group)
    items = groups[group]
    if group == "Flags":
        items = sorted(items, key=lambda e: e[1] != "flag: Sri Lanka")      # home first
    for emoji, name in items:
        gender = re.match(r"(?:man|woman)\b(.*)", name)
        if gender and "person" + gender[1] in names:
            continue                                                     # listed with the person
        people = [names[g + name[6:]] for g in ("man", "woman") if name.startswith("person") and g + name[6:] in names]
        out.append("\t".join([emoji, name.replace("flag: ", "flag ") + ("*" if tone(emoji) in every else "")]
                             + ([" ".join(people)] if people else [])))
        total += 1
open(sys.argv[2], "w", encoding="utf-8", newline="\n").write("\n".join(out) + "\n")
print(total, "emoji")
