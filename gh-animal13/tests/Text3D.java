package net.risingworld.api.worldelements;
import net.risingworld.api.objects.Npc;
public final class Text3D extends GameObject {
    public long npc;
    public String text;
    public Text3D(String value){text=value;}
    public void setText(String value){text=value;}
    public void setBillboard(boolean b){}
    public void setAlwaysVisible(boolean b){}
    public void setFontSize(float size){}
    public void setLocalPosition(float x,float y,float z){}
    public void attachTo(Npc n,AttachTarget target){npc=n.getGlobalID();}
}
