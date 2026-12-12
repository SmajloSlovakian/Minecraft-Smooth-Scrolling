package io.github.smajloslovakian.smoothscroll.duck;


public interface GuiGraphicsExtractorDuck {
    void pushMousePos(int x, int y);
    void popMousePos();
}