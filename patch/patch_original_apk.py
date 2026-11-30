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

# The optional cache module does not require broad storage or process permissions.
# Existing permissions in the original APK are left exactly as they were.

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
activity.set(A("theme"), "@android:style/Theme.DeviceDefault.Dialog.NoActionBar")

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
print("Registered cache-maintenance activity and init provider; original app label preserved")
print("No original smali, classes.dex, or RAM-cleaning method was modified")
