"""Uses the installed app on a phone or emulator: opens the sample hospital, signs in as several people and looks around.
Run: python3 tools/smoke.py SevaCare.apk <folder for screenshots>"""
import os, re, subprocess, sys, time
import xml.etree.ElementTree as ET

apk, shots = sys.argv[1], sys.argv[2]
APP = "com.sevacare.app.trial"
os.makedirs(shots, exist_ok=True)

def adb(*a, **k): return subprocess.run(["adb", *a], capture_output=True, timeout=180, **k)
def nodes():
    for _ in range(5):
        adb("shell", "uiautomator", "dump", "/sdcard/ui.xml")
        text = adb("exec-out", "cat", "/sdcard/ui.xml").stdout.decode("utf8", "replace")
        # Android 8 also lists what is below the screen, with no size: a person can not press that yet.
        try: return [n for n in ET.fromstring(text).iter("node") if n.get("bounds") != "[0,0][0,0]"]
        except ET.ParseError: time.sleep(1)
    return []
def words(n): return (n.get("text") or n.get("content-desc") or "").strip()
def shot(name): open(f"{shots}/{name}.png", "wb").write(adb("exec-out", "screencap", "-p").stdout)
def fail(why):
    shot("fail"); open(f"{shots}/log.txt", "wb").write(adb("logcat", "-d").stdout)
    print("\n".join(l for l in adb("logcat", "-d", "-s", "AndroidRuntime:E", "chromium:I").stdout.decode("utf8", "replace").splitlines()[-60:]))
    sys.exit(f"FAIL {why}\nOn screen: {[words(n) for n in nodes() if words(n)]}")
def find(want, wait=60, scroll=False, last=False):
    end = time.time() + wait; lifted = 0
    while time.time() < end:
        all_ = nodes()
        # An emulator that is still starting may say that some other app is slow.
        for n in all_:
            if words(n) in ("Wait", "Close app"): tap(n); break
        hits = [n for n in all_ if re.search(want, words(n))]
        if hits:
            n = hits[-1 if last else 0]; box = lambda m: list(map(int, re.findall(r"\d+", m.get("bounds")))); b, screen = box(n), box(all_[0])[3]
            # The menu floats over the foot of the page, so a line down there is lifted clear of it first, as a person would.
            if not scroll or lifted > 2 or (b[1] + b[3]) / 2 < screen * .8: return n
            lifted += 1; adb("shell", "input", "swipe", "500", "1300", "500", "900", "500"); time.sleep(1); continue
        if scroll: adb("shell", "input", "swipe", "500", "1500", "500", "800", "300")
        time.sleep(1)
    fail(f"not found: {want}")
def tap(n):
    x1, y1, x2, y2 = map(int, re.findall(r"\d+", n.get("bounds"))); adb("shell", "input", "tap", str((x1 + x2) // 2), str((y1 + y2) // 2)); time.sleep(1.5)
def press(want, **k):
    n = find(want, **k)
    # A page that is still filling in moves its lines, so wait until this one stays where it is.
    for _ in range(6):
        again = find(want, **k)
        if again.get("bounds") == n.get("bounds"): break
        n = again
    tap(n); print("ok  pressed", want, n.get("bounds"))
def sees(want, **k): find(want, **k); print("ok  sees", want)
def person(name, first):
    press("^Choose a sample login$", scroll=True); press("^" + name, scroll=True); sees("OTP sent to"); shot("sign-in"); press("^Verify & Enter$", scroll=True); sees(first)
    if any(words(n) == "Got it" for n in nodes()): press("^Got it$")
def leave(family=False):
    if family: press("^Profile$")
    else: press("^Your account")
    press("^Sign out$", scroll=True)

out = adb("install", "-r", "-g", apk).stdout.decode(); print(out.strip())
if "Success" not in out: sys.exit("The app did not install")
adb("logcat", "-c"); adb("shell", "am", "start", "-W", "-n", f"{APP}/com.sevacare.app.MainActivity")
sees("^Mobile number"); shot("01-login")
press("^Emergency help$"); sees("^Call 108$"); shot("01-emergency"); sees("Hospitals near you|Sunrise Eye Centre|City Care Hospital|^Nearest$", scroll=True); press("^Back$", scroll=False) if any(words(n) == "Back" for n in nodes()) else adb("shell", "input", "keyevent", "4"); sees("^Mobile number")
press("^About Rekha", scroll=True); sees("Enter as"); shot("02-about"); press("^Continue to Sign In$", scroll=True)
person("Divya", "Waiting for"); shot("03-family-home"); press("^Bill$", scroll=True); sees("Split with family"); shot("04-family-bill"); press("^Home$"); press("^Help$", scroll=True); sees("Call the nurse"); shot("05-family-help")
adb("shell", "am", "force-stop", APP); adb("shell", "am", "start", "-W", "-n", f"{APP}/com.sevacare.app.MainActivity"); sees("Waiting for"); shot("05-still-signed-in"); leave(True)
person("Suresh", "Waiting for"); press("^Book$"); sees("Dr Arjun Rao"); shot("05-book"); press("^Records$"); press("^Open report, Complete blood count", scroll=True); sees("White cells"); shot("05-blood-report"); press("^Close$"); press("^Home$"); press("^Emergency help", scroll=True); sees("What happened|Book an ambulance"); sees("^Send the nearest ambulance$", scroll=True); shot("05-emergency"); press("^Home$"); leave(True)
person("Yogesh", "We have arrived|Venkatesh Murthy"); shot("05-driver"); leave()
person("Lakshmi", "Intensive care"); shot("06-nurse"); press("Gopal Hegde", scroll=True); sees("Next doses|Readings"); shot("07-chart"); press("^Readings$"); shot("08-readings"); press("^Close$"); leave()
person("Raghunath", "Beds in use"); shot("09-chairman"); press("^Reports$"); sees("Money received"); shot("10-reports")
press("^Your account"); press("^Switch person", scroll=True); sees("Everything done so far"); shot("10-switch"); press("^Dr Meera", scroll=True); sees("In the wards"); shot("10-switched")
press("^Your account"); press("^Switch person", scroll=True); press("^Start the sample again$", scroll=True); sees("^Mobile number"); shot("10-again")
press("^Choose a sample login$", scroll=True); press("Set up a new hospital", scroll=True); sees("Set up your hospital"); shot("11-new-hospital")
if not adb("shell", "pidof", APP).stdout.strip(): fail("the app stopped")
print("The app works on Android", adb("shell", "getprop", "ro.build.version.release").stdout.decode().strip())
