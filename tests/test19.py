"""Disposable English emulator with the synthetic player installed."""
import time
from smoke import pkg, shell, tap, send, start, shown, fill

def access(action):
    tap('Test player', True)
    tap('Quick access')
    tap(action)

def reset():
    assert 'Success' in shell('pm','clear',pkg)
    # A UI hierarchy dump can consume the entire default three-second countdown.
    start()
    tap('Auto-open delay')
    tap('8 s')

reset()
send()
access('Download shortcut')
tap('Download · Test player')
assert 'Exact delivery' in shown()
send()
access('Browser shortcut')
tap('Browse · Test player')
assert 'Exact delivery' in shown()
send()
access('App groups')
tap('Players')
fill('New group name','Streams')
tap('SAVE')
tap('Players')
assert 'Gallery' not in shown()
tap('Test player')
assert 'Exact delivery' in shown()
send()
access('Use for this website')
view=shown()
assert '10.0.0.8:8181' in view and 'signature=' not in view and 'a.mp4' not in view
tap('SAVE')
assert 'Website preference' in shown()
tap('Options')
tap('Ignore website once')
assert 'Website preference' not in shown()
send()
deadline=time.monotonic()+16
while 'Exact delivery' not in shown():
    assert time.monotonic()<deadline, 'Website preference did not launch the selected player'
send()
tap('Test player',True)
tap('Hide for Video')
view=shown()
assert 'Download ·' not in view and 'Browse ·' not in view and 'Players' not in view
start()
tap('Quick access')
assert 'Streams' in shown()
assert 'http://10.0.0.8:8181' in shown()
tap('http://10.0.0.8:8181')
tap('REMOVE')
assert '10.0.0.8' not in shown()
print('Shortcut and group delivery, website default, bypass, hiding and removal passed')

reset()
send()
access('Download shortcut')
access('App groups')
tap('Players')
tap('SAVE')
access('Use for this website')
tap('SAVE')
tap('Options')
tap('Create rule')
tap('Choose apps')
tap('Gallery')
tap('APPLY')
tap('Save rule')
deadline=time.monotonic()+10
while 'Rule applied' not in shown():
    assert time.monotonic()<deadline, 'Saved quick rule was not applied before sending the next request'
send()
deadline=time.monotonic()+10
while 'Rule applied' not in shown():
    assert time.monotonic()<deadline, 'Saved quick rule did not apply to the next request'
view=shown()
assert 'Rule applied' in view and 'Gallery' in view and 'Website preference' not in view
assert 'Test player' not in view and 'Download ·' not in view and 'Players' not in view
print('Saved allowlist overrides site preference and filters shortcuts and groups')
