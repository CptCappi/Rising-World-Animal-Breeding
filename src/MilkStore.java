package animalbreeding;

import java.io.*;
import java.nio.file.*;
import java.util.*;

/** All quantities are exact quarter buckets. One journal per physical vessel. */
final class MilkStore {
    record Vessel(long id,long created,int x,int y,int z,String type,int units) {
        Vessel {
            if(id<=0 || capacity(type)==0 || units<0 || units>capacity(type))
                throw new IllegalArgumentException("Invalid milk vessel");
        }
        Vessel with(int q){return new Vessel(id,created,x,y,z,type,q);}
        String line(){return id+" "+created+" "+x+" "+y+" "+z+" "+type+" "+units;}
        static Vessel parse(String s){
            String[] f=s.trim().split(" ");
            if(f.length!=7)throw new IllegalArgumentException("Bad milk record");
            return new Vessel(Long.parseLong(f[0]),Long.parseLong(f[1]),Integer.parseInt(f[2]),
                Integer.parseInt(f[3]),Integer.parseInt(f[4]),f[5],Integer.parseInt(f[6]));
        }
    }
    static int capacity(String name){
        return switch(name){
            case "tub","trough" -> 40;
            case "woodenbarrelopen" -> 80;
            case "cauldron" -> 20;
            default -> 0;
        };
    }
    static int bucket(String name,int stack,int status,float value,float max){
        if(!"bucketwood".equals(name) || stack!=1 || !Float.isFinite(max) || max<=0)return -1;
        if(status==0 && value==0)return 0;
        if(status!=50 || !Float.isFinite(value))return -1;
        for(int i=1;i<=4;i++)if(value==max*i/4f)return i;
        return -1;
    }
    static String amount(int q){return q/4+new String[]{"",".25",".5",".75"}[q%4];}
    final Map<Long,Vessel> records=new HashMap<>();
    final Set<Long> frozen=new HashSet<>();
    private final Path dir;
    MilkStore(Path dir)throws IOException{
        this.dir=Files.createDirectories(dir);
        try(var files=Files.newDirectoryStream(dir)){
            for(Path f:files){
                String name=f.getFileName().toString();
                if(name.endsWith(".pending"))frozen.add(Long.valueOf(name.split("[.]")[0]));
                if(!name.endsWith(".milk"))continue;
                Vessel v=Vessel.parse(Files.readString(f));
                if(!name.equals(v.id()+".milk") || v.units()==0)throw new IOException("Bad vessel "+name);
                records.put(v.id(),v);
            }
        }
    }
    // Reserve before touching the game inventory. Never replay a partially completed transfer.
    synchronized Vessel move(Vessel current,int held,java.util.function.IntConsumer change)throws IOException{
        long id=current.id();
        if(held<0 || held>4 || frozen.contains(id) ||
           !current.equals(records.getOrDefault(id,current.with(0))))throw new IllegalStateException("Stale or locked vessel");
        int delta=held==0 ? -Math.min(4,current.units()) : Math.min(held,capacity(current.type())-current.units());
        if(delta==0)return current;
        Vessel next=current.with(current.units()+delta);
        Path pending=dir.resolve(id+".pending"),file=dir.resolve(id+".milk");
        frozen.add(id);
        Files.writeString(pending,current.line()+"\n"+next.line()+"\n",StandardOpenOption.CREATE_NEW,StandardOpenOption.SYNC);
        change.accept(held-delta);
        if(next.units()==0){
            Files.delete(file);
            records.remove(id);
        }else{
            Path tmp=Files.createTempFile(dir,"milk-",".tmp");
            Files.writeString(tmp,next.line(),StandardOpenOption.TRUNCATE_EXISTING,StandardOpenOption.SYNC);
            Files.move(tmp,file,StandardCopyOption.REPLACE_EXISTING,StandardCopyOption.ATOMIC_MOVE);
            records.put(id,next);
        }
        Files.delete(pending);
        frozen.remove(id);
        return next;
    }
}
