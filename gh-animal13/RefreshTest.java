package animalbreeding;
import java.util.*;

class RefreshTest {
    public static void main(String[] args) throws Exception {
        long tick = 750_000_000L;
        var a = Set.of("A");
        var both = Set.of("A","B");
        Set<String> none = Set.of();
        NameplateRefresh.reset();
        for (int i=0;i<4800;i++) assert !NameplateRefresh.decide(none,i*tick);
        long t = 4800*tick;
        int scans = 0;
        for (int i=0;i<4800;i++) if (NameplateRefresh.decide(a,t+i*tick)) scans++;
        assert scans==600 : scans;
        t += 4800*tick;
        assert NameplateRefresh.decide(both,t);
        assert !NameplateRefresh.decide(both,t+tick);
        var viewers = new HashSet<>(both);
        Thread callback = new Thread(() -> NameplateRefresh.joined("A"));
        callback.start();
        callback.join();
        assert NameplateRefresh.decide(both,t+2*tick);
        assert NameplateRefresh.prune(viewers,both);
        assert viewers.equals(Set.of("B"));
        viewers.add("A");
        assert NameplateRefresh.decide(a,t+3*tick);
        assert NameplateRefresh.prune(viewers,a);
        assert viewers.equals(a);
        assert NameplateRefresh.decide(none,t+4*tick) && NameplateRefresh.empty();
        assert !NameplateRefresh.decide(none,t+5*tick);
        assert NameplateRefresh.decide(a,t+6*tick);
        NameplateRefresh.reset();
        assert NameplateRefresh.decide(a,t+7*tick);
        System.out.println("1h simulated: empty 0, occupied "+scans+"/4800 scans. Join, rejoin, leave and reload passed.");
    }
}
