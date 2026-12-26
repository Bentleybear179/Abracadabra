package net.bentleybear.abracadabra.buildinggadgets.api.gadgets;

import net.bentleybear.abracadabra.buildinggadgets.util.modes.BaseMode;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.BuildToMe;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.Copy;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.Cut;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.Grid;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.HorizontalRow;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.HorizontalWall;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.Paste;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.Stairs;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.Surface;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.VerticalColumn;
import net.bentleybear.abracadabra.buildinggadgets.util.modes.VerticalWall;
import com.google.common.collect.ImmutableSortedSet;
import java.util.HashMap;
import java.util.LinkedHashSet;

public enum GadgetModes {
    INSTANCE;

    private final HashMap<GadgetTarget, LinkedHashSet<BaseMode>> gadgetModes = new HashMap<>();

    GadgetModes() {
        this.setupDefaultModes();
    }

    private void setupDefaultModes() {
        HashMap<GadgetTarget, LinkedHashSet<BaseMode>> modes = new HashMap<>();
        modes.put(GadgetTarget.BUILDING, new LinkedHashSet<BaseMode>() {
            {
                this.add(new BuildToMe());
                this.add(new VerticalWall());
                this.add(new VerticalColumn(false));
                this.add(new Surface(false));
                this.add(new HorizontalWall());
                this.add(new Stairs());
                this.add(new HorizontalRow(false));
                this.add(new Grid(false));
            }
        });
        modes.put(GadgetTarget.EXCHANGING, new LinkedHashSet<BaseMode>() {
            {
                this.add(new Surface(true));
                this.add(new VerticalColumn(true));
                this.add(new HorizontalRow(true));
                this.add(new Grid(true));
            }
        });
        modes.put(GadgetTarget.DESTRUCTION, new LinkedHashSet<BaseMode>() {});
        modes.put(GadgetTarget.COPYPASTE, new LinkedHashSet<BaseMode>() {
            {
                this.add(new Copy());
                this.add(new Paste());
            }
        });
        modes.put(GadgetTarget.CUTPASTE, new LinkedHashSet<BaseMode>() {
            {
                this.add(new Cut());
                this.add(new Paste());
            }
        });
        this.gadgetModes.putAll(modes);
    }

    public boolean registerMode(GadgetTarget target, BaseMode mode) {
        return this.gadgetModes.computeIfAbsent(target, key -> new LinkedHashSet<>()).add(mode);
    }

    public ImmutableSortedSet<BaseMode> getModesForGadget(GadgetTarget target) {
        return ImmutableSortedSet.copyOf(this.gadgetModes.computeIfAbsent(target, key -> new LinkedHashSet<>()));
    }
}
