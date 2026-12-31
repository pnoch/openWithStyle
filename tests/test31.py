"""Disposable AOSP emulator with test player. Clears app data and resets display overrides."""
import re
import time
from smoke import pkg, shell, shown, screen, start, tap, send

assert shell('getprop', 'ro.kernel.qemu').strip() == '1'

def resize(size):
    shell('wm', 'size', size)
    time.sleep(1)

def options():
    tap('Link handlers')
    tap('EMUI and LAN')

def bounds(node):
    return list(map(int, re.findall(r'\d+', node.get('bounds'))))

def panel():
    nodes = list(screen().iter('node'))
    sheet = next(n for n in nodes if n.get('resource-id').endswith('/selector_sheet'))
    grid = next(n for n in nodes if n.get('class') == 'android.widget.GridView')
    x,y,r,b = bounds(sheet)
    return r-x, y, b, bounds(grid[1])[0]-bounds(grid[0])[2]

try:
    shell('pm','clear',pkg)
    shell('wm','density','320')
    resize('1080x2400')
    start()
    tap('Web links')
    tap('Link handlers')
    tap('Restore defaults')
    tap('Link handlers')
    tap('Download links')
    options()
    tap('HTML pages')
    options()
    tap('EMUI compatibility')
    assert 'duplicate' in shown(), 'Missing overlap warning on Web links'
    options()
    tap('Apply EMUI preset')
    assert 'duplicate' not in shown()
    matches = shell('cmd','package','query-activities','--brief','-p',pkg,
                    '-a','android.intent.action.VIEW','-d','http://example.invalid/play.html')
    assert 'PlainWebActivity' in matches and 'SiteHandlerActivity' in matches
    assert 'HtmlPageActivity' not in matches
    tap('Link handlers')
    assert next(n for n in screen().iter('node') if n.get('text') == 'Download links').get('checked') == 'false'
    tap('Restore defaults')
    start()
    tap('Layout and preview')
    tap('Panel and screens')
    tap('Panel position')
    tap('Center')
    tap('Separate wide layout')
    resize('2048x1536')
    assert 'Center' in shown() and 'Wide layout' in shown()
    tap('Panel width')
    tap('80%')
    tap('Panel position')
    tap('Top')
    tap('Tile spacing')
    tap('Wide')
    # Confirm the picker closed and committed before send() clears the task.
    settings = shown()
    assert 'Wide layout' in settings and 'text="Wide"' in settings and 'text="Tight"' not in settings
    send()
    width,y,b,gap = panel()
    assert abs(width-1638)<=2 and y<160 and gap==20, (width,y,b,gap)
    resize('1080x2400')
    width,y,b,gap = panel()
    assert width==1040 and abs(y+b-2400)<160 and gap==12, (width,y,b,gap)
    resize('2048x1536')
    assert abs(panel()[0]-1638)<=2
    print('EMUI preset, warning, isolated switches, layout copy, resize, position and spacing passed')
finally:
    shell('wm','size','reset')
    shell('wm','density','reset')
