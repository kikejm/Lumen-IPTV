import subprocess, sys, time, re, os, io, glob
import xml.etree.ElementTree as ET
from PIL import Image
D = sys.argv[1]; PART = sys.argv[2] if len(sys.argv) > 2 else "all"; TV = D == "tv"
PKG = "app.lumentv.debug" if TV else "app.lumentv.mobile.debug"
ACT = f"{PKG}/app.lumentv." + ("MainActivity" if TV else "MobileActivity")
APK = glob.glob(f"apks-normal/{D}/debug/*.apk")[0]; STRICT = glob.glob(f"apks-estricto/{D}/debug/*.apk")[0]
def on(x): return PART in ("all", x)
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
    for _ in range(4):
        if "isn't responding" not in alltext(): break
        print("  el emulador se atasca:", alltext()[:80]); tap("Wait"); time.sleep(10); start()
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
sh("settings put global hide_error_dialogs 1"); sh("settings put secure immersive_mode_confirmations confirmed"); sh("am broadcast -a android.intent.action.CLOSE_SYSTEM_DIALOGS"); time.sleep(0 if TV else 45); sh("svc power stayon true"); sh("wm dismiss-keyguard")
print(sh("wm size; wm density; date"))
def fresh(): adb("uninstall", PKG); print(adb("install", "-r", APK)); onboard()
G = "TV en directo"
if on("A"):
    print("== A. Instalación nueva (con la regla, como en la release)")
    print(adb("install", "-r", STRICT)); onboard()
    check("llega a Inicio", waitfor("Accesos" if TV else "ACCESOS")); time.sleep(8)
    check("instalación nueva: no sale", not open_()); shot("a-instalacion-nueva"); adb("uninstall", PKG)
    if not TV:
        sh("settings put global auto_time 0"); now = int(time.time()); sh("date 120110002026.00"); adb("install", "-r", STRICT); sh(f"date @{now+60}"); print(sh(f"dumpsys package {PKG} | grep firstInstall"))
        onboard(); check("instalada antes de la novedad: sale", waitfor("Más tarde")); adb("uninstall", PKG)
def nxt():
    """Pulsa Siguiente hasta el último paso; devuelve cuántos ha pasado."""
    n = 0
    while "Siguiente" in alltext() and n < 9:
        key("DPAD_CENTER") if TV else tap("Siguiente"); time.sleep(1.2); n += 1; shot(f"b-paso{n+1}")
        if TV: check(f"paso {n+1}: el foco sigue en el principal", (focused() or "") in ("Siguiente", LAST), focused())
    return n
LAST = "Ver la guía" if "ejemplo" in open("tools/e2e-tmp/modo").read() else "Ver TV en directo"
if on("B"):
    print("== B. Foco, pasos y cierre"); fresh(); check("sale en Inicio", waitfor("Más tarde")); time.sleep(3); shot("b-paso1")
    if TV:
        check("foco inicial en el principal", "Siguiente" in (focused() or ""), focused())
        key("DPAD_RIGHT", "DPAD_UP", "DPAD_DOWN"); check("derecha, arriba y abajo no lo sacan", "Siguiente" in (focused() or ""), focused())
        key("DPAD_LEFT"); check("izquierda va a Más tarde", "Más tarde" in (focused() or ""), focused()); shot("b-foco-mas-tarde")
        key("DPAD_LEFT", "DPAD_UP", "DPAD_DOWN", "DPAD_LEFT"); check("no se pierde", "Más tarde" in (focused() or ""), focused())
        key("DPAD_RIGHT"); check("vuelve al principal", "Siguiente" in (focused() or ""), focused())
        nxt(); check("último paso, foco en el verbo", LAST in (focused() or ""), focused())
        key("DPAD_LEFT", "DPAD_CENTER"); time.sleep(1.5); check("Más tarde la cierra", not open_()); check("el foco vuelve a Inicio", G in (focused() or ""), focused()); shot("b-tras-cerrar")
        time.sleep(4); check("no reaparece en la misma visita", not open_())
        restart(); check("con Más tarde vuelve a salir", waitfor("Más tarde", 40))
        key("BACK"); time.sleep(1.5); check("Atrás la cierra y sigue en Inicio", not open_() and "Accesos" in alltext()); check("foco en Inicio tras Atrás", G in (focused() or ""), focused())
        restart(); time.sleep(12); check("vista: no vuelve al reiniciar", "Accesos" in alltext() and not open_())
    else:
        nxt(); check("último paso", LAST in alltext())
        sh("wm user-rotation lock 1"); time.sleep(3); shot("h-ultimo"); check("girar no la cierra ni cambia de paso", LAST in alltext())
        tap("Más tarde"); check("Más tarde la cierra", not open_())
        restart(); check("con Más tarde vuelve a salir (horizontal)", waitfor("Más tarde", 40)); time.sleep(2); shot("h-paso1")
        tap("Siguiente"); shot("h-paso2"); sh("input swipe 1200 550 1200 200 400"); time.sleep(1); shot("h-paso2-desplazado"); t = alltext(); check("horizontal: botones y cerrar a la vista", all(x in t for x in ("Más tarde", "Siguiente", "Cerrar")))
        sh("wm user-rotation lock 0"); time.sleep(3); tap("Cerrar"); check("× la cierra", not open_())
        restart(); time.sleep(12); check("vista: no vuelve al reiniciar", "ACCESOS" in alltext() and not open_())
if on("C"):
    print("== C. Botón final, letra grande, tocar fuera"); fresh(); waitfor("Más tarde"); time.sleep(1)
    if TV: key("DPAD_LEFT", "DPAD_CENTER")
    else: tap("Más tarde")
    sh(f"settings put system font_scale {1.3 if TV else 2.0}"); restart(); check("sale con letra grande", waitfor("Más tarde", 40)); time.sleep(2); shot("l-letra-1")
    if TV: key("DPAD_CENTER")
    else: tap("Siguiente")
    time.sleep(1.5); shot("l-letra-2"); sh("settings put system font_scale 1.0"); time.sleep(2)
    restart(); waitfor("Más tarde", 40)
    for _ in range(nxt() * 0 + 1): key("DPAD_CENTER") if TV else tap(LAST)
    time.sleep(5); t = alltext(); print("  ", t[:200]); check("el botón final cierra y lleva a la función", not open_() and ("Ahora" in t if LAST == "Ver la guía" else ("Pulse OK" in t if TV else "España" in t))); shot("c-destino")
    restart(); time.sleep(12); check("vista con el botón: no vuelve", ("Accesos" if TV else "ACCESOS") in alltext() and not open_())
    if not TV:
        clear(); onboard(); waitfor("Más tarde"); sh("input tap 540 200"); time.sleep(1.5); check("tocar fuera la cierra", not open_())
        restart(); time.sleep(12); check("tras tocar fuera no vuelve", not open_() and "ACCESOS" in alltext())
        clear(); sh("settings put global animator_duration_scale 0"); onboard(); waitfor("Más tarde"); key("BACK"); time.sleep(1.5); check("Atrás la cierra y sigue en Inicio", not open_() and "ACCESOS" in alltext())
        sh("settings put global animator_duration_scale 1")
if on("D"):
    print("== D. Reproducción y otra ventana encima"); fresh(); waitfor("Más tarde"); time.sleep(1)
    if TV: key("DPAD_LEFT", "DPAD_CENTER")
    else: tap("Más tarde")
    time.sleep(12); sh(f"am force-stop {PKG}"); time.sleep(1)
    if TV:
        sh(f"am start -W -n {ACT}; for i in 1 2 3 4 5 6; do input keyevent DPAD_CENTER; done"); time.sleep(3); t = alltext(); print("  ", t[:120])
        check("en TV en directo no sale", "Más tarde" not in t and "ES:" in t); shot("d-directo")
        key("DPAD_CENTER"); time.sleep(4); key("DPAD_CENTER"); time.sleep(8); check("reproduciendo no sale", not open_()); shot("d-reproduciendo")
    else:
        sh(f"am start -W -n {ACT}; input keyevent BACK"); time.sleep(6); t = alltext(); shot("o-dialogo-salir")
        check("no sale encima de otro diálogo", "Más tarde" not in t and "Cancelar" in t)
        b = find("Cancelar"); d = find("Directo") or [215, 2100, 430, 2320]
        sh(f"input tap {(b[0]+b[2])//2} {(b[1]+b[3])//2}; sleep 0.3; input tap 324 2210"); time.sleep(5); t = alltext(); print("  ", t[:200]); shot("d-directo")
        check("en Directo no sale", "Más tarde" not in t and "España" in t)
        tap("España"); time.sleep(2); tap("ES: La 1 HD"); time.sleep(7); tap("ES: La 1 HD"); time.sleep(8); shot("d-reproduciendo"); check("reproduciendo no sale", not open_())
    for _ in range(6):
        if ("Accesos" if TV else "ACCESOS") in alltext() or open_(): break
        key("BACK"); time.sleep(1)
    r = waitfor("Más tarde", 10); print("  vuelta a Inicio, sale:", r); shot("d-vuelta-inicio")
    if TV: check("al volver a Inicio, sale", r)
crash()
print("RESULTADO:", "TODO BIEN" if not fails else f"{len(fails)} FALLOS: {fails}")
sys.exit(1 if fails else 0)
