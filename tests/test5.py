"""Run with the fixture on a disposable AOSP 35 emulator without Huawei apps."""
from smoke import pkg, send, shell, shown, start, tap

def integration():
    tap('Options')
    tap('System tools')
    tap('HarmonyOS integration')

assert 'Success' in shell('pm', 'clear', pkg)
start()
tap('HarmonyOS integration')
tap('Enable system tools')
tap('Try a public video')
tap('HarmonyOS integration')
tap('Advanced diagnostics')
report = shown()
assert 'HTTPS MP4' in report and 'RTSP' in report and 'signature=' not in report
shell('input', 'keyevent', 'BACK')
send()
integration()
view = shown()
assert 'FeatureFramework' not in view and 'SearchApps' not in view
tap('Open as video')
assert 'video/mp4' in shown()
tap('CONTINUE')
if 'System URL delivered' not in shown(): tap('Test player')
assert 'System URL delivered' in shown()
shell('am','start','-W','-f','0x10008000','-n',pkg+'.test/.Sender','--ez','typed','true')
integration()
tap('Open as URL')
assert 'tokens' in shown()
tap('CANCEL')
integration()
tap('System share')
tap('CONTINUE')
if 'Share delivered' not in shown(): tap('Test player')
assert 'Share delivered' in shown()
shell('am','start','-W','-f','0x10008000','-n',pkg+'.test/.Sender','--ez','pdf','true')
integration()
view = shown()
assert 'Open as URL' not in view and 'Open as video' not in view and 'HUAWEI Docs' not in view
assert 'System share' in view
print('Integration menu, synthetic probes, absent components, video, URL confirmation, sharing and file restrictions passed')
