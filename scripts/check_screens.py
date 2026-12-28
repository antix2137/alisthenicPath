import re, subprocess as sp, time, xml.etree.ElementTree as ET
def adb(*args):
    return sp.check_output(['adb',*args],timeout=24)
def shot(name):
    time.sleep(1.2)
    open('snapshots/'+name+'.png','wb').write(adb('exec-out','screencap','-p'))
def tap(label,click=True):
    for _ in range(3):
        try:
            adb('shell','uiautomator','dump','/sdcard/window.xml')
            root=ET.fromstring(adb('exec-out','cat','/sdcard/window.xml'))
            for element in root.iter('node'):
                if label in (element.get('text'),element.get('content-desc')):
                    a,b,c,d=map(int,re.findall(r'\d+',element.get('bounds')))
                    if c<=a or d<=b:continue
                    if click:adb('shell','input','tap',str((a+c)//2),str((b+d)//2))
                    time.sleep(.45)
                    return
        except (ET.ParseError,sp.CalledProcessError):pass
        if label in ('I can do this','Save partial workout','Sign in with Google','Choose video','Build my workout','Complete set','Pause','Skip rest'):
            adb('shell','input','swipe','540','1550','540','840','340')
        time.sleep(1)
    shot("failure")
    raise AssertionError('Could not find '+label)
time.sleep(4)
tap('Skills')
tap('Show list')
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
for branch in ["Pull","Core","Legs","Push"]:
    tap(branch)
    if branch!="Push":shot("02-"+branch)
tap('Show list')
tap('Show map')
tap('Stats')
shot('03-stats')
tap('Month')
tap('Year')
tap('All')
tap('Profile')
shot('04-profile')
tap('Cloud save')
tap('Sign in with Google',False)
tap('AI Form')
shot('05-ai')
tap('Recorded')
tap('Choose video',False)
tap('Home')
tap('Start workout')
shot('06-setup')
tap('Build my workout')
shot('07-session')
tap('Complete set')
tap('Pause')
shot('08-rest')
tap('Skip rest')
tap('Complete set')
tap('Save partial workout')
tap('Build my workout',False)
tap('Home')
shot('09-return')
print("All screens traversed")
