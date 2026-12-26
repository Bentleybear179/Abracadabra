package net.bentleybear.abracadabra.buildinggadgets.util.datatypes;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;

public class TagPos {
    public CompoundTag tag;
    public BlockPos pos;

    public TagPos(CompoundTag tag, BlockPos pos) {
        this.tag = tag;
        this.pos = pos;
    }

    public TagPos(CompoundTag compoundTag) {
        if (!compoundTag.contains("blocktag") || !compoundTag.contains("blockpos")) {
            this.tag = null;
            this.pos = null;
        }

        this.tag = compoundTag.getCompoundOrEmpty("tedata");
        this.pos = BlockPos.of(compoundTag.getLongOr("blockpos", 0L));
    }

    public CompoundTag getTag() {
        CompoundTag compoundTag = new CompoundTag();
        compoundTag.put("tedata", this.tag);
        compoundTag.putLong("blockpos", this.pos.asLong());
        return compoundTag;
    }

    @Override
    public boolean equals(Object obj) {
        return !(obj instanceof TagPos) ? false : ((TagPos)obj).tag.equals(this.tag) && ((TagPos)obj).pos.equals(this.pos);
    }
}
