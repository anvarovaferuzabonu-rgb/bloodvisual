package dev.blood.visual.module.impl;

import dev.blood.visual.module.Category;
import dev.blood.visual.module.Module;

/** Включает красное главное меню (замена выполняется в BloodVisual). */
public final class MainMenuModule extends Module {
    public MainMenuModule() {
        super("Main Menu", "Red Blood Visual main menu instead of the vanilla one.", Category.UTILITIES, true);
    }
}
