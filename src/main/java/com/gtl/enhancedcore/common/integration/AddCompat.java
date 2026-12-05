package com.gtl.enhancedcore.common.integration;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * ADD 3.3 / 3.6 双版本适配的能力探测入口。
 *
 * <p>整合包里的 ADD 版本串被改过（3.3-fix15 / 3.6.3Custom），不能靠版本号判断；
 * 一律问「这个能力现在在不在」。能力缺失时调用方走静默跳过分支，不抛异常。
 */
public final class AddCompat {

    public static final String MOD_ID = "gtladditions";

    private AddCompat() {
    }

    public static boolean loaded() {
        return ModList.get() != null && ModList.get().isLoaded(MOD_ID);
    }

    /** 类是否存在（内嵌类用 $）。 */
    public static boolean hasClass(String className) {
        if (!loaded()) return false;
        try {
            Class.forName(className, false, AddCompat.class.getClassLoader());
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }

    /** 物品是否注册。 */
    public static boolean hasItem(String path) {
        return loaded() && ForgeRegistries.ITEMS.containsKey(new ResourceLocation(MOD_ID, path));
    }

    /** 方法是否存在（用于 mixin 注入前的运行期确认）。 */
    public static boolean hasMethod(String className, String methodName, Class<?>... params) {
        if (!hasClass(className)) return false;
        try {
            Class<?> type = Class.forName(className, false, AddCompat.class.getClassLoader());
            type.getMethod(methodName, params);
            return true;
        } catch (Throwable ignored) {
            return false;
        }
    }
}
