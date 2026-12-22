import subprocess, sys, time, re, os, io, glob
import xml.etree.ElementTree as ET
from PIL import Image
D = sys.argv[1]; TV = D == "tv"
PKG = "app.lumentv.debug" if TV else "app.lumentv.mobile.debug"
ACT = f"{PKG}/app.lumentv." + ("MainActivity" if TV else "MobileActivity")
APK = glob.glob(f"apks/{D}/debug/*.apk")[0]
os.makedirs("shots", exist_ok=True)
fails = []
def adb(*a, raw=False, check=False):
    r = subprocess.run(["adb", *a], capture_output=True, timeout=120)
    return r.stdout if raw else (r.stdout + r.stderr).decode(errors="replace")
def sh(c): return adb("shell", c)
def key(*k):
    for x in k: sh(f"input keyevent {x}"); time.sleep(0.5)
def shot(n):
    im = Image.open(io.BytesIO(adb("exec-out", "screencap", "-p", raw=True))).convert("RGB")
    if not TV: im = im.resize((im.width*2//3, im.height*2//3))
    im.save(f"shots/{D}-{n}.jpg", quality=80); print("  shot", n)
def dump():
    for _ in range(4):
        sh("rm -f /sdcard/w.xml"); sh("uiautomator dump /sdcard/w.xml")
        x = adb("exec-out", "cat", "/sdcard/w.xml", raw=True)
        try: return ET.fromstring(x)
        except Exception: time.sleep(1)
    print("  (sin dump)"); return ET.Element("none")
def txt(n): return " ".join(filter(None, [m.get(a) for m in n.iter() for a in ("text", "content-desc")])).strip()
def alltext(): return txt(dump())
def focused():
    f = [n for n in dump().iter() if n.get("focused") == "true"]
    return txt(f[-1]) if f else None
def bounds(n): return list(map(int, re.findall(r"\d+", n.get("bounds"))))
def find(t):
    c = [n for n in dump().iter() if t in (n.get("text"), n.get("content-desc"))]
    return bounds(c[-1]) if c else None
def tap(t):
    b = find(t)
    if not b: print("  no encuentro", t); return False
    sh(f"input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}"); time.sleep(1.2); return True
def check(n, ok, extra=""):
    print(("PASS " if ok else "FAIL ") + n, extra)
    if not ok: fails.append(n); shot("fail-" + re.sub(r"\W+", "_", n)[:40])
def open_(): return "Más tarde" in alltext()
def waitfor(t, s=60):
    e = time.time() + s
    while time.time() < e:
        if t in alltext(): return True
        time.sleep(1)
    return False
def start(): sh(f"am start -W -n {ACT}")
def restart(): sh(f"am force-stop {PKG}"); time.sleep(1); start()
def onboard():
    start()
    label = "Guardar y cargar" if TV else "Conectar"
    if not waitfor(label): check("aparece el alta de lista", False); return
    if TV:
        for _ in range(14):
            if label in (focused() or ""): break
            key("DPAD_DOWN")
        key("DPAD_CENTER")
    else:
        if not tap(label): sh("input swipe 500 1800 500 600"); tap(label)
def clear(): sh(f"pm clear {PKG}"); sh(f"appops set {PKG} REQUEST_INSTALL_PACKAGES allow")
def crash(): 
    l = adb("logcat", "-d", "-s", "AndroidRuntime:E"); 
    check("sin cierres inesperados", PKG not in l, l[-1500:] if PKG in l else "")

adb("root"); time.sleep(4); adb("wait-for-device")
sh("settings put global auto_time 0"); sh("svc power stayon true"); sh("wm dismiss-keyguard")
print(sh("wm size; wm density; date"))
print("== A. Instalación nueva")
print(adb("install", "-r", APK)); onboard()
check("llega a Inicio", waitfor("Accesos" if TV else "ACCESOS")); time.sleep(8)
check("instalación nueva: no sale", not open_()); shot("a-instalacion-nueva")
adb("uninstall", PKG)
print("== B. Instalada antes de la novedad")
now = int(time.time())
sh("date 120110002026.00"); print(adb("install", "-r", APK)); sh(f"date @{now+60}"); print(sh("date"))
print(sh(f"dumpsys package {PKG} | grep firstInstall"))
onboard(); check("sale en Inicio", waitfor("Más tarde")); time.sleep(3); shot("b-paso1")
if TV:
    check("foco inicial en el principal", "Siguiente" in (focused() or ""), focused())
    key("DPAD_RIGHT", "DPAD_UP", "DPAD_DOWN"); check("derecha/arriba/abajo no lo sacan", "Siguiente" in (focused() or ""), focused())
    key("DPAD_LEFT"); check("izquierda va a Más tarde", "Más tarde" in (focused() or ""), focused()); shot("b-foco-mas-tarde")
    key("DPAD_LEFT", "DPAD_UP", "DPAD_DOWN", "DPAD_LEFT"); check("no se pierde", "Más tarde" in (focused() or ""), focused())
    key("DPAD_RIGHT"); check("vuelve al principal", "Siguiente" in (focused() or ""), focused())
    key("DPAD_CENTER"); time.sleep(1); check("paso 2, foco en el principal", "Siguiente" in (focused() or "") and "dos líneas" in alltext(), focused()); shot("b-paso2-dos-lineas")
    key("DPAD_CENTER"); time.sleep(1); check("paso 3, foco en Ver la guía", "Ver la guía" in (focused() or ""), focused()); shot("b-paso3")
    key("DPAD_LEFT", "DPAD_CENTER"); time.sleep(1.5); check("Más tarde la cierra", not open_()); check("el foco vuelve a Inicio", "TV en directo" in (focused() or ""), focused()); shot("b-tras-cerrar")
    time.sleep(5); check("no reaparece en la misma visita", not open_())
    restart(); check("con Más tarde vuelve a salir", waitfor("Más tarde", 40))
    key("BACK"); time.sleep(1.5); check("Atrás la cierra y sigue en Inicio", not open_() and "Accesos" in alltext()); check("foco en Inicio tras Atrás", "TV en directo" in (focused() or ""), focused())
    restart(); time.sleep(12); check("vista: no vuelve al reiniciar", "Accesos" in alltext() and not open_())
    print("== C. Botón final y letra grande")
    clear(); sh("settings put system font_scale 1.3"); onboard(); check("sale", waitfor("Más tarde")); time.sleep(2); key("DPAD_CENTER"); time.sleep(1.5); shot("c-letra-130")
    sh("settings put system font_scale 1.0"); time.sleep(4); shot("c-tras-cambiar-letra")
    restart(); check("sale otra vez", waitfor("Más tarde", 40)); key("DPAD_CENTER", "DPAD_CENTER", "DPAD_CENTER"); time.sleep(4); check("lleva a la guía", "Ahora" in alltext() and not open_()); shot("c-guia")
    restart(); time.sleep(12); check("vista con el botón: no vuelve", "Accesos" in alltext() and not open_())
    print("== D. Reproducción")
    clear(); onboard(); waitfor("Más tarde"); key("DPAD_LEFT", "DPAD_CENTER"); time.sleep(15)
    sh(f"am force-stop {PKG}"); time.sleep(1)
    sh(f"am start -W -n {ACT}; for i in 1 2 3 4 5 6; do input keyevent DPAD_CENTER; done"); time.sleep(3); print("  tras abrir:", (focused() or "")[:80]); shot("d-directo")
    if open_(): print("  la ventana salió antes de poder entrar; se deja para más tarde y se repite"); 
    t = alltext(); check("en TV en directo no sale", "Más tarde" not in t)
    key("DPAD_CENTER"); time.sleep(4); key("DPAD_CENTER"); time.sleep(10); check("reproduciendo no sale", not open_()); shot("d-reproduciendo")
    for _ in range(4):
        if "Accesos" in alltext() or open_(): break
        key("BACK"); time.sleep(2)
    check("al volver a Inicio sí", waitfor("Más tarde", 15)); shot("d-vuelta-inicio")
else:
    a = Image.open("shots/mobile-b-paso1.jpg"); time.sleep(1.2); shot("b-paso1-otro-fotograma")
    b1, b2 = [Image.open(f"shots/mobile-b-paso1{s}.jpg").crop((150, 500, 570, 900)).resize((40, 40)).tobytes() for s in ("", "-otro-fotograma")]
    print("  diferencia entre fotogramas:", sum(abs(x-y) for x, y in zip(b1, b2)))
    tap("Siguiente"); check("paso 2", "dos líneas" in alltext()); shot("b-paso2")
    tap("Siguiente"); check("paso 3", "Ver la guía" in alltext()); shot("b-paso3")
    print("== Horizontal")
    sh("settings put system accelerometer_rotation 0"); sh("settings put system user_rotation 1"); time.sleep(3); shot("h-paso3")
    check("girar no la cierra ni cambia de paso", "Ver la guía" in alltext())
    tap("Más tarde"); check("Más tarde la cierra", not open_())
    restart(); check("con Más tarde vuelve a salir (horizontal)", waitfor("Más tarde", 40)); time.sleep(2); shot("h-paso1")
    tap("Siguiente"); shot("h-paso2"); sh("input swipe 1200 600 1200 150 400"); time.sleep(1); shot("h-paso2-desplazado"); t = alltext(); check("horizontal: botones y cerrar a la vista", all(x in t for x in ("Más tarde", "Siguiente", "Cerrar")))
    sh("settings put system user_rotation 0"); time.sleep(3)
    tap("Cerrar"); check("× la cierra", not open_())
    restart(); time.sleep(12); check("vista: no vuelve al reiniciar", "ACCESOS" in alltext() and not open_())
    print("== Tocar fuera, Atrás, letra grande")
    clear(); onboard(); waitfor("Más tarde"); sh("input tap 540 200"); time.sleep(1.5); check("tocar fuera la cierra", not open_())
    restart(); time.sleep(12); check("tras tocar fuera no vuelve", not open_() and "ACCESOS" in alltext())
    clear(); sh("settings put system font_scale 2.0"); onboard(); check("sale con letra 200 %", waitfor("Más tarde")); time.sleep(2); tap("Siguiente"); shot("l-letra-200")
    sh("settings put system font_scale 1.0"); time.sleep(3)
    sh("settings put global animator_duration_scale 0"); restart(); waitfor("Más tarde", 40); time.sleep(2); shot("q-sin-animaciones-1"); time.sleep(1.3); shot("q-sin-animaciones-2")
    f1, f2 = [Image.open(f"shots/mobile-q-sin-animaciones-{i}.jpg").crop((150, 500, 570, 900)).tobytes() for i in (1, 2)]
    check("sin animaciones la imagen no se mueve", sum(abs(x-y) for x, y in zip(f1[::97], f2[::97])) < 500)
    sh("settings put global animator_duration_scale 1")
    key("BACK"); time.sleep(1); check("Atrás la cierra", not open_()); check("sigue en la app", "ACCESOS" in alltext())
    clear(); onboard(); waitfor("Más tarde"); tap("Siguiente"); tap("Siguiente"); tap("Ver la guía"); time.sleep(3); check("lleva a la guía", not open_() and "Ahora" in alltext()); shot("c-guia")
    print("== Otra ventana encima y reproducción")
    clear(); onboard(); waitfor("Más tarde"); tap("Más tarde"); time.sleep(15); sh(f"am force-stop {PKG}"); time.sleep(1)
    sh(f"am start -W -n {ACT}; input keyevent BACK"); time.sleep(6); t = alltext(); print("  ", t[:200]); shot("o-dialogo-salir")
    if "Cancelar" in t:
        check("no sale encima de otro diálogo", "Más tarde" not in t); tap("Cancelar"); check("sale al cerrarlo", waitfor("Más tarde", 10))
    else: print("  NO COMPROBADO: el diálogo no llegó a abrirse antes")
    tap("Más tarde"); sh(f"am force-stop {PKG}"); time.sleep(1)
    b = None
    sh(f"am start -W -n {ACT}; input tap 324 2200"); time.sleep(5); t = alltext(); print("  ", t[:200]); shot("d-directo")
    check("en Directo no sale", "Más tarde" not in t)
    tap("Todos"); time.sleep(2); tap("ES: La 1 HD"); time.sleep(6); tap("ES: La 1 HD"); time.sleep(8); check("reproduciendo no sale", not open_()); shot("d-reproduciendo")
    for _ in range(5):
        if "ACCESOS" in alltext() or open_(): break
        key("BACK"); time.sleep(2)
    print("  vuelta:", alltext()[:200]); shot("d-vuelta-inicio")
crash()
print("RESULTADO:", "TODO BIEN" if not fails else f"{len(fails)} FALLOS: {fails}")
sys.exit(1 if fails else 0)
