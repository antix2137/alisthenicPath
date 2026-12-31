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
            if any("Pixel Launcher" in e.get("text","") for e in root.iter("node")):
                adb("shell","input","tap","345","1095")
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
        if label in ('Polski','English','Muscles · 3D','Verify with AI','Create plan','My plans','Calendar','Personalization','Cloud save','I can do this','Save partial workout','Sign in with Google','Choose video','Build my workout','Complete set','Pause','Skip rest'):
            adb('shell','input','swipe','540','1550','540','840','340')
        time.sleep(1)
    shot("failure")
    raise AssertionError('Could not find '+label)
def missing(*labels):
    adb('shell','uiautomator','dump','/sdcard/window.xml')
    xml=ET.fromstring(adb('exec-out','cat','/sdcard/window.xml'))
    actual={n.get('text','') for n in xml.iter('node')}
    assert actual.isdisjoint(labels),actual.intersection(labels)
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
shot('00-welcome')
tap('Get started')
tap('Start workout',False)
shot('01-home')
tap('Skills')
tap('1 / 33 mastered',False)
shot('02-map')
tap('Minimap')
shot('02-minimap')
tap('Minimap')
tap('Search skills')
shot('02-search')
tap('Close')
tap('Wall Push-up')
shot('03-legacy')
missing('I can do this','Reconfirm','Log result')
tap('Muscles · 3D')
adb('shell','input','swipe','535','1550','535','890','350')
shot('03-anatomy')
adb('shell','input','swipe','535','850','535','1620','370')
tap('Verify with AI')
shot('04-form')
tap('Recorded')
tap('Choose video',False)
shot('05-recorded')
tap('Live')
tap('Start camera')
time.sleep(6)
shot('06-live')
tap('Stop')
tap('Stats')
shot('07-stats')
tap('Profile')
shot('08-profile')
tap('Personalization')
shot('09-settings')
tap('Polski')
shot('09-polish')
tap('English')
tap('Home')
tap('Start workout')
shot('10-start')
tap('Build my workout')
tap('Complete set')
tap('Pause')
shot('11-timer')
tap('Skip rest')
tap('Complete set')
tap('Save partial workout')
shot('12-result')
tap('Close')
tap('Build my workout',False)
tap('Home')
shot('13-back')
tap('Start workout')
tap('Calendar')
adb('shell','input','swipe','490','1600','490','510','350')
shot('14-calendar')
tap('Home')
adb('shell','am','force-stop',pkg)
adb('shell','svc','wifi','disable')
adb('shell','svc','data','disable')
adb('shell','am','start','-W','-n',pkg+'/.MainActivity')
time.sleep(3)
tap('Skills')
tap('1 / 33 mastered',False)
shot('15-offline')
tap('Stats')
shot('16-offline-stats')
tap('Profile')
shot('17-offline-profile')
adb('shell','svc','wifi','enable')
adb('shell','svc','data','enable')
for name in ['gfxinfo','meminfo']:
    open('snapshots/'+name+'.txt','wb').write(adb('shell','dumpsys',name,pkg))
import sqlite3,tempfile,os
adb('shell','am','force-stop',pkg)
with tempfile.TemporaryDirectory() as folder:
    db='calisthenics-progress.db'
    for f in adb('shell','run-as',pkg,'ls','databases').decode().split():
        if f in (db,db+'-wal'):
            open(os.path.join(folder,f),'wb').write(adb('exec-out','run-as',pkg,'cat','databases/'+f))
    con=sqlite3.connect(os.path.join(folder,db))
    val=lambda q:con.execute(q).fetchone()[0]
    assert val("PRAGMA integrity_check")=="ok"
    assert val("PRAGMA user_version")==7
    xp=val("select totalXp from account_progress")
    print("xp",xp,"xp events",con.execute("select eventKey,amount from xp_events").fetchall())
    print("sessions",con.execute("select completedSkillIds,completedFully from workout_sessions").fetchall())
    assert val("select count(*) from user_progress where mastered=1")==1
    assert val("select count(*) from workout_sessions where completedFully=0")==1
    assert val("select count(*) from achievement_unlocks")>=1
    assert val("select sum(amount) from xp_events")==xp
    assert xp>=150
crashes=adb('logcat','-d','-b','crash').decode()
assert pkg not in crashes
print('PASS upgrade, AI-only actions, language, map, camera, workout, stats, offline, storage integrity, XP and achievements')
