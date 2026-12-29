"""Disposable AOSP emulator only. Simulate local-only, typed and untyped Preview."""
import os, subprocess, sys, tempfile, zipfile
from pathlib import Path
from smoke import pkg, shell, shown, start, send, tap

framework = 'com.huawei.featurelayer.featureframework'
assert shell('getprop','ro.kernel.qemu').strip() == '1'
assert not shell('pm','list','packages',framework).strip(), 'Use a fresh emulator without Huawei services'
sdk = Path(os.environ.get('ANDROID_HOME', Path.home()/'Android/Sdk'))
tools = sdk/'build-tools/35.0.0'

def install(mode):
    with tempfile.TemporaryDirectory() as tmp:
        manifest = Path(tmp)/'AndroidManifest.xml'
        apk = Path(tmp)/'target.apk'
        player = pkg+'.test.Player'
        extra = ''
        if mode != 'local':
            mime = 'android:mimeType="video/mp4"' if mode == 'typed' else ''
            extra = f'''<intent-filter><action android:name="android.intent.action.VIEW"/>
            <category android:name="android.intent.category.DEFAULT"/><data android:scheme="http" {mime}/></intent-filter>'''
        manifest.write_text(f'''<manifest xmlns:android="http://schemas.android.com/apk/res/android" package="{framework}">
        <uses-sdk android:minSdkVersion="24" android:targetSdkVersion="31"/>
        <application android:label="Test framework"><activity android:name="{player}" android:exported="false"/>
        <activity-alias android:name="com.huawei.HwChooserCustomSchemeEntryActivity" android:targetActivity="{player}" android:exported="true">
        <intent-filter><action android:name="android.intent.action.CHOOSER"/><category android:name="android.intent.category.DEFAULT"/></intent-filter></activity-alias>
        <activity-alias android:name="com.huawei.HwPreviewCustomSchemeEntryActivity" android:targetActivity="{player}" android:exported="true">
        <intent-filter><action android:name="android.intent.action.VIEW"/><category android:name="android.intent.category.DEFAULT"/>
        <data android:scheme="content" android:mimeType="application/pdf"/><data android:scheme="content" android:mimeType="video/mp4"/>
        <data android:mimeType="audio/mpeg"/><data android:mimeType="image/png"/></intent-filter>{extra}</activity-alias></application></manifest>''')
        subprocess.run([tools/'aapt','package','-M',manifest,'-I',sdk/'platforms/android-31/android.jar','-F',apk],check=True)
        with zipfile.ZipFile('app/build/outputs/apk/androidTest/debug/app-debug-androidTest.apk') as src, zipfile.ZipFile(apk,'a') as dst:
            dst.writestr('classes.dex',src.read('classes.dex'))
        subprocess.run([tools/'apksigner','sign','--ks',Path.home()/'.android/debug.keystore','--ks-pass','pass:android',apk],check=True)
        subprocess.run(['adb','install','-r',apk],check=True)

assert 'Success' in shell('pm','clear',pkg)
start()
tap('HarmonyOS integration')
tap('Enable system tools')
tap('Huawei entries')
tap('Show matching Huawei entries')
tap('DONE')
try:
    install('local')
    if '--selector' in sys.argv:
        send()
        tap('Huawei Preview', True)
        tap('Hide for Video')
        assert 'Huawei Preview' not in shown()
        tap('Apps')
        assert 'Download for Preview' not in shown() and 'Stream to Huawei Preview' not in shown()
        tap('CANCEL')
        tap('Test player')
        assert 'Exact delivery' in shown()
        shell('am','start','-W','-f','0x10008000','-a','android.intent.action.VIEW',
              '-n',pkg+'/com.aboutmycode.openwith.app.ImageFileHandlerActivity','-d','https://example.invalid/a.jpg')
        assert 'Huawei Preview' not in shown()
        print('Hidden Preview, signed forwarding and unsupported JPEG passed')
        sys.exit(0)
    if '--stream' in sys.argv:
        from stream_check import check
        check()
        sys.exit(0)
    send()
    assert 'Huawei Preview' not in shown()
    tap('Options')
    tap('HarmonyOS apps')
    assert 'Preview unavailable for this link' in shown()
    tap('CANCEL')
    tap('Open in HarmonyOS')
    tap('CONTINUE')
    assert 'Chooser URL delivered' in shown()
    shell('am','start','-W','-f','0x10008000','-n',pkg+'.test/.Sender','--ez','pdf','true')
    tap('Apps')
    tap('Huawei Preview')
    tap('CONTINUE')
    assert 'System file delivered' in shown()
    for mode, result in [('typed','System URL delivered'), ('plain','Untyped URL delivered')]:
        install(mode)
        send()
        assert 'Huawei Preview' in shown()
        tap('Apps')
        tap('Handler checks')
        report = shown()
        assert 'signature=' not in report and '10.0.0.8' not in report
        assert ('video/mp4' if mode == 'typed' else '.mp4 URL') in report
        tap('CLOSE')
        tap('Apps')
        tap('Huawei Preview')
        assert 'access tokens' in shown() and 'Remember' not in shown()
        tap('CONTINUE')
        assert result in shown()
    send()
    tap('Huawei Preview',True)
    tap('Hide for Video')
    tap('Apps')
    assert 'Huawei Preview' not in shown()
    print('Local-only, chooser, PDF grant, typed and plain signed video, confirmation and hiding passed')
finally:
    shell('pm','uninstall',framework)
