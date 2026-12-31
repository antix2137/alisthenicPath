import sys
if sys.argv[1]=="migration":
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
    sys.exit(0)
import re, subprocess as sp, time, xml.etree.ElementTree as ET,sqlite3,tempfile,os
pkg='com.example.calisthenicsprogress'
def adb(*args):return sp.check_output(['adb',*args],timeout=45)
def shell(*args):return adb('shell',*args).decode()
def shot(name):
    time.sleep(.65)
    open('snapshots/'+name+'.png','wb').write(adb('exec-out','screencap','-p'))
def tree():
    for _ in range(4):
        try:
            shell('uiautomator','dump','/sdcard/window.xml')
            nodes=ET.fromstring(adb('exec-out','cat','/sdcard/window.xml'))
            if any("Pixel Launcher" in e.get("text","") for e in nodes.iter("node")):
                shell("input tap 345 1095")
                time.sleep(2)
                continue
            return nodes
        except (ET.ParseError,sp.CalledProcessError):pass
    raise AssertionError('no UI tree')
def labels(doc):return [n.get('text') or n.get('content-desc','') for n in doc.iter("node") if n.get('text') or n.get('content-desc')]
def find(s,action='tap',scroll=False,attempts=4):
    for i in range(attempts):
        doc=tree()
        for el in doc.iter('node'):
            if s not in (el.get('text','').strip(),el.get('content-desc','').strip()):continue
            a,b,c,d=map(int,re.findall(r'\d+',el.get('bounds')))
            if c<=a or d<=b:continue
            if action=='tap':
                shell('input tap %s %s'%((a+c)//2,(b+d)//2))
                time.sleep(.45)
            print(action,s,flush=True)
            return doc
        if scroll:shell("input swipe 530 1540 530 800 360")
        time.sleep(.6)
    shot("failure")
    raise AssertionError((s,labels(doc)))
def restart():
    shell('am','force-stop',pkg)
    shell('am','start','-W','-n',pkg+'/.MainActivity')
    time.sleep(4)
def workout():
    find('Start workout')
    find('10')
    find('Build my workout')
def top():shell('input swipe 500 660 500 1620 350')
def history():
    shell('am','force-stop',pkg)
    with tempfile.TemporaryDirectory() as folder:
        db='calisthenics-progress.db'
        for f in shell('run-as',pkg,'ls','databases').split():
            if f in (db,db+'-wal'):
                open(os.path.join(folder,f),'wb').write(adb('exec-out','run-as',pkg,'cat','databases/'+f))
        con=sqlite3.connect(os.path.join(folder,db))
        val=lambda q:con.execute(q).fetchone()[0]
        assert val("PRAGMA integrity_check")=="ok"
        assert val("select count(*) from exercises")==125
        assert val("select count(*) from workout_sessions where completedSkillIds=''")==0
        assert val("select totalXp from account_progress")==val("select coalesce(sum(amount),0) from xp_events")
        print("xp",val("select totalXp from account_progress"),"xp events",con.execute("select eventKey,amount from xp_events").fetchall(),flush=True)
        print("sessions",con.execute("select completedSkillIds,completedFully from workout_sessions").fetchall(),flush=True)
        return tuple(val(q) for q in ["select count(*) from workout_sessions where completedFully=0","select count(*) from workout_sessions where completedFully=1","select totalXp from account_progress","select count(*) from xp_events","select count(*) from achievement_unlocks","select count(*) from reviews"])
def noPose():
    find("Stats")
    find("Month")
    find("Year")
    find("All")
    find("Week")
    shot("stats")
    path='/sdcard/Movies/NoPose062.mp4'
    shell('mkdir -p /sdcard/Movies')
    proc=sp.Popen(['adb','shell','screenrecord','--size','540x1080','--time-limit','5',path])
    time.sleep(.8)
    for i in range(4):
        shell("input swipe 530 1540 530 680 400" if i%2==0 else "input swipe 530 690 530 1540 400")
    assert proc.wait(timeout=15)==0
    shell('am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file://'+path)
    find('AI Form')
    find('Recorded')
    find('Choose video')
    time.sleep(2)
    shot("picker")
    doc=tree()
    print("Picker",labels(doc),flush=True)
    label=next((x for x in labels(doc) if 'NoPose062' in x or x.startswith('Video taken on ')),None)
    if label:
        find(label)
        time.sleep(2)
        shot('after-picker')
    else:
        raise AssertionError("Fixture not shown in picker")
    time.sleep(6)
    find("The selected video did not contain enough usable pose information.",'expect',True,6)
    shot('no-pose')
    print("PASS screen without a person rejected")
if sys.argv[1]=="media":
    time.sleep(5)
    find('Get started')
    find('AI Form')
    find('Allow camera')
    dialog=tree()
    deny=next((x for x in labels(dialog) if 'allow' in x.lower() and 'don' in x.lower()),None)
    assert deny,labels(dialog)
    find(deny)
    find('Allow camera','expect')
    shot('permission-denied')
    print('PASS camera permission denied')
    noPose()
    assert history()==(0,0,0,0,0,0)
    assert pkg not in adb('logcat','-d','-b','crash').decode()
    print('PASS negative clip no progress and no XP')
    sys.exit(0)
time.sleep(5)
find("Get started")
workout()
find('Complete set')
find('Skip rest')
find('Complete set')
find('Finish workout',scroll=True)
find('Workout saved','expect')
shot("initial-full")
find("Close")
before=history()
print("Before upgrade",before,flush=True)
assert before==(0,1,45,2,1,0),before
sp.run(['adb','install','-r','candidate/app-debug.apk'],check=True,timeout=60)
restart()
find("Start workout","expect")
assert history()==before
print('PASS 0.6.1 upgrade retained full workout, XP and badge',flush=True)
restart()
workout()
find('Save partial workout',scroll=True)
find('Complete a set to save this workout.','expect',True)
shot('zero-sets')
top()
find('Complete set')
find('Pause')
def pausedTime():
    doc=find('Resume','expect')
    raw=next(x for x in labels(doc) if re.fullmatch(r'\d+:\d\d',x))
    m,s=map(int,raw.split(':'))
    return m*60+s
left=pausedTime()
find('+30s')
shot('extended')
assert pausedTime()==left+30
find('Complete set')
assert pausedTime()==left+30
find('Home')
find('Stay')
assert pausedTime()==left+30
find('Home')
find('Leave')
find('Resume workout')
assert pausedTime()==left+30
print('PASS disabled empty save and set during rest, +30 paused, leave and resume',flush=True)
find('Save partial workout',scroll=True)
find('Workout saved','expect')
shot("one-set")
find('Close')
find('Home')
shot("partial")
partial=history()
assert partial==(1,1,45,2,1,0),partial
print('PASS one-set training saved with no bonus',flush=True)
restart()
workout()
find('Complete set')
find('Skip rest')
find('Complete set')
find('Finish workout',scroll=True)
find('Workout saved','expect')
shot("second-full")
find("Close")
find('Home')
after=history()
assert after==(1,2,65,3,1,0),after
print('PASS second full workout exactly 20 XP without duplicate badge',flush=True)
restart()
find('Start workout','expect')
assert history()==after
print('PASS process restart',flush=True)
assert pkg not in adb('logcat','-d','-b','crash').decode()
