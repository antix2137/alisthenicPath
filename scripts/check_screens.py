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
import os, json, statistics, math
pkg='com.example.calisthenicsprogress'
def coords(label):
    for _ in range(4):
        try:
            adb('shell','uiautomator','dump','/sdcard/window.xml')
            root=ET.fromstring(adb('exec-out','cat','/sdcard/window.xml'))
            for el in root.iter('node'):
                if label in (el.get('text','').strip(),el.get('content-desc','').strip()):
                    a,b,c,d=map(int,re.findall(r'\d+',el.get('bounds')))
                    return str((a+c)//2)+' '+str((b+d)//2)
        except (ET.ParseError,sp.CalledProcessError):pass
    raise AssertionError('No control '+label)
def capture(prefix,commands):
    time.sleep(.8)
    adb('shell','dumpsys','gfxinfo',pkg,'reset')
    adb('shell',commands)
    time.sleep(1.0)
    txt=adb('shell','dumpsys','gfxinfo',pkg,'framestats').decode()
    open('snapshots/'+prefix+'.txt','w').write(txt)
    frames=[]
    header=None
    for line in txt.splitlines():
        if line.startswith("Flags,") and "IntendedVsync" in line:
            header=line.strip(',').split(',')
        elif header and re.match(r'^0,\d+,',line):
            cols=dict(zip(header,map(int,line.strip(',').split(','))))
            if cols.get('FrameCompleted',0) <= cols['IntendedVsync'] or cols['FrameCompleted']>=2**62:continue
            frames.append({k: (cols[b]-cols[a])/1e6 for k,a,b in [
                ('endToEnd','IntendedVsync','FrameCompleted'),
                ('ui','HandleInputStart','SyncQueued'),
                ('draw','DrawStart','SyncQueued')]})
    if not frames: return dict(frames=0),[]
    def describe(k):
        nums=sorted(f[k] for f in frames)
        return [round(statistics.median(nums),2),round(nums[math.ceil(.9*len(nums))-1],2)]
    out=dict(frames=len(frames),median_p90_ms={k:describe(k) for k in frames[0]})
    print(prefix,out,flush=True)
    return out,frames

def test(version):
    tap('Skills')
    time.sleep(2)
    tap('Wall Push-up',False)
    shot(version+'-start')
    plus,minus,reset=[coords(label) for label in ('Zoom in','Zoom out','Reset view')]
    pan='input swipe 530 1410 530 625 1100; sleep 0.4; input swipe 530 675 530 1410 1100; sleep 0.4'
    zoom='; sleep 0.5; '.join(['input tap '+xy for xy in [plus,plus,minus,minus,reset]])
    adb('shell',pan+'; input tap '+reset+'; '+zoom)
    report={}
    for i in [1,2]:
        tag=version+'-pan-'+str(i)
        report[tag]=capture(tag,pan+'; '+pan)
        adb('shell','input tap '+reset)
        tag=version+'-zoom-'+str(i)
        report[tag]=capture(tag,zoom+'; sleep 0.4; '+zoom)
    open('snapshots/'+version+'.json','w').write(json.dumps(report))
    adb('shell','input swipe 530 1410 530 625 900')
    shot(version+'-pan')
    adb('shell','input tap '+reset+'; sleep 0.6; input tap '+plus)
    shot(version+'-zoom')
    tap('Wall Push-up')
    tap('Verify with AI',False)
    shot(version+'-detail')
    tap('Close')
    tap('Reset view')
    tap('Minimap')
    shot(version+'-mini')
    tap('Minimap')
    for branch in ['Pull','Core','Legs','Push']:
        tap(branch)
        shot(version+'-'+branch)
    tap('Wall Push-up',False)
    print('PASS map interactions '+version,flush=True)
time.sleep(6)
tap('Get started')
test('060')
adb('shell','am','force-stop',pkg)
sp.run(['adb','install','-r','candidate/app-debug.apk'],check=True,timeout=60)
adb('shell','am','start','-W','-n',pkg+'/.MainActivity')
time.sleep(4)
test('061')
