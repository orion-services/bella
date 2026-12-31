"""Rewrite VSIX store links that vsce turns into git clone URLs.

Open VSX and the Visual Studio Marketplace read Homepage, Repository, and Bugs
from extension.vsixmanifest. vsce normalizes a GitHub repository field with
hosted-git-info, which drops the Scaffolding tree path and emits
https://github.com/orion-services/bella.git. A browser opening that URL lands
on the default branch, which does not contain the extension.
"""

from __future__ import annotations

import json
import re
import sys
import zipfile
from pathlib import Path

REPOSITORY = "https://github.com/orion-services/bella/tree/Scaffolding/vscode"
HOMEPAGE = "https://bella.orion-services.dev"
BUGS = "https://github.com/orion-services/bella/issues"

LINK_PROPERTIES = {
    "Microsoft.VisualStudio.Services.Links.Source": REPOSITORY,
    "Microsoft.VisualStudio.Services.Links.Getstarted": REPOSITORY,
    "Microsoft.VisualStudio.Services.Links.GitHub": REPOSITORY,
    "Microsoft.VisualStudio.Services.Links.Repository": REPOSITORY,
    "Microsoft.VisualStudio.Services.Links.Support": BUGS,
    "Microsoft.VisualStudio.Services.Links.Learn": HOMEPAGE,
}


def vsix_path(root: Path) -> Path:
    manifest = json.loads((root / "package.json").read_text(encoding="utf-8"))
    path = root / f"{manifest['name']}-{manifest['version']}.vsix"
    if not path.is_file():
        raise SystemExit(f"VSIX not found: {path}")
    return path


def rewrite_manifest(text: str) -> str:
    for prop, url in LINK_PROPERTIES.items():
        pattern = rf'(<Property Id="{re.escape(prop)}" Value=")[^"]*(")'
        text, count = re.subn(pattern, rf"\g<1>{url}\2", text)
        if prop.endswith(("Source", "Support", "Learn")) and count != 1:
            raise SystemExit(f"Expected one {prop} entry in extension.vsixmanifest, found {count}")
    return text


def rewrite_package(text: str) -> str:
    package = json.loads(text)
    package["homepage"] = HOMEPAGE
    package["bugs"] = {"url": BUGS}
    repository = package.get("repository")
    if isinstance(repository, dict):
        repository["url"] = REPOSITORY
    else:
        package["repository"] = {"type": "git", "url": REPOSITORY}
    return json.dumps(package, indent=2, ensure_ascii=False) + "\n"


def main() -> None:
    root = Path(__file__).resolve().parents[1]
    source = vsix_path(root)
    temporary = source.with_suffix(".vsix.tmp")

    with zipfile.ZipFile(source, "r") as incoming, zipfile.ZipFile(
        temporary, "w"
    ) as outgoing:
        for info in incoming.infolist():
            data = incoming.read(info.filename)
            if info.filename == "extension.vsixmanifest":
                data = rewrite_manifest(data.decode("utf-8")).encode("utf-8")
            elif info.filename == "extension/package.json":
                data = rewrite_package(data.decode("utf-8")).encode("utf-8")
            outgoing.writestr(info, data)

    temporary.replace(source)
    print(f"Store links updated in {source.name}")
    print(f"  Homepage   {HOMEPAGE}")
    print(f"  Repository {REPOSITORY}")
    print(f"  Bugs       {BUGS}")


if __name__ == "__main__":
    sys.exit(main())
