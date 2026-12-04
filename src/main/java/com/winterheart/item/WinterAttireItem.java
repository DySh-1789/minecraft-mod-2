package com.winterheart.item;

import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

public class WinterAttireItem extends ArmorItem {
    public WinterAttireItem(Holder<ArmorMaterial> material, Type type, Properties properties) {
        super(material, type, properties);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("tooltip.winterheart.winter_attire").withStyle(ChatFormatting.AQUA));
        if (this.getType() == Type.BOOTS) {
            tooltip.add(Component.translatable("tooltip.winterheart.winter_boots_snow").withStyle(ChatFormatting.GRAY));
        }
    }
}
