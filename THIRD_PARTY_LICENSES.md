# Third-party licenses

This fork contains the following third-party components.

## imgui-java

- Copyright (c) 2019-present, Ilya "SpaiR" Prymshyts
- License: MIT
- Source: <https://github.com/SpaiR/imgui-java> (tag `v1.90.0`)

## Fabric API modules

The jar bundles these Fabric API modules as nested jars:

- `fabric-api-base` 1.0.5
- `fabric-key-binding-api-v1` 1.1.7
- `fabric-lifecycle-events-v1` 2.6.15
- `fabric-rendering-fluids-v1` 3.1.43
- `fabric-resource-loader-v0` 3.3.4
- `fabric-resource-loader-v1` 1.0.10
- `fabric-screen-api-v1` 3.1.7

Copyright (c) FabricMC contributors. License: **Apache-2.0**. The license text
is included inside each nested jar and in `build/licenses/Apache-2.0.txt`.

## Vexon 1.0.0 (main build only)

The `Anubis-1.0-Mobile-ARM64.jar` main build embeds
`Vexon-1.0.0-Mobile-Fix.jar` as a nested Fabric mod. The
`Anubis-1.0-Mobile-ARM64-AnubisOnly.jar` build does not.

- Original **Vexon 1.0.0** by **3000IQPlay the haxor**
- License declared in Vexon's `fabric.mod.json`: **CC0-1.0**
  ("CC0-1.0 (I approve of this license)")
- Patch source: <https://github.com/maltsoup/vexon-mobile-fix>
- Patch license: **CC0-1.0**
- Full CC0 text: `build/licenses/CC0-1.0.txt`

Vexon itself embeds two libraries:

| Library | Version | License | Source |
|---|---|---|---|
| DiscordIPC | `e29d6d8` | Apache-2.0 | <https://github.com/jagrosh/DiscordIPC> |
| JSON in Java | `20171018` | JSON License | <https://www.json.org/license.html>, Copyright (c) 2002 JSON.org |

The Apache-2.0 text is in `build/licenses/Apache-2.0.txt`; the JSON License
text is in `build/licenses/JSON-LICENSE.txt`. The nested Vexon jar also
contains the upstream libraries in its own `META-INF/jars/` directory.

## Dear ImGui

- Copyright (c) 2014-2024 Omar Cornut
- License: MIT
- Source: <https://github.com/ocornut/imgui>

The native library also includes these MIT-licensed Dear ImGui extensions:

| Component | Copyright |
|---|---|
| imnodes | Copyright (c) 2019 Johann Muszynski |
| ImGuizmo | Copyright (c) 2016 Cedric Guillemet |
| ImPlot | Copyright (c) 2020 Evan Pezent |
| imgui-node-editor | Copyright (c) 2019 Michał Cichoń |
| ImGuiColorTextEdit | Copyright (c) 2017 BalazsJako |
| imgui_club (memory editor) | Copyright (c) 2017-2019 Omar Cornut |
| imgui-knobs | Copyright (c) 2022 Simon Altschuler |

The complete upstream license files are included in `build/licenses/`, and
the relevant notices are also reproduced in the sources inside
`build/imgui-jni-src-v1.90.0.tar.gz` where the upstream projects provide them.

## MIT License

Permission is hereby granted, free of charge, to any person obtaining a copy
of this software and associated documentation files (the "Software"), to deal
in the Software without restriction, including without limitation the rights
to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
copies of the Software, and to permit persons to whom the Software is
furnished to do so, subject to the following conditions:

The above copyright notice and this permission notice shall be included in all
copies or substantial portions of the Software.

THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
SOFTWARE.

## Anubis Client

The original Anubis Client is licensed **GPL-3.0-only** according to its
`fabric.mod.json`. The full GPL-3.0 text is in `LICENSE`. The original source
repository is listed as <https://github.com/4ldenz/Anubis-client> (404 at the
time of writing).
