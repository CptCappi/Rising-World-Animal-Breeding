package net.risingworld.api;
public abstract class Plugin {
    // No native plugin initialization or real timer. The harness calls each poll directly.
    public void executeDelayed(float seconds,Runnable task){}
}
