"""Use a disposable English AOSP emulator without FeatureFramework."""
from smoke import pkg, shell, shown, start, tap

assert 'Success' in shell('pm', 'clear', pkg)
start()
tap('HarmonyOS integration')
tap('Enable system tools')
tap('Huawei entries')
tap('Handler checks')
report = shown()
assert 'Huawei Open With' in report and 'Huawei Share' in report
assert 'No launch recorded' in report and 'signature=' not in report
tap('CLOSE')
tap('Forget trusted destinations')
tap('DONE')
tap('Try a public link')
tap('HarmonyOS integration')
assert 'Huawei Open With' not in shown() and 'Huawei Share' not in shown()
print('Handler checks, trust reset and missing Huawei destinations passed')
