from pathlib import Path
from zipfile import ZipFile
import os,subprocess,sys,tempfile,hashlib
root=Path(__file__).resolve().parent
jdk=Path(sys.argv[1]).resolve()/'bin'
api=Path(sys.argv[2]).resolve(strict=True)
base=root/'upstream/AnimalBreeding.before.jar'
def run(tool,*args):
    subprocess.run([str(jdk/tool),*args],cwd=work,check=True)
with tempfile.TemporaryDirectory() as tmp:
    tmp=Path(tmp)
    work=tmp/'birth-0945'
    work.mkdir()
    run('javac','--release','21','-cp',os.pathsep.join(map(str,[api,base])),'-d','.',root/'src/HavenBirth.java')
    run('java',root/'src/BirthFix.java',base,'AnimalBreeding.jar')
    work=tmp/'perf'
    work.mkdir()
    run('javac','--release','21','-cp',os.pathsep.join(map(str,[api,base])),'-d','.',root/'src/HavenScan.java',root/'src/Herd.java',root/'src/MilkStore.java',root/'src/MilkSurface.java',root/'src/Dairy.java',root/'src/HorseMenu.java')
    run('java','-cp',os.pathsep.join(map(str,[api,base,work])),root/'src/Patch.java')
    out=root/'AnimalBreeding-gh8.jar'
    out.write_bytes((work/'AnimalBreeding.jar').read_bytes())


    run('javac','--release','21','-cp',api,'-d','gh9',root/'src/HitLink.java')
    run('java','-cp',os.pathsep.join(map(str,[api,out])),root/'src/HitPatch.java')
    (root/'AnimalBreeding-gh9.jar').write_bytes((work/'AnimalBreeding-gh9.jar').read_bytes())
    print(hashlib.sha256((root/'AnimalBreeding-gh9.jar').read_bytes()).hexdigest())

    run('javac','--release','21','-cp',api,'-d','gh10',root/'src/CarryGuard.java',root/'src/CarryTest.java')
    run('java','-cp',os.pathsep.join(map(str,[api,work/'AnimalBreeding-gh9.jar',work/'gh10'])),root/'src/CarryPatch.java')
    run('java','-ea','-Xverify:all','-cp',os.pathsep.join(map(str,[api,work/'AnimalBreeding-gh10.jar',work/'gh10'])),'animalbreeding.CarryTest')
    (root/'AnimalBreeding-gh10.jar').write_bytes((work/'AnimalBreeding-gh10.jar').read_bytes())
    print(hashlib.sha256((root/'AnimalBreeding-gh10.jar').read_bytes()).hexdigest())
