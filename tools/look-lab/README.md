# Look lab

Renders photos through the app's own shaders (`core/gl/Shaders.kt`) and every filter module (`filters/*/`), on a
desktop GPU, so looks can be tuned and checked before a phone build. It also compiles the GLSL, so shader errors
show up here first.

```bash
cd tools/look-lab
python3 -m venv .venv && .venv/bin/pip install moderngl numpy pillow
.venv/bin/python testchart.py chart.png               # synthetic scene: skin, sky, patches, lights
.venv/bin/python lab.py chart.png my-photo.jpg --out out/
.venv/bin/python lab.py chart.png --only ccd03 --set smear=0 --out out/   # try a value without editing Kotlin
```

Writes `out/<photo>_<camera>.jpg` and `out/<photo>_contact.jpg` (all cameras side by side).

Headless EGL. With an NVIDIA GPU under glvnd, select its EGL vendor:
`export __EGL_VENDOR_LIBRARY_FILENAMES=/usr/share/glvnd/egl_vendor.d/10_nvidia.json`.

`lab.py` mirrors `FilmPipeline.setLook`; it exits with the uniform's name when the shader gains one the lab does
not set yet. Desktop GL is stricter than most phone drivers, which is the point: fix what it reports.
