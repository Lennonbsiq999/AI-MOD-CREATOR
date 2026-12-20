"""Verify the remapped ToastTPA JAR before uploading it."""

import json
import re
import sys
import zipfile
from pathlib import Path


def verify(path: Path, version: str) -> None:
    with zipfile.ZipFile(path) as jar:
        damaged = jar.testzip()
        if damaged:
            raise ValueError(f"Damaged ZIP entry: {damaged}")
        metadata = json.loads(jar.read("fabric.mod.json"))
        if metadata["id"] != "toasttpa" or metadata["version"] != version:
            raise ValueError("Unexpected mod ID or version")
        if metadata["depends"]["minecraft"] != "~1.21.11":
            raise ValueError("Unexpected Minecraft version")
        if metadata["environment"] != "client":
            raise ValueError("Expected a client-only mod")
        if metadata["entrypoints"]["client"] != ["dev.toastomat.toasttpa.ToastTpaClient"]:
            raise ValueError("Unexpected client entrypoint")
        for name in ("Client", "Screen", "SettingsScreen", "ProfilesScreen", "Theme", "Heads", "Button"):
            entry = f"dev/toastomat/toasttpa/ToastTpa{name}.class"
            if jar.read(entry)[:4] != bytes.fromhex("CAFEBABE"):
                raise ValueError(f"Invalid class: {entry}")
        languages = [
            json.loads(jar.read(f"assets/toasttpa/lang/{language}.json"))
            for language in ("en_us", "de_de")
        ]
        if languages[0].keys() != languages[1].keys():
            raise ValueError("Translation keys differ")
        for key in languages[0]:
            placeholders = [sorted(re.findall(r"%(?:\d+\$)?[sd]", lang[key])) for lang in languages]
            if placeholders[0] != placeholders[1]:
                raise ValueError(f"Translation placeholders differ: {key}")
    print(f"Verified {path.name} for Minecraft 1.21.11")


if __name__ == "__main__":
    verify(Path(sys.argv[1]), sys.argv[2])
