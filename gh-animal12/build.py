from pathlib import Path
import hashlib,os,tempfile,subprocess,zipfile
os.chdir(Path(__file__).resolve().parent)
jdk=Path(os.environ.get("JAVA_HOME",r"C:\Program Files\Java\jdk-27.0.1.1"))/"bin"
api="../PluginAPI.jar"
base=Path("../gh-animal11/AnimalBreeding.jar")
assert base.is_file() # gh11 archive timestamps vary, reference SHA256 "9822a24b08f57b9dd80cfd702d26c55e2eb6713035499e8ca0e21a1ce04836eb"
with tempfile.TemporaryDirectory(dir=".") as t:
    jar=Path(t)/"AnimalBreeding.jar"
    def cp(a):return os.pathsep.join(map(str,[api,a,t]))
    subprocess.run([jdk/"javac.exe","--release","21","-encoding","UTF-8","-cp",cp(base),"-d",t,"MountNames.java","MountNamesTest.java","../gh-animal11/HorseMenuTest.java","../src/CarryTest.java"],check=True)
    subprocess.run([jdk/"java.exe","-cp",cp(base),"MountPatch.java",base,jar,t],check=True)
    for name in ["MountNamesTest","HorseMenuTest","CarryTest"]:
        subprocess.run([jdk/"java.exe","-ea","-Xverify:all","-cp",cp(jar),"animalbreeding."+name],check=True)
    with zipfile.ZipFile(base) as src,zipfile.ZipFile(jar) as dst:
        assert dst.testzip()==None
        assert set(dst.namelist())-set(src.namelist())=={"animalbreeding/MountNames.class"}
        assert {n for n in src.namelist() if src.read(n)!=dst.read(n)}=={"animalbreeding/AnimalBreeding.class","resources/plugin.yml"}
    Path("AnimalBreeding.jar").write_bytes(jar.read_bytes())
    print(hashlib.sha256(jar.read_bytes()).hexdigest())
