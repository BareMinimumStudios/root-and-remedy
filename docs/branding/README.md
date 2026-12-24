# Root & Remedy artwork

The mortar, sprig and pestle use a 32 × 32 grid. The banner pairs Georgia Bold and Georgia with a HUD-free Fabric 1.21.1 capture of the drying rack. The lettering, borders, button glyphs and emblem are drawn by the PowerShell script using Windows System.Drawing. No generative image tools were used.

Run `./docs/branding/render.ps1` in PowerShell on Windows with Georgia installed. It writes the storefront header, five buttons, the 512 × 512 icon, a transparent emblem and the icon packaged with both loaders.

The animated WebPs in `../images` are recorded gameplay. The demonstrations use staged ingredients, condensed timings and cuts between steps. Use the written guide for recipe timing.

The [storefront page](../MOD_PAGE.md) pins the five buttons to their 30px artwork commit so cached older images cannot change the layout. Update those links when replacing the buttons. Other project images use absolute main-branch links. Publish the linked files to the repository before pasting the page into a storefront. The project README uses relative links for local previews.

Run `./docs/branding/preview.ps1` in PowerShell 7 to rebuild `build/branding/preview.html`. The preview loads animations as they approach the viewport. Storefront hosts control their own loading behavior.

Capture after rendering so the camera, tools and liquid surfaces have time to update between frames. Sample by elapsed time. The current exports use 20–30 fps depending on the action. Check frame durations as well as frame counts, since WebP combines identical images into a single longer hold.
