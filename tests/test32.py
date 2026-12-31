"""Disposable AOSP 35, 1080x2400 at 320 dpi. Clears settings and test player data."""
import re
from smoke import pkg, shell, start, tap, screen, shown, send

assert shell('getprop','ro.kernel.qemu').strip() == '1'
def links():
    shell('am','start','-W','-f','0x10008000','-a','android.intent.action.VIEW',
          '-n',pkg+'/com.aboutmycode.betteropenwith.SiteHandlerActivity',
          '-d','https://example.invalid/sample/watch')

def customize(label):
    tap('Options')
    tap('Customize selector')
    tap(label)

def bounds(node):
    return list(map(int, re.findall(r'\d+',node.get('bounds'))))

def favorites():
    strip = next(n for n in screen().iter('node') if n.get('content-desc')=='Favorites')
    return [n.get('content-desc') for n in strip.iter('node') if n.get('content-desc')][1:]

for name in [pkg, pkg+'.test']:
    assert 'Success' in shell('pm','clear',name)
start()
tap('Search settings')
shell('input','text','width')
tap('Panel width')
assert 'Separate wide layout' in shown()
send()
customize('Panel width')
tap('80%')
sheet = next(n for n in screen().iter('node') if n.get('resource-id').endswith('/selector_sheet'))
assert bounds(sheet)[2]-bounds(sheet)[0] == 864
customize('Grid columns')
tap('2')
grid = next(n for n in screen().iter('node') if n.get('class')=='android.widget.GridView')
assert bounds(grid[0])[1] < bounds(grid[2])[1]
customize('Favorites row')
for name in ['Gallery','Test player']:
    tap(name,True)
    tap('Add favorite')
assert favorites() == ['Gallery','Test player']
tap('Test player',True)
tap('Move earlier')
assert favorites() == ['Test player','Gallery']
tap('Options')
tap('Sort apps')
tap('Name')
assert favorites() == ['Test player','Gallery']
links()
customize('Suggested apps')
assert 'Suggested apps' not in shown()
tap('Test player')
assert 'package="'+pkg+'.test"' in shown(), 'Wait for delivery before clearing the task'
links()
ui = shown()
assert 'Suggested apps' in ui and ui.count('content-desc="Test player"') == 1
customize('Focus web links')
ui = shown()
assert 'Test player' in ui and 'WebView Shell' not in ui
tap('Options')
tap('Show all once')
assert 'WebView Shell' in shown()
links()
assert 'WebView Shell' not in shown()
customize('Focus web links')
tap('Test player',True)
tap('Hide for Links')
ui = shown()
assert 'content-desc="Test player"' not in ui and 'Suggested apps' not in ui
print('Settings search, quick customization, independent favorites, suggestions, filtering and hidden apps passed')
