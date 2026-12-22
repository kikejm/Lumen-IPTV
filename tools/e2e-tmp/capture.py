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
adb("uninstall", PKG); print(adb("install", "-r", APK)); onboard(); waitfor("Más tarde"); time.sleep(1); key("BACK"); waitfor("Accesos" if TV else "ACCESOS"); time.sleep(20)
if TV:
    full("inicio-vpn")
    walk("TV en directo", "DPAD_DOWN", 3); key("DPAD_CENTER"); time.sleep(4); print(" ", focused())
    for i in range(3):
        key("DPAD_CENTER"); time.sleep(9); full(f"directo-{i}"); key("DPAD_DOWN")
    key("DPAD_LEFT"); time.sleep(1); print(" ", focused(), "|", alltext()[:300]); full("categorias")
    key("DPAD_RIGHT"); key("MENU"); time.sleep(1); print(" ", alltext()[:200]); walk("favoritos", "DPAD_DOWN", 5); key("DPAD_CENTER"); time.sleep(1)
    key("DPAD_LEFT"); walk("Historial", "DPAD_UP"); key("DPAD_CENTER"); time.sleep(3); full("historial")
else:
    full("inicio-vpn")
    tap("Directo"); time.sleep(2); print(" ", alltext()[:300]); tap("España"); time.sleep(3); full("lista")
    for i, ch in enumerate(["ES: La 1 HD", "ES: La 2 HD", "ES: Cuatro HD"]):
        tap(ch); time.sleep(8); full(f"directo-{i}")
    for ch in ["ES: La 1 HD", "ES: Cuatro HD", "ES: La 2 HD"]:
        tap("Opciones de " + ch); tap("Añadir a favoritos")
    key("BACK"); time.sleep(2); tap("Historial"); time.sleep(3); full("historial")
    key("BACK", "BACK", "BACK"); time.sleep(2); print(" ", alltext()[:200])
    if "Multipantalla" not in alltext(): restart(); waitfor("ACCESOS")
    time.sleep(2); full("inicio-favoritos")
    tap("Multipantalla"); time.sleep(2)
    for ch in ["ES: La 1 HD", "ES: Cuatro HD"]:
        tap("Elegir canal"); time.sleep(2); print(" ", alltext()[:300]); tap(ch); time.sleep(6)
    time.sleep(4); full("multi")
    b = find("ES: Cuatro HD"); sh(f"input tap 540 {b[1]-150 if b else 1500}"); time.sleep(5); full("multi-completa")
print("fin capturas")
