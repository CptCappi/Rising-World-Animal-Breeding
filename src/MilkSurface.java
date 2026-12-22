package animalbreeding;

import java.util.*;
import net.risingworld.api.*;
import net.risingworld.api.assets.*;
import net.risingworld.api.objects.Player;
import net.risingworld.api.objects.world.ObjectElement;
import net.risingworld.api.utils.Vector3f;
import net.risingworld.api.worldelements.Model;

/** Cosmetic only. Never write water level, object info or paint. */
final class MilkSurface {
    record Fit(float halfX,float halfZ,float bottom,float rim,float offsetZ) {}
    static Fit fit(String type){
        // Inset from the outer bounds of the 0.9.4.5 models. Check actual inner rims in game.
        return switch(type){
            case "tub" -> new Fit(.82f,.805f,.12f,.83f,0);
            case "woodenbarrelopen" -> new Fit(.565f,.565f,.14f,1.87f,0);
            case "trough" -> new Fit(1.58f,.49f,1.17f,1.75f,0);
            case "cauldron" -> new Fit(.68f,.68f,.54f,1.32f,-.05f);
            default -> throw new IllegalArgumentException(type);
        };
    }
    static float height(Fit f,float fraction){return f.bottom()+(f.rim()-f.bottom())*fraction;}
    private MeshAsset disc,rectangle;
    private MaterialAsset white;
    private final Map<Long,Map<Player,Model>> shown=new HashMap<>();
    // A shallow, irregular ripple field with a raised meniscus near the vessel wall.
    static float wave(double x,double z){
        double r=Math.sqrt(x*x+z*z);
        return (float)(.0018*Math.sin(16*x+3*Math.sin(5*z)+7*z)
            +.0012*Math.cos(19*z-8*x)+.0006*Math.sin(28*x+24*z)
            +.009*Math.pow(r,22));
    }
    static void roundMesh(MeshAsset m){
        int sides=72,rings=24;
        for(int k=0;k<=rings;k++){
            for(int i=0;i<(k==0?1:sides);i++){
                double a=2*Math.PI*i/sides;
                float x=(float)(k*Math.cos(a)/rings),z=(float)(k*Math.sin(a)/rings);
                float dx=(wave(x+.002,z)-wave(x-.002,z))/.004f;
                float dz=(wave(x,z+.002)-wave(x,z-.002))/.004f;
                m.addVertex(x,wave(x,z),z);
                m.addNormal(new Vector3f(-dx,1,-dz).normalizeLocal());
                m.addUV((x+1)/2,(z+1)/2);
                if(k==0)continue;
                int start=1+(k-1)*sides,u=start+i,v=start+(i+1)%sides;
                if(k==1)m.addIndices(0,v,u);
                else m.addIndices(u-sides,v,u,u-sides,v-sides,v);
            }
        }
    }
    private static MeshAsset mesh(boolean square){
        if(!square){
            var liquid=MeshAsset.create("gh6_ripple",1729,10152);
            roundMesh(liquid);
            liquid.uploadMeshData(false);
            return liquid;
        }
        int sides=square?4:48;
        var m=MeshAsset.create(square?"gh6_milk_trough":"gh6_milk_round",sides+1,3*sides);
        for(int i=0;i<=sides;i++){
            double a=2*Math.PI*(i-1)/sides+(square?Math.PI/4:0);
            float r=i==0?0:square?(float)Math.sqrt(2):1;
            float x=r*(float)Math.cos(a),z=r*(float)Math.sin(a);
            m.addVertex(x,0,z);
            m.addNormal(new Vector3f(0,1,0));
            m.addUV((x+1)/2,(z+1)/2);
            if(i>0)m.addIndices(0,i%sides+1,i);
        }
        m.uploadMeshData(false);
        return m;
    }
    private Model create(boolean square){
        if(white==null){
            white=MaterialAsset.create("gh6_fresh_milk");
            white.setMaterialType(MaterialAsset.MaterialType.Lit);
            white.setColor(1f,.985f,.94f,1f);
            white.setMetallic(0);white.setSmoothness(.81f);white.applyChanges();
        }
        if(square && rectangle==null)rectangle=mesh(true);
        if(!square && disc==null)disc=mesh(false);
        return new Model(square?rectangle:disc,white);
    }
    void clear(long id){
        var map=shown.remove(id);
        if(map!=null)map.forEach((p,m)->{if(p.isConnected())p.removeGameObject(m);});
    }
    void refresh(MilkStore.Vessel v,ObjectElement o,Player[] players){
        if(v.units()==0 || o==null || !o.isValid() || o.getCreationDate()!=v.created()
           || !v.type().equals(o.getDefinition().name) || o.getStatus()!=0){clear(v.id());return;}
        var pos=o.getWorldPosition();
        var map=shown.computeIfAbsent(v.id(),id->new HashMap<>());
        map.entrySet().removeIf(e->{
            Player p=e.getKey();
            if(!p.isConnected())return true;
            if(p.getPosition().distance(pos)<64 && !e.getValue().isDisposed())return false;
            p.removeGameObject(e.getValue());return true;
        });
        for(Player p:players){
            if(p==null || !p.isConnected() || map.containsKey(p) || p.getPosition().distance(pos)>60)continue;
            Fit f=fit(v.type());
            float fraction=(float)v.units()/MilkStore.capacity(v.type());
            var scale=o.getScale();var rot=o.getRotation();
            var offset=rot.mult(new Vector3f(0,height(f,fraction)*scale.y,f.offsetZ()*scale.z));
            float taper=switch(v.type()){
                case "tub" -> .88f+.12f*fraction;
                case "cauldron" -> .78f+.22f*fraction;
                default -> 1;
            };
            Model m=create(v.type().equals("trough"));
            m.setLocalScale(f.halfX()*scale.x*taper,1,f.halfZ()*scale.z*taper);
            m.setLocalRotation(rot);
            m.setLocalPosition(pos.x+offset.x,pos.y+offset.y,pos.z+offset.z);
            p.addGameObject(m);map.put(p,m);
        }
    }
    void close(){
        for(long id:new ArrayList<>(shown.keySet()))clear(id);
        if(rectangle!=null)rectangle.dispose();
        if(disc!=null)disc.dispose();
        if(white!=null)white.dispose();
    }
}
