#!/usr/bin/env python3
"""Offline release checks for Open With Style.

Builds both signed APKs, checks unit and lint results, manifest registrations,
permissions and signing certificates, and optionally compares a source archive
rebuild with the release APK payloads.
"""
import argparse
import glob
import os
import pathlib
import re
import shutil
import subprocess
import sys
import tempfile
import xml.etree.ElementTree as ET
import zipfile


def fail(message):
    raise SystemExit("Release check failed: " + message)


def run(args, cwd, env, capture=False):
    result = subprocess.run(
        args,
        cwd=cwd,
        env=env,
        check=True,
        text=True,
        stdout=subprocess.PIPE if capture else None,
        stderr=subprocess.STDOUT if capture else None,
    )
    return result.stdout if capture else ""


def gradle_env():
    env = dict(os.environ)
    if "JAVA_HOME" not in env:
        fail("set JAVA_HOME to a JDK 17 installation")
    if "ANDROID_HOME" not in env:
        home = pathlib.Path.home() / "Android" / "Sdk"
        if not home.exists():
            fail("set ANDROID_HOME to the Android SDK")
        env["ANDROID_HOME"] = str(home)
    return env


def build_tools(env):
    root = pathlib.Path(env["ANDROID_HOME"]) / "build-tools"
    versions = sorted(
        (p for p in root.iterdir() if p.is_dir()),
        key=lambda p: [int(v) if v.isdigit() else 0 for v in p.name.split(".")],
    )
    if not versions:
        fail("no Android build-tools installed")
    return versions[-1]


def build(root, env, source=False):
    tasks = [":app:test", ":app:assemblePreview", ":app:assembleStreaming"]
    if not source:
        tasks += [":app:lintDebug", ":app:lintStreaming", ":app:assembleDebugAndroidTest"]
    run(["bash", "gradlew", "--offline", *tasks, "--quiet"], root, env)


def version_name(root):
    text = (root / "app" / "build.gradle").read_text(encoding="utf-8")
    match = re.search(r"versionName\s+'([^']+)'", text)
    if not match:
        fail("versionName missing from app/build.gradle")
    return match.group(1)


def check_manifest(apk, tools, version, streaming):
    manifest = run(
        [str(tools / "aapt"), "dump", "xmltree", str(apk), "AndroidManifest.xml"],
        pathlib.Path(apk).parent,
        dict(os.environ),
        capture=True,
    )
    filters = manifest.count("E: intent-filter")
    if filters != 36:
        fail(f"{apk}: expected 36 intent filters, found {filters}")
    expected_version = version + ("-streaming" if streaming else "")
    match = re.search(r'android:versionName\([^)]*\)="([^"]+)"', manifest)
    if not match or match.group(1) != expected_version:
        fail(f"{apk}: expected versionName {expected_version}, found {match.group(1) if match else None}")
    permissions = run(
        [str(tools / "aapt"), "dump", "permissions", str(apk)],
        pathlib.Path(apk).parent,
        dict(os.environ),
        capture=True,
    )
    declared = re.findall(r"uses-permission: name='([^']+)'", permissions)
    expected = ["android.permission.INTERNET"] if streaming else []
    if declared != expected:
        fail(f"{apk}: expected permissions {expected}, found {declared}")
    if not re.search(r"package: app\.openwithstyle\.selector\b", permissions):
        fail(f"{apk}: unexpected package name")


def check_signature(apk, tools):
    output = run(
        [
            str(tools / "apksigner"),
            "verify",
            "--verbose",
            "--print-certs",
            str(apk),
        ],
        pathlib.Path(apk).parent,
        dict(os.environ),
        capture=True,
    )
    if "Verifies" not in output or "Verified using v1 scheme (JAR signing): true" not in output:
        fail(f"{apk}: APK signature verification did not pass")
    match = re.search(r"certificate SHA-256 digest: ([0-9a-fA-F]{64})", output)
    if not match:
        fail(f"{apk}: signer certificate digest missing")
    return match.group(1).lower()


def check_tests(root):
    totals = {}
    for variant in ["Debug", "Preview", "Release", "Streaming"]:
        files = glob.glob(
            str(root / "app" / "build" / "test-results" / f"test{variant}UnitTest" / "TEST-*.xml")
        )
        if not files:
            fail(f"no unit test results for {variant}")
        tests = 0
        for filename in files:
            suite = ET.parse(filename).getroot()
            for key in ("errors", "failures", "skipped"):
                if int(suite.get(key, "0")):
                    fail(f"{variant} unit tests contain {key}")
            tests += int(suite.get("tests", "0"))
        totals[variant] = tests
    return totals


def check_lint(root):
    counts = {}
    for variant in ("debug", "streaming"):
        report = root / "app" / "build" / "reports" / f"lint-results-{variant}.txt"
        if not report.exists():
            fail(f"missing lint report for {variant}")
        match = re.search(r"(\d+) errors, (\d+) warnings", report.read_text(encoding="utf-8"))
        if not match:
            fail(f"cannot parse lint report for {variant}")
        errors, warnings = map(int, match.groups())
        if errors:
            fail(f"{variant} lint has {errors} errors")
        counts[variant] = warnings
    return counts


def compare_payloads(first, second):
    with zipfile.ZipFile(first) as left, zipfile.ZipFile(second) as right:
        if left.testzip() is not None or right.testzip() is not None:
            fail(f"corrupt APK while comparing {first} and {second}")
        if set(left.namelist()) != set(right.namelist()):
            fail(f"APK entry lists differ: {first} and {second}")
        for name in left.namelist():
            if left.read(name) != right.read(name):
                fail(f"APK entry differs: {name} in {first} and {second}")


def main():
    parser = argparse.ArgumentParser(description=__doc__)
    parser.add_argument("--skip-build", action="store_true")
    parser.add_argument("--artifacts-dir", type=pathlib.Path)
    parser.add_argument("--source-zip", type=pathlib.Path)
    parser.add_argument("--expected-cert")
    args = parser.parse_args()

    root = pathlib.Path(__file__).resolve().parent.parent
    env = gradle_env()
    tools = build_tools(env)
    version = version_name(root)
    if not args.skip_build:
        build(root, env)

    preview = root / "app" / "build" / "outputs" / "apk" / "preview" / "app-preview.apk"
    streaming = root / "app" / "build" / "outputs" / "apk" / "streaming" / "app-streaming.apk"
    for apk in (preview, streaming):
        if not apk.exists():
            fail(f"missing built APK: {apk}")

    if args.artifacts_dir:
        artifacts_dir = args.artifacts_dir.resolve()
        artifacts_dir.mkdir(parents=True, exist_ok=True)
        standard_out = artifacts_dir / f"OpenWithStyle-{version}.apk"
        streaming_out = artifacts_dir / f"OpenWithStyle-{version}-streaming.apk"
        shutil.copyfile(preview, standard_out)
        shutil.copyfile(streaming, streaming_out)
        preview, streaming = standard_out, streaming_out

    check_manifest(preview, tools, version, False)
    check_manifest(streaming, tools, version, True)
    cert1 = check_signature(preview, tools)
    cert2 = check_signature(streaming, tools)
    if cert1 != cert2:
        fail("standard and streaming APKs use different signing certificates")
    if args.expected_cert and cert1.lower() != args.expected_cert.lower():
        fail(f"unexpected certificate {cert1}, expected {args.expected_cert}")
    tests = check_tests(root)
    warnings = check_lint(root)

    rebuilt = None
    if args.source_zip:
        source_zip = args.source_zip.resolve()
        with tempfile.TemporaryDirectory(prefix="ows-release-") as temp:
            with zipfile.ZipFile(source_zip) as archive:
                if archive.testzip() is not None:
                    fail("source archive is corrupt")
                commit = archive.comment.decode("utf-8").strip()
                if (root / ".git").exists():
                    head = run(["git", "rev-parse", "HEAD"], root, env, capture=True).strip()
                    if commit and commit != head:
                        fail(f"source archive commit {commit} does not match HEAD {head}")
                archive.extractall(temp)
            extracted = pathlib.Path(temp) / "OpenWithStyle"
            if not (extracted / "gradlew").exists():
                fail("source archive has no gradlew")
            build(extracted, env, source=True)
            rebuilt_standard = (
                extracted / "app" / "build" / "outputs" / "apk" / "preview" / "app-preview.apk"
            )
            rebuilt_streaming = (
                extracted / "app" / "build" / "outputs" / "apk" / "streaming" / "app-streaming.apk"
            )
            compare_payloads(preview, rebuilt_standard)
            compare_payloads(streaming, rebuilt_streaming)
            rebuilt = True

    print("Release check passed for " + version)
    print("Certificate SHA-256: " + cert1)
    print(
        "Unit tests: "
        + ", ".join(f"{name} {count}" for name, count in tests.items())
    )
    print(
        "Lint: "
        + ", ".join(f"{name} {count} warnings" for name, count in warnings.items())
        + ", zero errors"
    )
    print("Manifest: package app.openwithstyle.selector, 36 intent filters")
    print("Permissions: standard none; streaming INTERNET only")
    if rebuilt:
        print("Source archive rebuild: APK ZIP payloads matched")


if __name__ == "__main__":
    main()
