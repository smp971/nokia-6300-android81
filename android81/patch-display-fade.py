"""Use Oreo's display transition with a dim layer on the Nokia Leo."""

import argparse
from pathlib import Path


DISPLAY = Path("frameworks/base/services/core/java/com/android/server/display")
CONTROLLER_MARKER = "// LEO_SCREEN_FADE: short transitions on the low-RAM display."
LAYER_MARKER = "// LEO_DIM_LAYER: a dim surface needs neither GLES nor a screenshot."


def replace_once(source, before, after):
    if source.count(before) != 1:
        raise ValueError(f"Unexpected Oreo display source around {before.splitlines()[0]!r}")
    return source.replace(before, after, 1)


def patch_controller(source):
    if CONTROLLER_MARKER in source:
        return source
    source = replace_once(source, "    private final boolean mColorFadeEnabled;", f"""    {CONTROLLER_MARKER}
    private final boolean mLeoScreenFade = "leo".equals(android.os.Build.DEVICE)
            && android.os.SystemProperties.getBoolean("persist.leo.screen_fade", false);
    private final boolean mColorFadeEnabled;""")
    source = replace_once(source,
        "mColorFadeEnabled = !ActivityManager.isLowRamDeviceStatic();",
        "mColorFadeEnabled = mLeoScreenFade || !ActivityManager.isLowRamDeviceStatic();")
    source = replace_once(source,
        "mColorFadeFadesConfig = resources.getBoolean(",
        "mColorFadeFadesConfig = mLeoScreenFade || resources.getBoolean(")
    source = replace_once(source,
        "mColorFadeOnAnimator.setDuration(COLOR_FADE_ON_ANIMATION_DURATION_MILLIS);",
        "mColorFadeOnAnimator.setDuration(mLeoScreenFade ? 110 : COLOR_FADE_ON_ANIMATION_DURATION_MILLIS);")
    source = replace_once(source,
        "mColorFadeOffAnimator.setDuration(COLOR_FADE_OFF_ANIMATION_DURATION_MILLIS);",
        "mColorFadeOffAnimator.setDuration(mLeoScreenFade ? 140 : COLOR_FADE_OFF_ANIMATION_DURATION_MILLIS);")
    anchor = "    private void animateScreenStateChange(int target, boolean performScreenOffTransition) {\n"
    source = replace_once(source, anchor, anchor + """        if (mLeoScreenFade && target == Display.STATE_ON) {
            // Frame and brightness updates must not restart an in-progress reveal.
            if (mColorFadeOnAnimator.isStarted()) return;
            if (mColorFadeOffAnimator.isStarted()) {
                mColorFadeOffAnimator.cancel();
                mPendingScreenOff = false;
            }
        }
""")
    source = replace_once(source,
        "if (USE_COLOR_FADE_ON_ANIMATION && mColorFadeEnabled && mPowerRequest.isBrightOrDim()) {",
        "if ((USE_COLOR_FADE_ON_ANIMATION || mLeoScreenFade)\n"
        "                    && mColorFadeEnabled && mPowerRequest.isBrightOrDim()) {")
    return replace_once(source, "                    mColorFadeOnAnimator.start();", """                    if (mLeoScreenFade) {
                        // Reverse an interrupted fade from its current opacity.
                        mColorFadeOnAnimator.setFloatValues(mPowerState.getColorFadeLevel(), 1.0f);
                    }
                    mColorFadeOnAnimator.start();""")


def patch_layer(source):
    if LAYER_MARKER in source:
        return source
    anchor = "        // Prepare the surface for drawing."
    return replace_once(source, anchor, f"""        {LAYER_MARKER}
        if (mode == MODE_FADE && "leo".equals(android.os.Build.DEVICE)) {{
            if (!createSurface()) return false;
            mPrepared = true;
            return true;
        }}

{anchor}""")


def patch(root):
    patches = {"DisplayPowerController.java": patch_controller, "ColorFade.java": patch_layer}
    results = {}
    for name, transform in patches.items():
        path = root / DISPLAY / name
        original = path.read_text(encoding="utf-8")
        results[path] = (original, transform(original))
    for path, (original, updated) in results.items():
        if updated != original:
            path.write_text(updated, encoding="utf-8")


if __name__ == "__main__":
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--source", type=Path, default=Path("/root/android81-leo/src"))
    patch(parser.parse_args().source)
    print("Leo display fade source ready")
