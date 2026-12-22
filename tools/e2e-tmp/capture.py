import sys, time, io
sys.argv = [sys.argv[0], sys.argv[1]]
src = open("tools/e2e-tmp/run.py").read().split("adb(\"root\")")[0].replace("apks-normal/", "apks-captura/")
exec(src)
def full(n):
    im = Image.open(io.BytesIO(adb("exec-out", "screencap", "-p", raw=True))).convert("RGB")
    im.save(f"shots/{D}-cap-{n}.jpg", quality=93); print("  captura", n, im.size)
def walk(t, k, n=14):
    for _ in range(n):
        if t in (focused() or ""): return True
        key(k)
    print("  no llego a", t, "| foco:", focused()); return False
adb("root"); time.sleep(4); adb("wait-for-device")
sh("settings put secure immersive_mode_confirmations confirmed"); time.sleep(0 if TV else 45)
adb("uninstall", PKG); print(adb("install", "-r", APK)); onboard(); waitfor("Más tarde"); time.sleep(1); key("BACK"); time.sleep(15)
if TV:
    key("DPAD_CENTER"); time.sleep(4); key("DPAD_LEFT"); time.sleep(1); walk("España", "DPAD_DOWN", 8); key("DPAD_CENTER"); time.sleep(2); print(" ", focused())
    for i in range(3): key("DPAD_CENTER"); time.sleep(8); key("DPAD_DOWN")
    key("DPAD_UP"); print(" ", focused()); key("MENU"); time.sleep(1); walk("favoritos", "DPAD_DOWN", 5); key("DPAD_CENTER"); time.sleep(1.5); print(" ", focused())
    key("DPAD_LEFT"); time.sleep(1); print(" ", focused()); full("favorito")
    walk("Historial", "DPAD_UP", 6); key("DPAD_CENTER"); time.sleep(3); full("historial"); key("DPAD_LEFT"); time.sleep(1); full("historial-2")
else:
    print(" ", alltext()[:200]); tap("Multipantalla"); time.sleep(2)
    for ch in ["ES: La 1 HD", "ES: Cuatro HD"]:
        tap("Elegir canal"); time.sleep(2); tap(ch); time.sleep(5)
    time.sleep(16); full("m1"); sh("input tap 540 1000"); time.sleep(1); full("m2"); sh("input tap 540 1000"); time.sleep(1.8); full("m3")
print("fin capturas")
