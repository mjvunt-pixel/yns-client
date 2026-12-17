package dev.yns.hud.element;

import net.minecraft.client.MinecraftClient;
import net.minecraft.resource.ResourcePackProfile;

public class PackElement extends TextElement {
    public PackElement() { super("pack", "Pack Display", 4, 330, false); }

    @Override
    protected String[][] rows(MinecraftClient mc, boolean editing) {
        String name = "Default";
        for (ResourcePackProfile p : mc.getResourcePackManager().getEnabledProfiles()) {
            String id = p.getId();
            if (!id.startsWith("file/") && !id.equals("server")) continue;   // only real resource packs
            name = p.getDisplayName().getString();
        }
        if (name.length() > 28) name = name.substring(0, 27) + "…";
        return new String[][]{{"PACK", name}};
    }
}
