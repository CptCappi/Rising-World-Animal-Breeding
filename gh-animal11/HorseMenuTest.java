package animalbreeding;
import net.risingworld.api.definitions.Npcs;
class HorseMenuTest {
    public static void main(String[] args) throws Exception {
        for(String name:new String[]{"horse","stallion"}){
            assert HorseMenu.ridingAnimal(Npcs.Type.Mount,name);
            assert !HorseMenu.ridingAnimal(Npcs.Type.Animal,name);
        }
        for(String name:new String[]{"foal","goat","cow","pig",null})
            assert !HorseMenu.ridingAnimal(Npcs.Type.Mount,name);
        var cls=Class.forName("animalbreeding.AnimalBreeding",false,HorseMenuTest.class.getClassLoader());
        var p=net.risingworld.api.objects.Player.class;
        var n=net.risingworld.api.objects.Npc.class;
        cls.getDeclaredMethod("isOwner",p,n);
        cls.getDeclaredMethod("hasPermission",String.class,String.class);
        cls.getDeclaredMethod("showAnimalMenu",p,n);
        System.out.println("Horse and stallion routing, non-mount exclusions and menu API checks passed");
    }
}
