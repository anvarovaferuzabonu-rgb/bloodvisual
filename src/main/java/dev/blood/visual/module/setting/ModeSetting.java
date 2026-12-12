package dev.blood.visual.module.setting;

/** Выбор из списка (листается кликом ЛКМ/ПКМ в панели настроек). */
public final class ModeSetting extends Setting<Integer> {
    public final String[] modes;

    public ModeSetting(String name, String... modes) {
        super(name, 0);
        this.modes = modes;
    }

    public int index() { return value; }
    public String current() { return modes[value]; }
    public void next() { value = (value + 1) % modes.length; }
    public void prev() { value = (value + modes.length - 1) % modes.length; }
}
