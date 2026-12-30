"""Disposable AOSP emulator. Verify wide selector, fold resize state and Search."""
import os, re, subprocess, tempfile, time
from pathlib import Path
from smoke import pkg, shell, screen, start, tap, shown

assert shell('getprop', 'ro.kernel.qemu').strip() == '1'
assert not shell('pm', 'list', 'packages', 'app.ows.fold').strip(), 'Use a fresh emulator'
sdk = Path(os.environ.get('ANDROID_HOME', Path.home() / 'Android/Sdk'))
tools = sdk / 'build-tools/35.0.0'

def install(index, name):
    with tempfile.TemporaryDirectory() as tmp:
        manifest = Path(tmp) / 'AndroidManifest.xml'
        apk = Path(tmp) / 'target.apk'
        manifest.write_text(f'''<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="app.ows.fold{index}">
        <uses-sdk android:minSdkVersion="24" android:targetSdkVersion="31"/>
        <application android:hasCode="false" android:label="{name}"><activity android:name="android.app.Activity" android:exported="true">
        <intent-filter><action android:name="android.intent.action.VIEW"/><category android:name="android.intent.category.DEFAULT"/>
        <data android:scheme="http"/></intent-filter></activity></application></manifest>''')
        subprocess.run([tools / 'aapt', 'package', '-M', manifest, '-I', sdk / 'platforms/android-31/android.jar', '-F', apk], check=True)
        subprocess.run([tools / 'apksigner', 'sign', '--ks', Path.home() / '.android/debug.keystore', '--ks-pass', 'pass:android', apk], check=True)
        subprocess.run(['adb', 'install', '-r', apk], check=True)

def bounds(node):
    return list(map(int, re.findall(r'\d+', node.get('bounds'))))

def wait_for(text, timeout=15):
    deadline = time.monotonic() + timeout
    while text not in (view := shown()):
        assert time.monotonic() < deadline, (text, re.findall('text="([^"]+)"', view)[:12])
        time.sleep(.25)
    return view

def sheet_width():
    deadline = time.monotonic() + 15
    while True:
        nodes = list(screen().iter('node'))
        match = [n for n in nodes if (n.get('resource-id') or '').endswith('/selector_sheet')]
        if match:
            x, y, r, b = bounds(match[0])
            return r - x, x, y, r, b
        assert time.monotonic() < deadline, [n.get('text') for n in nodes if n.get('text')][:12]
        time.sleep(.25)

def grid_columns():
    wait_for('Open with')
    grid = next(n for n in screen().iter('node') if n.get('class') == 'android.widget.GridView')
    first_y = min(bounds(n)[1] for n in grid)
    columns = [n for n in grid if bounds(n)[1] == first_y]
    cell_width = bounds(columns[0])[2] - bounds(columns[0])[0]
    assert 190 <= cell_width <= 216, cell_width
    return len(columns)

def launch():
    shell('am', 'start', '-W', '-f', '0x10008000', '-a', 'android.intent.action.VIEW',
          '-n', pkg + '/com.aboutmycode.openwith.app.VideoFileHandlerActivity',
          '-d', 'http://192.0.2.33:18080/sample/clip.mp4')

try:
    for i in range(1, 13):
        install(i, f'Fold {i:02d}')
    shell('pm', 'clear', pkg)
    shell('wm', 'size', '2048x1536')
    shell('wm', 'density', '320')
    start()
    launch()
    width, x, y, r, b = sheet_width()
    assert 1900 <= width <= 1940 and x < 100 and b <= 1536, (width, x, y, r, b)
    columns = grid_columns()
    assert 7 <= columns <= 9, columns
    tap('Search')
    wait_for('Search apps')
    shell('input', 'keyevent', 'BACK')
    wait_for('Open with')
    tap('Options')
    tap('Edit apps')
    wait_for('Edit apps')
    tap('Fold 01')
    wait_for('✓ Fold 01')
    shell('wm', 'size', '1080x2400')
    time.sleep(1)
    width_phone, *_ = sheet_width()
    assert 1000 <= width_phone <= 1080, width_phone
    assert 'Edit apps' in shown() and '✓ Fold 01' in shown()
    shell('wm', 'size', '2048x1536')
    time.sleep(1)
    width_wide, *_ = sheet_width()
    assert 1900 <= width_wide <= 1940, width_wide
    assert '✓ Fold 01' in shown()
    tap('Done')
    wait_for('Open with')
    assert grid_columns() >= 7
    print('Wide selector width, balanced columns, Search, edit selection and fold resize passed')
finally:
    shell('wm', 'size', 'reset')
    shell('wm', 'density', 'reset')
    for i in range(1, 13):
        subprocess.run(['adb', 'uninstall', f'app.ows.fold{i}'], stdout=subprocess.DEVNULL, stderr=subprocess.DEVNULL)
