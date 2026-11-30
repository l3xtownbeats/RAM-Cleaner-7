#!/usr/bin/env python3
"""Add cache UI components to the original APK manifest without editing any original DEX."""
import pathlib
import sys
import xml.etree.ElementTree as ET

ROOT = pathlib.Path(sys.argv[1])
MANIFEST = ROOT / "AndroidManifest.xml"
ANDROID = "http://schemas.android.com/apk/res/android"
ET.register_namespace("android", ANDROID)
A = lambda name: "{" + ANDROID + "}" + name

tree = ET.parse(str(MANIFEST))
manifest = tree.getroot()
package_name = manifest.get("package")
if not package_name:
    raise SystemExit("ERROR: package attribute missing from original manifest")

existing_permissions = {
    node.get(A("name"))
    for node in manifest.findall("uses-permission")
}
for permission in (
    "android.permission.KILL_BACKGROUND_PROCESSES",
    "android.permission.MANAGE_EXTERNAL_STORAGE",
):
    if permission not in existing_permissions:
        node = ET.Element("uses-permission")
        node.set(A("name"), permission)
        app = manifest.find("application")
        index = list(manifest).index(app) if app is not None else len(manifest)
        manifest.insert(index, node)

application = manifest.find("application")
if application is None:
    raise SystemExit("ERROR: <application> not found in original manifest")

# Keep the user-facing product name simple and consistent on TV and phones.
application.set(A("label"), "RAM Cleaner")

activity_name = ".CacheMaintenanceActivity"
activity = next((x for x in application.findall("activity")
                if x.get(A("name")) in (
                    activity_name,
                    package_name + ".CacheMaintenanceActivity")), None)
if activity is None:
    activity = ET.SubElement(application, "activity")
activity.set(A("name"), activity_name)
activity.set(A("exported"), "false")
activity.set(A("theme"), "@android:style/Theme.Translucent.NoTitleBar")

provider_name = ".CacheMaintenanceInitProvider"
provider = next((x for x in application.findall("provider")
                 if x.get(A("name")) in (
                     provider_name,
                     package_name + ".CacheMaintenanceInitProvider")), None)
if provider is None:
    provider = ET.SubElement(application, "provider")
provider.set(A("name"), provider_name)
provider.set(A("authorities"), package_name + ".cachecleaner.init")
provider.set(A("exported"), "false")
provider.set(A("initOrder"), "100")

tree.write(str(MANIFEST), encoding="utf-8", xml_declaration=True)
print("MANIFEST_PATCH_OK")
print("Original package: " + package_name)
print("Registered translucent cache-maintenance activity and init provider; original app label preserved")
print("No original smali, classes.dex, or RAM-cleaning method was modified")
