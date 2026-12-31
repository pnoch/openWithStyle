"""Disposable AOSP 35, 1080x2400, 320 dpi, with the synthetic player."""
from smoke import pkg, shell, start, tap, send, shown, screen

assert shell('getprop','ro.kernel.qemu').strip() == '1'
assert 'Success' in shell('pm','clear',pkg)
def appearance():
    start()
    tap('Layout and preview')
    tap('Selector style')
    tap('Panel and labels')

start()
for theme in ['HarmonyOS light','HarmonyOS dark']:
    tap('Theme')
    tap(theme)
    assert theme in shown()
appearance()
for label, value in [('Corner radius','16 dp'),('Panel opacity','85%'),('Background dimming','65%'),('Label size','Large'),('Maximum lines','3')]:
    tap(label)
    tap(value)
    assert value in shown()
tap('Icon-only grid')
assert 'text="Player"' not in shown()
send()
ui = shown()
assert 'content-desc="Test player"' in ui and 'text="Test player"' not in ui
tap('Test player', True)
tap('Custom icon')
tap('Play')
assert 'content-desc="Test player"' in shown()
tap('Test player', True)
tap('Custom icon')
tap('Original icon')
assert 'content-desc="Test player"' in shown()
appearance()
tap('Reset appearance')
tap('RESET')
ui = shown()
assert 'text="Player"' in ui and '16 dp' not in ui and '85%' not in ui and '65%' not in ui
send()
tap('Test player')
assert 'Exact delivery' in shown()
print('Themes, preview, panel, accessible icon grid, custom icon, reset and forwarding passed')
