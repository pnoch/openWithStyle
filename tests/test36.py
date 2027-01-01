"""Disposable AOSP 35 with SDK build-tools and debug keystore. Installs temporary apps and clears app data."""
import json
import os
import re
import subprocess
import tempfile
import time
from pathlib import Path
from smoke import pkg, shell, screen, shown, start, tap

assert shell('getprop', 'ro.kernel.qemu').strip() == '1'
sdk = Path(os.environ.get('ANDROID_HOME', Path.home() / 'Android/Sdk'))
build_tools = sorted(
    (p for p in (sdk / 'build-tools').iterdir() if p.is_dir()),
    key=lambda p: [int(v) if v.isdigit() else 0 for v in p.name.split('.')],
)[-1]
keystore = Path.home() / '.android' / 'debug.keystore'
sample = 'http://192.0.2.33:18080/sample/clip.mp4'
filename = 'ows36-stress.json'
device_file = '/sdcard/Download/' + filename
count = 24

def install(index):
    with tempfile.TemporaryDirectory() as tmp:
        manifest = Path(tmp) / 'AndroidManifest.xml'
        apk = Path(tmp) / 'target.apk'
        label = f'Long Name Application For Stress Layout Check {index:02d}'
        manifest.write_text(f'''<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="app.ows.stress{index}">
        <uses-sdk android:minSdkVersion="24" android:targetSdkVersion="31"/>
        <application android:hasCode="false" android:label="{label}"><activity android:name="android.app.Activity" android:exported="true">
        <intent-filter><action android:name="android.intent.action.VIEW"/><category android:name="android.intent.category.DEFAULT"/>
        <data android:scheme="http"/></intent-filter></activity></application></manifest>''')
        subprocess.run(
            [str(build_tools / 'aapt'), 'package', '-M', str(manifest),
             '-I', str(sdk / 'platforms/android-31/android.jar'), '-F', str(apk)],
            check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        subprocess.run(
            [str(build_tools / 'apksigner'), 'sign', '--ks', str(keystore),
             '--ks-pass', 'pass:android', str(apk)],
            check=True, stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
        subprocess.run(['adb', 'install', '-r', str(apk)], check=True,
                       stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)

def bounds(node):
    return list(map(int, re.findall(r'\d+', node.get('bounds'))))

def click_node(node):
    x, y, r, b = bounds(node)
    shell('input', 'tap', str((x + r) // 2), str((y + b) // 2))

def wait_for(text, timeout=15):
    deadline = time.monotonic() + timeout
    while text not in (view := shown()):
        assert time.monotonic() < deadline, (text, [n.get('text') for n in screen().iter('node') if n.get('text')][:15])
        time.sleep(.2)
    return view

def launch():
    output = shell('am', 'start', '-W', '-n', pkg + '/com.aboutmycode.openwith.app.VideoFileHandlerActivity',
                   '-a', 'android.intent.action.VIEW', '-d', sample)
    return int(re.search(r'TotalTime: (\d+)', output).group(1))

def sheet_bounds():
    wait_for('Open with')
    node = next(n for n in screen().iter('node') if (n.get('resource-id') or '').endswith('/selector_sheet'))
    return bounds(node)

def pick_import_file():
    deadline = time.monotonic() + 20
    opened_root = False
    while time.monotonic() < deadline:
        tree = screen()
        match = next((n for n in tree.iter('node')
                      if (n.get('content-desc') or '').startswith(filename + ',')
                      or n.get('text') == filename), None)
        if match is not None:
            click_node(match)
            return
        if not opened_root:
            roots = next((n for n in tree.iter('node') if n.get('content-desc') == 'Show roots'), None)
            if roots is not None:
                click_node(roots)
                opened_root = True
        else:
            downloads = next((n for n in tree.iter('node')
                              if n.get('text') == 'Downloads' or n.get('content-desc') == 'Downloads'), None)
            if downloads is not None:
                click_node(downloads)
                opened_root = False
        time.sleep(.3)
    raise AssertionError('Backup file not visible in document picker')

try:
    assert 'Success' in shell('pm', 'clear', pkg)
    for i in range(1, count + 1):
        install(i)
    shell('wm', 'size', '2048x1536')
    shell('wm', 'density', '320')
    shell('settings', 'put', 'system', 'font_scale', '1.0')
    shell('am', 'force-stop', pkg)
    launch()
    wait_for('Open with')
    grid = next(n for n in screen().iter('node') if n.get('class') == 'android.widget.GridView')
    cells = [n for n in grid if (n.get('content-desc') or '').startswith('Long Name Application')]
    assert len(cells) >= count, len(cells)
    first_y = min(bounds(n)[1] for n in cells)
    first_row = [n for n in cells if bounds(n)[1] == first_y]
    assert 7 <= len(first_row) <= 9, len(first_row)
    assert 190 <= bounds(first_row[0])[2] - bounds(first_row[0])[0] <= 216

    shell('settings', 'put', 'system', 'font_scale', '1.5')
    shell('am', 'force-stop', pkg)
    launch()
    wait_for('Open with')
    cell = next(n for n in screen().iter('node')
                if (n.get('content-desc') or '').startswith('Long Name Application'))
    x, y, r, b = bounds(cell)
    assert b - y >= 96 and x >= 0 and r <= 2048 and b <= 1536, (x, y, r, b)
    shell('settings', 'put', 'system', 'font_scale', '1.0')
    shell('am', 'force-stop', pkg)

    rules = []
    for i in range(1, 101):
        last = i == 100
        rules.append({
            'name': f'Stress {i}', 'source': '', 'scope': 0, 'fallback': False,
            'host': '192.0.2.33' if last else f'stress{i}.invalid', 'pattern': '',
            'ext': 'mp4' if last else '', 'mime': '',
            'action': 2 if last else 0, 'apps': pkg + '.test' if last else ''})
    with tempfile.NamedTemporaryFile('w', suffix='.json') as f:
        json.dump({'version': 1, 'settings': {'rules': rules}}, f)
        f.flush()
        subprocess.run(['adb', 'push', f.name, device_file], check=True,
                       stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
    shell('am', 'broadcast', '-a', 'android.intent.action.MEDIA_SCANNER_SCAN_FILE', '-d', 'file://' + device_file)
    shell('wm', 'size', '1080x2400')
    shell('wm', 'density', '320')
    shell('am', 'force-stop', pkg)
    start()
    tap('Settings backup')
    tap('IMPORT')
    pick_import_file()
    timeout = time.monotonic() + 10
    while '100 rules' not in shown():
        assert time.monotonic() < timeout, 'Backup summary did not count 100 rules'
    tap('REPLACE')
    wait_for('100 saved')
    assert 'Content preferences' in shown()

    times = []
    for i in range(3):
        shell('am', 'force-stop', pkg)
        times.append(launch())
        if i == 0:
            view = wait_for('Rule applied')
            assert 'content-desc="Test player"' in view and 'Gallery' not in view
    times.sort()
    assert times[1] < 4000, times

    shell('wm', 'size', '800x1200')
    shell('wm', 'density', '320')
    shell('am', 'force-stop', pkg)
    launch()
    x, y, r, b = sheet_bounds()
    assert x >= 0 and y >= 0 and r <= 800 and b <= 1200 and 'Rule applied' in shown(), (x, y, r, b)
    shell('wm', 'size', '2400x1080')
    shell('am', 'force-stop', pkg)
    launch()
    x, y, r, b = sheet_bounds()
    assert x >= 0 and y >= 0 and r <= 2400 and b <= 1080 and 'Rule applied' in shown(), (x, y, r, b)
    shell('wm', 'size', '2048x1536')
    shell('am', 'force-stop', pkg)
    launch()
    x, y, r, b = sheet_bounds()
    assert 1900 <= r - x <= 1940 and 'Rule applied' in shown()
    print('24 temporary apps, 100 rules, long labels, large text and resized windows passed; median', times[1], 'ms')
finally:
    shell('rm', '-f', device_file)
    shell('settings', 'put', 'system', 'font_scale', '1.0')
    shell('wm', 'size', 'reset')
    shell('wm', 'density', 'reset')
    shell('am', 'force-stop', pkg)
    for i in range(1, count + 1):
        subprocess.run(['adb', 'uninstall', f'app.ows.stress{i}'], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
