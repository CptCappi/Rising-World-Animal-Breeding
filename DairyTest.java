package animalbreeding;
import static animalbreeding.MilkStore.*;
import java.nio.file.*;
import java.util.*;
import net.risingworld.api.utils.MouseButton;

public class DairyTest {
    public static void main(String[] args)throws Exception{
        Class.forName("animalbreeding.Dairy",false,DairyTest.class.getClassLoader()).getDeclaredMethods();
        Path root=Path.of(args[0]);
        MilkStore store=new MilkStore(root);
        int cases=0;
        for(int held=-1;held<=5;held++){
            assert Dairy.matchesButton(MouseButton.Left,held)==(held>=1 && held<=4);
            assert Dairy.matchesButton(MouseButton.Right,held)==(held==0);
            assert !Dairy.matchesButton(MouseButton.Middle,held);
        }
        assert Dairy.canClick(4,false) && Dairy.canClick(1,true);
        assert Dairy.canClick(0,true) && !Dairy.canClick(0,false) && !Dairy.canClick(-1,true);
        assert MilkSurface.wave(0,0)!=MilkSurface.wave(.5,.1);
        assert MilkSurface.wave(1,0)>MilkSurface.wave(0,0);
        var ctor=net.risingworld.api.assets.MeshAsset.class.getDeclaredConstructor(int.class,int.class);
        ctor.setAccessible(true);
        var mesh=ctor.newInstance(1729,10152);
        MilkSurface.roundMesh(mesh);
        var vertices=mesh.getVertices();
        var idx=mesh.getIndices();
        assert vertices.size()==1729 && mesh.getNormals().size()==1729 && idx.size()==10152;
        for(int i=0;i<idx.size();i+=3){
            var a=vertices.get(idx.get(i));
            var b=vertices.get(idx.get(i+1));
            var c=vertices.get(idx.get(i+2));
            assert (b.z-a.z)*(c.x-a.x)-(b.x-a.x)*(c.z-a.z)>0;
        }
        assert capacity("woodenbarrel")==0;
        assert bucket("bucketwood",1,0,0,1)==0;
        for(int i=1;i<=4;i++)assert bucket("bucketwood",1,50,i*.25f,1)==i;
        assert bucket("bucketwood",1,0,.25f,1)==-1;
        assert bucket("bucketwood",1,1,1,1)==-1;
        assert bucket("bucketwood",1,50,.2f,1)==-1;
        assert bucket("bucketwood",2,50,1,1)==-1;
        assert bucket("bottle",1,50,1,1)==-1;
        assert bucket("bucketwood",1,50,Float.NaN,1)==-1;
        for(String type:List.of("tub","woodenbarrelopen","trough","cauldron")){
            int cap=capacity(type);
            var shape=MilkSurface.fit(type);
            float last=0;
            Vessel v=new Vessel(99,1,-4,3,1,type,0);
            for(int q=1;q<=cap;q++){
                float level=MilkSurface.height(shape,(float)q/cap);
                assert level>last && level<=shape.rim()+.00001f;
                last=level;
                v=store.move(v,1,n->{assert n==0;});
                assert v.units()==q;
                cases++;
            }
            store=new MilkStore(root);
            assert v.equals(store.records.get(99L));
            assert store.move(v,4,n->{throw new AssertionError();}).equals(v);
            try{store.move(v.with(0),1,n->{});throw new AssertionError();}catch(IllegalStateException expected){}
            v=store.move(v,0,n->{assert n==4;});
            v=store.move(v,3,n->{assert n==0;});
            v=store.move(v,4,n->{assert n==3;});
            assert v.units()==cap;
            while(v.units()>0)v=store.move(v,0,n->{assert n==4;});
            v=store.move(v,3,n->{assert n==0;});
            v=store.move(v,0,n->{assert n==3;});
            assert new MilkStore(root).records.isEmpty();
        }
        Vessel a=new Vessel(100,1,0,0,0,"tub",0);
        try{store.move(a,1,n->{throw new IllegalStateException("interrupted");});throw new AssertionError();}
        catch(IllegalStateException expected){}
        store=new MilkStore(root);
        assert store.frozen.contains(100L);
        try{store.move(a,1,n->{});throw new AssertionError();}catch(IllegalStateException expected){}
        System.out.println("Dairy tests passed: "+cases+" fill levels, four vessel types, spillover, withdrawal, reload and interrupted transfer.");
    }
}
