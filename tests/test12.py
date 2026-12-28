"""Disposable AOSP 35: upstream, test11, the order experiment and the standard fixture."""
from smoke import pkg as trial, shell, shown, tap

pkg = 'org.openwithstyle.selector'
upstream = 'com.aboutmycode.betteropenwith'
url = 'http://192.0.2.33:18080/sample/clip.mp4'

def order(alias, *extra):
    result = shell('cmd','package','query-activities','--brief','--query-flags','131072',
                   '-a','android.intent.action.VIEW','-d',url,*extra)
    return [line.strip().split('/')[0] for line in result.splitlines() if line.endswith(alias)]

for alias, args in [('VideoFileHandlerActivity', []), ('VideoStreamHandlerActivity', ['-t','video/mp4'])]:
    actual = order(alias, *args)
    assert actual == [trial, upstream, pkg], f'{alias}: {actual}'
    print(alias, actual)
print('Browsable non-browser path matches:', order('VideoFileHandlerActivity',
      '-c','android.intent.category.DEFAULT','-c','android.intent.category.BROWSABLE','-f','0x10000400'))

def home():
    shell('am','start','-W','-f','0x10008000','-n',trial+'/com.aboutmycode.betteropenwith.HandlerListActivity')

assert 'Success' in shell('pm','clear',trial)
home()
assert 'Open With Style' in shown()
tap('Web links')
tap('Check next link')
shell('am','start','-W','-f','0x10008000','-n',pkg+'/com.aboutmycode.betteropenwith.HandlerListActivity')
tap('Web links')
assert 'Waiting for the next web link' not in shown()
home()
tap('Web links')
assert 'Waiting for the next web link' in shown()
shell('am','start','-W','-n',trial+'/com.aboutmycode.openwith.app.VideoFileHandlerActivity',
      '-a','android.intent.action.VIEW','-d',"'http://10.0.0.8:8181/a.mp4?x=%2F%3D&x=a+b&signature=fake%26#fragment'",'--ei','fixture','42')
view = shown()
assert 'Test player' in view and 'Open With Style' not in view and 'Better Open With' not in view
tap('Test player')
assert 'Exact delivery' in shown()
home()
tap('Web links')
assert 'Received: Video extensions' in shown()
print('Separate settings, sibling exclusion, receipt and signed URL delivery passed')
