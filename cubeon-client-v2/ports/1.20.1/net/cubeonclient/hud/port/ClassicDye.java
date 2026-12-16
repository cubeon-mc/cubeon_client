package net.cubeonclient.hud.port;
public final class ClassicDye {public static int rgb(net.minecraft.world.item.DyeColor color){float[] a=color.getTextureDiffuseColors();return Math.round(a[0]*255)<<16|Math.round(a[1]*255)<<8|Math.round(a[2]*255);}}
