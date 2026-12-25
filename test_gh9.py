from pathlib import Path
import tempfile,subprocess,zipfile,sys
jdk=Path(sys.argv[1]).resolve()/'bin'
with zipfile.ZipFile('AnimalBreeding-gh8.jar') as a,zipfile.ZipFile('AnimalBreeding-gh9.jar') as b:
 assert set(b.namelist())==set(a.namelist())|{'animalbreeding/HitLink.class'}
 assert [n for n in a.namelist() if a.read(n)!=b.read(n)]==['animalbreeding/AnimalProtectionFeature.class']
with tempfile.TemporaryDirectory() as t:
 d=Path(t)
 for pkg,name,body in [('objects','Player',''),('objects','Npc','public long getGlobalID(){return 4073165;}'),('events.player','PlayerHitNpcEvent','public boolean cancel;public boolean isCancelled(){return cancel;} public short getDamage(){return 10;} public Player p=new Player();public Player getPlayer(){return p;} public Npc getNpc(){return new Npc();}'),('events.npc','NpcDamageEvent','public enum Cause{HitByPlayer,ShotByPlayer} public Cause c=Cause.HitByPlayer; public Cause getCause(){return c;} public Npc n=new Npc(); public Npc getNpc(){return n;}')]:
  (d/(name+'.java')).write_text('package net.risingworld.api.'+pkg+';import net.risingworld.api.objects.*;public class '+name+'{'+body+'}')
 (d/'Test.java').write_text("""import animalbreeding.HitLink;
import net.risingworld.api.events.player.*;
import net.risingworld.api.events.npc.*;
import net.risingworld.api.objects.*;
class Test{public static void main(String[] args)throws Exception{
 var e=new PlayerHitNpcEvent();var d=new NpcDamageEvent();var prior=new Player();
 HitLink.begin(e);assert HitLink.resolve(prior,d)==e.p;assert HitLink.resolve(null,d)==null;
 HitLink.begin(e);e.cancel=true;assert HitLink.resolve(null,d)==null;e.cancel=false;
 HitLink.begin(e);d.c=NpcDamageEvent.Cause.ShotByPlayer;assert HitLink.resolve(prior,d)==prior;d.c=NpcDamageEvent.Cause.HitByPlayer;
 HitLink.begin(e);d.n=new Npc(){public long getGlobalID(){return 5;}};assert HitLink.resolve(null,d)==null;d.n=new Npc();
 HitLink.begin(e);Thread.sleep(300);assert HitLink.resolve(null,d)==null;
 System.out.println("6 checks and jar comparison passed");}}""")
 subprocess.run([jdk/'javac.exe','-cp','AnimalBreeding-gh9.jar','-d',d,*d.glob('*.java')],check=True)
 subprocess.run([jdk/'java.exe','-ea','-cp',str(d)+';AnimalBreeding-gh9.jar','Test'],check=True)
