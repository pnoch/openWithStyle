# Test15 selector layout

The Huawei screenshot shows five narrow columns, uneven icon heights and two large action rows. Give names more room and keep every action reachable.

## Approaches

The owner chose a new build with adaptive spacing. Configuring four columns in test14 would help one device but leave uneven alignment and footer spacing. A mockup alone would leave the installed selector unchanged.

## Proposed changes

Use the existing Java views. Target four automatic columns at the pictured width, adapt to available space and font size, and retain explicit column counts where they fit. Reserve consistent label space so one- and two-line names share an icon baseline. Keep compact mode and the favorites strip optional. Tighten footer gaps and padding while retaining 48 dp touch targets and all existing actions.

Keep the package, signing key, filters, forwarding, rules, favorites and HarmonyOS confirmation behavior unchanged. Verify grid alignment, manual columns, compact and list modes, footer accessibility, upgrade and routing on disposable emulators. Huawei validation remains separate.
