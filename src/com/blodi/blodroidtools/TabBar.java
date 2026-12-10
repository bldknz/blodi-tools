package com.blodi.blodroidtools;

/** Common API of the glass tab bar (iOS) and the flat tab bar (other styles). */
public interface TabBar {
    void setOnSelect(GlassTabBar.OnSelect l);
    void setSelected(int index);
}
