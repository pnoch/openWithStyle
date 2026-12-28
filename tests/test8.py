"""Run on a disposable emulator without Huawei services, with the test fixture installed."""
from smoke import pkg, shell, shown, start, send, tap

assert 'Success' in shell('pm', 'clear', pkg)
start()
tap('HarmonyOS experiments')
tap('Enable system tools')
tap('Selector actions')
assert 'Open in HarmonyOS' in shown()
tap('BY TYPE')
tap('Video')
tap('Pin above apps')
send()
assert 'Open in HarmonyOS' not in shown()
tap('Test player')
assert 'Exact delivery' in shown()
print('Per-type controls, absent Huawei handler and unchanged normal forwarding passed')
