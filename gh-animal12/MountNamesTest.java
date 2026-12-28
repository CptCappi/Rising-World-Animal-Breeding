package animalbreeding;
class MountNamesTest {
 public static void main(String[] args)throws Exception{
    Class.forName("animalbreeding.AnimalBreeding",false,MountNamesTest.class.getClassLoader()).getDeclaredMethods();
    for(String tag:new String[]{"17::Stable Horse","23::Captain","17::","other::name"}){
        assert MountNames.protectedName(true,tag);
        assert !MountNames.protectedName(false,tag);
        assert tag.equals(MountNames.cosmetic(false,tag));
    }
    assert "Stable Horse".equals(MountNames.cosmetic(true,"17::Stable Horse"));
    assert "Rosie".equals(MountNames.cosmetic(true,"Rosie"));
    assert !MountNames.protectedName(true,"Rosie");
    assert !MountNames.protectedName(true,null);
    assert !MountNames.protectedName(true,"");
    System.out.println("Mount names and release checks passed");
 }
}
