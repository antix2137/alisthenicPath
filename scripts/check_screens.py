import re, subprocess as sp, time, xml.etree.ElementTree as ET
def adb(*args):
    return sp.check_output(['adb',*args],timeout=24)
def shot(name):
    time.sleep(.65)
    open('snapshots/'+name+'.png','wb').write(adb('exec-out','screencap','-p'))
def tap(label,click=True):
    print('Looking for',label,flush=True)
    for _ in range(5):
        try:
            adb('shell','uiautomator','dump','/sdcard/window.xml')
            root=ET.fromstring(adb('exec-out','cat','/sdcard/window.xml'))
            if any("Pixel Launcher isn't responding" in e.get("text","") for e in root.iter("node")):
                adb('shell','input','keyevent','4')
                time.sleep(2)
                continue
            for element in root.iter('node'):
                if label in (element.get('text','').strip(),element.get('content-desc','').strip()):
                    a,b,c,d=map(int,re.findall(r'\d+',element.get('bounds')))
                    if c<=a or d<=b:continue
                    if click:adb('shell','input','tap',str((a+c)//2),str((b+d)//2))
                    time.sleep(.30)
                    return
        except (ET.ParseError,sp.CalledProcessError):pass
        if label in ('I can do this','Save partial workout','Sign in with Google','Choose video','Build my workout','Complete set','Pause','Skip rest'):
            adb('shell','input','swipe','540','1550','540','840','340')
        time.sleep(1)
    shot("failure")
    raise AssertionError('Could not find '+label)
time.sleep(6)
tap('Skills')
tap('Wall Push-up')
tap('I can do this')
tap('1 / 33 mastered',False)
shot('00-before')
pkg='com.example.calisthenicsprogress'
adb('shell','am','force-stop',pkg)
sp.run(['adb','install','-r','candidate/app-debug.apk'],check=True,timeout=60)
adb('shell','am','start','-W','-n',pkg+'/.MainActivity')
time.sleep(3)
tap('Start workout',False)
shot('01-home')
tap('Skills')
tap('1 / 33 mastered',False)
shot('02-map')
tap('Wall Push-up')
tap('Check form')
tap('Choose skill')
tap('Core')
tap('Basic Plank')
tap('Best',False)
shot('03-plank')
tap('Recorded')
tap('Choose skill')
tap('Legs')
tap('Bodyweight Squat')
tap('Reps',False)
tap('Choose video',False)
shot('04-squat')
tap('Choose skill')
tap('Pull')
tap('Active Hang')
tap('Best',False)
tap('Choose video',False)
shot('05-hang')
tap('Live')
tap('Start camera')
time.sleep(3)
shot('06-live')
tap('Switch camera')
time.sleep(3)
tap('Stop')
shot('07-stop')
