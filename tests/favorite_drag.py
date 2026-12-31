"""Disposable AOSP 35 with test player at 1080x2400, 320 dpi. Clears app data."""
import re
from smoke import pkg, shell, screen, tap, send

assert shell('getprop', 'ro.kernel.qemu').strip() == '1'
assert 'Success' in shell('pm', 'clear', pkg)
send()
tap('Options')
tap('Edit apps')
tap('Gallery')
tap('Test player')
tap('Pin')
tap('Options')
tap('Edit apps')

def grid():
    return next(n for n in screen().iter('node') if n.get('class') == 'android.widget.GridView')

def center(view):
    x, y, right, bottom = map(int, re.findall(r'\d+', view.get('bounds')))
    return [str((x + right) // 2), str((y + bottom) // 2)]

before = grid()
assert [n.get('content-desc') for n in before][:2] == ['Gallery', 'Test player']
shell('input', 'draganddrop', *center(before[1]), *center(before[0]), '1400')
tap('Done')
send()
assert [n.get('content-desc') for n in grid()][:2] == ['Test player', 'Gallery']
tap('Options')
tap('Sort apps')
assert next(n for n in screen().iter('node') if n.get('text') == 'Name').get('checked') == 'true'
print('Dragging favorites persisted across launches and preserved Name sorting')
