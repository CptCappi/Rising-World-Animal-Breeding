"""Offline test of a real AnimalBreeding JAR. Synthetic API classes never enter the plugin."""
from pathlib import Path
from tempfile import TemporaryDirectory
import argparse
import os
import shutil
import subprocess
import zipfile

here = Path(__file__).resolve().parent
args = argparse.ArgumentParser(description=__doc__)
args.add_argument('jar', type=Path)
args.add_argument('--api', type=Path, default=here.parents[1]/'PluginAPI.jar')
args.add_argument('--jdk', type=Path, default=Path(os.environ.get('JAVA_HOME',r'C:\Program Files\Java\jdk-27.0.1.1')))
args.add_argument('--baseline', action='store_true', help='Measure the original gh12 sync method.')
args.add_argument('--method', default='syncAllNameplates', help='No-argument scheduled sync entry point')
opts = args.parse_args()
def jdk(tool):
    binary = opts.jdk / 'bin' / (tool+'.exe' if os.name=='nt' else tool)
    return str(binary) if binary.is_file() else shutil.which(tool) or tool

jar = opts.jar.resolve(strict=True)
api = opts.api.resolve(strict=True)
with zipfile.ZipFile(jar) as z:
    if 'animalbreeding/AnimalBreeding.class' not in z.namelist():
        raise SystemExit("Expected the AnimalBreeding plugin JAR.")
with TemporaryDirectory(dir=here) as tmp:
    sources = sorted(str(f) for f in here.glob('*.java'))
    cp = os.pathsep.join(map(str,[jar,api]))
    subprocess.run([jdk('javac'),'-proc:none','--release','21','-encoding','UTF-8',
                    '-classpath',cp,'-d',tmp,*sources],check=True)
    subprocess.run([jdk('java'),'-Xverify:all','-ea','-classpath',tmp+os.pathsep+cp,
                    'NameplatesTest',opts.method,str(opts.baseline).lower()],check=True)
