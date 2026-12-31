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
    shell('screenrecord --size 540x1080 --time-limit 2 '+path)
    shell('am broadcast -a android.intent.action.MEDIA_SCANNER_SCAN_FILE -d file://'+path)
    find('AI Form')
    find('Recorded')
    find('Choose video')
    time.sleep(2)
    shot("picker")
    doc=tree()
    print("Picker",labels(doc),flush=True)
    label=next((x for x in labels(doc) if 'NoPose062' in x),None)
    if label:
        find(label)
    else:
        raise AssertionError("Fixture not shown in picker")
    time.sleep(6)
    find("The selected video did not contain enough usable pose information.",'expect',True,6)
    shot('no-pose')
    print("PASS screen without a person rejected")
time.sleep(5)
find("Get started")
workout()
find('Save partial workout',scroll=True)
shot("zero-sets")
find('Workout saved','expect')
find('Close')
find('Home')
print("BEFORE: empty session stored",history(),flush=True)
restart()
workout()
find('Complete set')
find('Pause')
find('Resume','expect')
find('+30s')
shot('extended')
print('BEFORE after +30s',labels(tree()),flush=True)
find('Save partial workout',scroll=True)
find('Close')
find('Home')
shot("partial")
print("BEFORE after partial",history(),flush=True)
restart()
noPose()
print("BEFORE after video",history(),flush=True)
