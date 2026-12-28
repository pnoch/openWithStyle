"""Disposable 920x1600, 320 dpi AOSP 35 emulator with the test APK installed."""
import os, re, subprocess, tempfile
from pathlib import Path
from smoke import pkg, shell, screen, start, send, tap

assert shell('getprop','ro.kernel.qemu').strip() == '1'
assert not shell('pm','list','packages','app.ows.layout').strip(), 'Use a fresh emulator'
sdk = Path(os.environ.get('ANDROID_HOME', Path.home()/'Android/Sdk'))
tools = sdk/'build-tools/35.0.0'

# Add two distinct packages so the stock three handlers cannot cap the grid.
def install(index, name):
    with tempfile.TemporaryDirectory() as tmp:
        manifest = Path(tmp)/'AndroidManifest.xml'
        apk = Path(tmp)/'target.apk'
        manifest.write_text(f'''<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="app.ows.layout{index}">
        <uses-sdk android:minSdkVersion="24" android:targetSdkVersion="31"/>
        <application android:hasCode="false" android:label="{name}"><activity android:name="android.app.Activity" android:exported="true">
        <intent-filter><action android:name="android.intent.action.VIEW"/><category android:name="android.intent.category.DEFAULT"/>
        <data android:scheme="http"/></intent-filter></activity></application></manifest>''')
        subprocess.run([tools/'aapt','package','-M',manifest,'-I',sdk/'platforms/android-31/android.jar','-F',apk],check=True)
        subprocess.run([tools/'apksigner','sign','--ks',Path.home()/'.android/debug.keystore','--ks-pass','pass:android',apk],check=True)
        subprocess.run(['adb','install','-r',apk],check=True)

def bounds(n):
    return list(map(int,re.findall(r'\d+',n.get('bounds'))))

try:
    install(1,'A')
    install(2,'Another Longer Name')
    shell('pm','clear',pkg)
    start()
    tap('HarmonyOS integration')
    tap('Enable system tools')
    send()
    for compact in (False,True):
        if compact:
            tap('Options')
            tap('Compact mode')
        nodes = list(screen().iter('node'))
        grid = next(n for n in nodes if n.get('class')=='android.widget.GridView')
        first = [n for n in grid if bounds(n)[1]==bounds(grid[0])[1]]
        assert len(first)==4, len(first)
        assert len({bounds(n[-1])[1] for n in first})==1
        for title in ('System browser','System share','Copy URL'):
            footer = next(n for n in nodes if n.get('text')==title)
            x,y,r,b = bounds(footer)
            assert min(b-y,r-x)>=96
        harmony = next((n for n in nodes if n.get('text')=='Open in HarmonyOS'),None)
        if harmony is not None:
            x,y,r,b = bounds(harmony)
            assert min(b-y,r-x)>=96 and bounds(footer)[1]-b==8
        assert bounds(harmony if harmony is not None else footer)[1]-bounds(grid)[3]==8
    if harmony is not None:
        tap('Options')
        tap('Standard mode')
        tap('Open in HarmonyOS',True)
        tap('Show as grid icon')
        grid = next(n for n in screen().iter('node') if n.get('class')=='android.widget.GridView')
        assert grid[-1].get('content-desc')=='Open in HarmonyOS'
        assert len(grid[-1]) and bounds(grid[-1][-1])[1]==bounds(grid[-2][-1])[1]
        tap('Open in HarmonyOS')
        buttons = {n.get('text','').lower() for n in screen().iter('node')}
        assert {'cancel','continue'} <= buttons
    print('Four columns, aligned labels, compact mode and accessible footer passed')
finally:
    for i in (1,2):
        subprocess.run(['adb','uninstall',f'app.ows.layout{i}'])
