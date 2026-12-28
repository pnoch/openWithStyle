"""Run seed on test12, then check after installing test13 over it. Disposable emulator only."""
import re, sys
from smoke import shell, shown, tap, screen, start, send

package = 'app.openwithstyle.selector'
def video():
    shell('am','start','-W','-f','0x10008000','-n',package+'/com.aboutmycode.openwith.app.VideoFileHandlerActivity',
          '-a','android.intent.action.VIEW','-d','http://192.0.2.33:18080/sample/clip.mp4')

def bounds(name):
    item = next(n for n in screen().iter('node') if n.get('content-desc') == name)
    return list(map(int,re.findall(r'\d+',item.get('bounds'))))

if sys.argv[1] == 'pinned':
    assert 'Success' in shell('pm','clear',package)
    start()
    tap('Layout and preview')
    tap('Favorites row')
    tap('Compact mode')
    send()
    tap('Options')
    tap('Edit apps')
    for name in ['Gallery','Test player','WebView Shell']:
        tap(name)
    tap('Pin')
    assert 'Favorites' in shown()
    tap('List')
    assert 'Favorites' in shown()
    tap('Test player')
    assert 'Exact delivery' in shown()
    print('Pinned list, multi-pin and exact delivery passed')
    sys.exit(0)

if sys.argv[1] == 'seed':
    assert 'Success' in shell('pm','clear',package)
    video()
    tap('Gallery',True)
    tap('Add favorite')
    assert '★ Gallery' in shown()
    sys.exit(0)

assert sys.argv[1] == 'check'
video()
assert '★ Gallery' in shown(), 'Lost the test12 favorite'
normal = bounds('Test player')
tap('Options')
assert 'Compact mode' in shown(), 'Missing compact mode action'
tap('Compact mode')
small = bounds('Test player')
assert small[3]-small[1] < normal[3]-normal[1]
start()
tap('Layout and preview')
tap('Favorites row')
video()
assert bounds('Gallery')[3] <= bounds('Test player')[1]
assert shown().count('content-desc="Gallery"') == 1
tap('Gallery',True)
tap('Remove favorite')
tap('Options')
tap('Sort apps')
tap('Smart')
send()
tap('Test player')
assert 'Exact delivery' in shown()
send()
order = [n.get('content-desc') for n in screen().iter('node') if n.get('content-desc')]
assert order[0] == 'Test player' and order.index('Gallery') < order.index('WebView Shell'), order
tap('Options')
tap('Standard mode')
assert bounds('Test player')[3]-bounds('Test player')[1] == normal[3]-normal[1]
print('Upgrade, compact sizing, favorite isolation, smart order and signed URL passed')
