"""Creates the layers of another Minecraft version from the 26.3 ones.

Usage: python scripts/make_layers.py <mc> <neo_version> <forge_version> <minecraft_version_range> <neo_range_start>
e.g.   python scripts/make_layers.py 26.2 26.2.0.93 65.1.6 "[26.2,26.9)" 26.2.0.93

Copies version-26.3 to version-<mc> (the Minecraft code of that version, edited from there) and neoforge-26.3 and forge-26.3 to
neoforge-<mc> and forge-<mc> with the versions replaced. Viewer plugins (the compat folder) are not copied: each viewer has its own
build per version, so they are added one version at a time. Never overwrites a folder that already exists.
"""
import re
import shutil
import sys
from pathlib import Path

ROOT = Path(__file__).resolve().parent.parent
SKIP = {"build", "run", ".gradle", ".idea", "libs"}


def copy(src, dst, skip=SKIP):
    shutil.copytree(src, dst, ignore=lambda d, names: [n for n in names if n in skip])


def rewrite(path, pairs, regex=()):
    text = path.read_text(encoding="utf-8")
    for a, b in pairs:
        text = text.replace(a, b)
    for a, b in regex:
        text = re.sub(a, b, text, flags=re.MULTILINE)
    path.write_text(text, encoding="utf-8", newline="\n")


def main(mc, neo, forge, mc_range, neo_start):
    for old, new in (("version-26.3", f"version-{mc}"), ("neoforge-26.3", f"neoforge-{mc}"), ("forge-26.3", f"forge-{mc}")):
        if (ROOT / new).exists():
            sys.exit(f"{new} already exists")
    copy(ROOT / "version-26.3", ROOT / f"version-{mc}")
    for loader in ("neoforge", "forge"):
        folder = ROOT / f"{loader}-{mc}"
        copy(ROOT / f"{loader}-26.3", folder, SKIP | {"compat"})
        props = folder / "gradle.properties"
        rewrite(props, [("minecraft_version=26.3", f"minecraft_version={mc}")],
                [(r"^neo_version=.*$", f"neo_version={neo}"), (r"^neo_version_range=.*$", f"neo_version_range=[{neo_start},)"),
                 (r"^forge_version=.*$", f"forge_version={forge}"), (r"^minecraft_version_range=.*$", f"minecraft_version_range={mc_range}")])
        rewrite(folder / "settings.gradle", [("26.3", mc)])
        gradle = folder / "build.gradle"
        java = "21" if mc.startswith("1.21") else "17" if mc.startswith("1.20") else "25"
        rewrite(gradle, [("JavaLanguageVersion.of(25)", f"JavaLanguageVersion.of({java})")])
        rewrite(gradle, [("version-26.3", f"version-{mc}"), (f"barelycore:26.3-{loader}", f"barelycore:{mc}-{loader}")],
                [(r"^.*libs/bei-.*$\n", "")])
        text = gradle.read_text(encoding="utf-8")
        cut = text.find("// --- Optional integrations ---")
        if cut >= 0:  # viewer, SMWTI and Jade builds differ per version: they are added one version at a time
            gradle.write_text(text[:cut].rstrip() + "\n", encoding="utf-8", newline="\n")
        gradle.write_text(gradle.read_text(encoding="utf-8").rstrip() + "\n\n// A version's own data files win over common's.\ntasks.named('processResources') { duplicatesStrategy = DuplicatesStrategy.EXCLUDE }\n", encoding="utf-8", newline="\n")
        toml = folder / "src/main/templates/META-INF" / ("neoforge.mods.toml" if loader == "neoforge" else "mods.toml")
        if loader == "forge":
            rewrite(toml, [('versionRange = "[26.3,26.4)"', f'versionRange = "{mc_range}"')])
        # the dev hook and the shared tests live in the version folder and common; nothing else names the version
    print(f"created version-{mc}, neoforge-{mc}, forge-{mc}")


if __name__ == "__main__":
    main(*sys.argv[1:6])
