package com.avisnetwork.glyphmagic.registry;

import com.avisnetwork.glyphmagic.item.GlyphItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;

public final class ModItems {

    public static final DeferredRegister<Item> ITEMS =
            DeferredRegister.create(ForgeRegistries.ITEMS, "glyphmagic");

    /** O "Ponto Vermelho" - item genérico que carrega qualquer glifo reconhecido via NBT. */
    public static final RegistryObject<Item> GLYPH_SHARD = ITEMS.register("glyph_shard",
            () -> new GlyphItem(new Item.Properties()
                    .stacksTo(16)
                    .rarity(net.minecraft.world.item.Rarity.RARE)));

    /** O Tinteiro Arcano - item usado para abrir a tela de desenho. */
    public static final RegistryObject<Item> ARCANE_INKWELL = ITEMS.register("arcane_inkwell",
            () -> new com.avisnetwork.glyphmagic.item.ArcaneInkwellItem(new Item.Properties().stacksTo(1)));

    /** Orbe do combo Corte-Barreira (círculo esquerdo + linha horizontal direita). */
    public static final RegistryObject<Item> CUT_BARRIER_ORB = ITEMS.register("cut_barrier_orb",
            () -> new com.avisnetwork.glyphmagic.item.CutBarrierOrbItem(new Item.Properties()
                    .stacksTo(16)
                    .rarity(net.minecraft.world.item.Rarity.EPIC)));

    private ModItems() {}
}
