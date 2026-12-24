"""Exercise the packaged helper against disposable API doubles, never the live world."""
from pathlib import Path
import os, subprocess, sys, tempfile
jdk=Path(sys.argv[1]).resolve()/'bin'
api=Path(sys.argv[2]).resolve()
jar=Path(__file__).resolve().parent/'AnimalBreeding-gh8.jar'
files={
'definitions/Npcs': 'public class Npcs {public static class NpcDefinition {public String name="cow";}}',
'definitions/Items':"""public class Items {
 public static class ItemDefinition {public float maxvalue=100; public short id, stacksize; public String name;}
}""",
'definitions/Definitions':"""public class Definitions {
 public static boolean missing, insufficientCapacity;
 public static Items.ItemDefinition getItemDefinition(String name){
  if(missing || !name.equals("lettuceleaves") && !name.equals("pumpkinslice"))return null;
  var item=new Items.ItemDefinition();
  item.name=name;
  item.id=(short)(name.equals("lettuceleaves")?607:615);
  item.stacksize=(short)(insufficientCapacity?1:name.equals("lettuceleaves")?32:8);
  return item;
 }
}""",
'objects/Inventory':"""public class Inventory {
 public enum SlotType {Quickslot,Inventory}
 public Item source,out;public boolean fail;
 public int getEquippedItemSlot(){return 0;}
 public SlotType getEquippedItemSlotType(){return SlotType.Quickslot;}
 public int getSlotCount(SlotType t){return 1;}
 public Item getItem(int s,SlotType t){return t==SlotType.Quickslot?source:out;}
 public Item addItemToSlot(short id,int v,int count,int s,SlotType t){
  assert out==null;out=new Item();out.name=id==607?"lettuceleaves":"pumpkinslice";out.stack=count;return out;
 }
 public boolean removeItem(int s,SlotType t){
  if(t==SlotType.Inventory)out=null;else if(fail)return false;else source=null;return true;
 }
 public void syncWithClient(){}
}""",
'objects/Player':"""public class Player {
 public Item b=new Item(); public boolean isConnected(){return true;}
 public boolean isDead(){return false;} public Item getEquippedItem(){return b;}
 public Inventory inv=new Inventory(); public Inventory getInventory(){return inv;}
 public void sendTextMessage(String s){}
 public net.risingworld.api.utils.Vector3f getPosition(){return new net.risingworld.api.utils.Vector3f();}
}""",
'objects/Item':"""public class Item {
 public String name="bucketwood"; public int stack=1; short status; float value;
 public String getName(){return name;} public boolean isValid(){return stack>0;}
 public int getStack(){return stack;} public void setStack(int s){stack=s;}
 public void destroy(){stack=0;} public short getStatus(){return status;}
 public void setStatus(short s){status=s;} public float getValue(){return value;}
 public void setValue(float v){value=v;}
 public net.risingworld.api.definitions.Items.ItemDefinition getDefinition(){var d=new net.risingworld.api.definitions.Items.ItemDefinition();d.name=name;return d;}
}""",
'objects/Npc':"""public class Npc {
 public net.risingworld.api.definitions.Npcs.NpcDefinition def=new net.risingworld.api.definitions.Npcs.NpcDefinition();
 public net.risingworld.api.definitions.Npcs.NpcDefinition getDefinition(){return def;}
 public java.util.Map<String,java.io.Serializable> data=new java.util.HashMap<>();
 public java.io.Serializable getPersistentAttribute(String k){return data.get(k);}
 public void setPersistentAttribute(String k,java.io.Serializable v){data.put(k,v);}
 public boolean hasPersistentAttribute(String k){return data.containsKey(k);}
 public int getHunger(){return 50;} public void setHunger(int h){}
 public boolean pregnant; public boolean isPregnant(){return pregnant;}
 public net.risingworld.api.utils.Vector3f getPosition(){return new net.risingworld.api.utils.Vector3f();}
}"""}
with tempfile.TemporaryDirectory() as tmp:
    d=Path(tmp)
    for name,source in files.items():
        folder,cls=name.split('/')
        (d/(cls+'.java')).write_text('package net.risingworld.api.'+folder+'; '+source)
    (d/'Test.java').write_text("""package animalbreeding;
import net.risingworld.api.objects.*;
import net.risingworld.api.definitions.Definitions;
public class Test {
 public static void main(String[] args)throws Exception{
  Class.forName("animalbreeding.AnimalBreeding",false,Test.class.getClassLoader()).getDeclaredMethods();
  assert Herd.label("Ramshorn").equals("Ram (Shorn)");
  assert Herd.species("sheepshorn").equals("sheep");
  assert Herd.food("lettuceleaves").equals("wheat");
  Player p=new Player();Npc n=new Npc();Item i=new Item();i.stack=2;
  assert Herd.food("grass").equals("wheat");
  assert Herd.food("wheat").equals("wheat");
  assert !Herd.food("lettuce").equals("wheat");
  assert Herd.cutLabel("lettuceleaves")==null;
  for(String name:new String[]{"lettuce","pumpkin"}){
   Inventory v=p.inv;v.source=new Item();v.source.name=name;
   var q=Inventory.SlotType.Quickslot;
   Definitions.missing=true;Herd.cut(p,name,0,q);assert v.source!=null && v.out==null;
   Definitions.missing=false;
   Definitions.insufficientCapacity=true;Herd.cut(p,name,0,q);assert v.source!=null && v.out==null;
   Definitions.insufficientCapacity=false;
   v.out=new Item();Herd.cut(p,name,0,q);assert v.source!=null && v.out.name.equals("bucketwood");
   v.out=null;v.fail=true;Herd.cut(p,name,0,q);assert v.source!=null && v.out==null;
   v.fail=false;Herd.cut(p,name,1,q);assert v.source!=null && v.out==null;
   Herd.cut(p,name,0,q);assert v.source==null;
   assert v.out.stack==(name.equals("lettuce")?4:6);
   assert v.out.name.equals(name.equals("lettuce")?"lettuceleaves":"pumpkinslice");
   v.out=null;Herd.cut(p,name,0,q);assert v.out==null;
  }
  Herd.feed(p,n,i);assert i.stack==0 && Herd.count(n)==2;
  i.stack=10;n.pregnant=true;Herd.feed(p,n,i);assert i.stack==10;
  n.pregnant=false;Herd.feed(p,n,i);Herd.feed(p,n,i);assert i.stack==7 && Herd.count(n)==5;
  Herd.inspect(p,n,true);assert p.b.getValue()==0;
  n.data.put(Herd.STAMP,42L);n.data.put("haven.unconfirmed",42L);
  Herd.inspect(p,n,true);assert p.b.getValue()==0;
  n.data.clear();n.data.put(Herd.STAMP,42L);p.b.name="wrong";
  Herd.inspect(p,n,true);assert !n.data.containsKey(Herd.CLAIM);
  p.b=new Item();Herd.inspect(p,n,true);assert p.b.getStatus()==50 && p.b.getValue()==25;
  p.b=new Item();Herd.inspect(p,n,true);assert p.b.getValue()==0;
  n.data.put(Herd.STAMP,43L);n.def.name="bull";Herd.inspect(p,n,true);assert p.b.getValue()==0;
  n.def.name="cow";Herd.inspect(p,n,true);assert p.b.getValue()==25;
  System.out.println("Herd tests passed");
 }
}""")
    cp=os.pathsep.join(map(str,[d,jar,api]))
    subprocess.run([jdk/'javac','--release','21','-d',d,'-cp',cp,*d.glob('*.java')],check=True)
    subprocess.run([jdk/'java','-Xverify:all','-ea','-cp',cp,'animalbreeding.Test'],check=True)

code=subprocess.check_output([jdk/'javap','-p','-c','-cp',jar,'animalbreeding.AnimalBreeding'],text=True,errors='replace')
def body(name):
    return next(part for part in code.split('\n  private ') if ' '+name+'(' in part.splitlines()[0])
assert 'float 40.0f' in body('qualifyingMates') and 'float 6.0f' not in body('qualifyingMates')
assert 'float 6.0f' in body('startMating')
assert 'No qualifying animals within 40 meters' in code
assert 'No qualifying animals within 6 meters' not in code
print('Mate range, menu and delay checks passed')
with tempfile.TemporaryDirectory() as tmp:
    cp=os.pathsep.join(map(str,[tmp,jar,api]))
    subprocess.run([jdk/'javac','--release','21','-d',tmp,'-cp',cp,jar.parent/'DairyTest.java'],check=True)
    subprocess.run([jdk/'java','-Xverify:all','-ea','-cp',cp,'animalbreeding.DairyTest',Path(tmp)/'world'],check=True)
