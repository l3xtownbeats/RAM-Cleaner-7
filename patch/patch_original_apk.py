#!/usr/bin/env python3
"""Patch the decoded original APK without replacing its original MainActivity implementation."""
import pathlib
import re
import sys
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(sys.argv[1])
MANIFEST = ROOT / "AndroidManifest.xml"
ANDROID = "http://schemas.android.com/apk/res/android"
ET.register_namespace("android", ANDROID)
A = lambda name: "{" + ANDROID + "}" + name

tree = ET.parse(str(MANIFEST))
manifest = tree.getroot()

existing_permissions = {
    node.get(A("name"))
    for node in manifest.findall("uses-permission")
}
for permission in (
    "android.permission.KILL_BACKGROUND_PROCESSES",
    "android.permission.QUERY_ALL_PACKAGES",
    "android.permission.MANAGE_EXTERNAL_STORAGE",
):
    if permission not in existing_permissions:
        node = ET.Element("uses-permission")
        node.set(A("name"), permission)
        # Permissions belong before <application>.
        app = manifest.find("application")
        index = list(manifest).index(app) if app is not None else len(manifest)
        manifest.insert(index, node)

application = manifest.find("application")
if application is None:
    raise SystemExit("ERROR: <application> not found in decoded manifest")

activity_name = "com.booster.ram.ramcleaner.CacheMaintenanceActivity"
if not any(x.get(A("name")) in (activity_name, ".CacheMaintenanceActivity")
           for x in application.findall("activity")):
    activity = ET.SubElement(application, "activity")
    activity.set(A("name"), ".CacheMaintenanceActivity")
    activity.set(A("label"), "Обслуживание кэша")
    activity.set(A("exported"), "false")
    activity.set(A("theme"), "@android:style/Theme.Translucent.NoTitleBar")

tree.write(str(MANIFEST), encoding="utf-8", xml_declaration=True)

candidates = list(ROOT.glob("smali*/com/booster/ram/ramcleaner/MainActivity.smali"))
if not candidates:
    # Apktool may use the plain smali directory without a wildcard directory match.
    candidates = list(ROOT.rglob("MainActivity.smali"))
if len(candidates) != 1:
    raise SystemExit("ERROR: expected one MainActivity.smali; found: " +
                     ", ".join(str(p) for p in candidates))

path = candidates[0]
source = path.read_text(encoding="utf-8")
method_start = re.search(r"(?m)^\.method[^\n]* onCreate\(Landroid/os/Bundle;\)V\s*$", source)
if not method_start:
    raise SystemExit("ERROR: MainActivity.onCreate(Bundle) not found")

method_end = source.find(".end method", method_start.end())
if method_end < 0:
    raise SystemExit("ERROR: end of MainActivity.onCreate not found")
prefix = source[:method_start.start()]
method = source[method_start.start():method_end]
suffix = source[method_end:]

pattern = re.compile(
    r"(?m)^([ \t]*invoke-virtual(?:/range)?\s+\{[^}]+\}, "
    r"L[^;]+;->setContentView\((?:I|Landroid/view/View;)\)V[ \t]*)$"
)
matches = list(pattern.finditer(method))
if not matches:
    raise SystemExit("ERROR: setContentView call not found in onCreate; "
                     "refusing to alter unknown bytecode")

if "CacheMaintenanceLauncher;->install" not in method:
    match = matches[-1]
    insertion = (
        match.group(1) + "\n"
        + "    invoke-static {p0}, "
        + "Lcom/booster/ram/ramcleaner/CacheMaintenanceLauncher;"
        + "->install(Landroid/app/Activity;)V"
    )
    method = method[:match.start()] + insertion + method[match.end():]
    path.write_text(prefix + method + suffix, encoding="utf-8")

print("PATCH_OK")
print("manifest: " + str(MANIFEST))
print("MainActivity patched: " + str(path))
print("Permissions: KILL_BACKGROUND_PROCESSES, QUERY_ALL_PACKAGES")
print("CacheMaintenanceActivity registered")
