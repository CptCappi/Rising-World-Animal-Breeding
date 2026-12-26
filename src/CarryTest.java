package animalbreeding;
class CarryTest {
 public static void main(String[] args)throws Exception{
  Class.forName("animalbreeding.ChickenCarryFeature",false,CarryTest.class.getClassLoader()).getDeclaredMethods();
  assert CarryGuard.permitted("owner","owner",false,null);
  assert CarryGuard.permitted("owner","other",true,"ozlc-friend");
  assert CarryGuard.permitted("","other",false,null);
  assert !CarryGuard.permitted("owner","other",false,"ozlc-friend");
  assert !CarryGuard.permitted(null,"other",true,"ozlc-friend");
  for(String role:new String[]{null,"ozlc-guest","ozlc-resident","haven-raid"})
    assert !CarryGuard.permitted("owner","other",true,role);
  System.out.println("Carry checks passed");
 }
}
