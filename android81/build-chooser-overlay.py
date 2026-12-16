"""Build the Nokia Oreo runtime overlay for native chooser keyboard focus."""

import argparse
from pathlib import Path
import re
import tempfile

import runpy

ROOT = Path(__file__).resolve().parent
builder = runpy.run_path(str(ROOT / "build-system-dark.py"))


def replace_once(text, old, new, name):
    if text.count(old) != 1:
        raise ValueError(f"{name}: expected one occurrence of {old!r}")
    return text.replace(old, new)


def as_overlay(text):
    # Resolve IDs, strings, dimensions and theme attributes in the target,
    # including internal IDs queried directly by ResolverActivity.
    text = re.sub(r"@\+?((?:id|dimen|color|string|drawable)/)", r"@*android:\1", text)
    text = re.sub(r"\?attr/", "?*android:attr/", text)
    text = text.replace(
        'xmlns:android="http://schemas.android.com/apk/res/android"',
        'xmlns:android="http://schemas.android.com/apk/res/android"\n'
        '        xmlns:private="http://schemas.android.com/apk/prv/res/android"',
        1,
    )
    return re.sub(
        r"android:(maxWidth|maxCollapsedHeight(?:Small)?|layout_alwaysShow|"
        r"layout_ignoreOffset|layout_hasNestedScrollIndicator)=",
        r"private:\1=",
        text,
    )


def build(args):
    source = ROOT / "framework-keypad/chooser"
    run, tool = builder["run"], builder["tool"]
    java = tool("jdk/*/bin/java.exe")
    tools = tool("build-tools/*/aapt.exe").parent
    with tempfile.TemporaryDirectory(prefix="chooser-overlay-", dir=ROOT / "output") as tmp:
        work = Path(tmp)
        res = work / "res"
        layouts = res / "layout"
        layouts.mkdir(parents=True)
        # Oreo's idmap cannot resolve drawables introduced by an overlay when
        # the target inflates its layout. Use a drawable in the framework table.
        focus_drawable = "@*android:drawable/list_selector_background"
        for name in ("resolve_grid_item", "resolver_list", "resolver_list_with_default"):
            text = (args.layouts / (name + ".xml")).read_text(encoding="utf-8")
            text = as_overlay(text)
            if name == "resolve_grid_item":
                text = replace_once(
                    text, 'android:background="?*android:attr/selectableItemBackgroundBorderless"',
                    f'android:background="{focus_drawable}"',
                    name,
                )
            else:
                # The native ListView manages selection, scroll and confirm.
                selector = 'android:listSelector="@*android:color/transparent"'
                focus = f'android:listSelector="{focus_drawable}"'
                if selector in text:
                    text = replace_once(text, selector, focus, name)
                else:
                    anchor = 'android:id="@*android:id/resolver_list"'
                    text = replace_once(text, anchor, anchor + "\n        " + focus, name)
                for button in ("button_once", "button_always"):
                    anchor = f'android:id="@*android:id/{button}"'
                    if anchor in text:
                        text = replace_once(
                            text, anchor, anchor + f'\n                android:background="{focus_drawable}"', name
                        )
            (layouts / (name + ".xml")).write_text(text, encoding="utf-8")
        unsigned, aligned = work / "unsigned.apk", work / "aligned.apk"
        run(tools / "aapt.exe", "package", "-f", "-M", source / "AndroidManifest.xml",
            "-S", res, "-I", args.framework_res.resolve(), "-F", unsigned)
        run(tools / "zipalign.exe", "-f", "4", unsigned, aligned)
        signer = tools / "lib/apksigner.jar"
        args.output.parent.mkdir(exist_ok=True, parents=True)
        keys = builder["TOOLS"]
        run(java, "-jar", signer, "sign", "--key", keys / "platform.pk8",
            "--cert", keys / "platform.x509.pem", "--out", args.output, aligned)
        run(java, "-jar", signer, "verify", args.output)


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--layouts", required=True, type=Path,
                        help="Oreo frameworks/base/core/res/res/layout")
    parser.add_argument("--framework-res", required=True, type=Path)
    parser.add_argument("--output", required=True, type=Path)
    build(parser.parse_args())
