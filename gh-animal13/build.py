from pathlib import Path
import argparse, hashlib, os, subprocess, sys, tempfile, zipfile

if not __debug__:
    raise SystemExit('Run without -O so verification checks are enabled.')
parser = argparse.ArgumentParser(description='Build AnimalBreeding gh13 from the published gh12 JAR.')
root = Path(__file__).resolve().parents[1]
parser.add_argument('--jdk', type=Path, default=os.environ.get('JAVA_HOME'))
parser.add_argument('--api', type=Path, default=root/'PluginAPI.jar')
parser.add_argument('--base', type=Path, default=root/'gh-animal12/AnimalBreeding.jar')
opts = parser.parse_args()
if not opts.jdk:
    parser.error('Supply --jdk or set JAVA_HOME to JDK 27.')
jdk = opts.jdk.resolve() / 'bin'
api = opts.api.resolve(strict=True)
base = opts.base.resolve(strict=True)
os.chdir(Path(__file__).resolve().parent)
def sha(p):
    return hashlib.sha256(p.read_bytes()).hexdigest()
assert sha(api) == 'e99031c494b12bba80fc3f29dbaa5ed570e663c44afb5e4c07451314bdea9131'
assert sha(base) == '56382357c962085dbec6d2ce826ba41200ed953ef82dd5b618e787f4f47b7d07'
with tempfile.TemporaryDirectory(dir='.') as temp:
    folder = Path(temp)
    def cp(jar):
        return os.pathsep.join(map(str,[api,jar,folder]))
    def run(command,*args):
        subprocess.run([jdk/(command+('.exe' if os.name=='nt' else '')),*args],check=True)
    jar = folder/'candidate.jar'
    run('javac','--release','21','-encoding','UTF-8','-cp',cp(base),'-d',temp,
        'NameplateRefresh.java','RefreshTest.java','../gh-animal12/MountNamesTest.java',
        '../gh-animal11/HorseMenuTest.java','../src/CarryTest.java')
    run('java','-cp',cp(base),'NameplatePatch.java',base,jar,folder)
    for name in ('RefreshTest','MountNamesTest','HorseMenuTest','CarryTest'):
        run('java','-ea','-Xverify:all','-cp',cp(jar),'animalbreeding.'+name)
    with zipfile.ZipFile(base) as src,zipfile.ZipFile(jar) as dst:
        assert dst.testzip() is None
        assert len(dst.namelist())==len(src.namelist())+1
        assert set(dst.namelist())-set(src.namelist())=={'animalbreeding/NameplateRefresh.class'}
        assert {n for n in src.namelist() if src.read(n)!=dst.read(n)}=={'animalbreeding/AnimalBreeding.class','resources/plugin.yml'}
        meta=dst.read('resources/plugin.yml').decode()
        assert all(field in meta for field in ['main: animalbreeding.AnimalBreeding','name: AnimalBreeding','gh13 -'])
    for target,extra in ((base, ['--baseline']), (jar, [])):
        subprocess.run([sys.executable, '-B', 'tests/run.py', target, '--api', api,
                        '--jdk', jdk.parent, *extra], check=True)
    result=Path('AnimalBreeding.jar')
    result.write_bytes(jar.read_bytes())
    print('gh13 SHA256',sha(result))
