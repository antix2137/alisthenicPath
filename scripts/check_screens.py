import sys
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
def assert_clean():
    assert pkg not in adb('logcat','-d','-b','crash').decode()
    assert history()==(0,0,0,0,0,0)
def routes():
    find('Skills')
    find('Search skills')
    find('Skills  ·  125','expect')
    find('Available')
    shot('available')
    find('Locked')
    shot('locked')
    find('Mastered')
    find('Skills  ·  0','expect')
    find('Close')
    find('Incline Push-up')
    detail=find('Practice only','expect')
    assert all(x not in labels(detail) for x in ('Reconfirm','Verify with AI','I can do this','Log result'))
    shot('locked-detail')
    find('Set as goal')
    restart()
    find('Skills')
    find('Incline Push-up')
    find('Clear goal')
    find('Show list')
    find('Wall Push-up')
    find('Verify with AI','expect')
    find('Close')
    find('Show map')
    for section,total in [('Pull',33),('Core',30),('Legs',29),('Push',33)]:
        find(section)
        find('0 / %d mastered'%total,'expect')
        shot('map-'+section)
    find('Minimap')
    shell('input tap 869 681')
    find('Reset view')
    find('Zoom in')
    find('Zoom out')
    find('Reset view')
    find('Wall Push-up','expect')
    print("PASS search, filters, locked skill, goal persisted, list, map, all paths and zoom")
    shell('settings put system accelerometer_rotation 0; settings put system user_rotation 1')
    time.sleep(3)
    shot("landscape")
    shell('settings put system user_rotation 0')
    time.sleep(3)
    find('Wall Push-up','expect')
    assert_clean()
    print('PASS rotation and no unwanted progress')
def planner():
    workout()
    find('Favorite',scroll=True)
    find('Saved','expect')
    find('Replace')
    shot('options')
    find('Cancel')
    find('Stop',scroll=True)
    find('Keep training')
    find('Stop',scroll=True)
    find('Discard')
    restart()
    find('Start workout')
    find('My plans',scroll=True)
    find('Start plan',scroll=True)
    find('Complete set','expect')
    find('Stop',scroll=True)
    find('Discard')
    find('Calendar',scroll=True)
    find('Next month',scroll=True)
    find('Previous month')
    find('Rest',scroll=True)
    shot('recovery')
    find('Home')
    find('Recovery day · streak protected','expect',True)
    find('Profile')
    find('Changelog',scroll=True)
    shot('notes')
    find('Training preferences',scroll=True)
    find('30',scroll=True)
    find('App appearance',scroll=True)
    find('List',scroll=True)
    restart()
    find('Skills')
    find('Show map','expect')
    find('Home')
    find('Start workout')
    find('30 min','expect')
    print('PASS favourite, swap dialog, cancel, discard, replay, calendar, settings and restart')
    assert_clean()
time.sleep(5)
find('Get started')
(routes if sys.argv[1]=='routes' else planner)()

sys.exit(0)
