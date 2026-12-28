from pathlib import Path
import os,subprocess,tempfile,hashlib,zipfile
os.chdir(Path(__file__).resolve().parent)
jdk=Path(os.environ.get("JAVA_HOME",r"C:\Program Files\Java\jdk-27.0.1.1"))/"bin"
api="../PluginAPI.jar"
base=Path("../AnimalBreeding-gh10.jar")
assert hashlib.sha256(base.read_bytes()).hexdigest()=="39d9c18d1e75c0cf2e7960a1e52525ceb7ee396bf5b9f3c3ee282fb466c42898"
with tempfile.TemporaryDirectory(dir=".") as tmp:
    tmp=Path(tmp)
    path="animalbreeding/HorseMenu.class"
    subprocess.run([jdk/"javac.exe","--release","21","-encoding","UTF-8","-cp",api,"-d",tmp,"HorseMenu.java","HorseMenuTest.java","../src/CarryTest.java","../src/CarryGuard.java"],check=True)
    jar=tmp/"AnimalBreeding.jar"
    with zipfile.ZipFile(base) as src,zipfile.ZipFile(jar,"w") as dst:
        for item in src.infolist():
            data=src.read(item)
            if item.filename==path:data=(tmp/path).read_bytes()
            if item.filename=="resources/plugin.yml":
                data=data.replace(b"gh8 - reliable crop cutting and horse breeding menu on N.",b"gh11 - horse and stallion breeding menu on N, F to ride.")
            dst.writestr(item,data)
    with zipfile.ZipFile(base) as src,zipfile.ZipFile(jar) as dst:
        assert src.namelist()==dst.namelist() and dst.testzip() is None
        assert {n for n in src.namelist() if src.read(n)!=dst.read(n)}=={path,"resources/plugin.yml"}
    for test in ["HorseMenuTest","CarryTest"]:
        subprocess.run([jdk/"java.exe","-ea","-Xverify:all","-cp",os.pathsep.join(map(str,[api,jar,tmp])),"animalbreeding."+test],check=True)
    Path("AnimalBreeding.jar").write_bytes(jar.read_bytes())
    print(hashlib.sha256(jar.read_bytes()).hexdigest())
